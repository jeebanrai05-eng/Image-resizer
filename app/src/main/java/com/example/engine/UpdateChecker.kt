package com.example.engine

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

data class RemoteVersionInfo(
  val versionCode: Int,
  val versionName: String,
  val releaseNotes: String,
  val releaseUrl: String,
  val mandatory: Boolean,
)

sealed class UpdateCheckState {
  data object Idle : UpdateCheckState()

  data object Checking : UpdateCheckState()

  data class UpToDate(val currentVersionName: String, val currentVersionCode: Int) :
    UpdateCheckState()

  data class UpdateAvailable(
    val currentVersionName: String,
    val remote: RemoteVersionInfo,
  ) : UpdateCheckState()

  data class Error(val message: String) : UpdateCheckState()
}

object UpdateChecker {

  fun parseVersionJson(jsonText: String): Result<RemoteVersionInfo> {
    return try {
      val obj = JSONObject(jsonText)
      val code = obj.optInt("versionCode", -1)
      val name = obj.optString("versionName", "").trim()
      val notes = obj.optString("releaseNotes", "").trim()
      val url = obj.optString("releaseUrl", "").trim()
      val mandatory = obj.optBoolean("mandatory", false)

      if (code <= 0 || name.isEmpty()) {
        return Result.failure(
          IllegalArgumentException("Invalid version.json format: missing versionCode or versionName.")
        )
      }
      Result.success(
        RemoteVersionInfo(
          versionCode = code,
          versionName = name,
          releaseNotes = notes.ifEmpty { "New version available." },
          releaseUrl = url,
          mandatory = mandatory,
        )
      )
    } catch (t: Throwable) {
      Result.failure(IllegalArgumentException("Failed to parse version.json: ${t.localizedMessage}"))
    }
  }

  fun checkUpdate(
    versionJsonUrl: String,
    currentVersionCode: Int,
    currentVersionName: String,
  ): UpdateCheckState {
    val trimmed = versionJsonUrl.trim()
    if (trimmed.isEmpty() || trimmed.contains("OWNER/REPO")) {
      return UpdateCheckState.Error(
        "Set your GitHub raw version.json URL first (e.g. https://raw.githubusercontent.com/<user>/<repo>/main/version.json)."
      )
    }
    if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
      return UpdateCheckState.Error("Invalid URL. Must start with https://")
    }

    var connection: HttpURLConnection? = null
    return try {
      connection =
        (URL(trimmed).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 8000
          readTimeout = 8000
          setRequestProperty("Accept", "application/json")
        }
      val status = connection.responseCode
      if (status !in 200..299) {
        return UpdateCheckState.Error("Server returned HTTP $status while fetching version.json.")
      }
      val body = connection.inputStream.bufferedReader().use { it.readText() }
      val parsed = parseVersionJson(body).getOrElse { err ->
        return UpdateCheckState.Error(err.message ?: "Invalid version.json")
      }

      if (parsed.versionCode > currentVersionCode) {
        UpdateCheckState.UpdateAvailable(currentVersionName = currentVersionName, remote = parsed)
      } else {
        UpdateCheckState.UpToDate(
          currentVersionName = currentVersionName,
          currentVersionCode = currentVersionCode,
        )
      }
    } catch (t: Throwable) {
      UpdateCheckState.Error("Update check failed: ${t.localizedMessage ?: "Network unavailable"}")
    } finally {
      connection?.disconnect()
    }
  }
}
