package com.appbuilderrr.app.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

enum class InputMode {
    PROMPT,
    HTML
}

data class GeneratedAppResult(
    val kotlinCode: String,
    val previewHtml: String
)

class GeminiService {

    suspend fun generateKotlinApp(
        apiKey: String,
        model: String,
        appName: String,
        packageName: String,
        inputMode: InputMode,
        userInput: String,
        primaryColorHex: String
    ): Result<GeneratedAppResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Gemini API Key সেট করা নেই। Settings ট্যাবে গিয়ে Key দিন।")
            )
        }

        val modeInstruction = when (inputMode) {
            InputMode.PROMPT -> """
                The user has provided a natural language description (in Bangla or English) of the Android app they want.
                Design a rich, polished, interactive, and complete Android native UI + logic in Jetpack Compose.
                Also create an interactive, mobile-responsive HTML/CSS/JS preview (`previewHtml`) that visually mirrors the exact same app UI, colors, Bangla/English text, and interactive behavior so the user can test it live in-app.
            """.trimIndent()

            InputMode.HTML -> """
                The user has provided HTML/CSS/JS code.
                DO NOT use WebView in `kotlinCode`! Transpile and convert the HTML/CSS layout, colors, cards, forms, buttons, lists, and interactive JS logic into 100% pure native Jetpack Compose (Material 3) components and Kotlin state.
                For `previewHtml`, return a complete, mobile-friendly HTML5 document representing that HTML app cleanly.
            """.trimIndent()
        }

        val prompt = """
            You are an expert Android Kotlin & Jetpack Compose engineer.
            Return a JSON object with EXACTLY two string fields: "kotlinCode" and "previewHtml".

            $modeInstruction

            Constraints for "kotlinCode" (MUST FOLLOW STRICTLY):
            1. Complete, compilable `MainActivity.kt` file.
            2. Package name MUST be exactly: `package $packageName`
            3. App name: "$appName", Primary accent color hex: $primaryColorHex
            4. Only use standard libraries included in our template:
               - `androidx.activity.ComponentActivity`, `androidx.activity.compose.setContent`, `androidx.activity.enableEdgeToEdge`
               - `androidx.compose.foundation.*`, `androidx.compose.foundation.layout.*`, `androidx.compose.foundation.lazy.*`
               - `androidx.compose.material3.*`
               - `androidx.compose.material.icons.Icons`, `androidx.compose.material.icons.filled.*`, `androidx.compose.material.icons.rounded.*`
               - `androidx.compose.runtime.*`
               - `androidx.compose.ui.*`, `androidx.compose.ui.graphics.Color`, `androidx.compose.ui.text.font.FontWeight`, `androidx.compose.ui.unit.*`
               - `kotlinx.coroutines.*`, `java.util.*`
            5. Do NOT import third-party libraries (no Retrofit, no Hilt, no Coil, no Navigation Compose, no R class references).
            6. Make sure all state, button clicks, dialogs, tabs, or calculations actually work cleanly.

            Constraints for "previewHtml":
            - A single self-contained HTML5 document (`<!DOCTYPE html><html>...</html>`) with modern dark/glassmorphic mobile styling matching accent color $primaryColorHex and interactive JS so the user can tap buttons and test the app inside the mobile preview frame.

            User Input:
            $userInput
        """.trimIndent()

        callGeminiJson(apiKey, model, prompt)
    }

    suspend fun refineKotlinApp(
        apiKey: String,
        model: String,
        currentCode: String,
        instruction: String
    ): Result<GeneratedAppResult> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Gemini API Key সেট করা নেই।"))
        }

        val prompt = """
            You are an expert Android Kotlin & Jetpack Compose engineer.
            Update the following `MainActivity.kt` code according to the user's change request (which may be in Bangla or English).
            Return a JSON object with EXACTLY two string fields: "kotlinCode" and "previewHtml".

            Constraints:
            1. Keep the exact same `package` declaration and `MainActivity` class name in `kotlinCode`.
            2. Only use standard AndroidX Compose Material 3 + Icons Extended + Kotlin stdlib/coroutines.
            3. Also output an updated self-contained `previewHtml` matching the updated UI and behavior.

            Change Request:
            $instruction

            Current MainActivity.kt:
            $currentCode
        """.trimIndent()

        callGeminiJson(apiKey, model, prompt)
    }

    private fun callGeminiJson(apiKey: String, model: String, prompt: String): Result<GeneratedAppResult> {
        return try {
            val cleanKey = apiKey.replace(Regex("\\s+"), "")
            val cleanModel = model.trim().ifEmpty { "gemini-flash-latest" }
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("X-goog-api-key", cleanKey)
                connectTimeout = 30_000
                readTimeout = 90_000
                doOutput = true
            }

            val body = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().put("text", prompt))
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.35)
                    put("maxOutputTokens", 12288)
                    put("responseMimeType", "application/json")
                })
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
            }

            val status = conn.responseCode
            val stream = if (status in 200..299) conn.inputStream else conn.errorStream
            val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }

            if (status !in 200..299) {
                val errMsg = runCatching {
                    JSONObject(responseText).getJSONObject("error").getString("message")
                }.getOrDefault("HTTP $status: $responseText")
                return Result.failure(IllegalStateException(errMsg))
            }

            val json = JSONObject(responseText)
            val rawText = json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()

            if (rawText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini থেকে কোনো কোড পাওয়া যায়নি।"))
            }

            val parsed = JSONObject(stripMarkdownFences(rawText))
            val kotlinCode = parsed.optString("kotlinCode", "").trim()
            val previewHtml = parsed.optString("previewHtml", "").trim()

            if (kotlinCode.isBlank()) {
                return Result.failure(IllegalStateException("Gemini থেকে Kotlin কোড পাওয়া যায়নি।"))
            }

            Result.success(
                GeneratedAppResult(
                    kotlinCode = kotlinCode + "\n",
                    previewHtml = previewHtml
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun stripMarkdownFences(raw: String): String {
        var text = raw.trim()
        if (text.startsWith("```")) {
            text = text.substringAfter('\n', text)
        }
        if (text.endsWith("```")) {
            text = text.substringBeforeLast("```")
        }
        return text.trim()
    }
}
