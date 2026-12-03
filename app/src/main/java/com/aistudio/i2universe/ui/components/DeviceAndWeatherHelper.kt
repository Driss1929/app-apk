package com.aistudio.i2universe.ui.components

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.aistudio.i2universe.domain.LanguageCode
import com.aistudio.i2universe.domain.PartnerUsername
import com.aistudio.i2universe.domain.PartnerWeatherSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant

object DeviceAndWeatherHelper {

    fun readBatteryPercent(context: Context): Int? {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
        val cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        return if (cap in 0..100) cap else null
    }

    suspend fun fetchRealOpenMeteoWeather(
        lat: Double,
        lng: Double,
        owner: PartnerUsername
    ): PartnerWeatherSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lng&current=temperature_2m,weather_code,wind_speed_10m&timezone=auto"
            )
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 7000
                readTimeout = 7000
            }
            val code = conn.responseCode
            if (code !in 200..299) return@runCatching null
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val cur = JSONObject(body).optJSONObject("current") ?: return@runCatching null
            val temp = cur.optDouble("temperature_2m", Double.NaN)
            val wmo = cur.optInt("weather_code", 0)
            val wind = cur.optDouble("wind_speed_10m", 0.0)
            if (temp.isNaN()) return@runCatching null
            val (label, emoji) = describeWmoCode(wmo)
            PartnerWeatherSnapshot(
                username = owner,
                temperatureC = temp,
                conditionLabel = label,
                emoji = emoji,
                windKmh = wind,
                fetchedAt = Instant.now().toString()
            )
        }.getOrNull()
    }

    private fun describeWmoCode(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear sky" to "☀️"
        1, 2 -> "Partly cloudy" to "⛅"
        3 -> "Overcast" to "☁️"
        45, 48 -> "Foggy" to "🌫️"
        51, 53, 55, 61, 63, 65 -> "Rain" to "🌧️"
        71, 73, 75 -> "Snow" to "❄️"
        80, 81, 82 -> "Showers" to "🌦️"
        95, 96, 99 -> "Thunderstorm" to "⛈️"
        else -> "Mild" to "🌤️"
    }

    fun startVoiceDictation(
        context: Context,
        languageCode: LanguageCode,
        onText: (String) -> Unit,
        onError: (String) -> Unit
    ): SpeechRecognizer? {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("On-device speech recognition is unavailable on this device.")
            return null
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val localeTag = when (languageCode) {
            LanguageCode.FR -> "fr-FR"
            LanguageCode.AR, LanguageCode.DARIJA -> "ar-MA"
            LanguageCode.EN -> "en-US"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onError(error: Int) {
                onError("Voice dictation stopped (code $error).")
                runCatching { recognizer.destroy() }
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull().orEmpty()
                if (best.isNotBlank()) onText(best)
                runCatching { recognizer.destroy() }
            }
            override fun onPartialResults(partialResults: Bundle?) = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        recognizer.startListening(intent)
        return recognizer
    }
}
