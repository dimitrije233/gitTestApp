package com.example.githubusertestapp.network

import retrofit2.http.GET
import com.example.githubusertestapp.model.Repo
import com.example.githubusertestapp.model.Tag
import com.example.githubusertestapp.model.User
import com.example.githubusertestapp.model.UserSearchResponse
import retrofit2.http.Path
import retrofit2.http.Query

interface GitHubApi {

    companion object {
        const val REPOS_PER_PAGE = 100
    }

    @GET("search/users")
    suspend fun searchUsers(
        @Query("q") query: String,
        @Query("per_page") perPage: Int = 30
    ): UserSearchResponse

    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 20
    ): com.example.githubusertestapp.model.RepoSearchResponse

    @GET("search/repositories")
    suspend fun searchHotRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String = "stars",
        @Query("order") order: String = "desc",
        @Query("per_page") perPage: Int = 20
    ): com.example.githubusertestapp.model.RepoSearchResponse

    @GET("users/{user}")
    suspend fun getUser(@Path("user") user: String): User

    @GET("users/{user}/repos")
    suspend fun getUserRepos(
        @Path("user") user: String,
        @Query("per_page") perPage: Int
    ): List<Repo>

    @GET("repos/{user}/{repo}")
    suspend fun getRepoDetails(
        @Path("user") user: String,
        @Path("repo") repo: String
    ): Repo

    @GET("repos/{user}/{repo}/tags")
    suspend fun getRepoTags(
        @Path("user") user: String,
        @Path("repo") repo: String
    ): List<Tag>
}