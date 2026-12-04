package com.gorilla.lessons

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** Тап по виджету = принудительное обновление. */
class RefreshAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        LessonWidget().updateAll(context)
    }
}

/** Запасное обновление раз в 15 минут (минимум у WorkManager), переживает перезагрузку. */
class RefreshWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        LessonWidget().updateAll(applicationContext)
        return Result.success()
    }
}

fun scheduleBackupRefresh(context: Context) {
    val req = PeriodicWorkRequestBuilder<RefreshWorker>(15, TimeUnit.MINUTES).build()
    WorkManager.getInstance(context)
        .enqueueUniquePeriodicWork("lessons_refresh", ExistingPeriodicWorkPolicy.KEEP, req)
}
