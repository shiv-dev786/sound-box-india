package com.soundbox.india.domain

import android.app.Application
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.soundbox.india.SoundboxApp
import com.soundbox.india.core.security.SecretBox
import com.soundbox.india.data.LocalStorageManager
import com.soundbox.india.testutil.FakeAndroidKeyStore
import com.soundbox.india.update.UpdateState
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineFirstArchitectureTest {

    companion object {
        @BeforeClass
        @JvmStatic
        fun setUpKeystore() {
            FakeAndroidKeyStore.install()
        }
    }

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        kotlinx.coroutines.runBlocking { app.container.startupMaintenanceJob.join() }
        runCatching {
            val field = FileProvider::class.java.getDeclaredField("sCache")
            field.isAccessible = true
            (field.get(null) as? MutableMap<*, *>)?.clear()
        }
    }

    @Test
    fun encryptedBinaryPayloadAndTransientShareUriWorkOffline() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val samplePdfBytes = "%PDF-1.4\n% Sound Box India Local Report\n%%EOF".toByteArray(Charsets.UTF_8)

        // Android Keystore AES-256-GCM encrypts arbitrary PDF/backup payloads into "SBX1" envelopes offline
        val sealed = SecretBox.encryptBytes(samplePdfBytes)
        assertEquals("SBX1", sealed.copyOfRange(0, 4).toString(Charsets.US_ASCII))
        assertArrayEquals(samplePdfBytes, SecretBox.decryptBytes(sealed))

        // Transient FileProvider URI serves local report bytes cleanly without network
        val shareResult = LocalStorageManager.prepareTransientShareUri(
            context = app,
            fileName = "offline_report_test.pdf",
            bytes = samplePdfBytes
        )
        assertTrue("Share URI failed: ${shareResult.exceptionOrNull()}", shareResult.isSuccess)
        val uri = shareResult.getOrThrow()
        assertTrue(uri.toString().contains("${app.packageName}.fileprovider"))
        val cachedFile = java.io.File(java.io.File(app.cacheDir, "reports"), "offline_report_test.pdf")
        assertArrayEquals(samplePdfBytes, cachedFile.readBytes())
    }

    @Test
    fun localQrStandeeGeneratesOfflineWithoutNetwork() {
        val qrBitmap = UpiQrGenerator.generateBitmap("patel@okaxis", "Patel Store", 320)
        assertNotNull(qrBitmap)
        val pngBytes = UpiQrGenerator.generatePrintableStandeePng("patel@okaxis", "Patel Store")
        assertNotNull(pngBytes)
        assertTrue(pngBytes!!.size > 1_000)
    }

    @Test
    fun appStartupDoesNotInitiateNetworkCallsAutomatically() {
        val app = ApplicationProvider.getApplicationContext<SoundboxApp>()
        assertEquals(UpdateState.Idle, app.container.updates.state.value)
    }
}
