package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "GeminiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class GeminiAiRepository {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        maxTokens: Int,
        systemPrompt: String
    ): GenerativeModel {
        // Ensure ThinkingLevel matches model constraints: gemini-4-hydrogen & 3.8-flash reject MINIMAL
        val safeLevel = when (modelName) {
            GeminiModelOption.FLASH_LITE.modelId -> level
            else -> if (level == ThinkingLevel.MINIMAL) ThinkingLevel.LOW else level
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = maxTokens.coerceIn(256, 8192)
                thinkingConfig = thinkingConfig {
                    thinkingLevel = safeLevel
                }
            },
            systemInstruction = if (systemPrompt.isNotBlank()) {
                content { text(systemPrompt) }
            } else {
                null
            }
        )
    }

    private val defaultPrimaryModel by lazy {
        createModel(
            modelName = GeminiModelOption.HYDROGEN.modelId,
            level = ThinkingLevel.LOW,
            maxTokens = 4096,
            systemPrompt = "You are SANAM AI, an intelligent Android assistant managed by ARSHAD ADMIN PANEL."
        )
    }

    private val defaultFallbackModel by lazy {
        createModel(
            modelName = GeminiModelOption.FLASH_LITE.modelId,
            level = ThinkingLevel.MINIMAL,
            maxTokens = 4096,
            systemPrompt = "You are SANAM AI, an intelligent Android assistant managed by ARSHAD ADMIN PANEL."
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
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
        primary: GenerativeModel = defaultPrimaryModel,
        fallback: GenerativeModel = defaultFallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamSanamReply(
        userMessage: String,
        config: SanamFeatureConfig
    ): Flow<String> = flow {
        val thinkingLevel = when (config.geminiThinkingLevel) {
            ThinkingOption.MEDIUM.name -> ThinkingLevel.MEDIUM
            ThinkingOption.MINIMAL.name -> ThinkingLevel.MINIMAL
            else -> ThinkingLevel.LOW
        }
        val personaContext = buildString {
            append(config.geminiSystemPrompt.ifBlank { "You are SANAM AI." })
            append(" Active interface mode: ${InterfaceMode.fromRaw(config.preferredInterfaceMode).label}.")
            if (config.voiceAssistantEnabled) append(" Voice assistant integration is active.")
            if (config.whatsappIntegrationEnabled) append(" WhatsApp support bridge is enabled.")
        }
        val primary = createModel(
            modelName = config.geminiModel,
            level = thinkingLevel,
            maxTokens = config.geminiMaxTokens.toInt(),
            systemPrompt = personaContext
        )
        val fallback = createModel(
            modelName = GeminiModelOption.FLASH_LITE.modelId,
            level = ThinkingLevel.MINIMAL,
            maxTokens = config.geminiMaxTokens.toInt(),
            systemPrompt = personaContext
        )

        val accumulated = StringBuilder()
        runWithFallback(primary = primary, fallback = fallback) { model ->
            accumulated.clear()
            model.generateContentStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response.")
        }
    }

    suspend fun draftReleaseNotes(
        versionName: String,
        updateTitle: String,
        isMandatory: Boolean
    ): Result<String> {
        return try {
            val prompt = """
                Write concise, clear Android app release notes (bullet points, max 4 lines) for SANAM AI v$versionName.
                Update title: "$updateTitle".
                Rollout priority: ${if (isMandatory) "Mandatory security & core update" else "Optional feature update"}.
                Keep it professional, user-friendly, and formatted with bullet symbols (•).
            """.trimIndent()
            val text = runWithFallback { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { sb.append(it) }
                }
                sb.toString().trim()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Model returned empty release notes."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Release notes generation timed out", e)
            Result.failure(IllegalStateException("Gemini request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Failed to draft release notes", e)
            Result.failure(e)
        }
    }

    suspend fun testGeminiConnection(config: SanamFeatureConfig): Result<String> {
        return try {
            val thinkingLevel = when (config.geminiThinkingLevel) {
                ThinkingOption.MEDIUM.name -> ThinkingLevel.MEDIUM
                ThinkingOption.MINIMAL.name -> ThinkingLevel.MINIMAL
                else -> ThinkingLevel.LOW
            }
            val primary = createModel(
                modelName = config.geminiModel,
                level = thinkingLevel,
                maxTokens = 512,
                systemPrompt = "Respond in one crisp confirmation sentence."
            )
            val fallback = createModel(
                modelName = GeminiModelOption.FLASH_LITE.modelId,
                level = ThinkingLevel.MINIMAL,
                maxTokens = 512,
                systemPrompt = "Respond in one crisp confirmation sentence."
            )
            val reply = runWithFallback(primary = primary, fallback = fallback) { model ->
                model.generateContent("Confirm SANAM AI runtime health for model ${config.geminiModel}.").text.orEmpty()
            }
            if (reply.isBlank()) {
                Result.failure(IllegalStateException("Empty diagnostic response from Gemini."))
            } else {
                Result.success(reply.trim())
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(AI_TAG, "Gemini diagnostic timed out", e)
            Result.failure(IllegalStateException("Diagnostic timed out. Check network or App Check attestation."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AI_TAG, "Gemini diagnostic failed", e)
            Result.failure(e)
        }
    }
}
