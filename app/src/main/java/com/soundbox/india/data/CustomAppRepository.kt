package com.soundbox.india.data

import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.CustomUpiApp
import com.soundbox.india.data.db.CustomAppDao
import com.soundbox.india.data.db.CustomAppEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

class CustomAppRepository(
    private val dao: CustomAppDao,
    scope: CoroutineScope
) {
    val apps: StateFlow<List<CustomUpiApp>> = dao.observeAll()
        .map { rows -> rows.map { CustomUpiApp(packageName = it.packageName, name = it.name) } }
        .catch { error ->
            if (error is CancellationException) throw error
            AppLog.warn("db", "Failed observing custom UPI apps; emitting safe empty list", error)
            emit(emptyList())
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun add(packageName: String, name: String) = withContext(Dispatchers.IO) {
        val cleanPackage = packageName.trim()
        if (cleanPackage.isEmpty()) return@withContext
        try {
            dao.insert(
                CustomAppEntity(
                    packageName = cleanPackage,
                    name = name.trim().ifBlank { cleanPackage }
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed adding custom UPI app", t)
        }
    }

    suspend fun remove(packageName: String) = withContext(Dispatchers.IO) {
        try {
            dao.delete(packageName)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed removing custom UPI app", t)
        }
    }

    suspend fun snapshot(): Map<String, String> = withContext(Dispatchers.IO) {
        try {
            dao.getAllBlocking().associate { it.packageName to it.name }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed loading custom UPI apps snapshot", t)
            emptyMap()
        }
    }

    suspend fun importAll(apps: List<CustomUpiApp>): Int = withContext(Dispatchers.IO) {
        if (apps.isEmpty()) return@withContext 0
        val existing = snapshot().keys
        var imported = 0
        for (app in apps) {
            val cleanPkg = app.packageName.trim()
            if (cleanPkg.isEmpty() || cleanPkg in existing) continue
            runCatching {
                dao.insert(
                    CustomAppEntity(
                        packageName = cleanPkg,
                        name = app.name.trim().ifBlank { cleanPkg }
                    )
                )
                imported++
            }.onFailure { AppLog.warn("db", "Skipped invalid custom app backup row", it) }
        }
        imported
    }
}
