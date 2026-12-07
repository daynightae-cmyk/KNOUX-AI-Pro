package com.knoux.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the account-erasure contract:
 *  1. The client erases app data through the SECURITY INVOKER RPC
 *     `ka_erase_my_account` at the project's PostgREST endpoint — never a
 *     privileged Admin call.
 *  2. The client never holds or references the service_role key, and never
 *     claims to delete the auth account itself (that is a server-side step).
 *  3. The Settings screen exposes a real "delete account" entry that routes to a
 *     dedicated screen, and that screen states the server-side limitation.
 *  4. The SQL migration still defines the function as `security invoker`.
 */
class AccountErasureContractTest {

    private val appDir: java.io.File by lazy {
        val wd = java.io.File(System.getProperty("user.dir")).absoluteFile
        listOf(wd, wd.parentFile)
            .map { java.io.File(it, "app").absoluteFile }
            .first { it.isDirectory }
    }

    private val rootDir: java.io.File get() = appDir.parentFile.absoluteFile

    private fun read(relative: String): String =
        java.io.File(rootDir, relative).readText()

    private val api = "app/src/main/java/com/knoux/ai/auth/KnouxAuthApi.kt"
    private val controller = "app/src/main/java/com/knoux/ai/auth/KnouxAuthController.kt"
    private val mainActivity = "app/src/main/java/com/knoux/ai/MainActivity.kt"
    private val screen = "app/src/main/java/com/knoux/ai/ui/v2/DeleteAccountScreen.kt"

    @Test
    fun erasureUsesOwnerScopedRpc() {
        val text = read(api)
        assertTrue(
            "Client must call the owner-scoped RPC",
            text.contains("/rest/v1/rpc/ka_erase_my_account"),
        )
        assertTrue(
            "Client must gate erasure on the signed-in verify path",
            text.contains("verifiedToken()") && text.contains("eraseMyAccount"),
        )
        assertTrue(
            "Controller must expose the erasure passthrough",
            read(controller).contains("fun eraseMyAccount"),
        )
    }

    @Test
    fun clientNeverHoldsPrivilegesOrClaimsAccountDeletion() {
        val text = read(api) + read(screen)
        // Talking about the service role in a comment is fine; shipping a value
        // for it, or an Admin delete call, is not.
        assertFalse("No service_role value may ship", text.contains("\"service_role"))
        assertFalse("No Admin delete may ship", text.contains("admin.deleteUser"))
        assertFalse("No Management token may ship", text.contains("Management"))
        // The screen must be explicit that the auth account itself is a server step.
        assertTrue(
            "Screen must disclose the server-side limitation",
            read(screen).contains("auth") && read(screen).contains("الخادم"),
        )
    }

    @Test
    fun settingsExposesRealDeleteAccountRoute() {
        val activity = read(mainActivity)
        assertTrue(
            "A dedicated route must be registered",
            activity.contains("private const val DELETE_ACCOUNT_ROUTE = \"delete-account\""),
        )
        assertTrue(
            "Route must render the delete-account screen",
            activity.contains("composable(DELETE_ACCOUNT_ROUTE)") && activity.contains("V2DeleteAccountScreen("),
        )
        assertTrue(
            "Settings must offer the delete-account entry",
            activity.contains("onDeleteAccount = { open(DELETE_ACCOUNT_ROUTE) }"),
        )
    }

    @Test
    fun migrationKeepsErasureFunctionInvokerScoped() {
        val sql = read("database/supabase/003_account_erasure.sql")
        assertTrue("RPC must exist", sql.contains("create or replace function public.ka_erase_my_account"))
        assertTrue("RPC must stay SECURITY INVOKER", sql.contains("security invoker"))
        assertTrue("RPC must require an authenticated user", sql.contains("auth.uid()"))
    }
}
