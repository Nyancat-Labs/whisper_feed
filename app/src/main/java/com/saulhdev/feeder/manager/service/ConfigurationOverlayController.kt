package com.saulhdev.feeder.manager.service

import android.app.Service
import android.content.res.Configuration
import android.os.LocaleList
import com.saulhdev.feeder.utils.AppLocales
import com.saulhdev.feeder.launcherpanel.OverlayController
import com.saulhdev.feeder.launcherpanel.OverlaysController

class ConfigurationOverlayController(private val service: Service) : OverlaysController(service) {

    override fun createController(
        configuration: Configuration?,
        serverVersion: Int,
        clientVersion: Int
    ): OverlayController {
        val context = if (configuration != null) {
            service.createConfigurationContext(withOwnLocales(configuration, AppLocales.current(service)))
        } else service
        return OverlayView(context)
    }

    companion object {
        /**
         * The launcher's configuration (size, density, dark mode) with Whisper's own
         * language. The launcher sends its configuration, and its language is the
         * phone's, so a Whisper set to French in Android's per-app language setting
         * showed an English panel (owner, 3 December).
         */
        fun withOwnLocales(launcher: Configuration, own: LocaleList): Configuration =
            Configuration(launcher).apply { setLocales(own) }
    }
}
