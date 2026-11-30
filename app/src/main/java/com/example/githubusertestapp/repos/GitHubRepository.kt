package com.example.githubusertestapp.repos

import com.example.githubusertestapp.model.Repo
import com.example.githubusertestapp.model.Tag
import com.example.githubusertestapp.model.User
import com.example.githubusertestapp.network.GitHubApi
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class GitHubRepository @Inject constructor(private val api: GitHubApi) {

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e // Rethrow to preserve coroutine cancellation
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUser(username: String): Result<User> = safeCall {
        api.getUser(username)
    }

    suspend fun getUserRepos(username: String): Result<List<Repo>> = safeCall {
        api.getUserRepos(username)
    }

    suspend fun getRepoDetails(user: String, repo: String): Result<Repo> = safeCall {
        api.getRepoDetails(user, repo)
    }

    suspend fun getRepoTags(user: String, repo: String): Result<List<Tag>> = safeCall {
        api.getRepoTags(user, repo)
    }
}
