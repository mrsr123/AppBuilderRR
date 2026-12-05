package com.appbuilderrr.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.appbuilderrr.app.ui.AppBuilderViewModel

@Composable
fun BuildScreen(viewModel: AppBuilderViewModel) {
    val uriHandler = LocalUriHandler.current
    val build = viewModel.buildStatus

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "GitHub Actions Cloud Build",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "জেনারেট হওয়া Kotlin প্রজেক্ট সরাসরি আপনার GitHub Repo-তে পুশ হয়ে Gradle দিয়ে আসল .apk তৈরি হবে।",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Target App: ${viewModel.appName}", fontWeight = FontWeight.SemiBold)
                Text("Package: ${viewModel.packageName}", style = MaterialTheme.typography.bodySmall)
                Text(
                    text = "Repo: ${viewModel.settings.githubRepo.ifBlank { "সেট করা নেই (Settings দেখুন)" }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        Button(
            onClick = { viewModel.pushAndBuildApk() },
            enabled = !viewModel.isPushingBuild && viewModel.generatedCode.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (viewModel.isPushingBuild) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text("GitHub-এ কোড পুশ হচ্ছে...")
            } else {
                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Push & Build Native APK", fontWeight = FontWeight.SemiBold)
            }
        }

        OutlinedButton(
            onClick = { viewModel.refreshBuildStatus() },
            enabled = !viewModel.isRefreshingStatus,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (viewModel.isRefreshingStatus) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("চেক করা হচ্ছে...")
            } else {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Refresh Build Status")
            }
        }

        if (build != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Build Run #${build.runId}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Status: ${build.status}", fontWeight = FontWeight.Medium)
                        build.conclusion?.let {
                            val badgeColor = if (it == "success") Color(0xFF00E676) else MaterialTheme.colorScheme.error
                            Text("($it)", color = badgeColor, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { uriHandler.openUri(build.htmlUrl) }) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("View Logs")
                        }

                        if (build.artifactDownloadUrl != null) {
                            Button(onClick = { uriHandler.openUri(build.artifactDownloadUrl) }) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Download APK")
                            }
                        }
                    }
                }
            }
        }
    }
}
