package app.yougram.feature.chat

import app.yougram.core.settings.DataPrefs
import app.yougram.core.settings.ProxyEntry
import app.yougram.core.settings.backupAllowed
import app.yougram.feature.auth.data.AuthStep
import app.yougram.feature.chat.data.MessageItem
import app.yougram.feature.chat.data.MiniAppLaunch
import org.junit.Assert.*
import org.junit.Test

class PrivacyTest {
    @Test fun credentialsStayLocalForBothExportAndRestore() {
        for (cloud in listOf(false, true)) {
            for (key in listOf("proxy_list", "proxy_active", "d_proxy_pass", "d_proxy_user", "d_proxy_server", "tw_watched")) {
                assertFalse(key, backupAllowed("yougram_settings", key, cloud))
            }
            assertTrue(backupAllowed("yougram_settings", "nav_order", cloud))
        }
    }

    @Test fun cloudUsesExplicitList() {
        assertFalse(backupAllowed("yougram_settings", "unknown", true))
        assertFalse(backupAllowed("yougram_plugins", "disabled", true))
        assertFalse(backupAllowed("yougram_chat_plates", "nav_order", true))
        assertFalse(backupAllowed("yougram_settings", "theme_font_path", true))
        assertTrue(backupAllowed("yougram_settings", "glass_blur", true))
    }

    @Test fun objectStringsDoNotRevealValues() {
        val secret = "PRIVATE-TEST-VALUE"
        listOf(
            ProxyEntry("test", server = "example.org", port = "1234", pass = secret),
            DataPrefs(proxyPass = secret), AuthStep.QrLogin(secret), AuthStep.EnterPassword(secret),
            MessageItem(1, 1, secret, false, 1), MiniAppLaunch(1, secret),
        ).forEach { assertFalse(it.toString().contains(secret)) }
    }
}
