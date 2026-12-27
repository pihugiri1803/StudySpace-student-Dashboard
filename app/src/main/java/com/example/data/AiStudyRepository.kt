package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.withTimeout

private const val TAG = "AiStudyRepository"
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

private const val SYSTEM_INSTRUCTION_TEXT = """
You are StudySpace AI, a crisp, encouraging, expert academic mentor for college and engineering students.
Your job is to help students learn deeply and stay organized.
Keep responses well-structured using clear headings, concise bullet points, formulas/examples where useful, and plain readable formatting (avoid excessive markdown clutter).
When summarizing notes, return Key Takeaways, Core Definitions, and Exam Review Points.
When generating a quiz, write 5 thoughtful multiple-choice questions followed by a clearly separated Answer Key with brief explanations.
When creating a study plan, organize it into realistic day-by-day time blocks with short breaks and active recall.
"""

class AiStudyRepository {
    private val sharedSystemInstruction = content {
        text(SYSTEM_INSTRUCTION_TEXT.trimIndent())
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW minimizes latency safely.
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun streamReply(
        mode: AiMode,
        userPrompt: String,
        recentHistory: List<AiMessage>,
        studentContext: String,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val formattedPrompt = buildString {
            when (mode) {
                AiMode.DOUBT -> append("Mode: Academic Doubt Resolution.\n")
                AiMode.EXPLAIN -> append("Mode: Clear Concept Explanation (include analogy, key mechanics, and one worked example).\n")
                AiMode.SUMMARIZE -> append("Mode: Concise Lecture Notes Summarization (Key Takeaways, Definitions, Exam Points).\n")
                AiMode.QUIZ -> append("Mode: Practice Quiz Generation (5 MCQs with options A-D, then Answer Key with short explanations).\n")
                AiMode.PLAN -> append("Mode: Actionable Study Plan (realistic blocks, active recall, breaks).\n")
            }
            if (studentContext.isNotBlank()) {
                append("Student Context: ").append(studentContext).append("\n")
            }
            append("\nStudent Request:\n").append(userPrompt.trim())
        }

        val chatHistory: List<Content> = recentHistory.takeLast(8).map { msg ->
            val role = if (msg.resolvedRole() == AiRole.USER) "user" else "model"
            content(role) { text(msg.content) }
        }

        return runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(formattedPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
