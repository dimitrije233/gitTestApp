package com.example.githubusertestapp.dependenciesInjection

import android.content.Context
import androidx.room.Room
import com.example.githubusertestapp.local.AppDatabase
import com.example.githubusertestapp.local.WatchlistDao
import com.example.githubusertestapp.network.GitHubApi
import com.example.githubusertestapp.repos.GitHubRepository
import com.example.githubusertestapp.repos.WatchlistRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideRoomDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "github_tracker.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideWatchlistDao(database: AppDatabase): WatchlistDao = database.watchlistDao()

    @Provides
    @Singleton
    fun provideWatchlistRepository(dao: WatchlistDao): WatchlistRepository =
        WatchlistRepository(dao)

    @Provides
    @Singleton
    fun provideGitHubRepository(api: GitHubApi): GitHubRepository =
        GitHubRepository(api)

    @Provides
    fun provideBaseUrl() = "https://api.github.com/"

    @Provides
    @Singleton
    fun provideRetrofit(BASE_URL: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideApi(retrofit: Retrofit): GitHubApi =
        retrofit.create(GitHubApi::class.java)
}