package com.soundbox.india.core.model

import androidx.compose.runtime.Immutable

@Immutable
data class StaffMember(
    val id: String,
    val name: String,
    val phone: String,
    val role: String,
    val joinedAt: Long
)
