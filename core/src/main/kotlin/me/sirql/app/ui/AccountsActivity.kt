/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerClient.InstallReferrerResponse
import com.android.installreferrer.api.InstallReferrerStateListener
import me.sirql.app.ui.account.AccountActivity
import me.sirql.app.ui.intro.IntroActivity
import me.sirql.app.ui.setup.LoginActivity
import dagger.hilt.android.AndroidEntryPoint
import java.util.logging.Logger
import javax.inject.Inject


@AndroidEntryPoint
class AccountsActivity: AppCompatActivity() {

    @Inject
    lateinit var accountsDrawerHandler: AccountsDrawerHandler

    private val introActivityLauncher = registerForActivityResult(IntroActivity.Contract) { cancelled ->
        if (cancelled)
            finish()
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // handle "Sync all" intent from launcher shortcut
        val syncAccounts = intent.action == Intent.ACTION_SYNC

        setContent {
            AccountsScreen(
                initialSyncAccounts = syncAccounts,
                onShowAppIntro = {
                    introActivityLauncher.launch(null)
                },
                accountsDrawerHandler = accountsDrawerHandler,
                onAddAccount = {
                    startActivity(Intent(this, LoginActivity::class.java))
                },
                onShowAccount = { account ->
                    val intent = Intent(this, AccountActivity::class.java)
                    intent.putExtra(AccountActivity.EXTRA_ACCOUNT, account)
                    startActivity(intent)
                },
                onManagePermissions = {
                    startActivity(Intent(this, PermissionsActivity::class.java))
                }
            )
        }

        continueSetupFromInstallReferrerIfFirstLaunch()
    }

    /**
     * On a fresh install that arrived via the "carddav profile" deferred deep
     * link (sirql/web.py's Android interstitial → Play Store referrer), jump
     * straight into a pre-filled [LoginActivity] instead of the empty account
     * list, so the user doesn't have to find and re-tap the original link.
     * Runs at most once per install, guarded by [PREFS_INSTALL_REFERRER].
     */
    private fun continueSetupFromInstallReferrerIfFirstLaunch() {
        val prefs = getSharedPreferences(PREFS_INSTALL_REFERRER, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_REFERRER_CHECKED, false))
            return

        val referrerClient = InstallReferrerClient.newBuilder(this).build()
        referrerClient.startConnection(object : InstallReferrerStateListener {
            override fun onInstallReferrerSetupFinished(responseCode: Int) {
                try {
                    if (responseCode == InstallReferrerResponse.OK)
                        launchLoginFromReferrer(referrerClient.installReferrer.installReferrer)
                } catch (e: Exception) {
                    Logger.getGlobal().warning("Couldn't read install referrer: $e")
                } finally {
                    // Mark as checked whenever setup actually finished (successfully
                    // or not) — only a disconnect *before* finishing should leave it
                    // unset, so we retry on the next launch instead of giving up.
                    prefs.edit().putBoolean(KEY_REFERRER_CHECKED, true).apply()
                    referrerClient.endConnection()
                }
            }

            override fun onInstallReferrerServiceDisconnected() {
                // no-op: KEY_REFERRER_CHECKED stays unset unless setup finished,
                // so we simply try again on the next launch.
            }
        })
    }

    private fun launchLoginFromReferrer(referrerUrl: String?) {
        if (referrerUrl.isNullOrBlank())
            return

        // The referrer is the percent-encoded carddav(s):// deep link URI
        // sirql/profile_service.py::build_play_store_referrer_url embeds in
        // the Play Store install URL.
        val uri = try {
            Uri.parse(Uri.decode(referrerUrl))
        } catch (_: Exception) {
            null
        } ?: return

        if (uri.scheme !in VALID_REFERRER_SCHEMES)
            return

        // Same Intent shape LoginActivity would receive from tapping the
        // original link directly, so it's parsed by the exact same code
        // path (LoginActivity.loginInfoFromIntent).
        startActivity(Intent(Intent.ACTION_VIEW, uri, this, LoginActivity::class.java))
    }

    companion object {
        private const val PREFS_INSTALL_REFERRER = "install_referrer"
        private const val KEY_REFERRER_CHECKED = "checked"
        private val VALID_REFERRER_SCHEMES = setOf("carddav", "carddavs", "davx5", "http", "https")
    }

}