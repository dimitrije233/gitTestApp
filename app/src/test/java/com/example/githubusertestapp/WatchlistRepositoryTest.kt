package com.example.githubusertestapp

import com.example.githubusertestapp.repos.WatchlistRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WatchlistRepositoryTest {

    @Test
    fun parseFullName_valid() {
        val result = WatchlistRepository.parseFullName("torvalds/linux")
        assertEquals("torvalds", result?.owner)
        assertEquals("linux", result?.name)
    }

    @Test
    fun parseFullName_invalid_missing_slash() {
        assertNull(WatchlistRepository.parseFullName("torvalds-linux"))
    }

    @Test
    fun parseFullName_invalid_multiple_slashes() {
        assertNull(WatchlistRepository.parseFullName("owner/repo/extra"))
    }

    @Test
    fun parseFullName_invalid_blank_owner() {
        assertNull(WatchlistRepository.parseFullName("/repo"))
    }

    @Test
    fun parseFullName_invalid_blank_repo() {
        assertNull(WatchlistRepository.parseFullName("owner/"))
    }
}
