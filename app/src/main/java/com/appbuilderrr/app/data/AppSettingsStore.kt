package com.appbuilderrr.app.data

import android.content.Context
import android.content.SharedPreferences

data class BuilderSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-flash-latest",
    val githubToken: String = "",
    val githubRepo: String = "",
    val githubBranch: String = "main"
)

class AppSettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("app_builder_rr_prefs", Context.MODE_PRIVATE)

    fun load(): BuilderSettings = BuilderSettings(
        geminiApiKey = prefs.getString(KEY_GEMINI_API, "") ?: "",
        geminiModel = prefs.getString(KEY_GEMINI_MODEL, "gemini-2.5-flash") ?: "gemini-2.5-flash",
        githubToken = prefs.getString(KEY_GITHUB_TOKEN, "") ?: "",
        githubRepo = prefs.getString(KEY_GITHUB_REPO, "") ?: "",
        githubBranch = prefs.getString(KEY_GITHUB_BRANCH, "main") ?: "main"
    )

    fun save(settings: BuilderSettings) {
        prefs.edit()
            .putString(KEY_GEMINI_API, settings.geminiApiKey.trim())
            .putString(KEY_GEMINI_MODEL, settings.geminiModel.trim().ifEmpty { "gemini-2.5-flash" })
            .putString(KEY_GITHUB_TOKEN, settings.githubToken.trim())
            .putString(KEY_GITHUB_REPO, settings.githubRepo.trim())
            .putString(KEY_GITHUB_BRANCH, settings.githubBranch.trim().ifEmpty { "main" })
            .apply()
    }

    companion object {
        private const val KEY_GEMINI_API = "gemini_api_key"
        private const val KEY_GEMINI_MODEL = "gemini_model"
        private const val KEY_GITHUB_TOKEN = "github_token"
        private const val KEY_GITHUB_REPO = "github_repo"
        private const val KEY_GITHUB_BRANCH = "github_branch"
    }
}
