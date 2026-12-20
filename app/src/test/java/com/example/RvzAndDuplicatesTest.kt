package com.example

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RvzAndDuplicatesTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private fun sha256(file: File): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val r = input.read(buf)
                if (r <= 0) break
                md.update(buf, 0, r)
            }
        }
        return md.digest()
    }

    @Test
    fun `gamecube iso to rvz v1 roundtrip preserves exact bytes and shrinks zeros`() {
        val dir = tempFolder.newFolder("gc_test")
        val isoFile = File(dir, "TestGame (USA).iso")
        val rvzFile = File(dir, "TestGame (USA).rvz")
        val restoredIso = File(dir, "TestGame_restored.iso")

        val totalSize = 1024 * 1024
        val isoBytes = ByteArray(totalSize)
        "GM4E01".toByteArray(Charsets.US_ASCII).copyInto(isoBytes, 0)
        isoBytes[0x1C] = 0xC2.toByte()
        isoBytes[0x1D] = 0x33.toByte()
        isoBytes[0x1E] = 0x9F.toByte()
        isoBytes[0x1F] = 0x3D.toByte()
        "Test GameCube Title".toByteArray(Charsets.US_ASCII).copyInto(isoBytes, 0x20)
        for (i in 0x100 until 0x10000) {
            isoBytes[i] = ((i * 3) and 0x1F).toByte()
        }
        for (i in (2 * 0x20000) until (3 * 0x20000)) {
            isoBytes[i] = (i % 17).toByte()
        }
        val rng = java.util.Random(42L)
        val noise = ByteArray(4096)
        rng.nextBytes(noise)
        noise.copyInto(isoBytes, totalSize - 4096)
        isoFile.writeBytes(isoBytes)

        val result = RvzAndWbfsEngine.convertToRvzV1(isoFile, rvzFile, "gc", 6, { false }, {})
        assertTrue("RVZ conversion failed: ${result.message}", result.success)
        assertTrue("RVZ should be verified", result.verified)
        assertTrue("RVZ (${rvzFile.length()}) should be much smaller than ISO ($totalSize)", rvzFile.length() < totalSize / 4)

        val verifyErr = RvzAndWbfsEngine.verifyRvzV1File(rvzFile, expectedIsoSize = totalSize.toLong())
        assertNull("Strict verifier should pass, got: $verifyErr", verifyErr)

        assertTrue("Roundtrip decompression should succeed", RvzAndWbfsEngine.decompressRvzV1ToIso(rvzFile, restoredIso))
        assertEquals("Restored ISO size mismatch", isoFile.length(), restoredIso.length())
        assertArrayEquals("Restored ISO SHA-256 mismatch", sha256(isoFile), sha256(restoredIso))
    }

    @Test
    fun `rvz strict verifier detects corrupted byte in payload`() {
        val dir = tempFolder.newFolder("gc_corrupt")
        val isoFile = File(dir, "CorruptTest.iso")
        val rvzFile = File(dir, "CorruptTest.rvz")

        val data = ByteArray(512 * 1024)
        "GALE01".toByteArray(Charsets.US_ASCII).copyInto(data, 0)
        for (i in 0x100 until 0x40000) data[i] = (i % 29).toByte()
        isoFile.writeBytes(data)

        val res = RvzAndWbfsEngine.convertToRvzV1(isoFile, rvzFile, "gc", 6, { false }, {})
        assertTrue(res.success)

        RandomAccessFile(rvzFile, "rw").use { raf ->
            raf.seek(100L)
            val b = raf.readByte()
            raf.seek(100L)
            raf.writeByte((b.toInt() xor 0xFF))
        }

        val err = RvzAndWbfsEngine.verifyRvzV1File(rvzFile)
        assertNotNull("Verifier must reject corrupted RVZ file", err)
    }

    @Test
    fun `wii wbfs reader follows dolphin hd_sec_size wlba_table offset and converts to rvz`() {
        val dir = tempFolder.newFolder("wii_wbfs")
        val wbfsFile = File(dir, "MarioTest.wbfs")

        val hdSecSize = 512
        val wbfsSecSize = 1 shl 21 // 2 MiB
        val numWbfsBlocks = 2
        val totalWbfsBytes = numWbfsBlocks * wbfsSecSize
        val hdSecCount = totalWbfsBytes / hdSecSize

        val wbfs = ByteArray(totalWbfsBytes)
        val bb = ByteBuffer.wrap(wbfs).order(ByteOrder.BIG_ENDIAN)
        bb.put("WBFS".toByteArray(Charsets.US_ASCII))
        bb.putInt(hdSecCount)
        bb.put(9.toByte())
        bb.put(21.toByte())
        bb.putShort(0)
        bb.put(1.toByte())

        "RMCE01".toByteArray(Charsets.US_ASCII).copyInto(wbfs, hdSecSize)
        wbfs[hdSecSize + 0x18] = 0x5D.toByte()
        wbfs[hdSecSize + 0x19] = 0x1C.toByte()
        wbfs[hdSecSize + 0x1A] = 0x9E.toByte()
        wbfs[hdSecSize + 0x1B] = 0xA3.toByte()

        wbfs[hdSecSize + 0x100] = 0x00
        wbfs[hdSecSize + 0x101] = 0x01

        "RMCE01".toByteArray(Charsets.US_ASCII).copyInto(wbfs, wbfsSecSize)
        wbfs[wbfsSecSize + 0x18] = 0x5D.toByte()
        wbfs[wbfsSecSize + 0x19] = 0x1C.toByte()
        wbfs[wbfsSecSize + 0x1A] = 0x9E.toByte()
        wbfs[wbfsSecSize + 0x1B] = 0xA3.toByte()
        "Wii Disc Data Payload".toByteArray(Charsets.US_ASCII).copyInto(wbfs, wbfsSecSize + 0x20)
        wbfsFile.writeBytes(wbfs)

        RvzAndWbfsEngine.WbfsDiscSource(wbfsFile).use { src ->
            assertEquals(RvzAndWbfsEngine.DISC_TYPE_WII, src.discType)
            val head = ByteArray(0x40)
            src.readAt(0L, head, 0, head.size)
            assertEquals("RMCE01", String(head, 0, 6, Charsets.US_ASCII))
            assertEquals(0x5D.toByte(), head[0x18])
            assertEquals(0xA3.toByte(), head[0x1B])

            val unmapped = ByteArray(4096) { 0x55.toByte() }
            src.readAt(10L * wbfsSecSize, unmapped, 0, unmapped.size)
            assertTrue("Unmapped WBFS sector must read as zeros", unmapped.all { it == 0.toByte() })
        }

        val rvzOut = File(dir, "MarioTest.rvz")
        val res = RvzAndWbfsEngine.convertToRvzV1(wbfsFile, rvzOut, "wii", 1, { false }, {})
        assertTrue("WBFS -> RVZ failed: ${res.message}", res.success)
        assertTrue("WBFS -> RVZ should be verified", res.verified)
        assertTrue("Tiny WBFS should yield tiny RVZ (< 1 MB), got ${rvzOut.length()}", rvzOut.length() < 1024 * 1024)
        assertNull(RvzAndWbfsEngine.verifyRvzV1File(rvzOut))
    }

    @Test
    fun `duplicate detector handles format priority exact sha1 regions multidisc and safe deletion`() {
        val dir = tempFolder.newFolder("dups_test")

        val binFile = File(dir, "Crash Bandicoot.bin").apply { writeBytes(ByteArray(4096) { 0x11 }) }
        val cueFile = File(dir, "Crash Bandicoot.cue").apply {
            writeText("FILE \"Crash Bandicoot.bin\" BINARY\n  TRACK 01 MODE2/2352\n    INDEX 01 00:00:00\n")
        }
        val chdFile = File(dir, "Crash Bandicoot.chd").apply { writeBytes(ByteArray(2048) { 0x22 }) }

        val payload = ByteArray(8192) { (it * 7 + 3).toByte() }
        val exactA = File(dir, "Alpha Copy.iso").apply { writeBytes(payload) }
        val exactB = File(dir, "Renamed Backup.iso").apply { writeBytes(payload) }

        File(dir, "Zelda (USA).iso").apply { writeBytes(ByteArray(3000) { 0x33 }) }
        File(dir, "Zelda (Europe).iso").apply { writeBytes(ByteArray(3100) { 0x44 }) }

        File(dir, "Final Fantasy VII (USA) (Disc 1).chd").apply { writeBytes(ByteArray(5000) { 0x55 }) }
        File(dir, "Final Fantasy VII (USA) (Disc 2).chd").apply { writeBytes(ByteArray(5000) { 0x66 }) }

        File(dir, "Xenoblade.wbfs").apply { writeBytes(ByteArray(7000) { 0x77.toByte() }) }
        File(dir, "Xenoblade.wbf1").apply { writeBytes(ByteArray(7000) { 0x88.toByte() }) }

        val groups = DuplicateGamesDetector.scanDirectoryDuplicates("psx", "PlayStation", "🎮", dir)
        assertEquals("Expected exactly 3 duplicate groups", 3, groups.size)

        val fmtGroup = groups.first { it.kind == DuplicateMatchKind.SAME_TITLE_DIFF_FORMAT }
        assertTrue(fmtGroup.kind.isSafeDefaultDelete)
        assertEquals(chdFile.name, fmtGroup.entries.first { it.isRecommendedKeep }.file.name)
        val cueEntry = fmtGroup.entries.first { it.file.name == cueFile.name }
        assertEquals(1, cueEntry.companionFiles.size)
        assertEquals(binFile.name, cueEntry.companionFiles.first().name)

        val exactGroup = groups.first { it.kind == DuplicateMatchKind.EXACT_CONTENT }
        assertTrue(exactGroup.kind.isSafeDefaultDelete)
        assertEquals(setOf(exactA.name, exactB.name), exactGroup.entries.map { it.file.name }.toSet())

        val regionGroup = groups.first { it.kind == DuplicateMatchKind.SAME_TITLE_DIFF_REGION }
        assertFalse(regionGroup.kind.isSafeDefaultDelete)

        val delSummary = DuplicateGamesDetector.deleteEntriesSafely(listOf(cueEntry))
        assertEquals(1, delSummary.deletedFilesCount)
        assertEquals(0, delSummary.failedCount)
        assertFalse(cueFile.exists())
        assertFalse(binFile.exists())
        assertTrue(chdFile.exists())
    }
}
