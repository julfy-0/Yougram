package app.yougram.ota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtaConfigTest {
    private val github = OtaConfig("julfy-0/Yougram", 50, "1.6.0")
    private val slim = github.copy(slimChatDistribution = true)
    private val base = "https://slimchat.me/you/app/yougram"

    @Test fun keepsChannelsSeparate() {
        assertEquals("$base/update.json", slim.manifestUrl)
        assertTrue(slim.acceptsFile("$base/Yougram-1.6.0-arm64.apk"))
        assertFalse(slim.acceptsFile(github.defaultApkUrl))
        assertTrue(github.acceptsFile(github.defaultApkUrl))
        assertFalse(github.acceptsFile(slim.defaultApkUrl))
    }

    @Test fun rejectsUnrelatedDownloads() {
        for (url in listOf(
            "$base/../test.apk", "$base/%2e%2e/test.apk", "$base-other/test.apk",
            "http://slimchat.me/you/app/yougram/test.apk", "https://slimchat.me@other.com/you/app/yougram/test.apk",
            "https://slimchat.me/you/app/test.apk",
        )) assertFalse(url, slim.acceptsFile(url))
    }
}
