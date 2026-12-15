package com.example.githubusertestapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.githubusertestapp.ui.frags.MainHubScreen
import com.example.githubusertestapp.ui.frags.ProfileScreen
import com.example.githubusertestapp.ui.frags.RepoDetailsScreen
import com.example.githubusertestapp.ui.frags.ReposScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var isDarkTheme by remember { mutableStateOf(true) }
            val toggled = remember(isDarkTheme) { isDarkTheme }
            val colorScheme = if (toggled) {
                darkColorScheme(
                    background = Color.Black,
                    surface = Color.Black,
                    primary = Color.White,
                    onPrimary = Color.Black,
                    onSurface = Color.White,
                    surfaceVariant = Color(0xFF1E1E1E),
                    onSurfaceVariant = Color(0xFFB0B0B0)
                )
            } else {
                lightColorScheme(
                    background = Color(0xFFF5F5F5),
                    surface = Color.White,
                    primary = Color(0xFF1976D2),
                    onPrimary = Color.White,
                    onSurface = Color(0xFF212121),
                    surfaceVariant = Color(0xFFE0E0E0),
                    onSurfaceVariant = Color(0xFF757575)
                )
            }

            androidx.compose.material3.MaterialTheme(
                colorScheme = colorScheme,
                typography = androidx.compose.material3.MaterialTheme.typography
            ) {
                GitHubApp(
                    isDarkTheme = isDarkTheme,
                    onToggleTheme = { isDarkTheme = !isDarkTheme }
                )
            }
        }
    }
}

@Composable
fun GitHubApp(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val navController = rememberNavController()
    NavHost(navController, startDestination = "hub") {
        composable("hub") {
            MainHubScreen(
                navController = navController,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme
            )
        }
        composable("repos/{username}") { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            ReposScreen(username = username, navController = navController)
        }
        composable("details/{username}/{repo}") {
            val username = it.arguments?.getString("username") ?: return@composable
            val repo = it.arguments?.getString("repo") ?: return@composable
            RepoDetailsScreen(username, repo, navController = navController)
        }
        composable("profile/{username}") { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: return@composable
            ProfileScreen(username, navController = navController)
        }
    }
}