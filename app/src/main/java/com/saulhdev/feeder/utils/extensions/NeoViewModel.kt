package com.saulhdev.feeder.utils.extensions

import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import org.koin.core.component.getScopeId
import org.koin.java.KoinJavaComponent

open class NeoViewModel : ViewModel() {
    init {
        Log.d(this::class.toString(), "neoviewmodel@koinscope: ${getScopeId()}")
    }
}

/**
 * A view model scoped to whatever owns this composition.
 *
 * The activity first, so that screens sharing a view model across navigation
 * get the same instance rather than one per back-stack entry.
 *
 * Falling back matters: the launcher overlay is a window on the launcher's
 * token and has no activity at all, so `LocalActivity.current` is null there
 * and the cast this used to do unconditionally threw. OverlayComposeHost
 * supplies its own ViewModelStoreOwner for exactly that case.
 */
@Composable
inline fun <reified T : ViewModel> koinNeoViewModel(): T {
    val owner = LocalActivity.current as? ComponentActivity
        ?: checkNotNull(LocalViewModelStoreOwner.current) {
            "No activity and no ViewModelStoreOwner in this composition"
        }
    return remember(owner) { owner.ownedViewModel<T>() }
}

/**
 * A view model kept in this owner's ViewModelStore, built by Koin.
 *
 * Every surface must get its view model this way, never with a bare
 * `inject()`. Koin's `viewModelOf` hands an owner-less caller a new instance
 * each time, and nothing ever clears it: its `viewModelScope` lives as long as
 * the process. The feed's view model loads the article list eagerly in that
 * scope, so each one leaked went on reloading five hundred articles on every
 * change to the tables. MainActivity took one per launch, and another each
 * time a language change recreated it; the launcher panel took one per panel.
 * A sync then ran a dozen feed loads a second and the collector freed 60-160MB
 * every few seconds, which is what made a chip tap wait during "Updating…"
 * (owner, 7 December 2026, Szept 671).
 *
 * Kept in a store, the instance is cleared with its owner: the activity when
 * it finishes, the launcher panel's own host (OverlayComposeHost) when the
 * panel is destroyed. The default key means the activity and the screens
 * composed inside it share one instance.
 */
inline fun <reified T : ViewModel> ViewModelStoreOwner.ownedViewModel(): T =
    ViewModelProvider(this, KoinViewModelFactory)[T::class.java]

/** Builds whatever view model is asked for from its Koin binding. */
object KoinViewModelFactory : ViewModelProvider.Factory {
    override fun <V : ViewModel> create(modelClass: Class<V>): V =
        modelClass.cast(KoinJavaComponent.get(modelClass))!!
}