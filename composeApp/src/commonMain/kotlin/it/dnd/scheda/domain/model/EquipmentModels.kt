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
    val manualAttackAbilityOverride: Boolean = false,
    val manualDamageAbilityOverride: Boolean = false,
    val manualDiceOverride: Boolean = false,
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
    val maxCharges: Int = 0,
    val chargesUsed: Int = 0,
    val chargeRecharge: String = "Dawn",
    val chargeRechargeFormula: String = "",
    val requiresAttunement: Boolean = false,
    val attuned: Boolean = false,
    // Passive bonuses granted automatically while equipped
    val acBonus: Int = 0,
    val acBonusRequiresUnarmored: Boolean = false,
    val unarmoredAcBase: Int = 0,
    val allSavesBonus: Int = 0,
    val allChecksBonus: Int = 0,
    val skillBonuses: Map<Int, Int> = emptyMap(),
    val abilityScoreMinimums: Map<String, Int> = emptyMap(),
    val abilityScoreBonuses: Map<String, Int> = emptyMap(),
    val senseGrants: List<CompendiumSenseGrant> = emptyList(),
    val defenseGrants: List<CompendiumDefenseGrant> = emptyList(),
    val speedModifiers: List<CompendiumSpeedModifier> = emptyList(),
    val description: String = "",
    val sourceTag: String = "",
    val customText: Boolean = false
)
