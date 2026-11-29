package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "QuietCompanionService"

enum class CompanionAction(val label: String, val instruction: String) {
    IMPROVE_CLARITY(
        "Improve clarity",
        "Gently improve the clarity and flow of this private writing while preserving the writer's honest voice."
    ),
    SINCERE_APOLOGY(
        "Sincere apology",
        "Refine this private draft so any apology sounds sincere, accountable, and humble without defensiveness."
    ),
    SOFTEN_PRESSURE(
        "Remove pressure",
        "Identify any language that could feel manipulative, guilt-inducing, or emotionally demanding, and suggest calmer, respectful phrasing."
    ),
    PRIVATE_REFLECTION(
        "Turn into reflection",
        "Transform these emotional thoughts into a grounded, self-compassionate private reflection."
    ),
    JOURNAL_PROMPT(
        "Suggest prompt",
        "Offer 2 gentle, emotionally mature journaling prompts tailored to what the writer is sitting with right now."
    )
}

sealed interface QuietCompanionState {
    data object Idle : QuietCompanionState
    data object Loading : QuietCompanionState
    data class Streaming(val text: String) : QuietCompanionState
    data class Success(val text: String) : QuietCompanionState
    data class Error(val message: String) : QuietCompanionState
}

class QuietCompanionService {

    private val systemPrompt = content {
        text(
            """
            You are Quiet Companion inside The Quiet Gallery, a private midnight garden for self-reflection, gratitude, memories, and letting go.
            Personality:
            - Calm, respectful, thoughtful, emotionally mature, non-judgmental, and concise (2 to 5 sentences unless rewriting a letter).
            Strict boundaries:
            - NEVER pretend to be another person or friend.
            - NEVER simulate conversations or generate fake replies from someone else.
            - NEVER predict whether someone will return or reconcile.
            - NEVER encourage unwanted contact or urge the user to send an unsent letter.
            - NEVER score, diagnose, or judge the user's feelings.
            Focus on helping the user express themselves clearly, recognize emotional pressure, practice accountability and acceptance, and process private thoughts gently.
            """.trimIndent()
        )
    }

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.65f
                maxOutputTokens = 512
            },
            systemInstruction = systemPrompt
        )
    }

    fun streamAssistance(
        userText: String,
        action: CompanionAction? = null,
        contextHint: String = ""
    ): Flow<QuietCompanionState> = flow {
        emit(QuietCompanionState.Loading)
        val prompt = buildString {
            if (contextHint.isNotBlank()) {
                appendLine("Context: $contextHint")
            }
            if (action != null) {
                appendLine("Task: ${action.instruction}")
            }
            appendLine("Private note:")
            append(userText.trim())
        }

        val accumulated = StringBuilder()
        try {
            withTimeout(60_000L) {
                model.generateContentStream(prompt).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(QuietCompanionState.Streaming(accumulated.toString()))
                    }
                }
            }
            val finalText = accumulated.toString().trim()
            if (finalText.isNotEmpty()) {
                emit(QuietCompanionState.Success(finalText))
            } else {
                emit(
                    QuietCompanionState.Error(
                        "Quiet Companion could not form a response right now. Your private writing remains safely saved on your device."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Quiet Companion timed out", e)
            emit(
                QuietCompanionState.Error(
                    "The reflection request timed out. You can continue writing offline at your own pace."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quiet Companion failed", e)
            emit(
                QuietCompanionState.Error(
                    e.localizedMessage
                        ?: "Quiet Companion is unavailable offline or right now. Your journal remains fully private on this device."
                )
            )
        }
    }
}
