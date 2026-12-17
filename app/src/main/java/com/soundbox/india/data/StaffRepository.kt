package com.soundbox.india.data

import com.soundbox.india.core.common.AppLog
import com.soundbox.india.core.model.StaffMember
import com.soundbox.india.core.security.SecretText
import com.soundbox.india.data.db.StaffDao
import com.soundbox.india.data.db.StaffEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext
import java.util.UUID

class StaffRepository(
    private val dao: StaffDao,
    scope: CoroutineScope
) {
    val staff: StateFlow<List<StaffMember>> = dao.observeAll()
        .map { rows -> rows.map(StaffEntity::toModel) }
        .catch { error ->
            if (error is CancellationException) throw error
            AppLog.warn("db", "Failed observing staff records; emitting safe empty list", error)
            emit(emptyList())
        }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    suspend fun add(name: String, phone: String, role: String = "Staff") =
        withContext(Dispatchers.IO) {
            val cleanName = name.trim().take(MAX_NAME_LENGTH)
            if (cleanName.isEmpty()) return@withContext
            try {
                dao.insert(
                    StaffEntity(
                        id = UUID.randomUUID().toString(),
                        name = SecretText(cleanName),
                        phone = SecretText(phone.trim().take(MAX_PHONE_LENGTH)),
                        role = role.trim().take(MAX_ROLE_LENGTH).ifBlank { "Staff" },
                        joinedAt = System.currentTimeMillis()
                    )
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                AppLog.warn("db", "Failed inserting staff record", t)
            }
        }

    suspend fun remove(id: String) = withContext(Dispatchers.IO) {
        try {
            dao.delete(id)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            AppLog.warn("db", "Failed removing staff record", t)
        }
    }

    suspend fun importAll(members: List<StaffMember>): Int = withContext(Dispatchers.IO) {
        if (members.isEmpty()) return@withContext 0
        val existingIds = runCatching { dao.getAllBlocking().map { it.id }.toSet() }.getOrDefault(emptySet())
        var imported = 0
        for (member in members) {
            val cleanName = member.name.trim().take(MAX_NAME_LENGTH)
            if (member.id.isBlank() || cleanName.isEmpty() || member.id in existingIds) continue
            runCatching {
                dao.insert(
                    StaffEntity(
                        id = member.id,
                        name = SecretText(cleanName),
                        phone = SecretText(member.phone.trim().take(MAX_PHONE_LENGTH)),
                        role = member.role.trim().take(MAX_ROLE_LENGTH).ifBlank { "Staff" },
                        joinedAt = member.joinedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
                    )
                )
                imported++
            }.onFailure { AppLog.warn("db", "Skipped invalid staff backup row", it) }
        }
        imported
    }

    private companion object {
        const val MAX_NAME_LENGTH = 60
        const val MAX_PHONE_LENGTH = 20
        const val MAX_ROLE_LENGTH = 30
    }
}

private fun StaffEntity.toModel(): StaffMember = StaffMember(
    id = id,
    name = name.value,
    phone = phone.value,
    role = role,
    joinedAt = joinedAt
)
