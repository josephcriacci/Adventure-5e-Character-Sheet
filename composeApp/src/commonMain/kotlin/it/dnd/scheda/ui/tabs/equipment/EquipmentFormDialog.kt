package it.dnd.scheda.ui.tabs.equipment

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.EquipmentItem
import it.dnd.scheda.domain.model.ExtraDamage
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.ui.components.AppCheckRow
import it.dnd.scheda.ui.components.AppIntField
import it.dnd.scheda.ui.components.AppTextField
import it.dnd.scheda.ui.components.DropdownSelector
import it.dnd.scheda.ui.components.FormDialog
import it.dnd.scheda.ui.components.SmallActionButton
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.LocalStrings
import it.dnd.scheda.ui.theme.AppColors
import java.util.UUID

private val DAMAGE_TYPE_KEYS = listOf(DnDConstants.DAMAGE_TYPE_NONE) + DnDConstants.DAMAGE_TYPES

@Stable
private class EquipmentFormState(
    private val initial: EquipmentItem,
    private val distanceUnit: DistanceUnit,
    private val weightUnit: WeightUnit,
    private val strings: AppStrings
) {
    var name by mutableStateOf(initial.name)
    var typeIndex by mutableIntStateOf(DnDConstants.EQUIPMENT_TYPES.indexOf(initial.type).coerceAtLeast(0))
    var weightText by mutableStateOf(weightUnit.format(initial.weight, includeUnit = false, strings = strings))
    var description by mutableStateOf(initial.description)

    // Weapon
    var weaponCatIdx by mutableIntStateOf(DnDConstants.WEAPON_CATEGORIES.indexOf(initial.category).coerceAtLeast(0))
    var weaponTypeIdx by mutableIntStateOf(DnDConstants.WEAPON_TYPES.indexOf(initial.attackType).coerceAtLeast(0))
    var twoHanded by mutableStateOf(initial.twoHanded)
    var properties by mutableStateOf(initial.properties)
    var reach by mutableStateOf(distanceUnit.formatCellRangeString(initial.reach, includeUnit = false, strings = strings))
    var range by mutableStateOf(distanceUnit.formatCellRangeString(initial.range, includeUnit = false, strings = strings))
    var dice by mutableStateOf(initial.dice)
    var atkAbilityIdx by mutableIntStateOf(DnDConstants.ABILITY_NAMES.indexOf(initial.attackAbility).coerceAtLeast(0))
    var dmgAbilityIdx by mutableIntStateOf(DnDConstants.ABILITY_NAMES.indexOf(initial.damageAbility).coerceAtLeast(0))
    var dmgTypeIdx by mutableIntStateOf(DAMAGE_TYPE_KEYS.indexOf(initial.damageType).coerceAtLeast(0))
    var attackBonus by mutableIntStateOf(initial.attackBonus)
    var damageBonus by mutableIntStateOf(initial.damageBonus)
    var extraDamages by mutableStateOf(initial.extraDamage)
    var manualAttackAbilityOverride by mutableStateOf(initial.manualAttackAbilityOverride)
    var manualDamageAbilityOverride by mutableStateOf(initial.manualDamageAbilityOverride)
    var manualDiceOverride by mutableStateOf(initial.manualDiceOverride)
    var autoResetCleared by mutableStateOf(false)

    // Armor / Shield
    var armorCatIdx by mutableIntStateOf(DnDConstants.ARMOR_CATEGORIES.indexOf(initial.category).coerceAtLeast(0))
    var armorBase by mutableIntStateOf(initial.armorBase)
    var armorAbilityIdx by mutableIntStateOf(
        DnDConstants.ABILITY_NAMES.indexOf(initial.armorAbility).let { if (it >= 0) it else 2 }
    )
    var maxDexIdx by mutableIntStateOf(if (initial.maxDexBonus < 0) 0 else (initial.maxDexBonus + 1).coerceIn(0, 7))
    var armorClassBonus by mutableIntStateOf(initial.armorClass)
    var minStrength by mutableIntStateOf(CharacterRules.effectiveArmorMinStrength(initial))
    var stealthDisadvantage by mutableStateOf(CharacterRules.effectiveArmorStealthDisadvantage(initial))
    var equipped by mutableStateOf(initial.equipped)
    var manualProficient by mutableStateOf(initial.manualProficient)

    // Wearable & Passive bonuses
    var wearableCatIdx by mutableIntStateOf(
        DnDConstants.WEARABLE_CATEGORIES.indexOf(initial.category).coerceAtLeast(0)
    )
    var acBonus by mutableIntStateOf(initial.acBonus)
    var acBonusRequiresUnarmored by mutableStateOf(initial.acBonusRequiresUnarmored)
    var unarmoredAcBase by mutableIntStateOf(initial.unarmoredAcBase)
    var allSavesBonus by mutableIntStateOf(initial.allSavesBonus)
    var allChecksBonus by mutableIntStateOf(initial.allChecksBonus)

    // Consumable / Other
    var quantity by mutableIntStateOf(maxOf(1, initial.quantity))
    var usesPerUnit by mutableIntStateOf(maxOf(1, initial.usesPerUnit))

    // Rechargeable magic item charges
    var maxCharges by mutableIntStateOf(maxOf(0, initial.maxCharges))
    var chargeRechargeIdx by mutableIntStateOf(
        DnDConstants.CHARGE_RECHARGE_OPTIONS.indexOf(initial.chargeRecharge).coerceAtLeast(0)
    )
    var chargeRechargeFormula by mutableStateOf(initial.chargeRechargeFormula)

    // Attunement (all item types)
    var requiresAttunement by mutableStateOf(initial.requiresAttunement || initial.attuned)
    var attuned by mutableStateOf(initial.attuned)

    val selectedType: String get() = DnDConstants.EQUIPMENT_TYPES[typeIndex]

    fun buildItem(): EquipmentItem {
        val baseId = initial.id.ifBlank { UUID.randomUUID().toString() }
        val cleanWeight = maxOf(0, weightUnit.parseToPounds(weightText) ?: initial.weight)
        val cleanDesc = description.trim()
        val cleanProps = properties.trim()
        val initialMinStr = CharacterRules.effectiveArmorMinStrength(initial)
        val initialStealthDisadv = CharacterRules.effectiveArmorStealthDisadvantage(initial)
        val textEditedManually = initial.customText || (
            initial.sourceTag.isNotBlank() && (
                name.trim() != initial.name.trim() ||
                    cleanDesc != initial.description.trim() ||
                    (selectedType == "Weapon" && cleanProps != initial.properties.trim()) ||
                    (selectedType == "Armor" && (
                        minStrength != initialMinStr || stealthDisadvantage != initialStealthDisadv
                        ))
                )
            )

        val finalRequiresAttunement = requiresAttunement || attuned
        val finalAttuned = finalRequiresAttunement && attuned

        return when (selectedType) {
            "Weapon" -> initial.copy(
                id = baseId,
                name = name.trim().ifBlank { strings.equipmentTypeName("Weapon") },
                type = "Weapon",
                category = DnDConstants.WEAPON_CATEGORIES[weaponCatIdx],
                attackType = DnDConstants.WEAPON_TYPES[weaponTypeIdx],
                twoHanded = twoHanded,
                properties = cleanProps,
                reach = if (weaponTypeIdx == 0) distanceUnit.parseRangeStringToCells(reach) else "",
                range = if (weaponTypeIdx == 1) distanceUnit.parseRangeStringToCells(range) else "",
                dice = dice.trim(),
                attackAbility = DnDConstants.ABILITY_NAMES[atkAbilityIdx],
                damageAbility = DnDConstants.ABILITY_NAMES[dmgAbilityIdx],
                manualAttackAbilityOverride = !autoResetCleared && (manualAttackAbilityOverride || (DnDConstants.ABILITY_NAMES[atkAbilityIdx] != initial.attackAbility)),
                manualDamageAbilityOverride = !autoResetCleared && (manualDamageAbilityOverride || (DnDConstants.ABILITY_NAMES[dmgAbilityIdx] != initial.damageAbility)),
                manualDiceOverride = !autoResetCleared && (manualDiceOverride || (dice.trim() != initial.dice.trim())),
                damageType = DAMAGE_TYPE_KEYS[dmgTypeIdx],
                attackBonus = attackBonus,
                damageBonus = damageBonus,
                extraDamage = extraDamages.filter { it.dice.isNotBlank() },
                manualProficient = manualProficient,
                weight = cleanWeight,
                maxCharges = maxOf(0, maxCharges),
                chargesUsed = initial.chargesUsed.coerceIn(0, maxOf(0, maxCharges)),
                chargeRecharge = DnDConstants.CHARGE_RECHARGE_OPTIONS[chargeRechargeIdx],
                chargeRechargeFormula = chargeRechargeFormula.trim(),
                requiresAttunement = finalRequiresAttunement,
                attuned = finalAttuned,
                acBonus = acBonus,
                allSavesBonus = allSavesBonus,
                allChecksBonus = allChecksBonus,
                description = cleanDesc,
                sourceTag = initial.sourceTag,
                customText = textEditedManually
            )
            "Armor" -> {
                val armorCategory = DnDConstants.ARMOR_CATEGORIES[armorCatIdx]
                val isSpecial = armorCategory == "Special"
                initial.copy(
                    id = baseId,
                    name = name.trim().ifBlank { strings.equipmentTypeName("Armor") },
                    type = "Armor",
                    category = armorCategory,
                    armorBase = if (isSpecial) 10 else maxOf(0, armorBase),
                    armorAbility = DnDConstants.ABILITY_NAMES[armorAbilityIdx],
                    maxDexBonus = if (isSpecial || maxDexIdx == 0) -1 else (maxDexIdx - 1),
                    armorClass = armorClassBonus,
                    minStrength = if (isSpecial) 0 else maxOf(0, minStrength),
                    stealthDisadvantage = if (isSpecial) false else stealthDisadvantage,
                    equipped = equipped,
                    manualProficient = if (isSpecial) true else manualProficient,
                    weight = cleanWeight,
                    maxCharges = maxOf(0, maxCharges),
                    chargesUsed = initial.chargesUsed.coerceIn(0, maxOf(0, maxCharges)),
                    chargeRecharge = DnDConstants.CHARGE_RECHARGE_OPTIONS[chargeRechargeIdx],
                    chargeRechargeFormula = chargeRechargeFormula.trim(),
                    requiresAttunement = finalRequiresAttunement,
                    attuned = finalAttuned,
                    allSavesBonus = allSavesBonus,
                    allChecksBonus = allChecksBonus,
                    description = cleanDesc,
                    sourceTag = initial.sourceTag,
                    customText = textEditedManually
                )
            }
            "Shield" -> initial.copy(
                id = baseId,
                name = name.trim().ifBlank { strings.equipmentTypeName("Shield") },
                type = "Shield",
                category = "Shield",
                armorClass = armorClassBonus,
                equipped = equipped,
                manualProficient = manualProficient,
                weight = cleanWeight,
                maxCharges = maxOf(0, maxCharges),
                chargesUsed = initial.chargesUsed.coerceIn(0, maxOf(0, maxCharges)),
                chargeRecharge = DnDConstants.CHARGE_RECHARGE_OPTIONS[chargeRechargeIdx],
                chargeRechargeFormula = chargeRechargeFormula.trim(),
                requiresAttunement = finalRequiresAttunement,
                attuned = finalAttuned,
                allSavesBonus = allSavesBonus,
                allChecksBonus = allChecksBonus,
                description = cleanDesc,
                sourceTag = initial.sourceTag,
                customText = textEditedManually
            )
            "Wearable" -> initial.copy(
                id = baseId,
                name = name.trim().ifBlank { strings.equipmentTypeName("Wearable") },
                type = "Wearable",
                category = DnDConstants.WEARABLE_CATEGORIES.getOrElse(wearableCatIdx) { "OtherWearable" },
                equipped = equipped,
                weight = cleanWeight,
                maxCharges = maxOf(0, maxCharges),
                chargesUsed = initial.chargesUsed.coerceIn(0, maxOf(0, maxCharges)),
                chargeRecharge = DnDConstants.CHARGE_RECHARGE_OPTIONS[chargeRechargeIdx],
                chargeRechargeFormula = chargeRechargeFormula.trim(),
                requiresAttunement = finalRequiresAttunement,
                attuned = finalAttuned,
                acBonus = acBonus,
                acBonusRequiresUnarmored = acBonusRequiresUnarmored,
                unarmoredAcBase = maxOf(0, unarmoredAcBase),
                allSavesBonus = allSavesBonus,
                allChecksBonus = allChecksBonus,
                description = cleanDesc,
                sourceTag = initial.sourceTag,
                customText = textEditedManually
            )
            "Consumable" -> initial.copy(
                id = baseId,
                name = name.trim().ifBlank { strings.equipmentTypeName("Consumable") },
                type = "Consumable",
                quantity = maxOf(1, quantity),
                usesPerUnit = maxOf(1, usesPerUnit),
                currentUnitUsed = initial.currentUnitUsed.coerceIn(0, maxOf(1, usesPerUnit) - 1),
                weight = cleanWeight,
                requiresAttunement = finalRequiresAttunement,
                attuned = finalAttuned,
                description = cleanDesc,
                sourceTag = initial.sourceTag,
                customText = textEditedManually
            )
            else -> initial.copy(
                id = baseId,
                name = name.trim().ifBlank { strings.equipmentTypeName("Other") },
                type = "Other",
                quantity = maxOf(1, quantity),
                weight = cleanWeight,
                maxCharges = maxOf(0, maxCharges),
                chargesUsed = initial.chargesUsed.coerceIn(0, maxOf(0, maxCharges)),
                chargeRecharge = DnDConstants.CHARGE_RECHARGE_OPTIONS[chargeRechargeIdx],
                chargeRechargeFormula = chargeRechargeFormula.trim(),
                requiresAttunement = finalRequiresAttunement,
                attuned = finalAttuned,
                description = cleanDesc,
                sourceTag = initial.sourceTag,
                customText = textEditedManually
            )
        }
    }
}

@Composable
fun EquipmentFormDialog(
    initialItem: EquipmentItem,
    distanceUnit: DistanceUnit,
    weightUnit: WeightUnit,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (EquipmentItem) -> Unit
) {
    val strings = LocalStrings.current
    val state = remember(initialItem, distanceUnit, weightUnit, strings.language) {
        EquipmentFormState(initialItem, distanceUnit, weightUnit, strings)
    }
    val typeLabels = remember(strings.language) {
        DnDConstants.EQUIPMENT_TYPES.map { strings.equipmentTypeName(it) }
    }

    FormDialog(
        title = if (isNew) strings.newItemTitle else strings.editItemTitle,
        onDismiss = onDismiss,
        onSave = { onSave(state.buildItem()) }
    ) {
        AppTextField(strings.name, state.name, { state.name = it })
        DropdownSelector(strings.type, typeLabels, state.typeIndex, { state.typeIndex = it })

        when (state.selectedType) {
            "Weapon" -> WeaponFormFields(state, distanceUnit)
            "Armor" -> ArmorFormFields(state)
            "Shield" -> ShieldFormFields(state)
            "Wearable" -> WearableFormFields(state)
            "Consumable" -> {
                AppIntField(strings.instancesQuantityLabel, state.quantity, { state.quantity = it })
                AppIntField(strings.usesPerInstanceLabel, state.usesPerUnit, { state.usesPerUnit = it })
            }
            else -> AppIntField(strings.quantity, state.quantity, { state.quantity = it })
        }

        AppTextField(
            label = strings.unitWeightLabel(strings.weightUnitShort(weightUnit)),
            value = state.weightText,
            onValueChange = { state.weightText = it },
            isNumber = weightUnit == WeightUnit.POUNDS
        )
        AppCheckRow(
            label = strings.requiresAttunementCheckLabel,
            checked = state.requiresAttunement,
            onCheckedChange = { checked ->
                state.requiresAttunement = checked
                if (!checked) state.attuned = false
            }
        )
        if (state.requiresAttunement) {
            AppCheckRow(
                label = strings.attunedCheckLabel,
                checked = state.attuned,
                onCheckedChange = { state.attuned = it }
            )
        }
        if (state.selectedType != "Consumable") {
            ChargesFormFields(state)
        }
        AppTextField(strings.description, state.description, { state.description = it }, singleLine = false, minLines = 3)
    }
}

@Composable
private fun WeaponFormFields(state: EquipmentFormState, distanceUnit: DistanceUnit) {
    val strings = LocalStrings.current
    val unitShort = strings.distanceUnitShort(distanceUnit)
    val weaponCatLabels = remember(strings.language) {
        DnDConstants.WEAPON_CATEGORIES.map { strings.weaponCategoryName(it) }
    }
    val weaponTypeLabels = remember(strings.language) {
        DnDConstants.WEAPON_TYPES.map { strings.weaponTypeName(it) }
    }
    val abilityLabels = remember(strings.language) {
        DnDConstants.ABILITY_NAMES.map { strings.abilityName(it) }
    }
    val damageTypeLabels = remember(strings.language) {
        DAMAGE_TYPE_KEYS.map { strings.damageTypeName(it) }
    }

    DropdownSelector(strings.weaponCategoryLabel, weaponCatLabels, state.weaponCatIdx, { state.weaponCatIdx = it })
    DropdownSelector(strings.attackTypeLabel, weaponTypeLabels, state.weaponTypeIdx, { state.weaponTypeIdx = it })
    AppCheckRow(strings.twoHandedCheckLabel, state.twoHanded, { state.twoHanded = it })
    AppCheckRow(strings.manualWeaponProfLabel, state.manualProficient, { state.manualProficient = it })
    AppTextField(strings.weaponPropertiesLabel, state.properties, { state.properties = it })

    if (state.weaponTypeIdx == 0) {
        AppTextField(strings.reachLabel(unitShort, strings.reachExample(distanceUnit)), state.reach, { state.reach = it })
    } else {
        AppTextField(strings.rangeLabel(unitShort, strings.rangeExample(distanceUnit)), state.range, { state.range = it })
    }

    AppTextField(strings.damageDiceLabel, state.dice, { state.dice = it; state.autoResetCleared = false })
    DropdownSelector(strings.attackAbilityLabel, abilityLabels, state.atkAbilityIdx, { state.atkAbilityIdx = it; state.autoResetCleared = false })
    DropdownSelector(strings.damageAbilityLabel, abilityLabels, state.dmgAbilityIdx, { state.dmgAbilityIdx = it; state.autoResetCleared = false })
    if (state.manualAttackAbilityOverride || state.manualDamageAbilityOverride || state.manualDiceOverride) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
        ) {
            Text(
                text = strings.weaponManualOverrideHint,
                color = AppColors.Gold,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                modifier = Modifier.weight(1f)
            )
            SmallActionButton(
                label = strings.resetAutoUpper,
                color = AppColors.Teal,
                onClick = {
                    state.manualAttackAbilityOverride = false
                    state.manualDamageAbilityOverride = false
                    state.manualDiceOverride = false
                    state.autoResetCleared = true
                },
                height = 30.dp
            )
        }
    }
    DropdownSelector(strings.damageTypeLabel, damageTypeLabels, state.dmgTypeIdx, { state.dmgTypeIdx = it })
    AppIntField(strings.attackBonusLabel, state.attackBonus, { state.attackBonus = it })
    AppIntField(strings.damageBonusLabel, state.damageBonus, { state.damageBonus = it })

    ExtraDamagesEditor(
        extraDamages = state.extraDamages,
        damageTypeLabels = damageTypeLabels,
        onChange = { state.extraDamages = it }
    )
    PassiveBonusesFormFields(state, showAcFields = true, showUnarmoredFields = false)
}

@Composable
private fun ExtraDamagesEditor(
    extraDamages: List<ExtraDamage>,
    damageTypeLabels: List<String>,
    onChange: (List<ExtraDamage>) -> Unit
) {
    val strings = LocalStrings.current
    Spacer(Modifier.height(6.dp))
    Text(strings.extraDamagesTitle, color = AppColors.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    extraDamages.forEachIndexed { idx, extra ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .background(AppColors.CardLight, RoundedCornerShape(10.dp))
                .padding(8.dp)
        ) {
            AppTextField(strings.extraDiceLabel, extra.dice, { newDice ->
                onChange(extraDamages.toMutableList().apply { this[idx] = extra.copy(dice = newDice) })
            })
            val exTypeIdx = DAMAGE_TYPE_KEYS.indexOf(extra.damageType).coerceAtLeast(0)
            DropdownSelector(strings.extraDamageTypeLabel, damageTypeLabels, exTypeIdx, { sel ->
                onChange(extraDamages.toMutableList().apply { this[idx] = extra.copy(damageType = DAMAGE_TYPE_KEYS[sel]) })
            })
            SmallActionButton(
                label = strings.removeExtraDamageLabel,
                color = AppColors.RedAccent,
                onClick = { onChange(extraDamages.toMutableList().apply { removeAt(idx) }) },
                height = 34.dp
            )
        }
    }
    SmallActionButton(
        label = strings.addExtraDamageLabel,
        color = AppColors.Teal,
        onClick = { onChange(extraDamages + ExtraDamage()) },
        modifier = Modifier.padding(vertical = 4.dp),
        height = 36.dp
    )
}

@Composable
private fun ArmorFormFields(state: EquipmentFormState) {
    val strings = LocalStrings.current
    val selectedCategory = DnDConstants.ARMOR_CATEGORIES.getOrElse(state.armorCatIdx) { "Light" }
    val isSpecialArmor = selectedCategory == "Special"

    val armorCatLabels = remember(strings.language) {
        DnDConstants.ARMOR_CATEGORIES.map { strings.armorCategoryName(it) }
    }
    val abilityLabels = remember(strings.language) {
        DnDConstants.ABILITY_NAMES.map { strings.abilityName(it) }
    }
    val dexCapLabels = remember(strings.language) {
        listOf(strings.dexCapNone, "+0", "+1", "+2", "+3", "+4", "+5", "+6")
    }

    DropdownSelector(strings.armorCategoryLabel, armorCatLabels, state.armorCatIdx, { sel ->
        state.armorCatIdx = sel
        val cat = DnDConstants.ARMOR_CATEGORIES[sel]
        if (cat == "Special") {
            state.armorBase = 10
            state.maxDexIdx = 0
        } else {
            state.armorBase = CharacterRules.defaultArmorBase(cat)
            val cap = CharacterRules.defaultDexterityCap(cat)
            state.maxDexIdx = if (cap < 0) 0 else (cap + 1)
        }
    })
    if (isSpecialArmor) {
        DropdownSelector(
            label = strings.specialArmorAbilityLabel,
            options = abilityLabels,
            selectedIndex = state.armorAbilityIdx,
            onSelect = { state.armorAbilityIdx = it }
        )
    } else {
        AppIntField(strings.armorBaseLabel, state.armorBase, { state.armorBase = it })
        DropdownSelector(strings.maxDexBonusLabel, dexCapLabels, state.maxDexIdx, { state.maxDexIdx = it })
    }
    AppIntField(strings.extraAcBonusLabel, state.armorClassBonus, { state.armorClassBonus = it })
    if (!isSpecialArmor) {
        AppIntField(strings.armorMinStrengthLabel, state.minStrength, { state.minStrength = maxOf(0, it) })
        AppCheckRow(strings.armorStealthDisadvCheckLabel, state.stealthDisadvantage, { state.stealthDisadvantage = it })
    }
    AppCheckRow(strings.equippedLabel, state.equipped, { state.equipped = it })
    if (!isSpecialArmor) {
        AppCheckRow(strings.manualProficiencyLabel, state.manualProficient, { state.manualProficient = it })
    }
    PassiveBonusesFormFields(state, showAcFields = false, showUnarmoredFields = false)
}

@Composable
private fun ShieldFormFields(state: EquipmentFormState) {
    val strings = LocalStrings.current
    AppIntField(strings.shieldAcBonusLabel, state.armorClassBonus, { state.armorClassBonus = it })
    AppCheckRow(strings.equippedShieldLabel, state.equipped, { state.equipped = it })
    AppCheckRow(strings.manualProficiencyLabel, state.manualProficient, { state.manualProficient = it })
    PassiveBonusesFormFields(state, showAcFields = false, showUnarmoredFields = false)
}

@Composable
private fun WearableFormFields(state: EquipmentFormState) {
    val strings = LocalStrings.current
    val slotLabels = remember(strings.language) {
        DnDConstants.WEARABLE_CATEGORIES.map { strings.wearableSlotName(it) }
    }
    DropdownSelector(strings.wearableSlotLabel, slotLabels, state.wearableCatIdx, { state.wearableCatIdx = it })
    AppCheckRow(strings.wearableEquippedCheckLabel, state.equipped, { state.equipped = it })
    PassiveBonusesFormFields(state, showAcFields = true, showUnarmoredFields = true)
}

@Composable
private fun PassiveBonusesFormFields(
    state: EquipmentFormState,
    showAcFields: Boolean,
    showUnarmoredFields: Boolean
) {
    val strings = LocalStrings.current
    Spacer(Modifier.height(6.dp))
    Text(
        text = strings.passiveBonusesSectionTitle,
        color = AppColors.Gold,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold
    )
    if (showAcFields) {
        AppIntField(strings.passiveAcBonusLabel, state.acBonus, { state.acBonus = it })
        if (showUnarmoredFields && state.acBonus != 0) {
            AppCheckRow(strings.passiveAcUnarmoredOnlyLabel, state.acBonusRequiresUnarmored, { state.acBonusRequiresUnarmored = it })
        }
    }
    if (showUnarmoredFields) {
        AppIntField(strings.passiveUnarmoredAcBaseLabel, state.unarmoredAcBase, { state.unarmoredAcBase = maxOf(0, it) })
    }
    AppIntField(strings.passiveAllSavesBonusLabel, state.allSavesBonus, { state.allSavesBonus = it })
    AppIntField(strings.passiveAllChecksBonusLabel, state.allChecksBonus, { state.allChecksBonus = it })
}

@Composable
private fun ChargesFormFields(state: EquipmentFormState) {
    val strings = LocalStrings.current
    val rechargeLabels = remember(strings.language) {
        DnDConstants.CHARGE_RECHARGE_OPTIONS.map { strings.chargeRechargeName(it) }
    }
    Spacer(Modifier.height(6.dp))
    Text(
        text = strings.chargesSectionTitle,
        color = AppColors.Teal,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold
    )
    AppIntField(strings.maxChargesLabel, state.maxCharges, { state.maxCharges = maxOf(0, it) })
    if (state.maxCharges > 0) {
        DropdownSelector(strings.chargeRechargeLabel, rechargeLabels, state.chargeRechargeIdx, { state.chargeRechargeIdx = it })
        if (DnDConstants.CHARGE_RECHARGE_OPTIONS[state.chargeRechargeIdx] != "Never") {
            AppTextField(strings.chargeRechargeFormulaLabel, state.chargeRechargeFormula, { state.chargeRechargeFormula = it })
        }
    }
}
