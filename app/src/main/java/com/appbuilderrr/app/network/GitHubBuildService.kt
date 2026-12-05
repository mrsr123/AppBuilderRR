package com.appbuilderrr.app.network

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class GitHubBuildStatus(
    val runId: Long,
    val status: String,
    val conclusion: String?,
    val htmlUrl: String,
    val artifactDownloadUrl: String? = null,
    val artifactName: String? = null
)

class GitHubBuildService {

    /**
     * Pushes all files in [files] as a single atomic commit to [repo] ("owner/name") on [branch].
     */
    suspend fun pushProjectToGitHub(
        token: String,
        repo: String,
        branch: String,
        commitMessage: String,
        files: Map<String, String>
    ): Result<String> = withContext(Dispatchers.IO) {
        if (token.isBlank() || repo.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("GitHub Token এবং Repo (username/repo) Settings-এ সেট করুন।")
            )
        }

        try {
            val cleanRepo = repo.trim().removePrefix("https://github.com/").removeSuffix(".git").trim('/')
            val cleanBranch = branch.trim().ifEmpty { "main" }

            // 1. Get latest commit SHA on branch
            val refResp = githubRequest(
                method = "GET",
                path = "/repos/$cleanRepo/git/ref/heads/$cleanBranch",
                token = token
            )

            // If repo is empty or branch doesn't exist, bootstrap with README.md via Contents API
            val headCommitSha: String = if (refResp.first == 404 || refResp.first == 409) {
                val initBody = JSONObject().apply {
                    put("message", "Initialize repository for App Builder RR")
                    put("content", Base64.encodeToString("# App Builder RR\n".toByteArray(), Base64.NO_WRAP))
                    put("branch", cleanBranch)
                }
                val initResp = githubRequest(
                    method = "PUT",
                    path = "/repos/$cleanRepo/contents/README.md",
                    token = token,
                    body = initBody.toString()
                )
                if (initResp.first !in 200..299) {
                    return@withContext Result.failure(
                        IllegalStateException("Repo ইনিশিয়ালাইজ করা যায়নি: ${initResp.second}")
                    )
                }
                JSONObject(initResp.second).getJSONObject("commit").getString("sha")
            } else if (refResp.first in 200..299) {
                JSONObject(refResp.second).getJSONObject("object").getString("sha")
            } else {
                return@withContext Result.failure(
                    IllegalStateException("GitHub branch পড়া যায়নি (${refResp.first}): ${refResp.second}")
                )
            }

            // 2. Get base tree SHA
            val commitResp = githubRequest(
                method = "GET",
                path = "/repos/$cleanRepo/git/commits/$headCommitSha",
                token = token
            )
            if (commitResp.first !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Commit পড়া যায়নি: ${commitResp.second}"))
            }
            val baseTreeSha = JSONObject(commitResp.second).getJSONObject("tree").getString("sha")

            // 3. Create tree with all project files
            val treeArray = JSONArray()
            for ((path, content) in files) {
                treeArray.put(JSONObject().apply {
                    put("path", path)
                    put("mode", "100644")
                    put("type", "blob")
                    put("content", content)
                })
            }

            val treeBody = JSONObject().apply {
                put("base_tree", baseTreeSha)
                put("tree", treeArray)
            }
            val treeResp = githubRequest(
                method = "POST",
                path = "/repos/$cleanRepo/git/trees",
                token = token,
                body = treeBody.toString()
            )
            if (treeResp.first !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Git tree তৈরি ব্যর্থ: ${treeResp.second}"))
            }
            val newTreeSha = JSONObject(treeResp.second).getString("sha")

            // 4. Create commit
            val newCommitBody = JSONObject().apply {
                put("message", commitMessage)
                put("tree", newTreeSha)
                put("parents", JSONArray().put(headCommitSha))
            }
            val newCommitResp = githubRequest(
                method = "POST",
                path = "/repos/$cleanRepo/git/commits",
                token = token,
                body = newCommitBody.toString()
            )
            if (newCommitResp.first !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Commit তৈরি ব্যর্থ: ${newCommitResp.second}"))
            }
            val newCommitSha = JSONObject(newCommitResp.second).getString("sha")

            // 5. Update branch ref
            val updateRefBody = JSONObject().apply {
                put("sha", newCommitSha)
                put("force", true)
            }
            val updateResp = githubRequest(
                method = "PATCH",
                path = "/repos/$cleanRepo/git/refs/heads/$cleanBranch",
                token = token,
                body = updateRefBody.toString()
            )
            if (updateResp.first !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Branch আপডেট ব্যর্থ: ${updateResp.second}"))
            }

            Result.success(newCommitSha)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchLatestBuildStatus(
        token: String,
        repo: String,
        branch: String
    ): Result<GitHubBuildStatus> = withContext(Dispatchers.IO) {
        try {
            val cleanRepo = repo.trim().removePrefix("https://github.com/").removeSuffix(".git").trim('/')
            val cleanBranch = branch.trim().ifEmpty { "main" }

            val runsResp = githubRequest(
                method = "GET",
                path = "/repos/$cleanRepo/actions/runs?branch=$cleanBranch&per_page=1",
                token = token
            )
            if (runsResp.first !in 200..299) {
                return@withContext Result.failure(IllegalStateException("Actions রান পাওয়া যায়নি: ${runsResp.second}"))
            }

            val runs = JSONObject(runsResp.second).optJSONArray("workflow_runs")
            if (runs == null || runs.length() == 0) {
                return@withContext Result.failure(IllegalStateException("এখনো কোনো বিল্ড রান শুরু হয়নি। কয়েক সেকেন্ড পর রিফ্রেশ করুন।"))
            }

            val run = runs.getJSONObject(0)
            val runId = run.getLong("id")
            val status = run.getString("status")
            val conclusion = if (run.isNull("conclusion")) null else run.optString("conclusion")
            val htmlUrl = run.getString("html_url")

            var artifactName: String? = null
            var artifactUrl: String? = null

            if (status == "completed" && conclusion == "success") {
                val artResp = githubRequest(
                    method = "GET",
                    path = "/repos/$cleanRepo/actions/runs/$runId/artifacts",
                    token = token
                )
                if (artResp.first in 200..299) {
                    val artifacts = JSONObject(artResp.second).optJSONArray("artifacts")
                    if (artifacts != null && artifacts.length() > 0) {
                        val first = artifacts.getJSONObject(0)
                        artifactName = first.optString("name")
                        // Browser-friendly artifact link on the workflow run page
                        artifactUrl = "$htmlUrl#artifacts"
                    }
                }
            }

            Result.success(
                GitHubBuildStatus(
                    runId = runId,
                    status = status,
                    conclusion = conclusion,
                    htmlUrl = htmlUrl,
                    artifactDownloadUrl = artifactUrl,
                    artifactName = artifactName
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun githubRequest(
        method: String,
        path: String,
        token: String,
        body: String? = null
    ): Pair<Int, String> {
        val url = URL("https://api.github.com$path")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = method
            setRequestProperty("Authorization", "Bearer ${token.trim()}")
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            setRequestProperty("User-Agent", "AppBuilderRR-Android")
            connectTimeout = 20_000
            readTimeout = 30_000
            if (body != null) {
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                doOutput = true
            }
        }

        if (body != null) {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body) }
        }

        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = if (stream != null) {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
        } else {
            ""
        }
        return code to text
    }
}
