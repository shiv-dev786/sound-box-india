package dev.soundbox.local.data

import dev.soundbox.local.core.model.CustomUpiApp
import dev.soundbox.local.data.db.CustomAppDao
import dev.soundbox.local.data.db.CustomAppEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

class CustomAppRepository(
    private val dao: CustomAppDao,
    scope: CoroutineScope
) {
    val apps: StateFlow<List<CustomUpiApp>> = dao.observeAll()
        .map { rows -> rows.map { CustomUpiApp(packageName = it.packageName, name = it.name) } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun add(packageName: String, name: String) = withContext(Dispatchers.IO) {
        val cleanPackage = packageName.trim()
        if (cleanPackage.isEmpty()) return@withContext
        dao.insert(
            CustomAppEntity(
                packageName = cleanPackage,
                name = name.trim().ifBlank { cleanPackage }
            )
        )
    }

    suspend fun remove(packageName: String) = withContext(Dispatchers.IO) {
        dao.delete(packageName)
    }

    suspend fun snapshot(): Map<String, String> = withContext(Dispatchers.IO) {
        dao.getAllBlocking().associate { it.packageName to it.name }
    }
}
