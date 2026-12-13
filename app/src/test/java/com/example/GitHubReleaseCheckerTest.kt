package com.example

import com.example.solitaire.data.GitHubReleaseChecker
import com.example.solitaire.data.GitHubReleaseInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitHubReleaseCheckerTest {

    @Test
    fun `normalizeRepoSlug parses owner_repo and full GitHub URLs`() {
        assertEquals("octocat/sa-solitaire", GitHubReleaseChecker.normalizeRepoSlug("octocat/sa-solitaire"))
        assertEquals("octocat/sa-solitaire", GitHubReleaseChecker.normalizeRepoSlug("  https://github.com/octocat/sa-solitaire  "))
        assertEquals("octocat/sa-solitaire", GitHubReleaseChecker.normalizeRepoSlug("https://github.com/octocat/sa-solitaire/releases"))
        assertEquals("octocat/sa-solitaire", GitHubReleaseChecker.normalizeRepoSlug("https://github.com/octocat/sa-solitaire.git"))
        assertNull(GitHubReleaseChecker.normalizeRepoSlug(""))
        assertNull(GitHubReleaseChecker.normalizeRepoSlug("onlyowner"))
        assertNull(GitHubReleaseChecker.normalizeRepoSlug("bad owner/repo"))
    }

    @Test
    fun `isNewerRelease compares semantic versions and build tags accurately`() {
        val base = GitHubReleaseInfo(
            tagName = "v1.0",
            title = "Initial release",
            body = "",
            htmlUrl = "https://github.com/octocat/sa-solitaire/releases/tag/v1.0",
            apkDownloadUrl = null,
        )
        assertFalse(GitHubReleaseChecker.isNewerRelease(base, "1.0", 1))
        assertFalse(GitHubReleaseChecker.isNewerRelease(base.copy(tagName = "v1.0.0"), "1.0", 1))
        assertTrue(GitHubReleaseChecker.isNewerRelease(base.copy(tagName = "v1.0.1"), "1.0", 1))
        assertTrue(GitHubReleaseChecker.isNewerRelease(base.copy(tagName = "v1.1"), "1.0", 1))
        assertTrue(GitHubReleaseChecker.isNewerRelease(base.copy(tagName = "v2"), "1.9", 5))
        assertTrue(GitHubReleaseChecker.isNewerRelease(base.copy(tagName = "v1.0", body = "versionCode: 2"), "1.0", 1))
        assertFalse(GitHubReleaseChecker.isNewerRelease(base.copy(tagName = "v0.9"), "1.0", 2))
    }
}
