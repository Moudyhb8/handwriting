package com.handscript.app

import androidx.lifecycle.ViewModelProvider
import com.handscript.app.auth.AuthRepository
import com.handscript.app.auth.AuthResult
import com.handscript.app.presentation.studio.AccountModel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import java.util.UUID

/** Auth02 only. Each navigation test gets a new identity and a real confirmation mail. */
class PreviewNavigationTest : AuthenticatedNavigationTest() {
    private val address = synthetic()
    private val password = UUID.randomUUID().toString()
    private var created: AuthRepository? = null

    @Before fun authenticate() = runBlocking {
        check(ui.activity.packageName == "com.handscript.app.authpreview" && BuildConfig.SUPABASE_URL == PREVIEW_ORIGIN)
        val model = ui.runOnIdle { ViewModelProvider(ui.activity)[AccountModel::class.java] }
        ui.waitUntil(25000) { !model.busy }
        val auth = model.auth
        check(auth.session.value == null && auth.waiting.value == null)
        check(auth.register(address, password, "") is AuthResult.Notice)
        created = auth
        check(auth.currentAccess() == null)
        check(auth.complete(mailLink(address, "signup")) is AuthResult.Success)
        check(auth.currentSession()?.email == address && auth.currentAccess() != null)
        ui.runOnIdle { model.open = false }
    }

    @After fun deleteFixture() = runBlocking {
        val auth = created ?: return@runBlocking
        if (auth.session.value == null) auth.signIn(address, password)
        check(auth.currentSession()?.email == address)
        check(auth.change(AuthRepository.Change.DELETE, password) is AuthResult.Notice)
    }
}
