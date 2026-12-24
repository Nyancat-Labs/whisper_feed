package com.saulhdev.feeder

import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.manager.sync.greader.AccountProblem
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.ui.components.NeedsSignInCard
import com.saulhdev.feeder.ui.pages.AccountPage
import com.saulhdev.feeder.viewmodels.AccountViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Szept 996: what the reader sees while their server refuses the sign-in. */
class NeedsSignInPagesTest : WithPages() {
    private val account get() = get<SyncAccount>()

    @After
    fun leave() = account.signOut()

    @Test
    fun `the card is there while the server refuses the sign-in, and only then`() {
        account.signIn("https://example.org/api/greader.php", "reader", "token")
        var opened = 0
        show { NeedsSignInCard { opened++ } }
        assertFalse(s(R.string.account_needs_sign_in_title) in texts())
        account.refused("an older token")
        compose.waitForIdle()
        assertFalse("not for a sign-in since replaced", s(R.string.account_needs_sign_in_title) in texts())
        account.refused("token")
        waitForText(s(R.string.account_needs_sign_in_title))
        compose.onNodeWithText(s(R.string.account_needs_sign_in_title)).performClick()
        assertEquals(1, opened)
        account.accepted()
        compose.waitUntil(5_000) { s(R.string.account_needs_sign_in_title) !in texts() }
    }

    @Test
    fun `the account page asks for the login again, with the address and username there`() {
        account.signIn("https://example.org/api/greader.php", "reader", "token")
        account.refused("token")
        val model = get<AccountViewModel>()
        show { AccountPage(model) }
        waitForText(s(R.string.account_step_login))
        val all = texts()
        assertTrue("$all", s(R.string.account_needs_sign_in_body) in all)
        assertTrue("$all", "https://example.org/api/greader.php" in all)
        assertTrue("and out is still possible", s(R.string.account_sign_out) in all)
        assertFalse("nothing to sync with", s(R.string.account_sync_now) in all)
        assertEquals("reader", model.state.value.username)

        compose.onNodeWithText(s(R.string.account_sign_out)).performClick()
        compose.waitUntil(5_000) { s(R.string.account_sign_out) !in texts() }
        assertFalse(account.isSignedIn)
        assertFalse(account.needsSignIn.value)
    }

    @Test
    fun `a sync the server refused leaves the account signed in`() {
        val vm = File("src/main/java/com/saulhdev/feeder/viewmodels/AccountViewModel.kt").readText()
        val watch = vm.substringAfter("private fun watchSync()")
        assertFalse(AccountProblem.SIGNED_OUT.name in watch)
        assertFalse("signOut()" in watch)
    }

    @Test
    fun `both feeds and Settings show the card, and the launcher page opens the account screen`() {
        fun source(path: String) = File("src/main/java/com/saulhdev/feeder/$path").readText()
        for (page in listOf("ui/pages/ArticleListPage.kt", "ui/pages/PreferencesPage.kt", "ui/overlay/FeedScaffold.kt"))
            assertTrue(page, source(page).contains("NeedsSignInCard("))
        assertTrue(source("manager/service/OverlayView.kt").contains("MainActivity.navigateIntent(context, Routes.ACCOUNT)"))
        assertTrue(source("ui/navigation/NavigationManager.kt").contains("uriPattern = \"\$NAV_BASE\${Routes.ACCOUNT}\""))
        assertTrue(source("utils/Diagnostics.kt").contains("signed in, refused by the server since"))
    }
}
