package it.dnd.scheda.domain.rules

import it.dnd.scheda.domain.model.CompanionSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.FeatureItem
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn

object CompanionRules {
    fun armorClassBase(companion: CompanionSheet): Int {
        val asSheet = companion.toCharacterSheet()
        var armorBase = companion.baseAc
        val dexMod = CharacterRules.abilityModifier(asSheet, "dex")
        var dexCap = -1
        var shieldBonus = 0
        var armorExtraBonus = 0
        var hasArmor = false

        for (item in companion.equipment) {
            if (!CharacterRules.isDefensiveType(item.type) || !item.equipped) continue
            if (item.type == "Armor") {
                val base = CharacterRules.armorEffectiveBase(asSheet, item)
                val itemDexCap = if (item.category == "Special") -1 else item.maxDexBonus
                val itemAcWithDex = base + (if (itemDexCap < 0) dexMod else minOf(dexMod, itemDexCap))
                val currentAcWithDex = armorBase + (if (dexCap < 0) dexMod else minOf(dexMod, dexCap))
                if (!hasArmor || itemAcWithDex > currentAcWithDex) {
                    armorBase = base
                    dexCap = itemDexCap
                    hasArmor = true
                }
                armorExtraBonus += CharacterRules.effectiveArmorExtraAcBonus(item)
            } else if (item.type == "Shield") {
                shieldBonus += CharacterRules.effectiveShieldAcBonus(item)
            }
        }
        val effectiveDex = if (dexCap < 0) dexMod else minOf(dexMod, dexCap)
        val baseAcWithFormula = if (!hasArmor) {
            maxOf(armorBase, CharacterRules.equipmentBestUnarmoredAcBase(asSheet)) + effectiveDex
        } else {
            armorBase + effectiveDex
        }
        return baseAcWithFormula + shieldBonus + armorExtraBonus + CharacterRules.equipmentPassiveAcBonus(asSheet)
    }

    fun armorClassTotal(companion: CompanionSheet): Int {
        return armorClassBase(companion) + companion.tempAcBonus
    }

    fun featureMaxUses(companion: CompanionSheet, feature: FeatureItem): Int {
        return CharacterRules.featureMaxUses(companion.toCharacterSheet(), feature)
    }

    fun totalEquipmentWeight(companion: CompanionSheet): Long {
        return CharacterRules.totalEquipmentWeight(companion.toCharacterSheet())
    }

    fun isWeaponProficient(companion: CompanionSheet, item: EquipmentItem): Boolean {
        return CharacterRules.isWeaponProficient(companion.toCharacterSheet(), item)
    }

    fun isArmorProficient(companion: CompanionSheet, item: EquipmentItem): Boolean {
        return CharacterRules.isArmorProficient(companion.toCharacterSheet(), item)
    }

    fun equipmentSummary(
        companion: CompanionSheet,
        item: EquipmentItem,
        distanceUnit: DistanceUnit = DistanceUnit.FEET,
        strings: AppStrings = StringsEn
    ): String {
        return CharacterRules.equipmentSummary(companion.toCharacterSheet(), item, distanceUnit, strings)
    }
}
