package it.dnd.scheda.domain.model

import it.dnd.scheda.domain.rules.DnDConstants
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ExtraDamage(
    val dice: String = "",
    val damageType: String = DnDConstants.DAMAGE_TYPE_NONE
)

@Serializable
data class EquipmentItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Item",
    val type: String = "Other", // "Weapon", "Armor", "Shield", "Consumable", "Other"
    // Weapon fields (reach and range stored internally in cells, e.g. "1" or "16/64")
    val category: String = "Simple",
    val attackType: String = "Melee",
    val twoHanded: Boolean = false,
    val properties: String = "",
    val reach: String = "",
    val range: String = "",
    val dice: String = "",
    val damageAbility: String = "Strength",
    val attackAbility: String = "Strength",
    val damageType: String = DnDConstants.DAMAGE_TYPE_NONE,
    val attackBonus: Int = 0,
    val damageBonus: Int = 0,
    val extraDamage: List<ExtraDamage> = emptyList(),
    // Armor / Shield fields
    val maxDexBonus: Int = -1,
    val armorBase: Int = 11,
    val armorAbility: String = "Constitution",
    val armorClass: Int = 0,
    val minStrength: Int = 0,
    val stealthDisadvantage: Boolean = false,
    val equipped: Boolean = false,
    val manualProficient: Boolean = false,
    // Common / Consumable / Misc fields (weight stored internally in pounds)
    val weight: Int = 0,
    val quantity: Int = 1,
    val usesPerUnit: Int = 1,
    val currentUnitUsed: Int = 0,
    val requiresAttunement: Boolean = false,
    val attuned: Boolean = false,
    val description: String = "",
    val sourceTag: String = "",
    val customText: Boolean = false
)
