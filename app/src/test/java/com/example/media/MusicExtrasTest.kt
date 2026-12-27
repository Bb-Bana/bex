package com.example.media

import com.example.data.model.BexMediaItem
import com.example.data.model.MediaKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicExtrasTest {
    @Test
    fun parsesMultipleLrcTimestampsForOneLyricLine() {
        val lines = LrcLyricsRepository.parseLrc(
            "[00:01.0][00:02.50]First line\n[00:03.000]Second line\n[offset:+100]",
        )

        assertEquals(3, lines.size)
        assertEquals(1_000L, lines[0].startMs)
        assertEquals("First line", lines[0].text)
        assertEquals(2_500L, lines[1].startMs)
        assertEquals("First line", lines[1].text)
        assertEquals(3_000L, lines[2].startMs)
        assertEquals("Second line", lines[2].text)
    }

    @Test
    fun ignoresRelativeM3uEntriesInsteadOfBuildingBrokenAppPrivateUris() {
        val items = M3uPlaylistCodec.parse(
            "#EXTM3U\n#EXTINF:180,Local track\nmusic/local.mp3\n",
        )

        assertTrue(items.isEmpty())
    }

    @Test
    fun importsAndExportsAbsoluteM3uEntriesWithMetadata() {
        val source = "\uFEFF#EXTM3U\n#EXTINF:123,Track One\nhttps://cdn.example.test/one.mp3\n"
        val imported = M3uPlaylistCodec.parse(source)

        assertEquals(1, imported.size)
        assertEquals("Track One", imported.single().title)
        assertEquals(123_000L, imported.single().durationMs)
        assertEquals(MediaKind.AUDIO, imported.single().kind)
        assertTrue(imported.single().isRemoteStream)

        val exported = M3uPlaylistCodec.export(
            listOf(
                BexMediaItem(
                    uri = imported.single().uri,
                    title = imported.single().title,
                    kind = imported.single().kind,
                    durationMs = imported.single().durationMs,
                    isRemoteStream = true,
                ),
            ),
        )
        assertTrue(exported.startsWith("#EXTM3U"))
        assertTrue(exported.contains("#EXTINF:123,Track One"))
        assertTrue(exported.contains("https://cdn.example.test/one.mp3"))
    }
}
