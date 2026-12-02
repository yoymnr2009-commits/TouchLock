package com.yok.touchlock

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("touchlock", Context.MODE_PRIVATE)
    private fun i(c: Context, k: String, d: Int) = sp(c).getInt(k, d)
    private fun put(c: Context, k: String, v: Int) = sp(c).edit().putInt(k, v).apply()

    /** 0 = לפי המערכת, 1..100 = בהירות קבועה בזמן הנעילה */
    fun brightness(c: Context) = i(c, "brightness", 0)
    fun setBrightness(c: Context, v: Int) = put(c, "brightness", v)

    /** 0 = ללא הגבלה, אחרת מספר דקות עד פתיחה אוטומטית */
    fun minutes(c: Context) = i(c, "minutes", 0)
    fun setMinutes(c: Context, v: Int) = put(c, "minutes", v)

    /** הכפתור הצף בסרגל הניווט */
    fun btnEnabled(c: Context) = i(c, "btn_on", 1) == 1
    fun setBtnEnabled(c: Context, v: Boolean) = put(c, "btn_on", if (v) 1 else 0)

    /** מיקום אופקי באחוזים מרוחב המסך (מרכז הכפתור) */
    fun btnX(c: Context) = i(c, "btn_x", 66)
    fun setBtnX(c: Context, v: Int) = put(c, "btn_x", v)

    /** הזזה למעלה מהקצה התחתון, ב-dp */
    fun btnY(c: Context) = i(c, "btn_y", 0)
    fun setBtnY(c: Context, v: Int) = put(c, "btn_y", v)

    /** גודל הסמל ב-dp */
    fun btnSize(c: Context) = i(c, "btn_size", 24)
    fun setBtnSize(c: Context, v: Int) = put(c, "btn_size", v)

    /** 0 = לבן, 1 = שחור */
    fun btnColor(c: Context) = i(c, "btn_color", 0)
    fun setBtnColor(c: Context, v: Int) = put(c, "btn_color", v)

    /** 0 = נגיעה, 1 = החלקה למעלה, 2 = שניהם */
    fun mode(c: Context) = i(c, "mode", 2)
    fun setMode(c: Context, v: Int) = put(c, "mode", v)
}
