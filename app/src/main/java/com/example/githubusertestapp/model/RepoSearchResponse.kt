package com.example.githubusertestapp.model

import com.google.gson.annotations.SerializedName

data class RepoSearchResponse(
    @SerializedName("total_count")
    val totalCount: Int,
    @SerializedName("incomplete_results")
    val incompleteResults: Boolean,
    @SerializedName("items")
    val items: List<RepoSearchItem>
)

data class RepoSearchItem(
    @SerializedName("id")
    val id: Long,
    @SerializedName("name")
    val name: String,
    @SerializedName("full_name")
    val fullName: String,
    @SerializedName("owner")
    val owner: Owner,
    @SerializedName("description")
    val description: String?,
    @SerializedName("stargazers_count")
    val stargazers_count: Int,
    @SerializedName("forks_count")
    val forks_count: Int,
    @SerializedName("open_issues_count")
    val open_issues_count: Int,
    @SerializedName("pushed_at")
    val pushed_at: String?
)

data class Owner(
    @SerializedName("login")
    val login: String,
    @SerializedName("avatar_url")
    val avatar_url: String
)
