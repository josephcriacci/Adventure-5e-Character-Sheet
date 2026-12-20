package it.dnd.scheda.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.ConditionInfo
import java.util.Locale

interface AppStrings {
    val language: AppLanguage
    val locale: Locale get() = language.toLocale()

    // Domain lookup translations
    fun abilityName(keyOrName: String): String
    fun abilityShort(key: String): String
    fun skillName(index: Int): String
    fun equipmentTypeName(key: String): String
    fun wearableSlotName(slotKey: String): String
    fun weaponCategoryName(key: String): String
    fun weaponTypeName(key: String): String
    fun armorCategoryName(key: String): String
    fun armorProficiencyName(key: String): String
    fun damageTypeName(key: String): String
    fun spellSchoolName(key: String): String
    fun spellLevelLabel(level: Int): String
    fun rechargeName(key: String): String
    fun featureCategoryName(key: String): String
    fun featureCategoryShort(key: String): String
    fun featureUseScalingLabel(key: String, useClassLevel: Boolean = false): String
    fun creatureSizeName(key: String): String
    fun coinName(key: String): String
    fun speedLabel(mode: Int): String
    fun noteCategoryName(key: String): String
    val conditions: List<ConditionInfo>
    fun distanceUnitLabel(unit: DistanceUnit): String
    fun distanceUnitShort(unit: DistanceUnit, singular: Boolean = false): String
    fun weightUnitLabel(unit: WeightUnit): String
    fun weightUnitShort(unit: WeightUnit): String
    val casterTypeLabels: List<String>
    val preparedCasterProgressionLabels: List<String>
    val dexCapNone: String

    // Common UI
    val appBrandSubtitle: String
    val backToCharacters: String
    val edit: String
    val editUpper: String
    val saveUpper: String
    val cancelUpper: String
    val delete: String
    val deleteUpper: String
    val closeUpper: String
    val okUpper: String
    val addUpper: String
    val yes: String
    val no: String
    val showAll: String
    val description: String
    val name: String
    val title: String
    val category: String
    val type: String
    val quantity: String
    val portraitContentDescription: String

    // Character list screen
    val yourCharactersTitle: String
    val optionsButton: String
    val savedOnDeviceSubtitle: String
    val newCharacterShort: String
    val newCharacterFull: String
    val importJsonButton: String
    val invalidJsonMessage: String
    val characterImportedMessage: String
    val noSheetTitle: String
    val noSheetEmptyText: String
    val defaultNewCharacterName: String
    val defaultCharacterFallbackName: String
    fun levelLabel(level: Int): String
    val openUpper: String
    val exportJsonShort: String
    val exportJsonFull: String
    val exportPdfShort: String
    val exportPdfFull: String
    val deleteCharacterTitle: String
    fun deleteCharacterMessage(name: String): String

    // Options screen
    val optionsTitle: String
    val optionsSubtitle: String
    val languageSectionTitle: String
    val languageSectionDescription: String
    val distanceUnitSectionTitle: String
    val distanceUnitSectionDescription: String
    fun distanceUnitExample(unit: DistanceUnit): String
    val weightUnitSectionTitle: String
    val weightUnitSectionDescription: String
    fun weightUnitExample(unit: WeightUnit): String

    // Character sheet tabs & header
    val tabCharacter: String
    val tabEquipment: String
    val tabFeatures: String
    val tabSpells: String
    val tabCompanions: String
    val tabNotes: String
    fun noClassLevel(level: Int): String

    // Combat stats, abilities, saves, skills & dialogs
    val hitPointsUpper: String
    val tempSuffix: String
    val armorClassTwoLines: String
    fun baseAcShort(base: Int): String
    val initiativeUpper: String
    val passivePerceptionTwoLines: String
    fun passiveSenseTwoLines(mode: Int): String
    val passivePerceptionShortTwoLines: String
    val conditionsUpper: String
    val proficiencyBonusTwoLines: String
    val proficiencyShortUpper: String
    val inspirationUpper: String
    val abilitiesTitle: String
    val savingThrowsTitle: String
    val skillsTitle: String
    val skillsEditHint: String
    val hpDialogTitle: String
    fun hpCurrentLabel(current: Int, max: Int): String
    fun hpTempLabel(temp: Int): String
    val damageButton: String
    val healButton: String
    val addTempHpButton: String
    val setTempHpButton: String
    val clearTempHpButton: String
    val tempAcDialogTitle: String
    fun tempAcSummary(base: Int, total: Int): String
    val tempAcModifierLabel: String
    val quickEffectsUpper: String
    val quickShieldOfFaithLabel: String
    val quickShieldOfFaithNote: String
    val quickHalfCoverLabel: String
    val quickHalfCoverNote: String
    val quickShieldSpellLabel: String
    val quickShieldSpellNote: String
    val resetZeroButton: String
    val tempAcNoteLabelFull: String
    val tempAcNoteLabelSimple: String
    fun tempAbilityDialogTitle(abilityName: String): String
    fun tempAbilitySummary(base: Int, total: Int, formattedMod: String): String
    fun baseStatShort(base: Int): String
    val tempAbilityNoteLabel: String
    val conditionsDialogTitle: String
    fun conditionsCharacterHeader(count: Int): String
    val conditionActiveSubtitle: String
    val conditionDefaultSubtitle: String
    val extraInitiativeDialogTitle: String
    val proficiencyBonusDialogTitle: String
    fun movementSpeedsDialogTitle(unitLabelLower: String): String
    fun groundSpeedLabel(unitShort: String): String
    fun swimSpeedLabel(unitShort: String): String
    fun swimSpeedFullLabel(unitShort: String): String
    fun climbSpeedLabel(unitShort: String): String
    fun flySpeedLabel(unitShort: String): String
    val autoSpeedsCardTitle: String
    val speedBonusesButtonUpper: String
    val speedBonusesHideUpper: String
    fun extraWalkBonusLabel(unitShort: String): String
    fun extraSwimBonusLabel(unitShort: String): String
    fun extraClimbBonusLabel(unitShort: String): String
    fun extraFlyBonusLabel(unitShort: String): String
    fun speedBlockedByArmor(restriction: String): String
    val speedEqualWalkShort: String

    // Death saves, Exhaustion, Initiative auto
    val deathSavesTitle: String
    val deathSaveSuccessesLabel: String
    val deathSaveFailuresLabel: String
    val deathSaveStabilizedBadge: String
    val deathSaveDeadBadge: String
    val resetUpper: String
    val exhaustionLevelTitle: String
    fun exhaustionShortBadge(level: Int): String
    fun exhaustionEffect(level: Int): String
    val exhaustionDisadvChecksHint: String
    val exhaustionDisadvAttacksSavesHint: String
    fun exhaustionHalfHpShort(level: Int): String
    val exhaustionHalfSpeedShort: String
    val exhaustionZeroSpeedShort: String
    fun autoInitiativeNote(summary: String): String

    // Rests
    val restsTitle: String
    fun shortRestsAvailable(remaining: Int, max: Int): String
    fun hitDiceAvailable(summary: String): String
    val shortRestButton: String
    val longRestButton: String
    fun restsHelpText(maxShortRests: Int): String
    val noShortRestsTitle: String
    fun noShortRestsMessage(maxShortRests: Int): String
    val shortRestDialogTitle: String
    val shortRestDialogDescription: String
    fun hitDiceToSpend(selected: Int): String
    fun hitDiceAvailableDetail(available: Int, dieSize: Int, total: Int): String
    val noHitDiceAvailable: String
    val longRestConfirmTitle: String
    val longRestConfirmMessage: String
    val restUpper: String

    // Proficiencies & languages
    val languagesAndProficienciesTitle: String
    val languagesUpper: String
    val weaponsUpper: String
    val armorsAndShieldsUpper: String
    val toolsUpper: String
    val noLanguagesAdded: String
    val noWeaponProficiencies: String
    val noArmorProficiencies: String
    val noToolsAdded: String
    val languagesPlaceholder: String
    val toolsPlaceholder: String
    val toolProficiencyLevelLabel: String
    val toolAbilityLabel: String
    val toolAbilityNoneOption: String
    fun toolProficiencyLevelName(level: Int): String
    val specificWeaponsTitle: String
    val specificWeaponsPlaceholder: String
    val specificArmorsTitle: String
    val specificArmorsPlaceholder: String

    // Edit character profile dialog
    val editProfileDialogTitle: String
    val choosePhotoUpper: String
    val removePhotoUpper: String
    val characterNameLabel: String
    val racePlaceholderLabel: String
    val sizeLabel: String
    val hitDiceAndClassesUpper: String
    fun totalLevelLabel(level: Int): String
    fun classIndexHeader(index: Int): String
    val removeLabel: String
    val associatedClassLabel: String
    val hitDieTypeLabel: String
    val hitDieCountLabel: String
    val casterTypeLabel: String
    val castingAbilityLabel: String
    val casterProgressionLabel: String
    val addClassButton: String
    val maxHpLabel: String
    val hasCompanionsCheckLabel: String

    // Equipment, coins, carrying capacity
    val equipmentTitle: String
    val equipmentTabWeapons: String
    val equipmentTabDefense: String
    val equipmentTabConsumables: String
    val equipmentTabMisc: String
    fun totalEquipmentWeight(formatted: String): String
    val emptyWeapons: String
    val emptyDefense: String
    val emptyConsumables: String
    val emptyMisc: String
    val addWeaponUpper: String
    val addDefenseUpper: String
    val addConsumableUpper: String
    val addMiscUpper: String
    fun usesLabel(total: Int): String
    val useUpper: String
    fun proficiencyLabel(proficient: Boolean): String
    fun weightUpperLabel(formatted: String): String
    fun consumableMeta(qty: Int, usesPerUnit: Int, weight: String): String
    fun otherMeta(weight: String, qty: Int): String
    val detailWeight: String
    val detailInstances: String
    val detailUsesPerInstance: String
    val detailUsesRemaining: String
    val newItemTitle: String
    val editItemTitle: String
    fun unitWeightLabel(unitShort: String): String
    val weaponCategoryLabel: String
    val attackTypeLabel: String
    val twoHandedCheckLabel: String
    val manualWeaponProfLabel: String
    val weaponPropertiesLabel: String
    fun reachLabel(unitShort: String, example: String): String
    fun rangeLabel(unitShort: String, example: String): String
    fun reachExample(unit: DistanceUnit): String
    fun rangeExample(unit: DistanceUnit): String
    val damageDiceLabel: String
    val attackAbilityLabel: String
    val damageAbilityLabel: String
    val damageTypeLabel: String
    val attackBonusLabel: String
    val damageBonusLabel: String
    val extraDamagesTitle: String
    val extraDiceLabel: String
    val extraDamageTypeLabel: String
    val removeExtraDamageLabel: String
    val addExtraDamageLabel: String
    val armorCategoryLabel: String
    val specialArmorAbilityLabel: String
    val armorBaseLabel: String
    val maxDexBonusLabel: String
    val extraAcBonusLabel: String
    val equippedLabel: String
    val equippedShieldLabel: String
    val manualProficiencyLabel: String
    val shieldAcBonusLabel: String
    val instancesQuantityLabel: String
    val usesPerInstanceLabel: String
    val summaryAttack: String
    val summaryDamage: String
    val summaryType: String
    val summaryProperties: String
    val summaryRange: String
    val summaryReach: String
    val summaryExtraDamage: String
    val summaryTwoHanded: String
    val summaryBaseAc: String
    val summaryMaxDex: String
    val summaryUnlimited: String
    val summaryAcBonus: String
    val summaryAcShort: String
    val coinsTitle: String
    fun coinsCurrentLabel(amount: Int): String
    val spendButton: String
    val earnButton: String
    val setUpper: String
    val carryingCapacityTitle: String
    val carryingCapacityRowLabel: String
    val pushDragLiftRowLabel: String
    val strengthSizeRowLabel: String
    val overPushDragLiftWarning: String
    fun overCapacityWarning(reducedSpeed: String): String
    fun carryingCapacityRulesNote(reducedSpeed: String): String

    // Features
    val featuresTitle: String
    fun emptyFeatureCategory(categoryLower: String): String
    fun emptyFeaturesForClass(className: String): String
    fun classLevelShort(level: Int): String
    fun addCategoryUpper(categoryUpper: String): String
    val passiveTypeLabel: String
    val passiveShortLabel: String
    val rechargeLabel: String
    val usesDetailLabel: String
    val unlimitedLabel: String
    val unlimitedUsesLabel: String
    fun usesRemainingLabel(remaining: Int, max: Int, recharge: String): String
    val newFeatureTitle: String
    val editFeatureTitle: String
    val featureNameLabel: String
    val passiveCheckLabel: String
    val unlimitedUsesCheckLabel: String
    val baseUsesLabel: String
    val useScalingLabel: String
    val defaultFeatureName: String
    val featureCurrentValueMetaLabel: String

    // Spells
    val spellsTitle: String
    val notASpellcasterMessage: String
    val spellStatsTitle: String
    val classFieldLabel: String
    val casterTypeFieldLabel: String
    val abilityFieldLabel: String
    val spellAttackFieldLabel: String
    val spellDcFieldLabel: String
    val casterTypePreparedFull: String
    val casterTypePreparedHalf: String
    val casterTypeInnate: String
    val spellSlotsTitle: String
    val spellSlotsEditHint: String
    val spellSlotsViewHint: String
    fun spellSlotMaxShort(level: Int): String
    fun spellSlotLevel(level: Int): String
    val pactMagicTitle: String
    fun pactMagicSubtitle(slotLevel: Int, shortRestLabel: String): String
    val standardSlotsHeader: String
    val mysticArcanumTitle: String
    val mysticArcanumSubtitle: String
    val arcanumAvailableShort: String
    val arcanumUsedShort: String
    val knownSpellsTitle: String
    fun classSpellsTitle(classUpper: String): String
    val cantripsUpper: String
    val preparedShortUpper: String
    val preparedSpellsUpper: String
    val knownShortUpper: String
    val knownSpellsUpper: String
    fun overLimitMessage(excess: Int): String
    fun preparedBaseSubtitle(base: Int, bonusFormatted: String?, alwaysPreparedCount: Int): String
    fun alwaysKnownSubtitle(count: Int): String
    val noSpellsAdded: String
    fun noSpellsForClass(className: String): String
    val noLevelSelectedMessage: String
    val addSpellUpper: String
    fun addSpellForClassUpper(classUpper: String): String
    val tagAlwaysPrepared: String
    val tagAlwaysKnown: String
    val tagKnown: String
    val tagPrepared: String
    val newSpellTitle: String
    val editSpellTitle: String
    val casterClassLabel: String
    val levelFieldLabel: String
    val spellSchoolLabel: String
    val concentrationCheckLabel: String
    val ritualCheckLabel: String
    val alwaysPreparedCheckLabel: String
    val alwaysKnownCheckLabel: String
    val concentrationMetaLabel: String
    val statusMetaLabel: String
    val statusKnown: String
    val statusPrepared: String
    val statusAlwaysPrepared: String
    val statusAlwaysKnown: String
    val ritualSuffix: String
    val defaultSpellName: String
    fun defaultCasterClassName(index: Int): String

    // Companions
    val noCompanionTitle: String
    val noCompanionDescription: String
    val addCompanionFullUpper: String
    val addCompanionShortUpper: String
    val newCompanionTitle: String
    val editCompanionTitle: String
    val deleteCompanionTitle: String
    fun deleteCompanionMessage(name: String): String
    fun companionHpShort(current: Int, max: Int): String
    val companionHpDialogTitle: String
    val companionConditionsTitle: String
    fun companionConditionsHeader(count: Int): String
    val companionProfDialogTitle: String
    val companionNameLabel: String
    val companionRoleLabel: String
    val companionBaseAcLabel: String
    val weaponProficienciesUpper: String
    val armorProficienciesUpper: String
    val defaultCompanionName: String

    // Notes
    val campaignNotesTitle: String
    fun emptyNotesCategory(categoryLower: String): String
    val newNoteTitle: String
    val editNoteTitle: String
    val newCategoryOption: String
    val newCategoryNameLabel: String
    val defaultNoteTitle: String

    // Platform & PDF
    val pickPortraitDialogTitle: String
    val exportJsonDialogTitle: String
    val importJsonDialogTitle: String
    val exportPdfDialogTitle: String
    val jsonExportSuccess: String
    val jsonExportError: String
    val jsonImportError: String
    val fileTooLargeError: String
    val cannotOpenFileError: String
    val pdfExportSuccess: String
    fun pdfGenerateError(msg: String?): String
    fun pdfSaveError(msg: String?): String
    val pdfTemplateNotFoundError: String
    val pdfLanguagesPrefix: String
    val pdfWeaponsPrefix: String
    val pdfArmorsPrefix: String
    val pdfToolsPrefix: String
    val pdfCompanionPrefix: String
    val pdfSwimShort: String
    val pdfFlyShort: String
    val pdfAcShort: String
    val pdfHpShort: String
    val pdfSpeedShort: String
    val pdfProfShort: String
    val pdfSavingThrowsPrefix: String
    val pdfSkillsPrefix: String
    val pdfFeaturesPrefix: String

    // Spell compendium & legal attribution
    val addFromCompendiumUpper: String
    val spellCompendiumTitle: String
    fun compendiumSpellCount(count: Int): String
    val compendiumSearchPlaceholder: String
    val compendiumAllFilter: String
    val compendiumSourceLabel: String
    val compendiumClassFilterLabel: String
    val compendiumSchoolFilterLabel: String
    val compendiumNoMatches: String
    val compendiumAddedUpper: String
    val compendiumImportJsonUpper: String
    val compendiumExportTemplateUpper: String
    val compendiumBuiltInBadge: String
    val compendiumCustomBadge: String
    val compendiumDefaultCustomName: String
    fun compendiumImportedMessage(name: String, count: Int): String
    val compendiumInvalidJsonMessage: String
    fun compendiumDeletedMessage(name: String): String
    val compendiumDeleteTitle: String
    fun compendiumDeleteMessage(name: String): String
    val compendiumSectionTitle: String
    val compendiumSectionDescription: String
    val compendiumEmptyCustomNote: String
    val legalAttributionSectionTitle: String
    val legalAttributionSubtitle: String
    val legalAttributionText: String
    fun spellClassDisplayName(classKey: String): String

    // Character compendium (races, backgrounds, classes, subclasses)
    val raceLabel: String
    val backgroundLabel: String
    val backgroundPlaceholderLabel: String
    val subclassLabel: String
    val subclassPlaceholderLabel: String
    val customOptionLabel: String
    val noneOptionLabel: String
    val autoAddCompendiumFeaturesLabel: String
    fun compendiumRaceTraitsPreview(count: Int): String
    val racePickerTitle: String
    fun racePickerCount(count: Int): String
    val racePickerSearchPlaceholder: String
    val racePickerCustomUpper: String
    val racePickerSelectUpper: String
    val racePickerChangeUpper: String
    val racePickerNoResults: String
    val racePickerTraitsHeader: String
    val racePickerNoTraits: String
    val racePickerTapForDetails: String
    fun racePickerTraitCountShort(count: Int): String
    val backgroundPickerTitle: String
    fun backgroundPickerCount(count: Int): String
    val backgroundPickerSearchPlaceholder: String
    val backgroundPickerNoneUpper: String
    val backgroundPickerCustomUpper: String
    val backgroundPickerNoResults: String
    val backgroundPickerFeaturesHeader: String
    val backgroundPickerNoFeatures: String
    val backgroundPickerTapForDetails: String
    fun featurePoolOptionsCount(count: Int): String
    fun featurePoolCounterLabel(selected: Int, max: Int): String
    fun featurePoolRemainingHint(remaining: Int): String
    val featurePoolSearchPlaceholder: String
    fun featurePoolEligibleFilter(level: Int): String
    val featurePoolNoResults: String
    val featurePoolAddUpper: String
    val featurePoolRemoveUpper: String
    val featurePoolAddShortUpper: String
    val featurePoolRemoveShortUpper: String
    val classPickerTitle: String
    fun classPickerCount(count: Int): String
    val classPickerSearchPlaceholder: String
    val classPickerNoResults: String
    val classPickerTapForDetails: String
    val classPickerSpellcastingLabel: String
    val classPickerNonCaster: String
    val classPickerHalfCaster: String
    val classPickerPreparedCaster: String
    val classPickerKnownCaster: String
    fun classPickerSubclassAtLevelShort(level: Int): String
    fun classPickerChoicesSummary(names: String): String
    val classPickerFeaturesHeader: String
    val classPickerNoFeatures: String
    fun subclassPickerTitle(className: String): String
    fun subclassPickerCount(count: Int): String
    val subclassPickerNoneUpper: String
    val subclassPickerSearchPlaceholder: String
    val subclassPickerNoResults: String
    val subclassPickerTapForDetails: String
    val subclassPickerFeaturesHeader: String
    val subclassPickerNoFeatures: String
    val subclassPickerCustomTitle: String
    fun subclassPickerFeatureCountShort(count: Int): String
    val subclassBannerChangeUpper: String
    val subclassVariantDefaultLabel: String
    fun subclassVariantPickerTitle(label: String): String
    fun subclassVariantPickerCount(count: Int): String
    val subclassVariantSpellsHeader: String
    val subclassVariantExpandedHeader: String
    fun compendiumBackgroundFeaturesPreview(names: String): String
    fun compendiumClassFeaturesPreview(level: Int, classCount: Int, subclassCount: Int): String
    val characterCompendiumSectionTitle: String
    val characterCompendiumSectionDescription: String
    val characterCompendiumEmptyCustomNote: String
    val characterCompendiumDefaultCustomName: String
    fun characterCompendiumCounts(races: Int, backgrounds: Int, classes: Int): String
    fun characterCompendiumImportedMessage(name: String, count: Int): String
    val characterCompendiumInvalidJsonMessage: String

    // Equipment compendium
    val equipmentCompendiumTitle: String
    fun equipmentCompendiumCount(count: Int): String
    val equipmentCompendiumSearchPlaceholder: String
    val equipmentCompendiumNoMatches: String
    val equipmentCompendiumSectionTitle: String
    val equipmentCompendiumSectionDescription: String
    val equipmentCompendiumEmptyCustomNote: String
    val equipmentCompendiumDefaultCustomName: String
    fun equipmentCompendiumImportedMessage(name: String, count: Int): String
    val equipmentCompendiumInvalidJsonMessage: String
    fun equipmentCompendiumOwnedCount(count: Int): String
    val equipmentCostLabel: String

    // Compendiums master toggle
    val compendiumsMasterSectionTitle: String
    val compendiumsMasterToggleTitle: String
    val compendiumsMasterEnabledSubtitle: String
    val compendiumsMasterDisabledSubtitle: String
    val compendiumsMasterDescription: String
    val unifiedCompendiumImportButtonUpper: String
    val unifiedCompendiumImportHint: String
    val unifiedCompendiumInvalidMessage: String
    fun unifiedCompendiumBatchImportedMessage(spells: Int, characters: Int, equipment: Int, failed: Int): String
    val compendiumTemplatesLabel: String
    val compendiumCategorySpellsShort: String
    val compendiumCategoryCharacterShort: String
    val compendiumCategoryEquipmentShort: String

    // Feature level thresholds editor
    val featureThresholdsTitle: String
    val featureThresholdsHint: String
    val featureThresholdLevelShort: String
    val featureThresholdUsesShort: String
    val addThresholdUpper: String

    // Attunement tracker
    val attunementTitle: String
    fun attunementSlotsLabel(used: Int, max: Int): String
    fun attunementOverLimitWarning(excess: Int): String
    fun attunementArtificerNote(max: Int): String
    val attunementEmptyHint: String
    val requiresAttunementCheckLabel: String
    val attunedCheckLabel: String
    val attuneUpper: String
    val attunedUpper: String
    val attunementMetaLabel: String

    // Concentration & spell duration tracker
    val activeSpellsTitle: String
    val concentrationActiveLabel: String
    val noConcentrationActive: String
    val dropConcentrationUpper: String
    val concentrateUpper: String
    val trackSpellUpper: String
    val activeSpellUpper: String
    val replaceConcentrationTitle: String
    fun replaceConcentrationMessage(oldSpell: String, newSpell: String): String
    val replaceUpper: String
    fun concentrationDamageBanner(spellName: String, dc: Int): String
    val concentrationCheckTitle: String
    fun concentrationCheckMessage(damage: Int, spellName: String, dc: Int): String
    val concentrationKeptUpper: String
    val concentrationLostUpper: String
    val spellDurationLabel: String
    val advanceRoundShort: String
    val advanceOneMinShort: String
    val advanceTenMinShort: String
    val advanceOneHourShort: String
    fun roundsShort(n: Int): String
    fun minutesShort(n: Int): String
    fun hoursShort(n: Int): String
    fun daysShort(n: Int): String
    val noActiveSpellsHint: String

    // Non-proficient armor penalties
    fun armorPenaltyBanner(items: String): String
    val armorPenaltyNotProficient: String
    val armorPenaltyWeaponDisadv: String
    val armorPenaltySavesHint: String
    val armorPenaltySkillsHint: String
    fun armorPenaltySpellsBanner(items: String): String
    val disadvantageShortBadge: String
    val armorMinStrengthLabel: String
    val armorStealthDisadvCheckLabel: String
    val armorStealthDisadvShort: String
    fun armorMinStrengthMeta(req: Int): String
    fun armorMinStrengthPenalty(req: Int, speedDelta: String): String
    fun armorMinStrengthDwarfExempt(req: Int): String
    fun armorStealthSkillsHint(items: String): String
    fun armorStrSpeedPenaltyShort(speedDelta: String): String

    // Starting equipment & innate spells
    val applyStartingEquipmentCheckLabel: String
    val autoProficienciesHint: String
    val addInnateSpellUpper: String

    // Cast spell in details dialog
    val castSpellUpper: String
    val castRitualUpper: String
    val castAsRitualUpper: String
    val castSpellRitualOnlyHint: String
    val spellNotPreparedCannotCast: String
    fun castSlotShortLabel(slotLevel: Int): String
    fun castPactSlotShortLabel(slotLevel: Int): String
    fun castArcanumShortLabel(level: Int): String
    fun castSlotsRemainingLabel(remaining: Int): String
    val castSpellNoSlotsAvailable: String
    fun castSpellWillReplaceConcentration(oldSpell: String): String

    // Search & quick filters
    val searchSpellsPlaceholder: String
    val searchEquipmentPlaceholder: String
    val searchFeaturesPlaceholder: String
    val searchNotesPlaceholder: String
    val filterPreparedUpper: String
    val filterConcentrationUpper: String
    val filterRitualUpper: String
    val filterEquippedUpper: String
    val filterAttunementUpper: String
    val filterWithUsesUpper: String
    val noSearchMatches: String
    val clearFiltersUpper: String

    // Duplicate character & full backup
    val duplicateUpper: String
    fun duplicatedCharacterName(originalName: String): String
    val characterDuplicatedMessage: String
    val backupSectionTitle: String
    val backupSectionDescription: String
    fun backupSummaryCounts(characters: Int, compendiums: Int): String
    val backupExportUpper: String
    val backupRestoreUpper: String
    val backupRestoreConfirmTitle: String
    val backupRestoreConfirmMessage: String
    val backupInvalidMessage: String
    fun backupRestoredMessage(characters: Int, compendiums: Int): String

    // Status, senses & defenses dialog
    val statusUpper: String
    val statusDialogTitle: String
    val statusTabConditions: String
    val statusTabSenses: String
    val statusTabDefenses: String
    fun senseName(key: String): String
    fun conditionImmunityName(key: String): String
    val sensesAutoSectionTitle: String
    val sensesManualHint: String
    val sensesEmptyHint: String
    val damageResistancesTitle: String
    val damageImmunitiesTitle: String
    val damageVulnerabilitiesTitle: String
    val conditionImmunitiesTitle: String
    val autoFromCompendiumTag: String
    val defensesManualHint: String
    fun activeConditionsCountShort(count: Int): String

    // Auto-evolution, custom class & spell slot deltas
    val autoEvolutionSubtitleOn: String
    val autoEvolutionSubtitleOff: String
    val customClassUpper: String
    val customClassNotTrackedHint: String
    val customizeClassUpper: String
    val customizedBadgeUpper: String
    val resetDefaultsUpper: String
    val classCustomizeSectionTitle: String
    fun castingAbilityRemapHint(fromAbility: String, toAbility: String): String
    fun spellSlotBaseDelta(base: Int, bonusFormatted: String): String
    val resetSlotsBaseUpper: String

    // Automatic AC formulas & enriched PDF export
    val acBreakdownSectionTitle: String
    fun acBlockedByArmor(label: String): String
    fun acBlockedByShield(label: String): String
    fun acBlockedByAttunement(label: String): String
    val attunementRequiredForMagicHint: String
    val acShieldBonusLabel: String
    val pdfSensesPrefix: String
    val pdfResistancesPrefix: String
    val pdfImmunitiesPrefix: String
    val pdfVulnerabilitiesPrefix: String
    val pdfConditionImmunitiesPrefix: String
    val pdfConditionsPrefix: String
    val pdfPassiveInsightShort: String
    val pdfPassiveInvestigationShort: String
    val pdfAttunementPrefix: String
    val pdfArmorPenaltyPrefix: String
    val pdfStealthDisadvShort: String
    val pdfAcFormulaPrefix: String
    val pdfNotesPrefix: String

    // Wearable slots & passive item bonuses
    val wearableSlotLabel: String
    val wearableEquippedCheckLabel: String
    val passiveBonusesSectionTitle: String
    val passiveAcBonusLabel: String
    val passiveAcUnarmoredOnlyLabel: String
    val passiveUnarmoredAcBaseLabel: String
    val passiveAllSavesBonusLabel: String
    val passiveAllChecksBonusLabel: String
    val passiveMinScoreShort: String
    val passiveAllSavesShort: String
    val passiveAllChecksShort: String

    // Jack of All Trades, Powerful Build, Fighting Styles, Rechargeable Charges
    fun jackOfAllTradesBanner(bonus: Int): String
    val powerfulBuildBadge: String
    val fightingStylesActiveTitle: String
    fun fightingStyleName(styleId: String): String
    fun fightingStyleInactiveReason(reasonKey: String): String
    fun fightingStyleUnarmedDetail(die: String, handsFree: Boolean): String
    fun fightingStyleThrownHint(bonus: Int): String
    val acBlockedNoArmorHint: String
    val acBlockedHeavyOrShieldHint: String
    val chargesSectionTitle: String
    val maxChargesLabel: String
    val chargeRechargeLabel: String
    val chargeRechargeFormulaLabel: String
    fun chargeRechargeName(key: String): String
    fun chargesCounterLabel(remaining: Int, max: Int): String

    // Equipment compendium advanced filters
    val equipmentFilterCategoryLabel: String
    val equipmentFilterAttackTypeLabel: String
    val equipmentFilterMagicLabel: String
    val equipmentFilterStandardOption: String
    val equipmentFilterMagicOption: String
    val equipmentFilterAttunementLabel: String
    val equipmentFilterRequiresAttunementOption: String
    val equipmentFilterNoAttunementOption: String
    val equipmentFilterPropertiesLabel: String
    fun weaponPropertyFilterName(key: String): String
    fun consumableSubcategoryName(key: String): String
    val weaponManualOverrideHint: String
    val resetAutoUpper: String
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.ITALIAN -> StringsIt
    AppLanguage.ENGLISH -> StringsEn
}

val LocalStrings = staticCompositionLocalOf<AppStrings> { StringsEn }
