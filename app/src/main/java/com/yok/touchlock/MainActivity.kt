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
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(40), dp(20), dp(24))

        fun text(t: String, size: Float, top: Int = 0): TextView {
            val tv = TextView(this)
            tv.text = t
            tv.textSize = size
            tv.setPadding(0, dp(top), 0, dp(4))
            return tv
        }

        root.addView(text("נעילת מגע", 26f))
        root.addView(
            text(
                "1. הפעל את שירות הנגישות \"נעילת מגע\".\n" +
                    "2. עבור לניווט בשלושה כפתורים והגדר את כפתור הנגישות כקיצור הדרך בסרגל.\n" +
                    "3. לחץ על המנעול בסרגל כדי לנעול. גע במסך כדי להציג בהירות, טיימר והחלקה לפתיחה.",
                15f, 12
            )
        )

        val open = Button(this)
        open.text = "פתח הגדרות נגישות"
        open.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        root.addView(open)

        // בהירות ברירת מחדל
        fun bLabel(v: Int) = if (v == 0) "בהירות בזמן נעילה: לפי המערכת" else "בהירות בזמן נעילה: $v%"
        val bText = text(bLabel(Prefs.brightness(this)), 16f, 20)
        root.addView(bText)
        val bBar = SeekBar(this)
        bBar.max = 100
        bBar.progress = Prefs.brightness(this)
        bBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                Prefs.setBrightness(this@MainActivity, p)
                bText.text = bLabel(p)
            }
            override fun onStartTrackingTouch(s: SeekBar) {}
            override fun onStopTrackingTouch(s: SeekBar) {}
        })
        root.addView(bBar)
        root.addView(text("0 = לפי המערכת", 12f))

        // טיימר ברירת מחדל
        root.addView(text("פתיחה אוטומטית", 16f, 20))
        val values = listOf(0, 5, 15, 30, 60, 120)
        val labels = listOf("ללא הגבלה", "5 דקות", "15 דקות", "30 דקות", "שעה", "שעתיים")
        val spinner = Spinner(this)
        spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, labels)
        spinner.setSelection(values.indexOf(Prefs.minutes(this)).coerceAtLeast(0))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>, v: View?, pos: Int, id: Long) {
                Prefs.setMinutes(this@MainActivity, values[pos])
            }
            override fun onNothingSelected(p: AdapterView<*>) {}
        }
        root.addView(spinner)

        setContentView(ScrollView(this).also { it.addView(root) })
    }
}
