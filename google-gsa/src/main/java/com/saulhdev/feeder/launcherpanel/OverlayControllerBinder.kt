package com.saulhdev.feeder.launcherpanel

import androidx.core.os.BundleCompat
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.util.Log
import android.util.Pair
import android.view.WindowManager.LayoutParams
import com.google.android.libraries.launcherclient.ILauncherOverlayCallback
import com.google.android.libraries.launcherclient.LauncherOverlayInterfaceBinder

class OverlayControllerBinder(
    private val overlaysController: OverlaysController,
    val callerUid: Int,
    val packageName: String,
    val serverVersion: Int,
    val clientVersion: Int
) : LauncherOverlayInterfaceBinder() {
    private var baseCallback: BaseCallback = BaseCallback()
    private var mainThreadHandler = Handler(Looper.getMainLooper(), baseCallback)
    private var callback: ILauncherOverlayCallback? = null
    var options: Int = 0
    private var lastAttachWasLandscape: Boolean = false

    private fun checkCallerId() {
        if (getCallingUid() != callerUid) {
            throw RuntimeException("Invalid client")
        }
    }


    override fun startScroll() {
        checkCallerId()
        Message.obtain(this.mainThreadHandler, 3).sendToTarget()
    }

    override fun endScroll() {
        checkCallerId()
        Message.obtain(this.mainThreadHandler, 5).sendToTarget()
    }

    override fun onScroll(progress: Float) {
        checkCallerId()
        Message.obtain(this.mainThreadHandler, 4, progress).sendToTarget()
    }

    // Older launchers, which don't know setActivityState.
    override fun onPause() = setActivityState(0)

    override fun onResume() = setActivityState(3)

    override fun openOverlay(options: Int) {
        checkCallerId()
        this.mainThreadHandler.removeMessages(6)
        Message.obtain(this.mainThreadHandler, 6, 1, options).sendToTarget()
    }

    override fun closeOverlay(options: Int) {
        checkCallerId()
        mainThreadHandler.removeMessages(6)
        Message.obtain(mainThreadHandler, 6, 0, options).sendToTarget()
    }

    /**
     * The launcher came to the front or left it: 1 is started, 3 resumed as
     * well. What the page does then is [OverlayController.onLauncherState].
     *
     * Not a closeOverlay, which these calls were taken for. Of those only the
     * last one waiting is kept, and with the main thread busy starting the
     * article that was tapped, "paused", "stopped" and "Home was pressed"
     * took each other's place: the page stayed open after Home (Szept 1008).
     */
    override fun setActivityState(state: Int) {
        checkCallerId()
        Message.obtain(mainThreadHandler, 1, state).sendToTarget()
    }

    /** Nothing to listen for: there is no voice search here. */
    override fun requestVoiceDetection(start: Boolean) = checkCallerId()

    @Synchronized
    override fun windowAttached(attrs: LayoutParams, callbacks: ILauncherOverlayCallback, options: Int) {
        Log.d("Google gsa", "windowAttached called with options: $options")
        val bundle = Bundle().apply {
            putParcelable("layout_params", attrs)
            putInt("client_options", options)
        }
        checkCallerId()
        val configuration: Configuration? = Configuration()
        lastAttachWasLandscape = configuration?.orientation == 2
        callback = callbacks
        BL(bundle.getInt("client_options", 7))
        Message.obtain(mainThreadHandler, 0, 1, 0, Pair.create(bundle, callback)).sendToTarget()
    }

    @Synchronized
    override fun windowAttached(bundle: Bundle?, callback: ILauncherOverlayCallback?) {
        checkCallerId()
        val configuration = BundleCompat.getParcelable(bundle!!, "configuration", Configuration::class.java)
        lastAttachWasLandscape = configuration != null && configuration.orientation == 2
        BL(bundle.getInt("client_options", 7))
        Message.obtain(
            this.mainThreadHandler,
            0,
            1,
            0,
            Pair.create<Bundle?, ILauncherOverlayCallback?>(bundle, callback)
        ).sendToTarget()
    }

    @Synchronized
    fun BL(i: Int) {
        val newOptions = if ((i and 11) != 0 && (i and 1) != 0) 1 else i and 11
        if (options != newOptions) {
            mainThreadHandler.removeCallbacksAndMessages(null)
            Message.obtain(mainThreadHandler, 0, 0, 0).sendToTarget()
            of(true)
            options = newOptions
            baseCallback = if (options == 1) {
                MinusOneOverlayCallback(overlaysController, this)
            } else {
                BaseCallback()
            }
            mainThreadHandler = Handler(Looper.getMainLooper(), baseCallback)
        }
    }


    /**
     * The launcher's window went away. Its panel went with it, and the next
     * attach replaces what is left here, so nothing is closed: a new launcher
     * window can attach before the old one says it is gone.
     */
    override fun windowDetached(isChangingConfigurations: Boolean) = checkCallerId()

    @Synchronized
    fun destroy() {
        synchronized(overlaysController) {
            of(false)
        }
    }
    @Synchronized
    private fun of(isChangingConfigurations: Boolean) {
        // 2 is what OverlayControllerCallback closes the panel on. This sent
        // 11, which nothing listened for, so the window stayed (Szept 967).
        Message.obtain(mainThreadHandler, 2, if (isChangingConfigurations) 1 else 0, 0).sendToTarget()
    }

    fun a(callback: ILauncherOverlayCallback?, i: Int) {
        callback?.let {
            try {
                it.overlayStatusChanged(overlaysController.defaultVersion or i)
            } catch (_: Throwable) {
                // Ignored as per original
            }
        }
    }
}