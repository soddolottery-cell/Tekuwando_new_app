package com.example.core.auth

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import org.json.JSONObject

private val Context.examDraftDataStore: DataStore<Preferences> by preferencesDataStore(name = "biruk_exam_drafts")

data class ExamDraftRecord(
    val attemptId: String,
    val examId: String,
    val answers: Map<String, String>,
    val updatedAtEpochMs: Long
)

interface ExamDraftStorage {
    suspend fun saveDraft(studentId: String, examId: String, attemptId: String, answers: Map<String, String>)
    suspend fun loadDraft(studentId: String, examId: String): ExamDraftRecord?
    suspend fun clearDraft(studentId: String, examId: String)
}

class DataStoreExamDraftStorage(
    private val context: Context
) : ExamDraftStorage {

    private fun prefKey(studentId: String, examId: String): Preferences.Key<String> {
        val cleanStudent = studentId.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        val cleanExam = examId.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
        return stringPreferencesKey("exam_draft_${cleanStudent}_$cleanExam")
    }

    override suspend fun saveDraft(
        studentId: String,
        examId: String,
        attemptId: String,
        answers: Map<String, String>
    ) {
        val answersJson = JSONObject().apply {
            answers.forEach { (qId, value) -> put(qId, value) }
        }
        val payload = JSONObject().apply {
            put("attemptId", attemptId)
            put("examId", examId)
            put("updatedAtEpochMs", System.currentTimeMillis())
            put("answers", answersJson)
        }.toString()

        context.examDraftDataStore.edit { prefs ->
            prefs[prefKey(studentId, examId)] = payload
        }
    }

    override suspend fun loadDraft(studentId: String, examId: String): ExamDraftRecord? {
        val prefs = context.examDraftDataStore.data.first()
        val raw = prefs[prefKey(studentId, examId)] ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val attemptId = obj.optString("attemptId", "")
            val updatedAt = obj.optLong("updatedAtEpochMs", 0L)
            val answersObj = obj.optJSONObject("answers") ?: JSONObject()
            val map = linkedMapOf<String, String>()
            val keys = answersObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = answersObj.optString(k, "")
            }
            ExamDraftRecord(
                attemptId = attemptId,
                examId = examId,
                answers = map,
                updatedAtEpochMs = updatedAt
            )
        }.getOrNull()
    }

    override suspend fun clearDraft(studentId: String, examId: String) {
        context.examDraftDataStore.edit { prefs ->
            prefs.remove(prefKey(studentId, examId))
        }
    }
}
