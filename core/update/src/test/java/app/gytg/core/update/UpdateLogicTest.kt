package app.gytg.core.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    private fun r(tag: String) = Release(tag, "https://x/$tag.apk", "https://x/$tag")

    @Test fun versionsVergleichen() {
        assertTrue(UpdateLogic.isNewer("0.1.10", "0.1.9"))
        assertTrue(UpdateLogic.isNewer("1.0", "0.9.9"))
        assertFalse(UpdateLogic.isNewer("0.1.2", "0.1.2"))
        assertFalse(UpdateLogic.isNewer("0.1.1", "0.1.2"))
        assertFalse(UpdateLogic.isNewer("abc", "0.1.0"))
        assertTrue(UpdateLogic.isNewer("0.2.0", "0.1.2-debug"))
    }

    @Test fun nimmtNeuesteVersionDerRichtigenApp() {
        val releases = listOf(r("vault-v0.1.2"), r("mind-v0.9.0"), r("vault-v0.1.10"), r("vault-v0.1.3"))
        val info = UpdateLogic.newestFor("vault", releases, "0.1.2")
        assertEquals("0.1.10", info?.version)
        assertEquals("https://x/vault-v0.1.10.apk", info?.downloadUrl)
    }

    @Test fun nichtsWennAktuell() {
        assertNull(UpdateLogic.newestFor("vault", listOf(r("vault-v0.1.2")), "0.1.2"))
        assertNull(UpdateLogic.newestFor("home", listOf(r("vault-v9.0.0")), "0.1.0"))
    }

    @Test fun ohneApkDieReleaseSeite() {
        val info = UpdateLogic.newestFor("move", listOf(Release("move-v0.2.0", null, "https://page")), "0.1.1")
        assertEquals("https://page", info?.downloadUrl)
    }
}
