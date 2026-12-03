package com.aistudio.i2universe.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val featureTag: String, val text: String) : AiUiState
    data class Success(val featureTag: String, val text: String) : AiUiState
    data class Error(val featureTag: String, val message: String) : AiUiState
}

data class AiStructuredDateIdea(
    val title: String,
    val vibe: String,
    val budgetNote: String,
    val steps: List<String>
)

class CoupleAiRepository {
    private companion object {
        const val TAG = "CoupleAiRepository"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }

    private val systemPrompt: Content = content {
        text(
            """
            You are the warm, respectful, non-explicit relationship companion for Idriss and Imane's private app (I² Universe).
            Strictly keep all content PG / non-explicit, culturally thoughtful (fluent in English, French, Modern Standard Arabic, and Moroccan Darija), concise, and practical.
            Never fabricate medical diagnoses or invent real-world coordinates.
            """.trimIndent()
        )
    }

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        buildModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val structuredIdeaSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Romantic or cozy date idea title"),
            "vibe" to Schema.string(description = "Atmosphere tag e.g. Cozy Tea, Sunset Walk, Stargazing"),
            "budgetNote" to Schema.string(description = "Friendly MAD cost note"),
            "steps" to Schema.array(items = Schema.string(), description = "3 to 5 clear activity steps")
        )
    )

    private fun buildIdeaModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = structuredIdeaSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryIdeaModel by lazy { buildIdeaModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackIdeaModel by lazy { buildIdeaModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    fun resetState() {
        _aiState.value = AiUiState.Idle
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateStreamingResponse(featureTag: String, prompt: String): Result<String> {
        _aiState.value = AiUiState.Loading
        return try {
            val fullText = runWithFallback { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        _aiState.value = AiUiState.Streaming(featureTag, acc.toString())
                    }
                }
                acc.toString()
            }
            if (fullText.isNotBlank()) {
                _aiState.value = AiUiState.Success(featureTag, fullText)
                Result.success(fullText)
            } else {
                val msg = "Model returned an empty response."
                _aiState.value = AiUiState.Error(featureTag, msg)
                Result.failure(IllegalStateException(msg))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI streaming timed out for $featureTag", e)
            val msg = "AI request timed out. Please try again."
            _aiState.value = AiUiState.Error(featureTag, msg)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI streaming failed for $featureTag", e)
            val msg = e.localizedMessage ?: "AI request failed."
            _aiState.value = AiUiState.Error(featureTag, msg)
            Result.failure(e)
        }
    }

    suspend fun generateStructuredDateIdea(contextHint: String): Result<AiStructuredDateIdea> {
        _aiState.value = AiUiState.Loading
        return try {
            val rawJson = runWithFallback(primaryIdeaModel, fallbackIdeaModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(
                    "Create one thoughtful date idea tailored for Idriss & Imane. Context: $contextHint"
                ).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                val msg = "Model returned empty JSON."
                _aiState.value = AiUiState.Error("date_idea", msg)
                return Result.failure(IllegalStateException(msg))
            }
            val json = JSONObject(rawJson)
            val stepsArr = json.getJSONArray("steps")
            val parsed = AiStructuredDateIdea(
                title = json.getString("title"),
                vibe = json.getString("vibe"),
                budgetNote = json.getString("budgetNote"),
                steps = (0 until stepsArr.length()).map { stepsArr.getString(it) }
            )
            val summary = "${parsed.title} (${parsed.vibe} · ${parsed.budgetNote})\n" +
                parsed.steps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
            _aiState.value = AiUiState.Success("date_idea", summary)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Structured date idea timed out", e)
            _aiState.value = AiUiState.Error("date_idea", "AI request timed out. Please try again.")
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Structured date idea failed", e)
            _aiState.value = AiUiState.Error("date_idea", e.localizedMessage ?: "Failed to generate idea.")
            Result.failure(e)
        }
    }
}
