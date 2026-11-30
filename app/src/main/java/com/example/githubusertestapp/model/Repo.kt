package com.example.githubusertestapp.model

import com.google.gson.annotations.SerializedName

data class Repo(
    val name: String,
    @SerializedName("open_issues_count")
    val open_issues_count: Int = 0,
    @SerializedName("forks_count")
    val forks_count: Int = 0,
    @SerializedName("watchers_count")
    val watchers_count: Int = 0,
    @SerializedName("stargazers_count")
    val stargazers_count: Int = watchers_count,
    @SerializedName("description")
    val description: String? = null
)
