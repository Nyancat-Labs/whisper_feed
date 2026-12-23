/*
 * This file is part of Whisper
 * Copyright (c) 2026   Whisper contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.saulhdev.feeder.launcherpanel

import android.app.Activity
import android.app.Application
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * Szept 967: nine panel windows stood behind each other on a phone. A
 * connection that ended left its window, and the next one added another.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OnePanelTest {

    class PanelService : Service() {
        override fun onBind(intent: Intent?): IBinder? = null
    }

    private class Panels(private val service: Service) : OverlaysController(service) {
        val made = mutableListOf<OverlayController>()
        var closed = 0
        override fun createController(configuration: Configuration?, version: Int, clientVersion: Int): OverlayController =
            object : OverlayController(service, android.R.style.Theme_Material, android.R.style.Theme_Material) {
                override fun onDestroy() { closed++ }
            }.also { made += it }
    }

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val intent = Intent("com.android.launcher3.WINDOW_OVERLAY")
        .setData(Uri.parse("app://${app.packageName}:${Process.myUid()}?v=7&cv=9"))
    private lateinit var launcher: Activity
    private lateinit var service: Service
    private var before = 0

    @Before
    fun setUp() {
        shadowOf(app.packageManager).setPackagesForUid(Process.myUid(), app.packageName)
        launcher = Robolectric.buildActivity(Activity::class.java).setup().get()
        service = Robolectric.buildService(PanelService::class.java).create().get()
        before = windows()
    }

    private fun windows() = WindowInspector.getGlobalWindowViews().size
    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun attach(panels: Panels) {
        val binder = panels.onBind(intent) as OverlayControllerBinder
        binder.windowAttached(Bundle().apply {
            putParcelable("layout_params", WindowManager.LayoutParams().apply { copyFrom(launcher.window.attributes) })
            putParcelable("configuration", Configuration())
            putInt("client_options", 15)
        }, null)
        idle()
    }

    @Test
    fun `a launcher that disconnects leaves no window behind`() {
        val panels = Panels(service)
        attach(panels)
        assertEquals(before + 1, windows())
        panels.onUnbind(intent)
        idle()
        assertEquals(before, windows())
        assertEquals(1, panels.closed)
    }

    @Test
    fun `nine connections, one window`() {
        val panels = Panels(service)
        repeat(9) { attach(panels); panels.onUnbind(intent) }
        attach(panels)
        assertEquals(before + 1, windows())
        assertEquals(10, panels.made.size)
        assertEquals(9, panels.closed)
    }

    @Test
    fun `the service going away takes its window`() {
        val panels = Panels(service)
        attach(panels)
        panels.onDestroy()
        idle()
        assertEquals(before, windows())
    }

    @Test
    fun `a panel left by an earlier connection goes when the next one opens`() {
        val first = Panels(service)
        attach(first)
        // No word from the first connection that it ended.
        val second = Panels(service)
        attach(second)
        assertEquals(before + 1, windows())
        assertEquals(1, first.closed)
        assertEquals(0, second.closed)
        // Its late goodbye closes nothing twice, and not the new panel.
        first.onUnbind(intent)
        idle()
        assertEquals(before + 1, windows())
        assertEquals(1, first.closed)
    }

    @Test
    fun `the old launcher window's late detach leaves the new panel open`() {
        val panels = Panels(service)
        attach(panels)
        (panels.onBind(intent) as OverlayControllerBinder).requestVoiceDetection(false) // code 5, windowDetached
        idle()
        assertEquals(before + 1, windows())
        attach(panels)
        assertEquals(before + 1, windows())
    }
}
