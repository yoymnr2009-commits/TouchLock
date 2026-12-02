package com.yok.touchlock

import android.content.Context

object Prefs {
    private fun sp(c: Context) = c.getSharedPreferences("touchlock", Context.MODE_PRIVATE)

    /** 0 = לפי המערכת, 1..100 = בהירות קבועה בזמן הנעילה */
    fun brightness(c: Context) = sp(c).getInt("brightness", 0)
    fun setBrightness(c: Context, v: Int) = sp(c).edit().putInt("brightness", v).apply()

    /** 0 = ללא הגבלה, אחרת מספר דקות עד פתיחה אוטומטית */
    fun minutes(c: Context) = sp(c).getInt("minutes", 0)
    fun setMinutes(c: Context, v: Int) = sp(c).edit().putInt("minutes", v).apply()
}
