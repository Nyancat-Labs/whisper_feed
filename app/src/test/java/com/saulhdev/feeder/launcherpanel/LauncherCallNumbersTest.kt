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

import android.app.Application
import android.os.Parcel
import android.view.WindowManager
import androidx.test.core.app.ApplicationProvider
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback
import com.google.android.libraries.launcherclient.LauncherOverlayInterfaceBinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Szept 972: four of the launcher's calls were numbered differently here, so
 * "close the page" was refused. The numbers are ILauncherOverlay.aidl's.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LauncherCallNumbersTest {

    private val calls = mutableListOf<String>()

    private val binder = object : LauncherOverlayInterfaceBinder() {
        override fun startScroll() { calls += "startScroll" }
        override fun onScroll(progress: Float) { calls += "onScroll $progress" }
        override fun endScroll() { calls += "endScroll" }
        override fun windowAttached(bundle: android.os.Bundle?, callback: ILauncherOverlayCallback?) { calls += "attached" }
        override fun windowAttached(attrs: WindowManager.LayoutParams, callbacks: ILauncherOverlayCallback, options: Int) { calls += "attached" }
        override fun windowDetached(isChangingConfigurations: Boolean) { calls += "detached $isChangingConfigurations" }
        override fun closeOverlay(options: Int) { calls += "close $options" }
        override fun onPause() { calls += "onPause" }
        override fun onResume() { calls += "onResume" }
        override fun openOverlay(options: Int) { calls += "open $options" }
        override fun requestVoiceDetection(start: Boolean) { calls += "voice $start" }
        override fun setActivityState(state: Int) { calls += "state $state" }
    }

    private fun call(code: Int, arg: Int? = null): Boolean {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken("com.google.android.libraries.launcherclient.ILauncherOverlay")
            arg?.let(data::writeInt)
            data.setDataPosition(0)
            return binder.transact(code, data, reply, 0)
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    @Test
    fun `each number is the call the launcher means by it`() {
        assertTrue(call(5, 1))
        assertTrue("close the page is heard", call(6, 1))
        assertTrue(call(7))
        assertTrue(call(8))
        assertTrue(call(9, 1))
        assertTrue(call(10, 0))
        assertTrue(call(16, 3))
        assertEquals(listOf("detached true", "close 1", "onPause", "onResume", "open 1", "voice false", "state 3"), calls)
    }

    @Test
    fun `a call nobody knows is still refused`() {
        ApplicationProvider.getApplicationContext<Application>()
        assertFalse(call(40))
    }
}
