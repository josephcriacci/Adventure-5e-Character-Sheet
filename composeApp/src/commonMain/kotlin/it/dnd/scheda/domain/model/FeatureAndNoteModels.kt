package it.dnd.scheda.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class FeatureItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Feature",
    val category: String = "Class Feature",
    val description: String = "",
    val isPassive: Boolean = false,
    val unlimitedUses: Boolean = true,
    val baseUses: Int = 1,
    val useScaling: String = "none",
    val maxUses: Int = 0,
    val used: Int = 0,
    val recharge: String = "Long Rest",
    val usesByLevel: Map<Int, Int> = emptyMap(),
    val rechargeByLevel: Map<Int, String> = emptyMap(),
    val valueByLevel: Map<Int, String> = emptyMap(),
    val classId: String = "",
    val sourceTag: String = "",
    val customText: Boolean = false
)

@Serializable
data class NoteItem(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Note",
    val category: String = "General",
    val description: String = ""
)
