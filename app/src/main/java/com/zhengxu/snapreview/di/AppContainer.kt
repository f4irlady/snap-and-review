package com.zhengxu.snapreview.di

import android.content.Context
import com.zhengxu.snapreview.agent.AgentOrchestrator
import com.zhengxu.snapreview.agent.AgentTracer
import com.zhengxu.snapreview.agent.AgentTools
import com.zhengxu.snapreview.agent.ToolRegistry
import com.zhengxu.snapreview.data.db.AgentStepEntity
import com.zhengxu.snapreview.data.db.AppDatabase
import com.zhengxu.snapreview.data.prefs.SecretStore
import com.zhengxu.snapreview.data.prefs.SecretStoreImpl
import com.zhengxu.snapreview.data.prefs.SettingsRepository
import com.zhengxu.snapreview.data.repo.AgentTraceRepository
import com.zhengxu.snapreview.data.repo.EntryRepository
import com.zhengxu.snapreview.data.storage.ImageStore
import com.zhengxu.snapreview.domain.PdfSheetExporter
import com.zhengxu.snapreview.domain.ReminderScheduler
import com.zhengxu.snapreview.domain.SheetExporter
import com.zhengxu.snapreview.domain.TextExtractor
import com.zhengxu.snapreview.domain.MlKitTextExtractor
import com.zhengxu.snapreview.domain.WorkManagerReminderScheduler
import com.zhengxu.snapreview.notify.NotificationHelper

/**
 * Manual DI: a Singleton object graph, exactly the pattern shown in EE5415 L05/L06.
 * Hilt is deliberately avoided (not covered by the course).
 */
class AppContainer(private val appContext: Context) {

    val database: AppDatabase = AppDatabase.get(appContext)

    val entryRepository: EntryRepository =
        EntryRepository(database.entryDao(), database.reviewEventDao())

    val agentTraceRepository: AgentTraceRepository =
        AgentTraceRepository(database.agentStepDao())

    val imageStore: ImageStore = ImageStore(appContext)

    val textExtractor: TextExtractor = MlKitTextExtractor(appContext)

    val sheetExporter: SheetExporter = PdfSheetExporter(appContext, imageStore)

    val settings: SettingsRepository = SettingsRepository(appContext)

    /** Disk-backed (EncryptedSharedPreferences); created lazily to keep app start cheap. */
    val secretStore: SecretStore by lazy { SecretStoreImpl(appContext) }

    val reminderScheduler: ReminderScheduler = WorkManagerReminderScheduler(appContext)

    val notificationHelper: NotificationHelper = NotificationHelper(appContext)

    val toolRegistry: ToolRegistry = AgentTools.build(
        repository = entryRepository,
        imageStore = imageStore,
        textExtractor = textExtractor,
        sheetExporter = sheetExporter
    )

    private val tracer: AgentTracer = object : AgentTracer {
        override suspend fun record(
            runId: String,
            stepIndex: Int,
            role: String,
            name: String?,
            payload: String,
            resultSummary: String?,
            durationMs: Long
        ) {
            agentTraceRepository.append(
                AgentStepEntity(
                    runId = runId,
                    stepIndex = stepIndex,
                    role = role,
                    name = name,
                    payload = payload.take(4000),
                    resultSummary = resultSummary?.take(2000),
                    durationMs = durationMs,
                    createdAt = System.currentTimeMillis()
                )
            )
        }
    }

    val orchestrator: AgentOrchestrator = AgentOrchestrator(toolRegistry, tracer)
}
