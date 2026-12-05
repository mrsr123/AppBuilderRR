package com.appbuilderrr.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.appbuilderrr.app.data.AndroidProjectTemplate
import com.appbuilderrr.app.data.AppSettingsStore
import com.appbuilderrr.app.data.BuilderSettings
import com.appbuilderrr.app.data.ProjectExporter
import com.appbuilderrr.app.network.GeminiService
import com.appbuilderrr.app.network.GitHubBuildService
import com.appbuilderrr.app.network.GitHubBuildStatus
import com.appbuilderrr.app.network.InputMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AppBuilderViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsStore = AppSettingsStore(application)
    private val geminiService = GeminiService()
    private val gitHubService = GitHubBuildService()

    var settings by mutableStateOf(settingsStore.load())
        private set

    var appName by mutableStateOf("My Native App")
    var packageName by mutableStateOf("com.rr.mynativeapp")
    var inputMode by mutableStateOf(InputMode.PROMPT)
    var userInput by mutableStateOf("")
    var primaryColorHex by mutableStateOf("#7C4DFF")

    var generatedCode by mutableStateOf("")
    var previewHtml by mutableStateOf("")
    var refinePrompt by mutableStateOf("")

    var isGenerating by mutableStateOf(false)
        private set
    var isExporting by mutableStateOf(false)
        private set
    var isPushingBuild by mutableStateOf(false)
        private set
    var isRefreshingStatus by mutableStateOf(false)
        private set

    var exportedFilePath by mutableStateOf<String?>(null)
        private set
    var buildStatus by mutableStateOf<GitHubBuildStatus?>(null)
        private set
    var lastCommitSha by mutableStateOf<String?>(null)
        private set

    var statusMessage by mutableStateOf<String?>(null)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    fun clearMessages() {
        statusMessage = null
        errorMessage = null
    }

    fun updateSettings(newSettings: BuilderSettings) {
        settingsStore.save(newSettings)
        settings = settingsStore.load()
        statusMessage = "সেটিংস সেভ হয়েছে!"
        errorMessage = null
    }

    fun generateApp(onSuccess: () -> Unit) {
        if (userInput.isBlank()) {
            errorMessage = if (inputMode == InputMode.PROMPT) {
                "অ্যাপ তৈরির জন্য একটি প্রম্পট লিখুন।"
            } else {
                "HTML কোড পেস্ট করুন।"
            }
            return
        }

        val safePackage = AndroidProjectTemplate.sanitizePackageName(packageName)
        packageName = safePackage

        viewModelScope.launch {
            isGenerating = true
            clearMessages()
            val result = geminiService.generateKotlinApp(
                apiKey = settings.geminiApiKey,
                model = settings.geminiModel,
                appName = appName.trim().ifEmpty { "My Native App" },
                packageName = safePackage,
                inputMode = inputMode,
                userInput = userInput,
                primaryColorHex = primaryColorHex
            )
            isGenerating = false

            result.onSuccess { generated ->
                generatedCode = generated.kotlinCode
                previewHtml = generated.previewHtml
                statusMessage = "Kotlin Native অ্যাপ ও লাইভ প্রিভিউ তৈরি হয়েছে!"
                onSuccess()
            }.onFailure { err ->
                errorMessage = err.message ?: "কোড জেনারেট করতে সমস্যা হয়েছে।"
            }
        }
    }

    fun refineApp() {
        if (generatedCode.isBlank() || refinePrompt.isBlank()) {
            errorMessage = "পরিবর্তনের নির্দেশনা লিখুন।"
            return
        }

        viewModelScope.launch {
            isGenerating = true
            clearMessages()
            val result = geminiService.refineKotlinApp(
                apiKey = settings.geminiApiKey,
                model = settings.geminiModel,
                currentCode = generatedCode,
                instruction = refinePrompt
            )
            isGenerating = false

            result.onSuccess { updated ->
                generatedCode = updated.kotlinCode
                if (updated.previewHtml.isNotBlank()) {
                    previewHtml = updated.previewHtml
                }
                refinePrompt = ""
                statusMessage = "অ্যাপ ও প্রিভিউ আপডেট হয়েছে!"
            }.onFailure { err ->
                errorMessage = err.message ?: "কোড আপডেট করা যায়নি।"
            }
        }
    }

    fun exportToFileManager() {
        if (generatedCode.isBlank()) {
            errorMessage = "আগে Create ট্যাব থেকে অ্যাপ জেনারেট করুন।"
            return
        }

        val safePackage = AndroidProjectTemplate.sanitizePackageName(packageName)
        val safeAppName = appName.trim().ifEmpty { "My Native App" }
        val files = AndroidProjectTemplate.buildProjectFiles(
            appName = safeAppName,
            packageName = safePackage,
            mainActivityCode = generatedCode
        )

        viewModelScope.launch {
            isExporting = true
            clearMessages()
            val result = ProjectExporter.exportProjectZipToDownloads(
                context = getApplication(),
                appName = safeAppName,
                files = files
            )
            isExporting = false

            result.onSuccess { path ->
                exportedFilePath = path
                statusMessage = "ফোনের ফাইল ম্যানেজারে সেভ হয়েছে: $path"
            }.onFailure { err ->
                errorMessage = err.message ?: "ফাইল ম্যানেজারে সেভ করা যায়নি।"
            }
        }
    }

    fun pushAndBuildApk() {
        if (generatedCode.isBlank()) {
            errorMessage = "আগে Create ট্যাব থেকে Kotlin কোড জেনারেট করুন।"
            return
        }

        val safePackage = AndroidProjectTemplate.sanitizePackageName(packageName)
        val files = AndroidProjectTemplate.buildProjectFiles(
            appName = appName.trim().ifEmpty { "My Native App" },
            packageName = safePackage,
            mainActivityCode = generatedCode
        )

        viewModelScope.launch {
            isPushingBuild = true
            clearMessages()

            val pushResult = gitHubService.pushProjectToGitHub(
                token = settings.githubToken,
                repo = settings.githubRepo,
                branch = settings.githubBranch,
                commitMessage = "Build $appName ($safePackage) via App Builder RR",
                files = files
            )
            isPushingBuild = false

            pushResult.onSuccess { sha ->
                lastCommitSha = sha
                statusMessage = "GitHub-এ কোড পুশ হয়েছে! Cloud Build শুরু হচ্ছে..."
                delay(3500)
                refreshBuildStatus()
            }.onFailure { err ->
                errorMessage = err.message ?: "GitHub পুশ ব্যর্থ হয়েছে।"
            }
        }
    }

    fun refreshBuildStatus() {
        if (settings.githubToken.isBlank() || settings.githubRepo.isBlank()) {
            errorMessage = "GitHub Token ও Repo Settings-এ সেট করুন।"
            return
        }

        viewModelScope.launch {
            isRefreshingStatus = true
            val result = gitHubService.fetchLatestBuildStatus(
                token = settings.githubToken,
                repo = settings.githubRepo,
                branch = settings.githubBranch
            )
            isRefreshingStatus = false

            result.onSuccess { status ->
                buildStatus = status
                errorMessage = null
            }.onFailure { err ->
                errorMessage = err.message ?: "বিল্ড স্ট্যাটাস আনা যায়নি।"
            }
        }
    }
}
