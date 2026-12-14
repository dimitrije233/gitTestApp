package com.example.githubusertestapp.ui.frags

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController

@Composable
fun UsernameInputScreen(navController: NavController) {
    var username by remember { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Enter GitHub Username", color = colors.onSurface, fontFamily = FontFamily.Monospace)
        Spacer(Modifier.height(8.dp))
        TextField(
            value = username,
            onValueChange = { username = it },
            colors = TextFieldDefaults.colors(
                focusedTextColor = colors.onSurface,
                unfocusedTextColor = colors.onSurface,
                focusedContainerColor = colors.surface,
                unfocusedContainerColor = colors.surface,
                cursorColor = colors.primary
            )
        )

        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            if (username.isNotBlank()) navController.navigate("repos/$username")
        }, colors = ButtonDefaults.buttonColors(containerColor = colors.primary)) {
            Text("Search", color = colors.onPrimary, fontFamily = FontFamily.Monospace)
        }

        Spacer(Modifier.height(24.dp))
        Button(onClick = {
            navController.navigate("watchlist")
        }, colors = ButtonDefaults.buttonColors(containerColor = colors.surfaceVariant)) {
            Text("View Watchlist", color = colors.onSurface, fontFamily = FontFamily.Monospace)
        }
    }
}