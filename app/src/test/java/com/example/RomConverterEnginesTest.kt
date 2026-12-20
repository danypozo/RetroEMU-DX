package com.example

import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipFile

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RomConverterEnginesTest {

    private lateinit var tempDir: File

    @Before
    fun setUp() {
        tempDir = File(System.getProperty("java.io.tmpdir"), "rom_conv_test_${System.nanoTime()}").apply {
            mkdirs()
        }
        RomConversionStateHolder.resetForTests()
    }

    @After
    fun tearDown() {
        tempDir.deleteRecursively()
        RomConversionStateHolder.resetForTests()
    }

    @Test
    fun `ZIP compress, verify CRC-32, and extract restores identical bytes`() {
        val src = File(tempDir, "SuperTest.gba")
        val original = ByteArray(128 * 1024) { i -> ((i / 16) % 251).toByte() }
        src.writeBytes(original)

        val zipFile = File(tempDir, "SuperTest.zip")
        val compRes = RomZipAndCsoEngine.compressFilesToZip(listOf(src), zipFile, compressionLevel = 6)
        assertTrue(compRes.message, compRes.success)
        assertTrue(compRes.verified)
        assertTrue(zipFile.exists())
        assertTrue("ZIP must compress repetitive ROM payload", zipFile.length() < src.length())

        ZipFile(zipFile).use { zf ->
            assertNotNullEntry(zf, "SuperTest.gba")
        }

        val extractDir = File(tempDir, "extracted")
        val extRes = RomZipAndCsoEngine.extractZip(zipFile, extractDir)
        assertTrue(extRes.message, extRes.success)
        val restored = File(extractDir, "SuperTest.gba").readBytes()
        assertArrayEquals(original, restored)
    }

    @Test
    fun `CSO v1 roundtrip ISO to CSO to ISO preserves exact bytes`() {
        val isoFile = File(tempDir, "DemoPSP.iso")
        val payload = ByteArray(2048 * 40 + 517) { idx ->
            if (idx % 2048 < 1800) ((idx / 64) % 97).toByte() else (idx and 0xFF).toByte()
        }
        isoFile.writeBytes(payload)

        val csoFile = File(tempDir, "DemoPSP.cso")
        val compRes = RomZipAndCsoEngine.compressIsoToCso(isoFile, csoFile, compressionLevel = 6)
        assertTrue(compRes.message, compRes.success)
        assertTrue(compRes.verified)
        assertTrue("CSO must shrink compressible ISO", csoFile.length() < isoFile.length())

        // Verify CISO magic header
        val magic = ByteArray(4)
        csoFile.inputStream().use { it.read(magic) }
        assertEquals("CISO", String(magic, Charsets.US_ASCII))

        val restoredIso = File(tempDir, "DemoPSP_restored.iso")
        val decompRes = RomZipAndCsoEngine.decompressCsoToIso(csoFile, restoredIso)
        assertTrue(decompRes.message, decompRes.success)
        assertArrayEquals(payload, restoredIso.readBytes())
    }

    @Test
    fun `CHD v5 encodes standalone ISO and CUE+BIN and passes strict SHA-1 and CRC-16 verifier`() {
        // 1. Standalone ISO -> CHD v5 (DVD metadata)
        val isoFile = File(tempDir, "SampleDisc.iso")
        val isoData = ByteArray(2048 * 20) { i -> ((i / 32) % 127).toByte() }
        isoFile.writeBytes(isoData)

        val isoChd = File(tempDir, "SampleDisc.chd")
        val isoRes = M3uAndChdEngine.convertToChdV5(isoFile, isoChd, compressionLevel = 6)
        assertTrue(isoRes.message, isoRes.success)
        assertTrue(isoRes.verified)
        assertTrue(isoChd.length() < isoFile.length())
        assertTrue(M3uAndChdEngine.verifyChdV5File(isoChd))

        // Validate raw CHD v5 header magic, version, and header size
        val hdr = ByteArray(124)
        isoChd.inputStream().use { it.read(hdr) }
        val bb = ByteBuffer.wrap(hdr).order(ByteOrder.BIG_ENDIAN)
        val magic = ByteArray(8).also { bb.get(it) }
        assertEquals("MComprHD", String(magic, Charsets.US_ASCII))
        assertEquals(124, bb.int)
        assertEquals(5, bb.int)

        // 2. CUE + BIN -> CHD v5 (CHT2 metadata)
        val binFile = File(tempDir, "SamplePSX.bin")
        val binData = ByteArray(2352 * 12) { i -> ((i / 16) % 61).toByte() }
        binFile.writeBytes(binData)
        val cueFile = File(tempDir, "SamplePSX.cue")
        cueFile.writeText(
            """
            FILE "SamplePSX.bin" BINARY
              TRACK 01 MODE2/2352
                INDEX 01 00:00:00
            """.trimIndent() + "\n"
        )
        val cueChd = File(tempDir, "SamplePSX.chd")
        val cueRes = M3uAndChdEngine.convertToChdV5(cueFile, cueChd, compressionLevel = 6)
        assertTrue(cueRes.message, cueRes.success)
        assertTrue(cueRes.verified)
        assertTrue(M3uAndChdEngine.verifyChdV5File(cueChd))
    }

    @Test
    fun `M3U generator groups and sorts multi-disc sets accurately`() {
        File(tempDir, "Final Fantasy VII (USA) (Disc 2).chd").writeText("d2")
        File(tempDir, "Final Fantasy VII (USA) (Disc 1).chd").writeText("d1")
        File(tempDir, "Final Fantasy VII (USA) (Disc 3).chd").writeText("d3")
        File(tempDir, "SingleGame (USA).chd").writeText("single")

        val groups = M3uAndChdEngine.scanMultiDiscGroups("psx", "Sony PlayStation", tempDir)
        assertEquals(1, groups.size)
        val grp = groups.first()
        assertEquals(3, grp.discFiles.size)
        assertEquals("Final Fantasy VII (USA) (Disc 1).chd", grp.discFiles[0].name)
        assertEquals("Final Fantasy VII (USA) (Disc 3).chd", grp.discFiles[2].name)

        val res = M3uAndChdEngine.generateM3uPlaylist(grp)
        assertTrue(res.message, res.success)
        assertTrue(res.verified)
        val lines = grp.outputM3uFile.readLines(Charsets.UTF_8)
        assertEquals(3, lines.size)
    }

    @Test
    fun `cancel confirmation flow guards accidental cancellation and toggles overlay visibility`() {
        RomConversionStateHolder.beginJob("Convirtiendo", "CHD", 3, deleteOriginal = false, zipLevel = 6)
        assertTrue(RomConversionStateHolder.state.value.isActive)
        assertFalse(RomConversionStateHolder.cancelRequested)

        // Hide and restore overlay
        RomConversionStateHolder.setOverlayHidden(true)
        assertTrue(RomConversionStateHolder.state.value.isOverlayHidden)

        // Request cancel opens confirmation dialog AND un-hides overlay without cancelling yet
        RomConversionStateHolder.requestCancelConfirmation()
        assertTrue(RomConversionStateHolder.state.value.showCancelConfirmDialog)
        assertFalse(RomConversionStateHolder.state.value.isOverlayHidden)
        assertFalse(RomConversionStateHolder.cancelRequested)

        // Dismiss keeps conversion running
        RomConversionStateHolder.dismissCancelConfirmation()
        assertFalse(RomConversionStateHolder.state.value.showCancelConfirmDialog)
        assertFalse(RomConversionStateHolder.cancelRequested)

        // Confirm actually cancels
        RomConversionStateHolder.requestCancelConfirmation()
        RomConversionStateHolder.confirmCancel()
        assertTrue(RomConversionStateHolder.cancelRequested)
        assertEquals(ConversionStatus.CANCELLING, RomConversionStateHolder.state.value.status)
    }

    private fun assertNotNullEntry(zf: ZipFile, name: String) {
        assertTrue("Expected ZIP entry '$name'", zf.getEntry(name) != null)
    }
}
