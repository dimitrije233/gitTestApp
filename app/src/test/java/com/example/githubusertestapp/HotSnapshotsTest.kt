package com.example.githubusertestapp

import com.example.githubusertestapp.repos.StarSnapshot
import com.example.githubusertestapp.repos.computeHot
import com.example.githubusertestapp.repos.parseSnapshots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HotSnapshotsTest {

    private fun repo(
        date: String,
        stars: Int,
        fullName: String = "octo/hello",
        forks: Int = 0,
        pushedAt: String? = "2026-01-01T00:00:00Z",
        ownerAvatarUrl: String? = null
    ) = StarSnapshot(date, fullName, stars, forks, pushedAt, ownerAvatarUrl)

    @Test
    fun `velocity uses the closest snapshot on or before the target day`() {
        val rows = listOf(
            repo("2026-01-01", 10),
            repo("2026-01-08", 15),
            repo("2026-01-15", 18)
        )
        val hot = computeHot(7, rows)
        assertEquals(1, hot.size)
        assertEquals(3, hot.first().velocity) // 18 - 15 (closest day <= target 2026-01-08)
        assertEquals(18, hot.first().currentStars)
    }

    @Test
    fun `uses the closest older snapshot even when the exact window start day is missing`() {
        val rows = listOf(
            repo("2026-01-01", 10),
            repo("2026-01-09", 20)
        )
        val hot = computeHot(7, rows)
        assertEquals(10, hot.first().velocity) // 20 - 10
    }

    @Test
    fun `repositories without two snapshots are not hot`() {
        val rows = listOf(repo("2026-01-15", 50, "octo/solo"))
        assertTrue(computeHot(7, rows).isEmpty())
    }

    @Test
    fun `repositories that lost stars are excluded`() {
        val rows = listOf(
            repo("2026-01-01", 100),
            repo("2026-01-08", 42)
        )
        assertTrue(computeHot(7, rows).isEmpty())
    }

    @Test
    fun `zero growth is not hot`() {
        val rows = listOf(
            repo("2026-01-01", 50),
            repo("2026-01-08", 50)
        )
        assertTrue(computeHot(7, rows).isEmpty())
    }

    @Test
    fun `results are ordered by velocity descending then name ascending`() {
        val rows = listOf(
            repo("2026-01-01", 10, "b/repo"), repo("2026-01-08", 30, "b/repo"),
            repo("2026-01-01", 5, "a/repo"),  repo("2026-01-08", 40, "a/repo")
        )
        val hot = computeHot(7, rows) // a: +35, b: +20
        assertEquals(listOf("a/repo", "b/repo"), hot.map { it.fullName })
    }

    @Test
    fun `parse tolerates missing optional fields and ignores extras`() {
        val json = """
            {"snapshots": [
                {"date": "2026-01-01", "full_name": "octo/edge", "stars": 5},
                {"full_name": "broken/no-date", "stars": 1},
                {"date": "2026-01-02", "full_name": "octo/good", "stars": 7, "forks": 2, "pushed_at": "x", "unexpected": true}
            ]}
        """.trimIndent()
        val parsed = parseSnapshots(json)
        assertEquals(2, parsed.size)
        val edge = parsed.single { it.fullName == "octo/edge" }
        assertEquals(5, edge.stars)
        val good = parsed.single { it.fullName == "octo/good" }
        assertEquals(7, good.stars)
        assertEquals(2, good.forks)
        assertEquals("x", good.pushedAt)
    }

    @Test
    fun `parse returns empty for missing or malformed store`() {
        assertTrue(parseSnapshots("{}").isEmpty())
        assertTrue(parseSnapshots("not json").isEmpty())
    }
}