package com.example.api

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object GeminiRetroApi {
    private const val TAG = "GeminiRetroApi"
    
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    suspend fun getChallengerCommentary(nickname: String, score: Int, region: String): String = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY") {
            Log.w(TAG, "Gemini API key is not configured or in placeholder state. Using offline engine.")
            return@withContext getOfflineChallengerCommentary(nickname, score, region)
        }

        // Clean values to avoid json escape issues
        val safeNick = nickname.replace("\"", "\\\"")
        val safeRegion = region.replace("\"", "\\\"")

        val prompt = "You are a witty, 8-bit retro geography arcade cabinet challenger named GEOTRON 9000. Under 150 characters, address player $safeNick who scored $score in the $safeRegion pack. Praise or jokingly roast them in retro game lingo (e.g. HIGH SCORE, INSERT COIN, COMBOS, LEVEL UP, NOOB). Do not use markdown."

        // Construct simple raw JSON to avoid complex library dependencies
        val jsonMedia = "application/json; charset=utf-8".toMediaType()
        val jsonRequest = """
            {
              "contents": [{
                "parts": [{"text": "$prompt"}]
              }],
              "generationConfig": {
                "temperature": 0.8
              }
            }
        """.trimIndent()

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey"

        try {
            val request = Request.Builder()
                .url(url)
                .post(jsonRequest.toRequestBody(jsonMedia))
                .header("Content-Type", "application/json")
                .build()

            val response = client.newCall(request).execute()
            val rawJson = response.body?.string() ?: ""
            
            if (response.isSuccessful && rawJson.isNotEmpty()) {
                val extracted = extractTextFromGeminiResponse(rawJson)
                if (extracted.isNotBlank()) {
                    return@withContext extracted.trim()
                }
            }
            Log.e(TAG, "Gemini API response unsuccesful or empty. Status: ${response.code}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed calling Gemini API", e)
        }

        return@withContext getOfflineChallengerCommentary(nickname, score, region)
    }

    private fun extractTextFromGeminiResponse(rawJson: String): String {
        try {
            // Locate content candidate parts text
            val pattern = "\"text\"\\s*:\\s*\"([^\"]*)\"".toRegex()
            val match = pattern.find(rawJson)
            if (match != null) {
                var text = match.groupValues[1]
                // Convert simple JSON escaped characters back
                text = text.replace("\\n", " ")
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\")
                return text
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to extract text from JSON", e)
        }
        return ""
    }

    private fun getOfflineChallengerCommentary(nickname: String, score: Int, region: String): String {
        val commentaryList = when {
            score >= 2000 -> listOf(
                "GEOTRON 9000: UNBELIEVABLE! $nickname achieved GOD MODE in $region with $score pts! Direct entry to the Hall of Fame!",
                "GEOTRON 9000: Level $region cleared! $score is a massive score! You are a geography wizard!",
                "GEOTRON 9000: EXCELLENT COMBO! $score pts in $region! Will anyone ever match this legendary streak?"
            )
            score >= 1000 -> listOf(
                "GEOTRON 9000: LEVEL UP! $nickname scoring $score pts in $region! A true high-score challenger is born!",
                "GEOTRON 9000: Neat multiplier combo, $nickname! $score points is respectable, but can you double it?",
                "GEOTRON 9000: Beautiful response time in $region. Current high score is within reach!"
            )
            else -> listOf(
                "GEOTRON 9000: INSERT COIN! $nickname only scored $score in $region. Practicing in offline mode is recommended!",
                "GEOTRON 9000: GAME OVER! $score is a start, but Tokyo is still far away. Retry the $region pack!",
                "GEOTRON 9000: Warning: low voltage combo! $score points in $region. Study the map and fight back!"
            )
        }
        return commentaryList.random()
    }
}
