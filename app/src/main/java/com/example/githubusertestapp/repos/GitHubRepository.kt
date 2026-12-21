package com.example.githubusertestapp.repos

import com.example.githubusertestapp.model.Repo
import com.example.githubusertestapp.model.Tag
import com.example.githubusertestapp.model.User
import com.example.githubusertestapp.network.GitHubApi
import com.example.githubusertestapp.network.GitHubApi.Companion.REPOS_PER_PAGE
import javax.inject.Inject

class GitHubRepository @Inject constructor(private val api: GitHubApi) {

    private suspend fun <T> safeCall(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e // Rethrow to preserve coroutine cancellation
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUser(username: String): Result<User> = safeCall {
        api.getUser(username)
    }

    suspend fun searchUsers(query: String): Result<List<User>> = safeCall {
        api.searchUsers(query).items
    }

    suspend fun getUserRepos(username: String): Result<List<Repo>> = safeCall {
        api.getUserRepos(username, REPOS_PER_PAGE)
    }

    suspend fun getRepoDetails(user: String, repo: String): Result<Repo> = safeCall {
        api.getRepoDetails(user, repo)
    }

    suspend fun getRepoTags(user: String, repo: String): Result<List<Tag>> = safeCall {
        api.getRepoTags(user, repo)
    }

    suspend fun getRepoReadme(user: String, repo: String): Result<String> = safeCall {
        val resp = api.getRepoReadme(user, repo)
        if (resp.encoding == "base64") {
            val clean = resp.content.replace("\n", "").replace("\r", "")
            val decoded = android.util.Base64.decode(clean, android.util.Base64.DEFAULT)
            String(decoded, Charsets.UTF_8)
        } else {
            resp.content
        }
    }
}
