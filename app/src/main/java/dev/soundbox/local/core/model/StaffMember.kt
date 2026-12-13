package dev.soundbox.local.core.model

data class StaffMember(
    val id: String,
    val name: String,
    val phone: String,
    val role: String,
    val joinedAt: Long
)
