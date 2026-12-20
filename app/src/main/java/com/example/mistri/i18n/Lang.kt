package com.example.mistri.i18n

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

enum class Lang(val label: String, val short: String, val locale: Locale) {
    ENGLISH("English", "EN", Locale.forLanguageTag("en-IN")),
    HINDI("हिंदी", "हि", Locale.forLanguageTag("hi-IN")),
    TAMIL("தமிழ்", "த", Locale.forLanguageTag("ta-IN")),
    TELUGU("తెలుగు", "తె", Locale.forLanguageTag("te-IN")),
    BENGALI("বাংলা", "বা", Locale.forLanguageTag("bn-IN")),
    MARATHI("मराठी", "म", Locale.forLanguageTag("mr-IN")),
    KANNADA("ಕನ್ನಡ", "ಕ", Locale.forLanguageTag("kn-IN")),
    MALAYALAM("മലയാളം", "മ", Locale.forLanguageTag("ml-IN")),
}

/** The chosen language and the order the user arranged the language list in. */
object Settings {
    private var prefs: android.content.SharedPreferences? = null

    var lang by mutableStateOf(Lang.ENGLISH); private set
    var order by mutableStateOf(Lang.entries.toList()); private set

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs = p
        lang = p.getString("lang", null)?.let { n -> Lang.entries.firstOrNull { it.name == n } } ?: Lang.ENGLISH
        val saved = p.getString("order", null)?.split(',')?.mapNotNull { n -> Lang.entries.firstOrNull { it.name == n } }.orEmpty()
        order = (saved + Lang.entries.filter { it !in saved }).distinct()
    }

    fun select(l: Lang) { lang = l; prefs?.edit()?.putString("lang", l.name)?.apply() }

    fun move(from: Int, to: Int) {
        if (from == to || from !in order.indices || to !in order.indices) return
        val list = order.toMutableList()
        list.add(to, list.removeAt(from))
        order = list
        prefs?.edit()?.putString("order", list.joinToString(",") { it.name })?.apply()
    }
}
