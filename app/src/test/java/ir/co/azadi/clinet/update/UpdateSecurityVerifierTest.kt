package ir.co.azadi.clinet.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@RunWith(RobolectricTestRunner::class)
class UpdateSecurityVerifierTest {

    @Test
    fun compareSemanticVersions_handlesNumericAndTagsCorrectly() {
        assertTrue(UpdateSecurityVerifier.compareSemanticVersions("0.1.7", "0.1.6") > 0)
        assertTrue(UpdateSecurityVerifier.compareSemanticVersions("v0.10.0", "0.2.9") > 0)
        assertEquals(0, UpdateSecurityVerifier.compareSemanticVersions("v0.1.6", "0.1.6"))
        assertTrue(UpdateSecurityVerifier.compareSemanticVersions("0.1.5", "0.1.6") < 0)
        assertTrue(UpdateSecurityVerifier.compareSemanticVersions("0.1.7", "0.1.7-beta") > 0)
    }

    @Test
    fun parseVersionCodeAndMandatory_onlyTriggersOnControlledMetadata() {
        val normalBody = "General bug fixes and UI improvements"
        assertFalse(UpdateSecurityVerifier.isMandatoryRelease(normalBody, "v0.1.7"))
        assertNull(UpdateSecurityVerifier.parseVersionCodeFromMetadata(normalBody))

        val mandatoryBody = "versionCode: 7\nmandatory: true\nFix critical tunnel issue"
        assertTrue(UpdateSecurityVerifier.isMandatoryRelease(mandatoryBody, "Release 0.1.7"))
        assertEquals(7L, UpdateSecurityVerifier.parseVersionCodeFromMetadata(mandatoryBody))
    }

    @Test
    fun extractSha256FromText_extractsMatchingAssetChecksum() {
        val validHash = "a".repeat(64)
        val otherHash = "b".repeat(64)
        val checksumFile = """
            $otherHash  other-file.apk
            $validHash  azadi-release.apk
        """.trimIndent()
        assertEquals(
            validHash,
            UpdateSecurityVerifier.extractSha256FromText(checksumFile, "azadi-release.apk")
        )
    }

    @Test
    fun verifyDownloadedApk_rejectsMismatchedSha256AndInvalidApk() {
        val context = RuntimeEnvironment.getApplication()
        val tempFile = File.createTempFile("test-update", ".apk", context.cacheDir)
        try {
            tempFile.writeText("not-a-real-apk-payload")
            val actualHash = UpdateSecurityVerifier.computeFileSha256(tempFile)
            assertEquals(64, actualHash.length)

            val wrongHash = "0".repeat(64)
            val result = UpdateSecurityVerifier.verifyDownloadedApk(
                context = context,
                apkFile = tempFile,
                expectedSha256 = wrongHash,
                expectedSizeBytes = tempFile.length(),
                installedVersionCode = 6L
            )
            assertTrue(result is ApkVerificationResult.Invalid)
        } finally {
            tempFile.delete()
        }
    }

    @Test
    fun installSourceDetector_defaultsToUnknownWhenNoInstallerPresent() {
        val context = RuntimeEnvironment.getApplication()
        val detected = InstallSourceDetector.detect(context)
        assertEquals(InstallSource.UNKNOWN, detected.source)
    }

    @Test
    fun githubReleaseClient_returnsOfflineWhenDisconnected() {
        val context = RuntimeEnvironment.getApplication()
        val client = GitHubReleaseClient(context)
        val result = client.fetchLatestRelease(isOnline = false)
        assertTrue(result is ReleaseFetchResult.Offline)
    }
}
