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

class GeminiService {

    suspend fun generateKotlinApp(
        apiKey: String,
        model: String,
        appName: String,
        packageName: String,
        inputMode: InputMode,
        userInput: String,
        primaryColorHex: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Gemini API Key সেট করা নেই। Settings ট্যাবে গিয়ে Key দিন।"))
        }

        val modeInstruction = when (inputMode) {
            InputMode.PROMPT -> """
                The user has provided a natural language description (in Bangla or English) of the Android app they want.
                Design a rich, polished, interactive, and complete Android native UI + logic in Jetpack Compose.
            """.trimIndent()

            InputMode.HTML -> """
                The user has provided HTML/CSS/JS code.
                DO NOT use WebView! Transpile and convert the HTML/CSS layout, colors, cards, forms, buttons, lists, and interactive JS logic into 100% pure native Jetpack Compose (Material 3) components and Kotlin state.
            """.trimIndent()
        }

        val prompt = """
            You are an expert Android Kotlin & Jetpack Compose engineer.
            Generate a SINGLE complete, compilable `MainActivity.kt` file for a native Android app.

            $modeInstruction

            Constraints (MUST FOLLOW STRICTLY):
            1. Package name MUST be exactly: `package $packageName`
            2. App name: "$appName", Primary accent color hex: $primaryColorHex
            3. Output ONLY valid Kotlin source code for `MainActivity.kt`. Do NOT include markdown fences (```), explanations, or extra text.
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
            7. Support Bangla and English text seamlessly if the user prompt uses Bangla.

            User Input:
            $userInput
        """.trimIndent()

        callGemini(apiKey, model, prompt)
    }

    suspend fun refineKotlinApp(
        apiKey: String,
        model: String,
        currentCode: String,
        instruction: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Gemini API Key সেট করা নেই।"))
        }

        val prompt = """
            You are an expert Android Kotlin & Jetpack Compose engineer.
            Update the following `MainActivity.kt` code according to the user's change request (which may be in Bangla or English).

            Constraints:
            1. Keep the exact same `package` declaration and `MainActivity` class name.
            2. Output ONLY the complete updated Kotlin source code for `MainActivity.kt`. No markdown fences, no explanations.
            3. Only use standard AndroidX Compose Material 3 + Icons Extended + Kotlin stdlib/coroutines.

            Change Request:
            $instruction

            Current MainActivity.kt:
            $currentCode
        """.trimIndent()

        callGemini(apiKey, model, prompt)
    }

    private fun callGemini(apiKey: String, model: String, prompt: String): Result<String> {
        return try {
            val cleanModel = model.trim().ifEmpty { "gemini-2.5-flash" }
            val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$cleanModel:generateContent?key=$apiKey"
            val url = URL(endpoint)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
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
                    put("maxOutputTokens", 8192)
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
            val candidates = json.optJSONArray("candidates")
            val rawText = candidates
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text", "")
                .orEmpty()

            if (rawText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini থেকে কোনো কোড পাওয়া যায়নি।"))
            }

            Result.success(stripMarkdownFences(rawText))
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
        return text.trim() + "\n"
    }
}
