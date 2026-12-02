package com.yok.touchlock

import android.accessibilityservice.AccessibilityButtonController
import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import kotlin.math.abs

class TouchLockService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var wm: WindowManager? = null
    private var root: FrameLayout? = null
    private var panel: View? = null
    private var lp: WindowManager.LayoutParams? = null
    private var minutes = 0
    private var brightness = 0

    private val unlockRunnable = Runnable { unlock() }
    private val hideRunnable = Runnable { panel?.visibility = View.GONE }

    private var btn: FrameLayout? = null
    private var btnIcon: ImageView? = null
    private var btnLp: WindowManager.LayoutParams? = null
    private var downX = 0f
    private var downY = 0f
    private val prefsListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> updateButton() }

    private val accent = 0xFF3E91FF.toInt()
    private val chipOff = 0x33FFFFFF

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        accessibilityButtonController.registerAccessibilityButtonCallback(
            object : AccessibilityButtonController.AccessibilityButtonCallback() {
                override fun onClicked(controller: AccessibilityButtonController) {
                    if (root == null) lock() else showPanel()
                }
            }
        )
        getSharedPreferences("touchlock", MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(prefsListener)
        createButton()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateButton()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        unlock()
        removeButton()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        unlock()
        removeButton()
        super.onDestroy()
    }

    // ---------- כפתור הנעילה הצף בסרגל הניווט ----------

    private fun navBarHeight(): Int {
        val id = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id)
        else (48 * resources.displayMetrics.density).toInt()
    }

    private fun createButton() {
        if (btn != null) return
        val frame = FrameLayout(this)
        val icon = ImageView(this)
        icon.setImageResource(R.drawable.ic_lock)
        frame.addView(icon, FrameLayout.LayoutParams(10, 10, Gravity.CENTER))
        frame.setOnTouchListener { v, e -> onButtonTouch(v, e) }

        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        p.gravity = Gravity.BOTTOM or Gravity.LEFT
        try {
            wm?.addView(frame, p)
            btn = frame
            btnIcon = icon
            btnLp = p
            updateButton()
        } catch (e: Exception) {
            btn = null
        }
    }

    private fun updateButton() {
        val v = btn ?: return
        val icon = btnIcon ?: return
        val p = btnLp ?: return
        val d = resources.displayMetrics.density

        v.visibility = if (Prefs.btnEnabled(this)) View.VISIBLE else View.GONE

        val size = (Prefs.btnSize(this) * d).toInt()
        icon.layoutParams = FrameLayout.LayoutParams(size, size, Gravity.CENTER)
        icon.setColorFilter(if (Prefs.btnColor(this) == 0) 0xFFFFFFFF.toInt() else 0xFF000000.toInt())
        icon.alpha = 0.9f

        val w = size + (28 * d).toInt()
        p.width = w
        p.height = navBarHeight()
        val screenW = resources.displayMetrics.widthPixels
        p.x = (screenW * Prefs.btnX(this) / 100f - w / 2f).toInt()
        p.y = (Prefs.btnY(this) * d).toInt()
        try { wm?.updateViewLayout(v, p) } catch (_: Exception) {}
    }

    private fun onButtonTouch(v: View, e: MotionEvent): Boolean {
        val d = resources.displayMetrics.density
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = e.rawX
                downY = e.rawY
                v.alpha = 0.5f
            }
            MotionEvent.ACTION_UP -> {
                v.alpha = 1f
                val dy = downY - e.rawY
                val dx = abs(e.rawX - downX)
                val mode = Prefs.mode(this)
                val isSwipe = dy > 36 * d && dy > dx
                val isTap = abs(dy) < 12 * d && dx < 12 * d
                if ((isSwipe && mode != 0) || (isTap && mode != 1)) {
                    v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                    lock()
                }
            }
            MotionEvent.ACTION_CANCEL -> v.alpha = 1f
        }
        return true
    }

    private fun removeButton() {
        getSharedPreferences("touchlock", MODE_PRIVATE)
            .unregisterOnSharedPreferenceChangeListener(prefsListener)
        btn?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        btn = null
        btnIcon = null
        btnLp = null
    }

    // ---------- נעילה / פתיחה ----------

    private fun lock() {
        if (root != null) return
        minutes = Prefs.minutes(this)
        brightness = Prefs.brightness(this)

        val view = buildOverlay()
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        )
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        applyBrightness(p)

        try {
            wm?.addView(view, p)
            root = view as FrameLayout
            lp = p
            startTimer()
        } catch (e: Exception) {
            root = null
            lp = null
        }
    }

    private fun unlock() {
        handler.removeCallbacks(unlockRunnable)
        handler.removeCallbacks(hideRunnable)
        root?.let { try { wm?.removeView(it) } catch (_: Exception) {} }
        root = null
        panel = null
        lp = null
    }

    private fun startTimer() {
        handler.removeCallbacks(unlockRunnable)
        if (minutes > 0) handler.postDelayed(unlockRunnable, minutes * 60_000L)
    }

    private fun applyBrightness(p: WindowManager.LayoutParams) {
        p.screenBrightness =
            if (brightness > 0) brightness / 100f
            else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    private fun showPanel() {
        panel?.visibility = View.VISIBLE
        scheduleHide()
    }

    private fun scheduleHide() {
        handler.removeCallbacks(hideRunnable)
        handler.postDelayed(hideRunnable, 4000)
    }

    // ---------- ממשק השכבה ----------

    private fun buildOverlay(): View {
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val frame = FrameLayout(this)
        frame.setBackgroundColor(0x01000000) // כמעט שקוף, אבל קולט מגע
        frame.setOnTouchListener { _, e ->
            if (e.actionMasked == MotionEvent.ACTION_DOWN) showPanel()
            true
        }

        // סמל מנעול קטן בתחתית
        val hint = ImageView(this)
        hint.setImageResource(R.drawable.ic_lock)
        hint.alpha = 0.35f
        frame.addView(hint, FrameLayout.LayoutParams(dp(28), dp(28)).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            bottomMargin = dp(110)
        })

        // לוח הבקרה במרכז
        val p = LinearLayout(this)
        p.orientation = LinearLayout.VERTICAL
        p.gravity = Gravity.CENTER_HORIZONTAL
        p.setPadding(dp(20), dp(20), dp(20), dp(20))
        p.background = GradientDrawable().apply {
            cornerRadius = dp(28).toFloat()
            setColor(0xE6202124.toInt())
        }
        p.visibility = View.GONE

        fun text(t: String, size: Float, bold: Boolean = false) = TextView(this).apply {
            text = t
            textSize = size
            setTextColor(0xFFFFFFFF.toInt())
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

        p.addView(text("המסך נעול", 17f, true))

        // בהירות
        val bRow = LinearLayout(this)
        bRow.orientation = LinearLayout.HORIZONTAL
        bRow.gravity = Gravity.CENTER_VERTICAL
        bRow.addView(text("☀", 20f))
        val bBar = SeekBar(this)
        bBar.max = 100
        bBar.progress = if (brightness > 0) brightness else 50
        bBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, prog: Int, fromUser: Boolean) {
                if (!fromUser) return
                brightness = prog.coerceAtLeast(1)
                lp?.let { params ->
                    applyBrightness(params)
                    root?.let { try { wm?.updateViewLayout(it, params) } catch (_: Exception) {} }
                }
                scheduleHide()
            }
            override fun onStartTrackingTouch(s: SeekBar) { handler.removeCallbacks(hideRunnable) }
            override fun onStopTrackingTouch(s: SeekBar) { scheduleHide() }
        })
        bRow.addView(bBar, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        p.addView(bRow, LinearLayout.LayoutParams(dp(280), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(14)
        })

        // טיימר
        p.addView(text("פתיחה אוטומטית אחרי (דקות)", 13f), LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(14) })

        val options = listOf("∞" to 0, "5" to 5, "15" to 15, "30" to 30, "60" to 60)
        val chips = mutableListOf<TextView>()
        fun refreshChips() {
            chips.forEachIndexed { i, t ->
                (t.background as GradientDrawable).setColor(if (options[i].second == minutes) accent else chipOff)
            }
        }
        val tRow = LinearLayout(this)
        tRow.orientation = LinearLayout.HORIZONTAL
        options.forEach { (label, value) ->
            val chip = text(label, 15f)
            chip.gravity = Gravity.CENTER
            chip.setPadding(0, dp(10), 0, dp(10))
            chip.background = GradientDrawable().apply { cornerRadius = dp(20).toFloat() }
            chip.setOnClickListener {
                minutes = value
                Prefs.setMinutes(this, value)
                refreshChips()
                startTimer()
                scheduleHide()
            }
            chips.add(chip)
            tRow.addView(chip, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(4)
                marginStart = dp(4)
            })
        }
        refreshChips()
        p.addView(tRow, LinearLayout.LayoutParams(dp(280), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(6)
        })

        // החלקה לפתיחה
        val swipe = SwipeUnlockView(this)
        swipe.onUnlock = { unlock() }
        swipe.onActivity = { handler.removeCallbacks(hideRunnable); scheduleHide() }
        p.addView(swipe, LinearLayout.LayoutParams(dp(280), dp(56)).apply { topMargin = dp(20) })

        frame.addView(p, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER
        ))
        panel = p
        return frame
    }
}
