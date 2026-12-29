package com.rajtax.calculator

import com.rajtax.calculator.update.GitHubUpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubUpdateCheckerTest {

    @Test
    fun extractVersionMetadata_readsEmbeddedHtmlCommentAndTitle() {
        val body = """
            <!-- versionCode:8 versionName:1.4.1 -->
            ### राजस्थान सरकार शिक्षा विभाग
            - **GitHub Auto-Update**: नया अपडेट पॉपअप
        """.trimIndent()
        assertEquals(8L, GitHubUpdateChecker.extractVersionCode(body))
        assertEquals("1.4.1", GitHubUpdateChecker.extractVersionName(body))

        val titleOnly = "Raj Tax Calc v1.4.0 (Build 7 • #39)"
        assertEquals(7L, GitHubUpdateChecker.extractVersionCode(titleOnly))
        assertNull(GitHubUpdateChecker.extractVersionName(titleOnly))
    }

    @Test
    fun isRemoteNewer_prefersVersionCodeAndIgnoresLegacyTags() {
        // Build 8 > Build 7 -> Update available
        assertTrue(
            GitHubUpdateChecker.isRemoteNewer(
                remoteVersionCode = 8L,
                remoteVersionName = "1.4.1",
                tagName = "v1.0.40",
                currentVersionCode = 7L,
                currentVersionName = "1.4.0"
            )
        )

        // Build 7 == Build 7 -> Already on latest
        assertFalse(
            GitHubUpdateChecker.isRemoteNewer(
                remoteVersionCode = 7L,
                remoteVersionName = "1.4.0",
                tagName = "v1.0.39",
                currentVersionCode = 7L,
                currentVersionName = "1.4.0"
            )
        )

        // Legacy tag v1.0.37 without embedded versionCode must NOT trigger false popup on v1.4.0
        assertFalse(
            GitHubUpdateChecker.isRemoteNewer(
                remoteVersionCode = null,
                remoteVersionName = "1.0.37",
                tagName = "v1.0.37",
                currentVersionCode = 7L,
                currentVersionName = "1.4.0"
            )
        )

        // Semver tag v1.4.1 > 1.4.0 -> Update available even without versionCode
        assertTrue(
            GitHubUpdateChecker.isRemoteNewer(
                remoteVersionCode = null,
                remoteVersionName = "1.4.1",
                tagName = "v1.4.1",
                currentVersionCode = 7L,
                currentVersionName = "1.4.0"
            )
        )
    }

    @Test
    fun cleanReleaseNotes_stripsCommentsAndMarkdownCleanly() {
        val raw = """
            <!-- versionCode:8 versionName:1.4.1 -->
            ### मुख्य अपडेट
            - **IFMS PDF Auto-Fill**: पूरा डेटा ऑटो-फिल
            सीधा APK डाउनलोड करने के लिए नीचे क्लिक करें
        """.trimIndent()
        val cleaned = GitHubUpdateChecker.cleanReleaseNotes(raw)
        assertFalse(cleaned.contains("versionCode"))
        assertFalse(cleaned.contains("###"))
        assertFalse(cleaned.contains("**"))
        assertTrue(cleaned.contains("मुख्य अपडेट"))
        assertTrue(cleaned.contains("IFMS PDF Auto-Fill: पूरा डेटा ऑटो-फिल"))
    }
}
