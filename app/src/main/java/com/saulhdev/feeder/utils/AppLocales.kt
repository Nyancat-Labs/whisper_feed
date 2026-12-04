package com.saulhdev.feeder.utils

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList

/**
 * The language Whisper should be in right now: the one chosen for it in
 * Android's per-app language setting, or the phone's own when none is.
 *
 * Asked of the system each time rather than read from a context, because a
 * context made earlier keeps the language it was made with. The launcher page
 * is drawn in such a context, made once when the launcher connects, so a
 * language changed afterwards never reached it: the app in Polish, the
 * launcher page still in English (owner, 4 December 2026, Szept 624).
 */
object AppLocales {
    fun current(context: Context): LocaleList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val own = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            if (own != null && !own.isEmpty) return own
        }
        return Resources.getSystem().configuration.locales
    }

    /** [context] again, in [locales]: the same everything else. */
    fun localized(context: Context, locales: LocaleList): Context {
        if (context.resources.configuration.locales == locales) return context
        val config = Configuration(context.resources.configuration).apply { setLocales(locales) }
        return context.createConfigurationContext(config)
    }
}
