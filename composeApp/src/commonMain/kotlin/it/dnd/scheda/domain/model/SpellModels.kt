package it.dnd.scheda.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class SpellSlot(
    val max: Int = 0,
    val used: Int = 0
)

@Serializable
data class SpellItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Spell",
    val level: Int = 0,
    val school: String = "Abjuration",
    val concentration: Boolean = false,
    val ritual: Boolean = false,
    val duration: String = "",
    val description: String = "",
    val prepared: Boolean = false,
    val alwaysPrepared: Boolean = false,
    val cantripKnown: Boolean = false,
    val casterClassId: String = "",
    val sourceTag: String = "",
    val customText: Boolean = false
)

@Serializable
data class ActiveSpellEffect(
    val id: String = UUID.randomUUID().toString(),
    val spellId: String = "",
    val spellName: String = "",
    val isConcentration: Boolean = false,
    val durationLabel: String = "",
    val totalRounds: Int = -1,
    val remainingRounds: Int = -1
)
