package com.saulhdev.feeder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import com.saulhdev.feeder.utils.extensions.ownedViewModel
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.koin.androidx.viewmodel.dsl.viewModelOf
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import java.io.File

/**
 * Every surface keeps its view model in a store that is cleared with it
 * (Szept 671). Resolved with a bare `inject()`, each launch of the app and
 * each launcher panel left one feed view model behind, still reloading the
 * article list on every change to the tables, for as long as the process lived.
 */
class OwnedViewModelTest {

    class Subject : ViewModel() {
        var cleared = false
        override fun onCleared() { cleared = true }
    }

    private class Owner : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    @Before fun setUp() { startKoin { modules(module { viewModelOf(::Subject) }) } }
    @After fun tearDown() { stopKoin() }

    @Test
    fun `one owner gets one instance, another owner its own`() {
        val a = Owner()
        val b = Owner()
        assertSame(a.ownedViewModel<Subject>(), a.ownedViewModel<Subject>())
        assertNotSame(a.ownedViewModel<Subject>(), b.ownedViewModel<Subject>())
    }

    @Test
    fun `clearing the owner clears its view model`() {
        val owner = Owner()
        val vm = owner.ownedViewModel<Subject>()
        assertFalse(vm.cleared)
        owner.viewModelStore.clear()
        assertTrue("the view model outlived its owner", vm.cleared)
    }

    @Test
    fun `no surface resolves a view model with a bare inject`() {
        val offenders = File("src/main/java").walkTopDown()
            .filter { it.extension == "kt" }
            .flatMap { f ->
                f.readLines().mapIndexedNotNull { i, line ->
                    val bare = Regex("""by inject\(\s*\w*ViewModel::class""").containsMatchIn(line) ||
                        Regex("""\bget<\w*ViewModel>\(""").containsMatchIn(line)
                    if (bare) "${f.name}:${i + 1}" else null
                }
            }.toList()
        assertTrue("Use ownedViewModel() or koinNeoViewModel(): $offenders", offenders.isEmpty())
    }
}
