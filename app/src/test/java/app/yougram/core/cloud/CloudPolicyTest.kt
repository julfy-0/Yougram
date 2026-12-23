package app.yougram.core.cloud

import app.yougram.core.settings.backupAllowed
import app.yougram.core.settings.validCloudValue
import java.io.IOException
import org.junit.Assert.*
import org.junit.Test

class CloudPolicyTest {
    @Test fun onlyKnownPresentationValuesAreAllowed() {
        assertTrue(validCloudValue("nav_order", "s", "Chats,Settings,Music,Calls"))
        assertTrue(validCloudValue("glass_blur", "f", 24))
        assertTrue(validCloudValue("theme_custom_accent", "i", -1))
        assertTrue(validCloudValue("c_bubble_own_color", "l", 0))
        assertTrue(validCloudValue("c_bubble_other_color", "l", 4294967295L))
        assertFalse(validCloudValue("nav_order", "s", "Chats,https://example.org"))
        assertFalse(validCloudValue("glass_blur", "f", Double.NaN))
        assertFalse(validCloudValue("theme_corner_scale", "f", -1.0))
        assertFalse(validCloudValue("theme_mode", "s", "1"))
        assertFalse(validCloudValue("theme_dynamic", "b", "true"))
    }

    @Test fun privateTextAndDataStayLocal() {
        for (key in listOf("home_layout", "auth_tokens", "d_proxy_pass", "theme_font_path", "photos_tdlib")) {
            assertFalse(backupAllowed("yougram_settings", key, true))
            assertFalse(validCloudValue(key, "s", "value"))
        }
        assertTrue(backupAllowed("yougram_settings", "home_layout", false))
        assertFalse(backupAllowed("yougram_cloud", "theme_mode", true))
    }

    @Test fun boundedInputChecksActualBytes() {
        val bytes = ByteArray(9000) { it.toByte() }
        assertArrayEquals(bytes, bytes.inputStream().readBounded(9000))
        assertThrows(IOException::class.java) { bytes.inputStream().readBounded(8999) }
    }
}
