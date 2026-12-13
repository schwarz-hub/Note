package com.example.planner.ai

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiCoachVM"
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

private val VALID_COLOR_KEYS = setOf(
    "DEFAULT", "AMBER", "CRIMSON", "EMERALD", "COBALT", "VIOLET", "BRONZE"
)

@Immutable
data class SuggestedAiTask(
    val title: String,
    val colorKey: String,
    val added: Boolean = false,
)

sealed interface AiCoachUiState {
    data object Idle : AiCoachUiState
    data object Loading : AiCoachUiState
    data class Streaming(val text: String) : AiCoachUiState
    data class Success(
        val text: String,
        val suggestedTasks: List<SuggestedAiTask> = emptyList(),
    ) : AiCoachUiState
    data class Error(val message: String) : AiCoachUiState
}

/**
 * ViewModel pre Gemini AI asistenta cez Firebase AI Logic (Firebase.ai).
 * Používa gemini-4-hydrogen (ThinkingLevel.LOW) s automatickým záložným prechodom
 * na gemini-3.5-flash-lite (ThinkingLevel.MINIMAL).
 */
class GeminiCoachViewModel : ViewModel() {

    private val sharedSystemInstruction by lazy {
        content {
            text(
                "Si stručný, praktický a disciplinovaný osobný kouč v slovenskom zápisníku Dark Planner. " +
                    "Odpovedaj vždy po slovensky, vecne, prehľadne a bez zbytočnej omáčky."
            )
        }
    }

    private val taskPlanSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "planSummary" to Schema.string(description = "Krátke slovenské zhrnutie akčného plánu"),
                "tasks" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(description = "Stručná konkrétna úloha po slovensky"),
                            "colorKey" to Schema.enumeration(
                                values = listOf("AMBER", "EMERALD", "COBALT", "VIOLET", "CRIMSON", "BRONZE", "DEFAULT"),
                                description = "Farebné označenie priority úlohy",
                            ),
                        ),
                    ),
                    description = "Zoznam 3 až 5 konkrétnych úloh",
                ),
            ),
        )
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction,
        )

    private fun createJsonTaskModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = taskPlanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction,
        )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryTaskModel by lazy {
        createJsonTaskModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTaskModel by lazy {
        createJsonTaskModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val _uiState = MutableStateFlow<AiCoachUiState>(AiCoachUiState.Idle)
    val uiState: StateFlow<AiCoachUiState> = _uiState.asStateFlow()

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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    /**
     * Streamuje odpoveď Gemini asistenta pre poznámky, denný plán alebo voľnú otázku.
     */
    fun askCoachStream(prompt: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        viewModelScope.launch {
            try {
                val fullText = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                    _uiState.value = AiCoachUiState.Loading
                    val buffer = StringBuilder()
                    model.generateContentStream(cleanPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            buffer.append(delta)
                            _uiState.value = AiCoachUiState.Streaming(buffer.toString())
                        }
                    }
                    buffer.toString()
                }
                if (fullText.isNotBlank()) {
                    _uiState.value = AiCoachUiState.Success(text = fullText)
                } else {
                    _uiState.value = AiCoachUiState.Error("Gemini vrátil prázdnu odpoveď.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Streaming timed out after fallback attempt", e)
                _uiState.value = AiCoachUiState.Error("Požiadavka vypršala. Skúste to znova.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Streaming generation failed", e)
                _uiState.value = AiCoachUiState.Error(
                    e.localizedMessage ?: "Nepodarilo sa získať odpoveď od Gemini."
                )
            }
        }
    }

    /**
     * Vygeneruje štruktúrovaný JSON zoznam úloh (3 až 5 položiek) cez responseSchema a streamovanie.
     */
    fun generateActionTasksFromGoal(goalPrompt: String) {
        val cleanGoal = goalPrompt.trim()
        if (cleanGoal.isEmpty()) return

        viewModelScope.launch {
            _uiState.value = AiCoachUiState.Loading
            try {
                val jsonString = runWithFallback(primaryTaskModel, fallbackTaskModel) { model ->
                    val buffer = StringBuilder()
                    val fullPrompt = "Navrhni 3 až 5 konkrétnych, krátkych úloh pre tento cieľ alebo kontext:\n$cleanGoal"
                    model.generateContentStream(fullPrompt).collect { chunk ->
                        buffer.append(chunk.text.orEmpty())
                    }
                    buffer.toString()
                }
                if (jsonString.isBlank()) {
                    _uiState.value = AiCoachUiState.Error("Gemini vrátil prázdny zoznam úloh.")
                    return@launch
                }

                val json = JSONObject(jsonString)
                val summary = json.optString("planSummary", "Navrhnutý akčný plán:")
                val tasksJson = json.optJSONArray("tasks")
                val parsedTasks = if (tasksJson != null) {
                    (0 until tasksJson.length()).mapNotNull { index ->
                        val item = tasksJson.optJSONObject(index) ?: return@mapNotNull null
                        val title = item.optString("title", "").trim()
                        if (title.isEmpty()) return@mapNotNull null
                        val rawColor = item.optString("colorKey", "AMBER").uppercase()
                        val safeColor = if (rawColor in VALID_COLOR_KEYS) rawColor else "AMBER"
                        SuggestedAiTask(title = title, colorKey = safeColor)
                    }
                } else {
                    emptyList()
                }

                _uiState.value = AiCoachUiState.Success(
                    text = summary,
                    suggestedTasks = parsedTasks,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Structured task generation timed out after fallback attempt", e)
                _uiState.value = AiCoachUiState.Error("Generovanie úloh vypršalo. Skúste to znova.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Structured task generation failed", e)
                _uiState.value = AiCoachUiState.Error(
                    e.localizedMessage ?: "Nepodarilo sa vygenerovať štruktúrovaný plán."
                )
            }
        }
    }

    fun markSuggestedTaskAdded(index: Int) {
        val current = _uiState.value
        if (current is AiCoachUiState.Success && index in current.suggestedTasks.indices) {
            val updated = current.suggestedTasks.mapIndexed { i, task ->
                if (i == index) task.copy(added = true) else task
            }
            _uiState.value = current.copy(suggestedTasks = updated)
        }
    }

    fun clearOutput() {
        _uiState.value = AiCoachUiState.Idle
    }
}
