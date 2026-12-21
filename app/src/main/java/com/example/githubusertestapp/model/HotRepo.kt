package com.example.githubusertestapp.model

/**
 * A repository ranked as "hot" by star growth, computed locally from the bundled
 * snapshot history (see `hot/snapshots.json`). Velocity is the number of stars
 * gained within the selected time window, and is always a positive, measured
 * value — no growth is fabricated for repositories without the required history.
 */
data class HotRepo(
    val fullName: String,    // "owner/repo"
    val ownerAvatarUrl: String?,
    val currentStars: Int,   // star count on the most recent snapshot
    val velocity: Int,       // stars gained over the selected window
    val forks: Int,          // fork count on the most recent snapshot
    val pushedAt: String?    // the "pushed_at" seen on the latest snapshot
)