package com.yok.touchlock

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var root: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun text(t: String, size: Float, top: Int = 0): TextView {
        val tv = TextView(this)
        tv.text = t
        tv.textSize = size
        tv.setPadding(0, dp(top), 0, dp(4))
        return tv
    }

    private fun slider(title: (Int) -> String, min: Int, max: Int, cur: Int, onChange: (Int) -> Unit) {
        val t = text(title(cur), 16f, 16)
        val s = SeekBar(this)
        s.max = max - min
        s.progress = cur - min
        s.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                t.text = title(p + min)
                onChange(p + min)
            }
            override fun onStartTrackingTouch(sb: SeekBar) {}
            override fun onStopTrackingTouch(sb: SeekBar) {}
        })
        root.addView(t)
        root.addView(s)
    }

    private fun choice(title: String, labels: List<String>, cur: Int, onChange: (Int) -> Unit) {
        root.addView(text(title, 16f, 16))
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        sp.setSelection(cur.coerceIn(0, labels.size - 1))
        sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: View?, pos: Int, id: Long) = onChange(pos)
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
        root.addView(sp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(40), dp(20), dp(24))

        root.addView(text("נעילת מגע", 26f))
        root.addView(
            text(
                "1. הפעל את שירות הנגישות \"נעילת מגע\".\n" +
                    "2. כפתור המנעול יופיע בסרגל הניווט (בניווט בשלושה כפתורים). את המיקום מכוונים למטה, ותוך כדי הזזה רואים את השינוי בזמן אמת.\n" +
                    "3. נגיעה בכפתור או החלקה ממנו כלפי מעלה (לפי ההגדרה) נועלת את המגע.",
                15f, 12
            )
        )

        val open = Button(this)
        open.text = "פתח הגדרות נגישות"
        open.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        root.addView(open)

        // ---- הכפתור בסרגל ----
        root.addView(text("הכפתור בסרגל הניווט", 20f, 24))
        val sw = Switch(this)
        sw.text = "הצג כפתור נעילה"
        sw.isChecked = Prefs.btnEnabled(this)
        sw.setOnCheckedChangeListener { _, c -> Prefs.setBtnEnabled(this, c) }
        root.addView(sw)

        slider({ "מיקום אופקי: $it%" }, 0, 100, Prefs.btnX(this)) { Prefs.setBtnX(this, it) }
        slider({ "הזזה למעלה: $it" }, 0, 120, Prefs.btnY(this)) { Prefs.setBtnY(this, it) }
        slider({ "גודל הסמל: $it" }, 16, 40, Prefs.btnSize(this)) { Prefs.setBtnSize(this, it) }
        choice("צבע הסמל", listOf("לבן", "שחור"), Prefs.btnColor(this)) { Prefs.setBtnColor(this, it) }
        choice(
            "איך נועלים", listOf("נגיעה", "החלקה למעלה", "נגיעה או החלקה"), Prefs.mode(this)
        ) { Prefs.setMode(this, it) }

        // ---- בזמן הנעילה ----
        root.addView(text("בזמן הנעילה", 20f, 28))
        slider(
            { if (it == 0) "בהירות: לפי המערכת" else "בהירות: $it%" },
            0, 100, Prefs.brightness(this)
        ) { Prefs.setBrightness(this, it) }

        val values = listOf(0, 5, 15, 30, 60, 120)
        choice(
            "פתיחה אוטומטית",
            listOf("ללא הגבלה", "5 דקות", "15 דקות", "30 דקות", "שעה", "שעתיים"),
            values.indexOf(Prefs.minutes(this)).coerceAtLeast(0)
        ) { Prefs.setMinutes(this, values[it]) }

        setContentView(ScrollView(this).also { it.addView(root) })
    }
}
