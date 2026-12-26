package io.github.osamaxz0.ezbooknative.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class StorageMigrationTests {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun jsonEscapedMatchesOrgJsonSpelling() {
        val path = "/data/user/0/io.github.osamaxz0.ezbooknative/cache/pending-queue"
        // Android's bundled org.json escapes `/` as `\/`, while JVM org.json:json
        // does not. Verify jsonEscaped produces the escaped form Android stores
        // and that round-tripping through org.json yields the original path.
        val escaped = StorageMigration.jsonEscaped(path)
        assertEquals("\\/data\\/user\\/0\\/io.github.osamaxz0.ezbooknative\\/cache\\/pending-queue", escaped)
        assertFalse(escaped.contains("//"))
        val stored = """[{"file":"$escaped\/a.jpg"}]"""
        val swapped = stored.replace(
            escaped,
            StorageMigration.jsonEscaped("/data/user/0/io.github.osamaxz0.ezbooknative/files/pending-queue"),
        )
        assertEquals(
            "/data/user/0/io.github.osamaxz0.ezbooknative/files/pending-queue/a.jpg",
            JSONArray(swapped).getJSONObject(0).getString("file"),
        )
    }

    @Test fun moveFileMovesBytes() {
        val src = tmp.newFile("a.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val dst = File(tmp.newFolder("new"), "a.jpg")
        assertTrue(StorageMigration.moveFile(src, dst))
        assertFalse(src.exists())
        assertEquals(listOf<Byte>(1, 2, 3), dst.readBytes().toList())
    }

    @Test fun moveFileIsIdempotentWhenTargetAlreadyThere() {
        val src = tmp.newFile("b.jpg").apply { writeBytes(byteArrayOf(9)) }
        val dst = tmp.newFile("b-new.jpg").apply { writeBytes(byteArrayOf(9)) }
        assertTrue(StorageMigration.moveFile(src, dst))
        assertFalse(src.exists())
        assertEquals(listOf<Byte>(9), dst.readBytes().toList())
    }
}
