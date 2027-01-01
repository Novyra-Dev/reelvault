package org.reelvault.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoreTest {
    private fun t(id: Long, order: Long) = Title(id = id, name = "T$id", sortOrder = order, addedAt = id)

    @Test
    fun parseSeasonsIgnoresBadEntries() {
        assertEquals(listOf(10, 8, 12), parseSeasons(" 10, x, 8 ,0,12"))
    }

    @Test
    fun seasonPositionFindsSeasonAndEpisode() {
        assertEquals(Pair(2, 3), seasonPosition(13, listOf(10, 8, 12)))
        assertNull(seasonPosition(0, listOf(10, 8)))
    }

    @Test
    fun seasonPositionIsNullPastTheEnd() {
        assertNull(seasonPosition(50, listOf(10, 8)))
    }

    @Test
    fun progressTextUsesSeasons() {
        val show = Title(name = "Show", type = TYPE_SERIES, seasonEpisodes = "10,8", watchedEpisodes = 13, totalEpisodes = 20)
        assertEquals("S2 E3 \u00B7 13 of 20 ep.", progressText(show))
    }

    @Test
    fun movieProgressLabelIsWatched() {
        assertEquals("Watched", progressLabel(Title(name = "Film", type = TYPE_MOVIE, watchedEpisodes = 1)))
    }

    @Test
    fun csvEscapeQuotesOnlyWhenNeeded() {
        assertEquals("plain", csvEscape("plain"))
        assertEquals("\"a,b\"", csvEscape("a,b"))
        assertEquals("\"say \"\"hi\"\"\"", csvEscape("say \"hi\""))
        assertEquals("\"two\nlines\"", csvEscape("two\nlines"))
    }

    @Test
    fun customOrderUsesSortOrderThenAddedAt() {
        val list = listOf(t(1, 3), t(2, 1), t(3, 2))
        assertEquals(listOf(2L, 3L, 1L), list.inCustomOrder().map { it.id })
    }

    @Test
    fun moveSwapsWithNeighbour() {
        val list = listOf(t(1, 1), t(2, 2), t(3, 3))
        assertEquals(listOf(2L, 1L, 3L), moveTitle(list, 2, -1)!!.map { it.id })
        assertEquals(listOf(1L, 3L, 2L), moveTitle(list, 2, 1)!!.map { it.id })
    }

    @Test
    fun yearSummaryCountsOnlyThatYear() {
        val titles = listOf(
            Title(id = 1, name = "Film", type = TYPE_MOVIE, rating = 9),
            Title(id = 2, name = "Show", type = TYPE_SERIES)
        )
        val logs = listOf(
            WatchLog(titleId = 1, watchedAt = 1_780_000_000_000, label = "Watched"),
            WatchLog(titleId = 2, watchedAt = 1_780_000_000_000, label = "S1 E1"),
            WatchLog(titleId = 2, watchedAt = 1_700_000_000_000, label = "S1 E2")
        )
        val s = summarizeYear(titles, logs, 2026, java.time.ZoneOffset.UTC)
        assertEquals(2, s.titles)
        assertEquals(1, s.episodes)
        assertEquals(1, s.movies)
        assertEquals(listOf("Film"), s.top.map { it.name })
    }

    @Test
    fun backupKeepsJsonAndPosters() {
        val dir = java.nio.file.Files.createTempDirectory("rv").toFile()
        val poster = java.io.File(dir, "p_1.jpg").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val out = java.io.ByteArrayOutputStream()
        writeBackup(out, "{}", listOf(poster))
        val read = readBackup(out.toByteArray().inputStream(), java.io.File(dir, "in"))
        assertEquals("{}", read.json)
        assertEquals(listOf<Byte>(1, 2, 3), read.posters.getValue("p_1.jpg").readBytes().toList())
        assertEquals("{}", readBackup("{}".byteInputStream(), dir).json)
        dir.deleteRecursively()
    }

    @Test
    fun moveAtEdgeDoesNothing() {
        val list = listOf(t(1, 1), t(2, 2))
        assertNull(moveTitle(list, 1, -1))
        assertNull(moveTitle(list, 2, 1))
    }
}
