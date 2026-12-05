package com.appbuilderrr.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.appbuilderrr.app.data.BuilderSettings
import com.appbuilderrr.app.ui.AppBuilderViewModel

@Composable
fun SettingsScreen(viewModel: AppBuilderViewModel) {
    val current = viewModel.settings
    var geminiKey by remember(current) { mutableStateOf(current.geminiApiKey) }
    var geminiModel by remember(current) { mutableStateOf(current.geminiModel) }
    var githubToken by remember(current) { mutableStateOf(current.githubToken) }
    var githubRepo by remember(current) { mutableStateOf(current.githubRepo) }
    var githubBranch by remember(current) { mutableStateOf(current.githubBranch) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "API & Cloud Build Settings",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = geminiKey,
            onValueChange = { geminiKey = it },
            label = { Text("Google Gemini API Key") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("gemini-2.5-flash", "gemini-2.5-pro").forEach { model ->
                FilterChip(
                    selected = geminiModel == model,
                    onClick = { geminiModel = model },
                    label = { Text(model) }
                )
            }
        }

        OutlinedTextField(
            value = githubToken,
            onValueChange = { githubToken = it },
            label = { Text("GitHub Personal Access Token (repo + workflow)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = githubRepo,
            onValueChange = { githubRepo = it },
            label = { Text("GitHub Repo (যেমন: username/my-app-builds)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = githubBranch,
            onValueChange = { githubBranch = it },
            label = { Text("Branch (default: main)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                viewModel.updateSettings(
                    BuilderSettings(
                        geminiApiKey = geminiKey,
                        geminiModel = geminiModel,
                        githubToken = githubToken,
                        githubRepo = githubRepo,
                        githubBranch = githubBranch
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Save Settings", fontWeight = FontWeight.SemiBold)
        }

        Spacer(Modifier.height(4.dp))

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("কীভাবে সেটআপ করবেন?", fontWeight = FontWeight.Bold)
                Text(
                    text = "১. Google AI Studio থেকে ফ্রি Gemini API Key নিন।\n" +
                        "২. GitHub-এ একটি খালি Repository তৈরি করুন।\n" +
                        "৩. GitHub Settings → Developer Settings → Personal Access Token (repo ও workflow পারমিশনসহ) তৈরি করে এখানে বসান।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
