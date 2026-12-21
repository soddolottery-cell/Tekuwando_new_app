package com.example

import android.content.Context
import com.example.core.auth.AndroidKeystoreTokenStorage
import com.example.core.auth.DataStoreExamDraftStorage
import com.example.core.auth.ExamDraftStorage
import com.example.core.auth.SessionManager
import com.example.core.network.NetworkModule
import com.example.data.AcademyRepository
import com.example.data.BirukAcademyRepository

class AppContainer(
    context: Context,
    customSessionManager: SessionManager? = null,
    customRepository: AcademyRepository? = null,
    customExamDraftStorage: ExamDraftStorage? = null
) {
    val sessionManager: SessionManager = customSessionManager
        ?: SessionManager(AndroidKeystoreTokenStorage(context.applicationContext))
    val repository: AcademyRepository = customRepository
        ?: BirukAcademyRepository(NetworkModule.createApiService(sessionManager), sessionManager)
    val examDraftStorage: ExamDraftStorage = customExamDraftStorage
        ?: DataStoreExamDraftStorage(context.applicationContext)
}
