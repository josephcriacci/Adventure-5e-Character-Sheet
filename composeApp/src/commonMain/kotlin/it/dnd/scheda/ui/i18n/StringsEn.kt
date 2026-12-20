package it.dnd.scheda.ui.i18n

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.ConditionInfo
import java.util.Locale

object StringsEn : AppStrings {
    override val language: AppLanguage = AppLanguage.ENGLISH

    private val skillNamesList = listOf(
        "Acrobatics", "Animal Handling", "Arcana", "Athletics", "Stealth",
        "Investigation", "Deception", "Intimidation", "Performance", "Insight",
        "Medicine", "Nature", "Perception", "Persuasion", "Sleight of Hand",
        "Religion", "Survival", "History"
    )

    override fun abilityName(keyOrName: String): String = when (keyOrName.trim().lowercase(Locale.ROOT)) {
        "str", "strength", "for", "forza" -> "Strength"
        "dex", "dexterity", "des", "destrezza" -> "Dexterity"
        "con", "constitution", "cos", "costituzione" -> "Constitution"
        "int", "intelligence", "intelligenza" -> "Intelligence"
        "wis", "wisdom", "sag", "saggezza" -> "Wisdom"
        "cha", "charisma", "car", "carisma" -> "Charisma"
        else -> keyOrName
    }

    override fun abilityShort(key: String): String = when (key.trim().lowercase(Locale.ROOT)) {
        "str", "for" -> "STR"
        "dex", "des" -> "DEX"
        "con", "cos" -> "CON"
        "int" -> "INT"
        "wis", "sag" -> "WIS"
        "cha", "car" -> "CHA"
        else -> key.uppercase(locale)
    }

    override fun skillName(index: Int): String = skillNamesList.getOrElse(index) { "" }

    override fun equipmentTypeName(key: String): String = when (key) {
        "Weapon" -> "Weapon"
        "Armor" -> "Armor"
        "Shield" -> "Shield"
        "Wearable" -> "Wearable"
        "Consumable" -> "Consumable"
        "Other" -> "Other"
        else -> key
    }

    override fun wearableSlotName(slotKey: String): String = when (slotKey) {
        "Armor" -> "Armor"
        "Shield" -> "Shields"
        "Ring" -> "Rings"
        "Head" -> "Head"
        "Neck" -> "Neck"
        "Cloak" -> "Cloaks"
        "Hands" -> "Hands"
        "Feet" -> "Feet"
        "Waist" -> "Waist"
        "Body" -> "Body"
        else -> "Other"
    }

    override fun weaponCategoryName(key: String): String = when (key) {
        "Simple" -> "Simple"
        "Martial" -> "Martial"
        else -> key
    }

    override fun weaponTypeName(key: String): String = when (key) {
        "Melee" -> "Melee"
        "Ranged" -> "Ranged"
        else -> key
    }

    override fun armorCategoryName(key: String): String = when (key) {
        "Light" -> "Light"
        "Medium" -> "Medium"
        "Heavy" -> "Heavy"
        "Special" -> "Special"
        "Shield" -> "Shield"
        "Shields" -> "Shields"
        else -> key
    }

    override fun armorProficiencyName(key: String): String = when (key) {
        "Light" -> "Light"
        "Medium" -> "Medium"
        "Heavy" -> "Heavy"
        "Shields" -> "Shields"
        else -> key
    }

    override fun damageTypeName(key: String): String = when (key) {
        "None" -> "None"
        "Bludgeoning" -> "Bludgeoning"
        "Slashing" -> "Slashing"
        "Piercing" -> "Piercing"
        "Acid" -> "Acid"
        "Cold" -> "Cold"
        "Fire" -> "Fire"
        "Force" -> "Force"
        "Lightning" -> "Lightning"
        "Necrotic" -> "Necrotic"
        "Poison" -> "Poison"
        "Psychic" -> "Psychic"
        "Radiant" -> "Radiant"
        "Thunder" -> "Thunder"
        else -> key
    }

    override fun spellSchoolName(key: String): String = when (key) {
        "Abjuration" -> "Abjuration"
        "Enchantment" -> "Enchantment"
        "Divination" -> "Divination"
        "Conjuration" -> "Conjuration"
        "Illusion" -> "Illusion"
        "Evocation" -> "Evocation"
        "Necromancy" -> "Necromancy"
        "Transmutation" -> "Transmutation"
        else -> key
    }

    override fun spellLevelLabel(level: Int): String = when (level) {
        0 -> "Cantrip"
        1 -> "1st level"
        2 -> "2nd level"
        3 -> "3rd level"
        else -> "${level}th level"
    }

    override fun rechargeName(key: String): String = when (key) {
        "Short Rest" -> "Short Rest"
        "Long Rest" -> "Long Rest"
        "Never" -> "Never"
        else -> key
    }

    override fun featureCategoryName(key: String): String = when (key) {
        "Class Feature" -> "Class Feature"
        "Racial Trait" -> "Racial Trait"
        "Misc" -> "Misc"
        else -> key
    }

    override fun featureCategoryShort(key: String): String = when (key) {
        "Class Feature" -> "Class"
        "Racial Trait" -> "Racial"
        else -> key
    }

    override fun featureUseScalingLabel(key: String, useClassLevel: Boolean): String = when (key) {
        "none" -> "None (fixed value only)"
        "proficiency", "pb" -> "+ Proficiency bonus"
        "proficiency_x2", "pb_x2" -> "+ 2 × Proficiency bonus"
        "str" -> "+ Strength"
        "dex" -> "+ Dexterity"
        "con" -> "+ Constitution"
        "int" -> "+ Intelligence"
        "wis" -> "+ Wisdom"
        "cha" -> "+ Charisma"
        "level" -> if (useClassLevel) "+ Class level" else "+ Character level"
        "half_level" -> if (useClassLevel) "+ Half class level (rounded down)" else "+ Half character level (rounded down)"
        "half_level_up" -> if (useClassLevel) "+ Half class level (rounded up)" else "+ Half character level (rounded up)"
        "level_x5" -> if (useClassLevel) "+ 5 × Class level" else "+ 5 × Character level"
        "thresholds" -> if (useClassLevel) "By class level thresholds" else "By character level thresholds"
        else -> key
    }

    override fun creatureSizeName(key: String): String = when (key) {
        "Tiny" -> "Tiny"
        "Small" -> "Small"
        "Medium" -> "Medium"
        "Large" -> "Large"
        "Huge" -> "Huge"
        "Gargantuan" -> "Gargantuan"
        else -> key
    }

    override fun coinName(key: String): String = when (key) {
        "bronze" -> "Copper"
        "silver" -> "Silver"
        "electrum" -> "Electrum"
        "gold" -> "Gold"
        "platinum" -> "Platinum"
        else -> key
    }

    override fun speedLabel(mode: Int): String = when (mode) {
        0 -> "SPEED · WALK"
        1 -> "SPEED · SWIM"
        2 -> "SPEED · CLIMB"
        else -> "SPEED · FLY"
    }

    override fun noteCategoryName(key: String): String = when (key) {
        "General" -> "General"
        "Quests" -> "Quests"
        "NPCs" -> "NPCs"
        "Locations" -> "Locations"
        "History & Lore" -> "History & Lore"
        "Clues & Items" -> "Clues & Items"
        else -> key
    }

    override val conditions: List<ConditionInfo> = listOf(
        ConditionInfo(
            key = "Blinded",
            name = "Blinded",
            effect = "• A blinded creature can't see and automatically fails any ability check that requires sight.\n" +
                "• Attack rolls against the creature have advantage, and the creature's attack rolls have disadvantage."
        ),
        ConditionInfo(
            key = "Charmed",
            name = "Charmed",
            effect = "• A charmed creature can't attack the charmer or target the charmer with harmful abilities or magical effects.\n" +
                "• The charmer has advantage on any ability check to interact socially with the creature."
        ),
        ConditionInfo(
            key = "Grappled",
            name = "Grappled",
            effect = "• A grappled creature's speed becomes 0, and it can't benefit from any bonus to its speed.\n" +
                "• The condition ends if the grappler is incapacitated.\n" +
                "• The condition also ends if an effect removes the grappled creature from the reach of the grappler or grappling effect, such as when a creature is hurled away by the thunderwave spell."
        ),
        ConditionInfo(
            key = "Deafened",
            name = "Deafened",
            effect = "• A deafened creature can't hear and automatically fails any ability check that requires hearing."
        ),
        ConditionInfo(
            key = "Poisoned",
            name = "Poisoned",
            effect = "• A poisoned creature has disadvantage on attack rolls and ability checks."
        ),
        ConditionInfo(
            key = "Incapacitated",
            name = "Incapacitated",
            effect = "• An incapacitated creature can't take actions or reactions."
        ),
        ConditionInfo(
            key = "Exhaustion",
            name = "Exhaustion",
            effect = "Some special abilities and environmental hazards, such as starvation and the long-term effects of freezing or scorching temperatures, can lead to a special condition called exhaustion. Exhaustion is measured in six levels. An effect can give a creature one or more levels of exhaustion, as specified in the effect's description.\n\n" +
                "• Level 1: Disadvantage on ability checks.\n" +
                "• Level 2: Speed halved.\n" +
                "• Level 3: Disadvantage on attack rolls and saving throws.\n" +
                "• Level 4: Hit point maximum halved.\n" +
                "• Level 5: Speed reduced to 0.\n" +
                "• Level 6: Death.\n\n" +
                "If an already exhausted creature suffers another effect that causes exhaustion, its current level of exhaustion increases by the amount specified in the effect's description.\n\n" +
                "A creature suffers the effect of its current level of exhaustion as well as all lower levels. For example, a creature suffering level 2 exhaustion has its speed halved and has disadvantage on ability checks.\n\n" +
                "An effect that removes exhaustion reduces its level as specified in the effect's description, with all exhaustion effects ending if a creature's exhaustion level is reduced below 1.\n\n" +
                "Finishing a long rest reduces a creature's exhaustion level by 1, provided that the creature has also ingested some food and drink."
        ),
        ConditionInfo(
            key = "Invisible",
            name = "Invisible",
            effect = "• An invisible creature is impossible to see without the aid of magic or a special sense. For the purpose of hiding, the creature is heavily obscured. The creature's location can be detected by any noise it makes or any tracks it leaves.\n" +
                "• Attack rolls against the creature have disadvantage, and the creature's attack rolls have advantage."
        ),
        ConditionInfo(
            key = "Paralyzed",
            name = "Paralyzed",
            effect = "• A paralyzed creature is incapacitated and can't move or speak.\n" +
                "• The creature automatically fails Strength and Dexterity saving throws.\n" +
                "• Attack rolls against the creature have advantage.\n" +
                "• Any attack that hits the creature is a critical hit if the attacker is within 5 feet of the creature."
        ),
        ConditionInfo(
            key = "Petrified",
            name = "Petrified",
            effect = "• A petrified creature is transformed, along with any nonmagical object it is wearing or carrying, into a solid inanimate substance (usually stone). Its weight increases by a factor of ten, and it ceases aging.\n" +
                "• The creature is incapacitated, can't move or speak, and is unaware of its surroundings.\n" +
                "• Attack rolls against the creature have advantage.\n" +
                "• The creature automatically fails Strength and Dexterity saving throws.\n" +
                "• The creature has resistance to all damage.\n" +
                "• The creature is immune to poison and disease, although a poison or disease already in its system is suspended, not neutralized."
        ),
        ConditionInfo(
            key = "Unconscious",
            name = "Unconscious",
            effect = "• An unconscious creature is incapacitated, can't move or speak, and is unaware of its surroundings.\n" +
                "• The creature drops whatever it's holding and falls prone.\n" +
                "• The creature automatically fails Strength and Dexterity saving throws.\n" +
                "• Attack rolls against the creature have advantage.\n" +
                "• Any attack that hits the creature is a critical hit if the attacker is within 5 feet of the creature."
        ),
        ConditionInfo(
            key = "Prone",
            name = "Prone",
            effect = "• A prone creature's only movement option is to crawl, unless it stands up and thereby ends the condition.\n" +
                "• The creature has disadvantage on attack rolls.\n" +
                "• An attack roll against the creature has advantage if the attacker is within 5 feet of the creature. Otherwise, the attack roll has disadvantage."
        ),
        ConditionInfo(
            key = "Frightened",
            name = "Frightened",
            effect = "• A frightened creature has disadvantage on ability checks and attack rolls while the source of its fear is within line of sight.\n" +
                "• The creature can't willingly move closer to the source of its fear."
        ),
        ConditionInfo(
            key = "Stunned",
            name = "Stunned",
            effect = "• A stunned creature is incapacitated, can't move, and can speak only falteringly.\n" +
                "• The creature automatically fails Strength and Dexterity saving throws.\n" +
                "• Attack rolls against the creature have advantage."
        ),
        ConditionInfo(
            key = "Restrained",
            name = "Restrained",
            effect = "• A restrained creature's speed becomes 0, and it can't benefit from any bonus to its speed.\n" +
                "• Attack rolls against the creature have advantage, and the creature's attack rolls have disadvantage.\n" +
                "• The creature has disadvantage on Dexterity saving throws."
        )
    )

    override fun distanceUnitLabel(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "Cells"
        DistanceUnit.METERS -> "Meters"
        DistanceUnit.FEET -> "Feet"
    }

    override fun distanceUnitShort(unit: DistanceUnit, singular: Boolean): String = when (unit) {
        DistanceUnit.CELLS -> if (singular) "cell" else "cells"
        DistanceUnit.METERS -> "m"
        DistanceUnit.FEET -> "ft"
    }

    override fun weightUnitLabel(unit: WeightUnit): String = when (unit) {
        WeightUnit.POUNDS -> "Pounds"
        WeightUnit.KILOGRAMS -> "Kilograms"
    }

    override fun weightUnitShort(unit: WeightUnit): String = when (unit) {
        WeightUnit.POUNDS -> "lb"
        WeightUnit.KILOGRAMS -> "kg"
    }

    override val casterTypeLabels = listOf("None", "Prepared Spellcaster", "Known Spellcaster")
    override val preparedCasterProgressionLabels = listOf(
        "Full Caster (up to 9th level)",
        "Half Caster (up to 5th level)"
    )
    override val dexCapNone = "No limit"

    // Common UI
    override val appBrandSubtitle = "ADVENTURE • 5E 2014"
    override val backToCharacters = "‹ CHARACTERS"
    override val edit = "Edit"
    override val editUpper = "EDIT"
    override val saveUpper = "SAVE"
    override val cancelUpper = "CANCEL"
    override val delete = "Delete"
    override val deleteUpper = "DELETE"
    override val closeUpper = "CLOSE"
    override val okUpper = "OK"
    override val addUpper = "+ ADD"
    override val yes = "Yes"
    override val no = "No"
    override val showAll = "Show all"
    override val description = "Description"
    override val name = "Name"
    override val title = "Title"
    override val category = "Category"
    override val type = "Type"
    override val quantity = "Quantity"
    override val portraitContentDescription = "Character portrait"

    // Character list screen
    override val yourCharactersTitle = "Your Characters"
    override val optionsButton = "⚙ OPTIONS"
    override val savedOnDeviceSubtitle = "Character sheets saved on this device."
    override val newCharacterShort = "+ NEW"
    override val newCharacterFull = "+ NEW CHARACTER"
    override val importJsonButton = "IMPORT JSON"
    override val invalidJsonMessage = "Invalid JSON file or unsupported format."
    override val characterImportedMessage = "Character imported."
    override val noSheetTitle = "NO SHEETS"
    override val noSheetEmptyText = "Create a character to get started."
    override val defaultNewCharacterName = "New Character"
    override val defaultCharacterFallbackName = "Character"
    override fun levelLabel(level: Int) = "Level $level"
    override val openUpper = "OPEN"
    override val exportJsonShort = "JSON"
    override val exportJsonFull = "EXPORT JSON"
    override val exportPdfShort = "PDF"
    override val exportPdfFull = "EXPORT PDF"
    override val deleteCharacterTitle = "Delete character"
    override fun deleteCharacterMessage(name: String) = "Delete \"$name\" and its character sheet?"

    // Options screen
    override val optionsTitle = "Options"
    override val optionsSubtitle = "Global character sheet preferences."
    override val languageSectionTitle = "LANGUAGE"
    override val languageSectionDescription = "Choose the interface language. Exported JSON files use a universal standard format compatible with any language."
    override val distanceUnitSectionTitle = "DISTANCE UNIT"
    override val distanceUnitSectionDescription = "Choose how to display and enter speeds, reach, and ranges. Internally all values are stored in cells (1 cell = 5 ft = 1.5 m)."
    override fun distanceUnitExample(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "E.g. standard speed: 6 cells · reach: 1 cell"
        DistanceUnit.METERS -> "E.g. standard speed: 9 m · reach: 1.5 m"
        DistanceUnit.FEET -> "E.g. standard speed: 30 ft · reach: 5 ft"
    }
    override val weightUnitSectionTitle = "WEIGHT UNIT"
    override val weightUnitSectionDescription = "Choose how to display and enter item weights. Internally all weights are stored in pounds using D&D conversion (1 kg = 2 lb)."
    override fun weightUnitExample(unit: WeightUnit): String = when (unit) {
        WeightUnit.POUNDS -> "E.g. longsword: 3 lb · plate armor: 65 lb"
        WeightUnit.KILOGRAMS -> "E.g. longsword: 1.5 kg · plate armor: 32.5 kg"
    }

    // Tabs & Header
    override val tabCharacter = "Character"
    override val tabEquipment = "Equipment"
    override val tabFeatures = "Features"
    override val tabSpells = "Spells"
    override val tabCompanions = "Companions"
    override val tabNotes = "Notes"
    override fun noClassLevel(level: Int) = "No class $level"

    // Combat stats, abilities, saves, skills & dialogs
    override val hitPointsUpper = "HIT POINTS"
    override val tempSuffix = "TEMP"
    override val armorClassTwoLines = "ARMOR\nCLASS"
    override fun baseAcShort(base: Int) = "Base $base"
    override val initiativeUpper = "INITIATIVE"
    override val passivePerceptionTwoLines = "PASSIVE\nPERCEPTION"
    override fun passiveSenseTwoLines(mode: Int) = when (mode) {
        0 -> "PASSIVE\nPERCEPTION"
        1 -> "PASSIVE\nINSIGHT"
        else -> "PASSIVE\nINVESTIGATION"
    }
    override val passivePerceptionShortTwoLines = "PASSIVE\nPERC."
    override val conditionsUpper = "CONDITIONS"
    override val proficiencyBonusTwoLines = "PROFICIENCY\nBONUS"
    override val proficiencyShortUpper = "PROF."
    override val inspirationUpper = "INSPIRATION"
    override val abilitiesTitle = "ABILITY SCORES"
    override val savingThrowsTitle = "SAVING THROWS"
    override val skillsTitle = "SKILLS"
    override val skillsEditHint = "Tap the indicator to cycle: ☆ None · ½ Half · ★ Proficient · ★★ Expertise"
    override val hpDialogTitle = "Hit Points"
    override fun hpCurrentLabel(current: Int, max: Int) = "Current: $current / $max"
    override fun hpTempLabel(temp: Int) = "Temporary: $temp"
    override val damageButton = "DAMAGE (−)"
    override val healButton = "HEAL (+)"
    override val addTempHpButton = "SET TEMPORARY HP"
    override val setTempHpButton = "SET TEMPORARY HP"
    override val clearTempHpButton = "CLEAR TEMPORARY HP"
    override val tempAcDialogTitle = "Temporary AC Modifier"
    override fun tempAcSummary(base: Int, total: Int) = "Base AC: $base  ·  Total AC: $total"
    override val tempAcModifierLabel = "Temporary modifier"
    override val quickEffectsUpper = "QUICK EFFECTS"
    override val quickShieldOfFaithLabel = "+2 Shield of Faith"
    override val quickShieldOfFaithNote = "Shield of Faith"
    override val quickHalfCoverLabel = "+2 Half Cover"
    override val quickHalfCoverNote = "Half Cover"
    override val quickShieldSpellLabel = "+5 Shield"
    override val quickShieldSpellNote = "Shield"
    override val resetZeroButton = "Reset (0)"
    override val tempAcNoteLabelFull = "Note (optional, e.g. Shield of Faith)"
    override val tempAcNoteLabelSimple = "Note (optional)"
    override fun tempAbilityDialogTitle(abilityName: String) = "Temporary $abilityName Modifier"
    override fun tempAbilitySummary(base: Int, total: Int, formattedMod: String) =
        "Base: $base  ·  Total: $total ($formattedMod)"
    override fun baseStatShort(base: Int) = "Base $base"
    override val tempAbilityNoteLabel = "Note (optional, e.g. Belt of Giant Strength)"
    override val conditionsDialogTitle = "Conditions"
    override fun conditionsCharacterHeader(count: Int) = "Select active conditions on the character ($count):"
    override val conditionActiveSubtitle = "Active condition"
    override val conditionDefaultSubtitle = "Condition · D&D 5e 2014"
    override val extraInitiativeDialogTitle = "Extra Initiative Bonus (beyond DEX)"
    override val proficiencyBonusDialogTitle = "Proficiency Bonus"
    override fun movementSpeedsDialogTitle(unitLabelLower: String) = "Movement speeds ($unitLabelLower)"
    override fun groundSpeedLabel(unitShort: String) = "Walking speed ($unitShort)"
    override fun swimSpeedLabel(unitShort: String) = "Swimming speed ($unitShort)"
    override fun swimSpeedFullLabel(unitShort: String) = "Swimming speed ($unitShort)"
    override fun climbSpeedLabel(unitShort: String) = "Climbing speed ($unitShort)"
    override fun flySpeedLabel(unitShort: String) = "Flying speed ($unitShort)"
    override val autoSpeedsCardTitle = "SPEEDS (AUTO)"
    override val speedBonusesButtonUpper = "BONUSES"
    override val speedBonusesHideUpper = "HIDE"
    override fun extraWalkBonusLabel(unitShort: String) = "Extra walking bonus ($unitShort)"
    override fun extraSwimBonusLabel(unitShort: String) = "Extra swimming bonus ($unitShort)"
    override fun extraClimbBonusLabel(unitShort: String) = "Extra climbing bonus ($unitShort)"
    override fun extraFlyBonusLabel(unitShort: String) = "Extra flying bonus ($unitShort)"
    override fun speedBlockedByArmor(restriction: String) = when (restriction) {
        "unarmored" -> "inactive (armor/shield)"
        "no_heavy" -> "inactive (heavy armor)"
        "no_medium_heavy" -> "inactive (medium/heavy armor)"
        else -> "inactive"
    }
    override val speedEqualWalkShort = "= walk"
    override val deathSavesTitle = "DEATH SAVING THROWS"
    override val deathSaveSuccessesLabel = "Successes"
    override val deathSaveFailuresLabel = "Failures"
    override val deathSaveStabilizedBadge = "STABILIZED"
    override val deathSaveDeadBadge = "DEAD"
    override val resetUpper = "RESET"
    override val exhaustionLevelTitle = "Exhaustion Level"
    override fun exhaustionShortBadge(level: Int) = "Exh. $level"
    override fun exhaustionEffect(level: Int) = when (level) {
        1 -> "1: Disadvantage on ability checks"
        2 -> "2: Speed halved"
        3 -> "3: Disadvantage on attack rolls and saving throws"
        4 -> "4: Hit point maximum halved"
        5 -> "5: Speed reduced to 0"
        6 -> "6: Death"
        else -> ""
    }
    override val exhaustionDisadvChecksHint = "Disadvantage on ability checks (Exhaustion 1+)"
    override val exhaustionDisadvAttacksSavesHint = "Disadvantage on saving throws (Exhaustion 3+)"
    override fun exhaustionHalfHpShort(level: Int) = "Exh. $level (½ HP)"
    override val exhaustionHalfSpeedShort = "½ Exhaustion"
    override val exhaustionZeroSpeedShort = "0 Exhaustion 5+"
    override fun autoInitiativeNote(summary: String) = "Auto bonuses included: $summary"

    // Rests
    override val restsTitle = "RESTS"
    override fun shortRestsAvailable(remaining: Int, max: Int) = "Short rests available: $remaining / $max"
    override fun hitDiceAvailable(summary: String) = "Hit dice available: $summary"
    override val shortRestButton = "Short Rest"
    override val longRestButton = "Long Rest"
    override fun restsHelpText(maxShortRests: Int) =
        "You can take a number of short rests equal to your total level ($maxShortRests). During a short rest you can choose how many hit dice of each type to spend; rolls and hit points are updated manually. Short rests and hit dice recharge on a long rest."
    override val noShortRestsTitle = "No short rests left"
    override fun noShortRestsMessage(maxShortRests: Int) =
        "You have already used all $maxShortRests short rests available for your character's total level. Take a long rest to recharge them."
    override val shortRestDialogTitle = "Short Rest"
    override val shortRestDialogDescription =
        "Features that recharge on a short rest will be restored. Choose how many hit dice to spend (leave at 0 to spend none); the app will not roll dice or modify hit points."
    override fun hitDiceToSpend(selected: Int) = "Hit dice to spend (selected: $selected):"
    override fun hitDiceAvailableDetail(available: Int, dieSize: Int, total: Int) =
        "Available: ${available}d${dieSize} (of $total)"
    override val noHitDiceAvailable = "No hit dice available to spend."
    override val longRestConfirmTitle = "Confirm long rest"
    override val longRestConfirmMessage =
        "Take a long rest? Hit points, spell slots, features, short rests, and all hit dice will be restored."
    override val restUpper = "REST"

    // Proficiencies & languages
    override val languagesAndProficienciesTitle = "LANGUAGES & PROFICIENCIES"
    override val languagesUpper = "LANGUAGES"
    override val weaponsUpper = "WEAPONS"
    override val armorsAndShieldsUpper = "ARMOR & SHIELDS"
    override val toolsUpper = "TOOLS"
    override val noLanguagesAdded = "No languages added"
    override val noWeaponProficiencies = "No weapon proficiencies"
    override val noArmorProficiencies = "No armor or shield proficiencies"
    override val noToolsAdded = "No tools added"
    override val languagesPlaceholder = "E.g. Common, Elvish, Draconic"
    override val toolsPlaceholder = "E.g. Thieves' Tools, Lute"
    override val toolProficiencyLevelLabel = "Proficiency level"
    override val toolAbilityLabel = "Ability (optional)"
    override val toolAbilityNoneOption = "None"
    override fun toolProficiencyLevelName(level: Int): String = when (level) {
        1 -> "½ Half proficiency"
        2 -> "★ Proficiency"
        3 -> "★★ Expertise"
        else -> "☆ None"
    }
    override val specificWeaponsTitle = "SPECIFIC WEAPONS (OPTIONAL)"
    override val specificWeaponsPlaceholder = "E.g. Shortsword, Rapier, Hand Crossbow"
    override val specificArmorsTitle = "SPECIFIC ARMOR OR SHIELDS (OPTIONAL)"
    override val specificArmorsPlaceholder = "E.g. Chain Shirt, Tower Shield"

    // Edit character profile
    override val editProfileDialogTitle = "Character Sheet"
    override val choosePhotoUpper = "CHOOSE PHOTO"
    override val removePhotoUpper = "REMOVE PHOTO"
    override val characterNameLabel = "Character name"
    override val racePlaceholderLabel = "Race (e.g. Human, High Elf, Dwarf)"
    override val sizeLabel = "Size"
    override val hitDiceAndClassesUpper = "HIT DICE & CLASSES"
    override fun totalLevelLabel(level: Int) = "Total level: $level"
    override fun classIndexHeader(index: Int) = "CLASS ${index + 1}"
    override val removeLabel = "Remove"
    override val associatedClassLabel = "Class name (e.g. Wizard, Bard, Rogue)"
    override val hitDieTypeLabel = "Hit die type"
    override val hitDieCountLabel = "Number of hit dice (class levels)"
    override val casterTypeLabel = "Spellcaster type"
    override val castingAbilityLabel = "Spellcasting ability"
    override val casterProgressionLabel = "Spellcaster progression"
    override val addClassButton = "+ Add hit die / class"
    override val maxHpLabel = "Maximum hit points"
    override val hasCompanionsCheckLabel = "Has familiar, companion, or mount"

    // Equipment, coins, carrying capacity
    override val equipmentTitle = "EQUIPMENT"
    override val equipmentTabWeapons = "Weapons"
    override val equipmentTabDefense = "Wearables"
    override val equipmentTabConsumables = "Consum."
    override val equipmentTabMisc = "Misc"
    override fun totalEquipmentWeight(formatted: String) = "Total equipment weight: $formatted"
    override val emptyWeapons = "No weapons"
    override val emptyDefense = "No wearable items"
    override val emptyConsumables = "No consumables"
    override val emptyMisc = "No misc items"
    override val addWeaponUpper = "+ ADD WEAPON"
    override val addDefenseUpper = "+ ADD WEARABLE"
    override val addConsumableUpper = "+ ADD CONSUMABLE"
    override val addMiscUpper = "+ ADD MISC"
    override fun usesLabel(total: Int) = "Uses: $total"
    override val useUpper = "USE"
    override fun proficiencyLabel(proficient: Boolean) = "Proficiency: ${if (proficient) "★ Yes" else "No"}"
    override fun weightUpperLabel(formatted: String) = "WEIGHT: $formatted"
    override fun consumableMeta(qty: Int, usesPerUnit: Int, weight: String) =
        "Count: $qty  ·  Uses/item: $usesPerUnit  ·  Weight: $weight"
    override fun otherMeta(weight: String, qty: Int) = "Weight: $weight  ·  Quantity: $qty"
    override val detailWeight = "Weight"
    override val detailInstances = "Count"
    override val detailUsesPerInstance = "Uses/item"
    override val detailUsesRemaining = "Uses remaining"
    override val newItemTitle = "New item"
    override val editItemTitle = "Edit item"
    override fun unitWeightLabel(unitShort: String) = "Unit weight ($unitShort)"
    override val weaponCategoryLabel = "Category"
    override val attackTypeLabel = "Attack type"
    override val twoHandedCheckLabel = "Two-handed weapon"
    override val manualWeaponProfLabel = "Manual proficiency with this weapon"
    override val weaponPropertiesLabel = "Properties (e.g. Light, Finesse)"
    override fun reachLabel(unitShort: String, example: String) = "Reach in $unitShort ($example)"
    override fun rangeLabel(unitShort: String, example: String) = "Range in $unitShort ($example)"
    override fun reachExample(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "e.g. 1 or 2"
        DistanceUnit.METERS -> "e.g. 1.5 or 3"
        DistanceUnit.FEET -> "e.g. 5 or 10"
    }
    override fun rangeExample(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "e.g. 16/64"
        DistanceUnit.METERS -> "e.g. 24/96"
        DistanceUnit.FEET -> "e.g. 80/320"
    }
    override val damageDiceLabel = "Damage dice (e.g. 1d8)"
    override val attackAbilityLabel = "Attack roll ability"
    override val damageAbilityLabel = "Damage ability"
    override val damageTypeLabel = "Damage type"
    override val attackBonusLabel = "Attack bonus"
    override val damageBonusLabel = "Damage bonus"
    override val extraDamagesTitle = "Extra damage"
    override val extraDiceLabel = "Extra dice (e.g. 1d6)"
    override val extraDamageTypeLabel = "Extra damage type"
    override val removeExtraDamageLabel = "Remove extra damage"
    override val addExtraDamageLabel = "+ Add extra damage"
    override val armorCategoryLabel = "Armor category"
    override val specialArmorAbilityLabel = "AC ability (10 + Ability + DEX)"
    override val armorBaseLabel = "Base armor AC"
    override val maxDexBonusLabel = "Max DEX bonus"
    override val extraAcBonusLabel = "Additional AC bonus"
    override val equippedLabel = "Equipped"
    override val equippedShieldLabel = "Equipped"
    override val manualProficiencyLabel = "Manual proficiency"
    override val shieldAcBonusLabel = "Shield AC bonus (e.g. 2)"
    override val instancesQuantityLabel = "Count (quantity)"
    override val usesPerInstanceLabel = "Uses per item"
    override val summaryAttack = "Attack"
    override val summaryDamage = "Damage"
    override val summaryType = "Type"
    override val summaryProperties = "Properties"
    override val summaryRange = "Range"
    override val summaryReach = "Reach"
    override val summaryExtraDamage = "Extra damage"
    override val summaryTwoHanded = "Two-handed"
    override val summaryBaseAc = "Base AC"
    override val summaryMaxDex = "Max DEX"
    override val summaryUnlimited = "unlimited"
    override val summaryAcBonus = "AC bonus"
    override val summaryAcShort = "AC"
    override val coinsTitle = "COINS"
    override fun coinsCurrentLabel(amount: Int) = "Current: $amount"
    override val spendButton = "SPEND (−)"
    override val earnButton = "GAIN (+)"
    override val setUpper = "SET"
    override val carryingCapacityTitle = "CARRYING CAPACITY"
    override val carryingCapacityRowLabel = "Carrying capacity"
    override val pushDragLiftRowLabel = "Push / Drag / Lift"
    override val strengthSizeRowLabel = "Strength · Size"
    override val overPushDragLiftWarning =
        "Maximum limit exceeded: weight exceeds even what you can push, drag, or lift."
    override fun overCapacityWarning(reducedSpeed: String) =
        "Over carrying capacity: while pushing or dragging this weight, your speed drops to $reducedSpeed."
    override fun carryingCapacityRulesNote(reducedSpeed: String) =
        "Carrying: 15 × STR (× size). Push, drag, or lift: up to 2× capacity; above carrying capacity your speed drops to $reducedSpeed."

    // Features
    override val featuresTitle = "FEATURES"
    override fun emptyFeatureCategory(categoryLower: String) = "No entries in $categoryLower"
    override fun emptyFeaturesForClass(className: String) = "No class features for $className"
    override fun classLevelShort(level: Int) = "LV $level"
    override fun addCategoryUpper(categoryUpper: String) = "+ ADD ($categoryUpper)"
    override val passiveTypeLabel = "Passive feature"
    override val passiveShortLabel = "Passive"
    override val rechargeLabel = "Recharge"
    override val usesDetailLabel = "Uses"
    override val unlimitedLabel = "Unlimited"
    override val unlimitedUsesLabel = "Unlimited uses"
    override fun usesRemainingLabel(remaining: Int, max: Int, recharge: String) =
        "Uses remaining: $remaining / $max · $recharge"
    override val newFeatureTitle = "New feature"
    override val editFeatureTitle = "Edit feature"
    override val featureNameLabel = "Feature name"
    override val passiveCheckLabel = "Passive feature (no uses or recharge)"
    override val unlimitedUsesCheckLabel = "Unlimited uses"
    override val baseUsesLabel = "Base uses"
    override val useScalingLabel = "Additional uses bonus"
    override val defaultFeatureName = "Feature"
    override val featureCurrentValueMetaLabel = "Current value"

    // Spells
    override val spellsTitle = "SPELLS"
    override val notASpellcasterMessage =
        "This character has no spellcasting class.\nSet \"Spellcaster type\" on one or more classes in Edit Character to manage slots, cantrips, and spells."
    override val spellStatsTitle = "SPELLCASTING STATS"
    override val classFieldLabel = "Class"
    override val casterTypeFieldLabel = "Type"
    override val abilityFieldLabel = "Ability"
    override val spellAttackFieldLabel = "Spell attack"
    override val spellDcFieldLabel = "Save DC"
    override val casterTypePreparedFull = "Prepared (Full Caster)"
    override val casterTypePreparedHalf = "Prepared (Half Caster)"
    override val casterTypeInnate = "Known / Innate"
    override val spellSlotsTitle = "SPELL SLOTS"
    override val spellSlotsEditHint = "Set the maximum number of spell slots for each level."
    override val spellSlotsViewHint = "Tap − to expend a slot and + to restore it."
    override fun spellSlotMaxShort(level: Int) = "Max lvl $level"
    override fun spellSlotLevel(level: Int) = spellLevelLabel(level)
    override val pactMagicTitle = "PACT MAGIC (WARLOCK)"
    override fun pactMagicSubtitle(slotLevel: Int, shortRestLabel: String) =
        "Level $slotLevel · Recharges on $shortRestLabel"
    override val standardSlotsHeader = "STANDARD SPELL SLOTS"
    override val mysticArcanumTitle = "MYSTIC ARCANUM"
    override val mysticArcanumSubtitle = "1/Long Rest per unlocked spell level"
    override val arcanumAvailableShort = "Ready"
    override val arcanumUsedShort = "Used"
    override val knownSpellsTitle = "KNOWN SPELLS"
    override fun classSpellsTitle(classUpper: String) = "SPELLS · $classUpper"
    override val cantripsUpper = "CANTRIPS"
    override val preparedShortUpper = "PREPARED"
    override val preparedSpellsUpper = "PREPARED SPELLS"
    override val knownShortUpper = "KNOWN"
    override val knownSpellsUpper = "KNOWN SPELLS"
    override fun overLimitMessage(excess: Int) = "Over limit (+$excess)"
    override fun preparedBaseSubtitle(base: Int, bonusFormatted: String?, alwaysPreparedCount: Int): String =
        buildString {
            append("Base $base")
            if (!bonusFormatted.isNullOrBlank()) append(" ($bonusFormatted)")
            if (alwaysPreparedCount > 0) append(" · +$alwaysPreparedCount always")
        }
    override fun alwaysKnownSubtitle(count: Int) = "+$count always known"
    override val noSpellsAdded = "No spells added."
    override fun noSpellsForClass(className: String) = "No spells added for $className."
    override val noLevelSelectedMessage =
        "No spell level selected. Tap one or more buttons above to display spells."
    override val addSpellUpper = "+ ADD SPELL"
    override fun addSpellForClassUpper(classUpper: String) = "+ ADD SPELL ($classUpper)"
    override val tagAlwaysPrepared = "★ ALWAYS PREPARED"
    override val tagAlwaysKnown = "★ ALWAYS KNOWN"
    override val tagKnown = "★ KNOWN"
    override val tagPrepared = "★ PREPARED"
    override val newSpellTitle = "New spell"
    override val editSpellTitle = "Edit spell"
    override val casterClassLabel = "Spellcasting class"
    override val levelFieldLabel = "Level"
    override val spellSchoolLabel = "School of magic"
    override val concentrationCheckLabel = "Requires concentration"
    override val ritualCheckLabel = "Can be cast as a ritual"
    override val alwaysPreparedCheckLabel = "Always prepared (doesn't count toward limit)"
    override val alwaysKnownCheckLabel = "Always known (doesn't count toward limit)"
    override val concentrationMetaLabel = "Concentration"
    override val statusMetaLabel = "Status"
    override val statusKnown = "Known"
    override val statusPrepared = "Prepared"
    override val statusAlwaysPrepared = "Always prepared"
    override val statusAlwaysKnown = "Always known"
    override val ritualSuffix = "Ritual"
    override val defaultSpellName = "Spell"
    override fun defaultCasterClassName(index: Int) = "Class ${index + 1}"

    // Companions
    override val noCompanionTitle = "NO COMPANIONS"
    override val noCompanionDescription =
        "Add a familiar, animal companion, mount, or sidekick to manage its hit points, ability scores, saving throws, skills, features, and equipment in one place."
    override val addCompanionFullUpper = "+ ADD COMPANION"
    override val addCompanionShortUpper = "+ COMPANION"
    override val newCompanionTitle = "New Companion"
    override val editCompanionTitle = "Edit Companion"
    override val deleteCompanionTitle = "Delete companion"
    override fun deleteCompanionMessage(name: String) =
        "Delete \"$name\"? This action cannot be undone."
    override fun companionHpShort(current: Int, max: Int) = "HP $current/$max"
    override val companionHpDialogTitle = "Companion Hit Points"
    override val companionConditionsTitle = "Companion Conditions"
    override fun companionConditionsHeader(count: Int) = "Active conditions ($count):"
    override val companionProfDialogTitle = "Companion Proficiency Bonus"
    override val companionNameLabel = "Companion name"
    override val companionRoleLabel = "Type / Role (e.g. Familiar, Animal Companion, Mount)"
    override val companionBaseAcLabel = "Unarmored base AC (10 standard, or natural armor)"
    override val weaponProficienciesUpper = "WEAPON PROFICIENCIES"
    override val armorProficienciesUpper = "ARMOR PROFICIENCIES"
    override val defaultCompanionName = "Companion"

    // Notes
    override val campaignNotesTitle = "CAMPAIGN NOTES"
    override fun emptyNotesCategory(categoryLower: String) = "No notes in $categoryLower"
    override val newNoteTitle = "New note"
    override val editNoteTitle = "Edit note"
    override val newCategoryOption = "+ New category..."
    override val newCategoryNameLabel = "New category name"
    override val defaultNoteTitle = "Note"

    // Platform & PDF
    override val pickPortraitDialogTitle = "Choose character portrait"
    override val exportJsonDialogTitle = "Export character JSON"
    override val importJsonDialogTitle = "Import character JSON"
    override val exportPdfDialogTitle = "Export PDF sheet"
    override val jsonExportSuccess = "Character exported."
    override val jsonExportError = "Error while writing JSON file."
    override val jsonImportError = "Unable to import: invalid or unreadable JSON file."
    override val fileTooLargeError = "File is too large"
    override val cannotOpenFileError = "Unable to open file"
    override val pdfExportSuccess = "PDF sheet exported successfully."
    override fun pdfGenerateError(msg: String?) = "PDF generation error: ${msg.orEmpty()}"
    override fun pdfSaveError(msg: String?) = "PDF save error: ${msg.orEmpty()}"
    override val pdfTemplateNotFoundError = "PDF template not found in resources"
    override val pdfLanguagesPrefix = "Languages"
    override val pdfWeaponsPrefix = "Weapons"
    override val pdfArmorsPrefix = "Armor & Shields"
    override val pdfToolsPrefix = "Tools"
    override val pdfCompanionPrefix = "COMPANION"
    override val pdfSwimShort = "Swim"
    override val pdfFlyShort = "Fly"
    override val pdfAcShort = "AC"
    override val pdfHpShort = "HP"
    override val pdfSpeedShort = "Spd"
    override val pdfProfShort = "Prof"
    override val pdfSavingThrowsPrefix = "Saving Throws"
    override val pdfSkillsPrefix = "Skills"
    override val pdfFeaturesPrefix = "Features"

    // Spell compendium & legal attribution
    override val addFromCompendiumUpper = "+ COMPENDIUM"
    override val spellCompendiumTitle = "Spell Compendium"
    override fun compendiumSpellCount(count: Int) = if (count == 1) "1 spell" else "$count spells"
    override val compendiumSearchPlaceholder = "Search spell by name..."
    override val compendiumAllFilter = "All"
    override val compendiumSourceLabel = "Compendium"
    override val compendiumClassFilterLabel = "Class"
    override val compendiumSchoolFilterLabel = "School"
    override val compendiumNoMatches = "No spells match the selected filters."
    override val compendiumAddedUpper = "✓ ADDED"
    override val compendiumImportJsonUpper = "+ IMPORT JSON"
    override val compendiumExportTemplateUpper = "EXPORT TEMPLATE"
    override val compendiumBuiltInBadge = "BUILT-IN"
    override val compendiumCustomBadge = "CUSTOM"
    override val compendiumDefaultCustomName = "Custom Compendium"
    override fun compendiumImportedMessage(name: String, count: Int) =
        "Imported \"$name\" ($count spells)."
    override val compendiumInvalidJsonMessage =
        "Invalid compendium JSON: expected a spell array or an object with a \"spells\" list."
    override fun compendiumDeletedMessage(name: String) = "Compendium \"$name\" removed."
    override val compendiumDeleteTitle = "Remove compendium"
    override fun compendiumDeleteMessage(name: String) =
        "Remove custom compendium \"$name\"? Spells already added to characters will be kept."
    override val compendiumSectionTitle = "SPELL COMPENDIUMS"
    override val compendiumSectionDescription =
        "Manage built-in SRD 5.1 spells and import custom JSON spell compendiums (homebrew or personal packs)."
    override val compendiumEmptyCustomNote =
        "No custom compendiums imported yet. Import a JSON file or export the sample template to create your own."
    override val legalAttributionSectionTitle = "LEGAL NOTICE & LICENSE"
    override val legalAttributionSubtitle = "System Reference Document 5.1 · CC-BY-4.0"
    override val legalAttributionText =
        "This work includes material taken from the System Reference Document 5.1 (“SRD 5.1”) by Wizards of the Coast LLC and available at https://dnd.wizards.com/resources/systems-reference-document. The SRD 5.1 is licensed under the Creative Commons Attribution 4.0 International License available at https://creativecommons.org/licenses/by/4.0/legalcode."
    override fun spellClassDisplayName(classKey: String): String = classKey

    // Character compendium (races, backgrounds, classes, subclasses)
    override val raceLabel = "Race"
    override val backgroundLabel = "Background"
    override val backgroundPlaceholderLabel = "Custom background (e.g. Acolyte, Soldier)"
    override val subclassLabel = "Subclass"
    override val subclassPlaceholderLabel = "Custom subclass (e.g. Champion, Battle Master)"
    override val customOptionLabel = "Custom..."
    override val noneOptionLabel = "None"
    override val autoAddCompendiumFeaturesLabel =
        "Automatically update features, proficiency bonus, spell slots, and spell limits from race, background, class, and subclass"
    override fun compendiumRaceTraitsPreview(count: Int) =
        "Compendium racial traits: $count"
    override val racePickerTitle = "Choose Race"
    override fun racePickerCount(count: Int) = if (count == 1) "1 race" else "$count races"
    override val racePickerSearchPlaceholder = "Search race or trait (e.g. Elf, Darkvision, Fly)..."
    override val racePickerCustomUpper = "CUSTOM"
    override val racePickerSelectUpper = "SELECT"
    override val racePickerChangeUpper = "CHOOSE"
    override val racePickerNoResults = "No race matches the search filter."
    override val racePickerTraitsHeader = "RACIAL TRAITS & ABILITIES"
    override val racePickerNoTraits = "No racial traits listed."
    override val racePickerTapForDetails = "Tap to view full traits & abilities"
    override fun racePickerTraitCountShort(count: Int) = if (count == 1) "1 trait" else "$count traits"
    override val backgroundPickerTitle = "Choose Background"
    override fun backgroundPickerCount(count: Int) = if (count == 1) "1 background" else "$count backgrounds"
    override val backgroundPickerSearchPlaceholder = "Search background, skill, or feature..."
    override val backgroundPickerNoneUpper = "NONE"
    override val backgroundPickerCustomUpper = "CUSTOM"
    override val backgroundPickerNoResults = "No background matches the search filter."
    override val backgroundPickerFeaturesHeader = "BACKGROUND FEATURES"
    override val backgroundPickerNoFeatures = "No background features listed."
    override val backgroundPickerTapForDetails = "Tap to view full description & features"
    override fun featurePoolOptionsCount(count: Int) = if (count == 1) "1 option" else "$count options"
    override fun featurePoolCounterLabel(selected: Int, max: Int) = "Known: $selected / $max"
    override fun featurePoolRemainingHint(remaining: Int) =
        if (remaining == 1) "1 choice available" else "$remaining choices available"
    override val featurePoolSearchPlaceholder = "Search option, prerequisite, or text..."
    override fun featurePoolEligibleFilter(level: Int) = "Lv. ≤ $level"
    override val featurePoolNoResults = "No option matches the filter."
    override val featurePoolAddUpper = "+ ADD TO FEATURES"
    override val featurePoolRemoveUpper = "− REMOVE FROM FEATURES"
    override val featurePoolAddShortUpper = "+ ADD"
    override val featurePoolRemoveShortUpper = "REMOVE"
    override val classPickerTitle = "Choose Class"
    override fun classPickerCount(count: Int) = if (count == 1) "1 class" else "$count classes"
    override val classPickerSearchPlaceholder = "Search class or class feature..."
    override val classPickerNoResults = "No class matches the search filter."
    override val classPickerTapForDetails = "Tap to view full class details & features"
    override val classPickerSpellcastingLabel = "Spellcasting"
    override val classPickerNonCaster = "Non-caster"
    override val classPickerHalfCaster = "Half-caster"
    override val classPickerPreparedCaster = "Prepared"
    override val classPickerKnownCaster = "Known"
    override fun classPickerSubclassAtLevelShort(level: Int) = "Subclass Lv. $level"
    override fun classPickerChoicesSummary(names: String) = "Selectable options: $names"
    override val classPickerFeaturesHeader = "CLASS FEATURES BY LEVEL"
    override val classPickerNoFeatures = "No class features listed."
    override fun subclassPickerTitle(className: String) = "Choose Subclass · $className"
    override fun subclassPickerCount(count: Int) = if (count == 1) "1 subclass" else "$count subclasses"
    override val subclassPickerNoneUpper = "NONE"
    override val subclassPickerSearchPlaceholder = "Search subclass or feature..."
    override val subclassPickerNoResults = "No subclass matches the search filter."
    override val subclassPickerTapForDetails = "Tap to view all subclass features"
    override val subclassPickerFeaturesHeader = "SUBCLASS FEATURES"
    override val subclassPickerNoFeatures = "No subclass features listed."
    override val subclassPickerCustomTitle = "Custom Subclass"
    override fun subclassPickerFeatureCountShort(count: Int) = if (count == 1) "1 feature" else "$count features"
    override val subclassBannerChangeUpper = "CHANGE"
    override val subclassVariantDefaultLabel = "Specialization"
    override fun subclassVariantPickerTitle(label: String) = "Choose $label"
    override fun subclassVariantPickerCount(count: Int) = if (count == 1) "1 option" else "$count options"
    override val subclassVariantSpellsHeader = "ALWAYS PREPARED SPELLS"
    override val subclassVariantExpandedHeader = "EXPANDED SPELL LIST"
    override fun compendiumBackgroundFeaturesPreview(names: String) =
        "Background feature: $names"
    override fun compendiumClassFeaturesPreview(level: Int, classCount: Int, subclassCount: Int) =
        if (subclassCount > 0) {
            "Unlocked at lvl $level: $classCount class + $subclassCount subclass features"
        } else {
            "Unlocked at lvl $level: $classCount class features"
        }
    override val characterCompendiumSectionTitle = "CHARACTER COMPENDIUMS (RACES, CLASSES, BACKGROUNDS)"
    override val characterCompendiumSectionDescription =
        "Manage built-in SRD 5.1 races, backgrounds, classes, and subclasses, or import custom JSON packs (homebrew or extra subclasses)."
    override val characterCompendiumEmptyCustomNote =
        "No custom character compendiums imported yet. Import a JSON file or export the sample template to add custom races, backgrounds, classes, or subclasses."
    override val characterCompendiumDefaultCustomName = "Custom Character Compendium"
    override fun characterCompendiumCounts(races: Int, backgrounds: Int, classes: Int) =
        "$races races  ·  $backgrounds backgrounds  ·  $classes classes"
    override fun characterCompendiumImportedMessage(name: String, count: Int) =
        "Imported \"$name\" ($count entries)."
    override val characterCompendiumInvalidJsonMessage =
        "Invalid character compendium JSON: expected races, backgrounds, or classes."

    // Equipment compendium
    override val equipmentCompendiumTitle = "Equipment Compendium"
    override fun equipmentCompendiumCount(count: Int) = if (count == 1) "1 item" else "$count items"
    override val equipmentCompendiumSearchPlaceholder = "Search equipment by name or property..."
    override val equipmentCompendiumNoMatches = "No equipment matches the selected filters."
    override val equipmentCompendiumSectionTitle = "EQUIPMENT COMPENDIUMS"
    override val equipmentCompendiumSectionDescription =
        "Manage built-in SRD 5.1 weapons, armor, shields, consumables, tools, and gear, or import custom JSON packs."
    override val equipmentCompendiumEmptyCustomNote =
        "No custom equipment compendiums imported yet. Import a JSON file or export the sample template to add custom items."
    override val equipmentCompendiumDefaultCustomName = "Custom Equipment Compendium"
    override fun equipmentCompendiumImportedMessage(name: String, count: Int) =
        "Imported \"$name\" ($count items)."
    override val equipmentCompendiumInvalidJsonMessage =
        "Invalid equipment compendium JSON: expected an item array or an object with an \"items\" list."
    override fun equipmentCompendiumOwnedCount(count: Int) = "×$count"
    override val equipmentCostLabel = "Cost"

    // Compendiums master toggle
    override val compendiumsMasterSectionTitle = "COMPENDIUMS"
    override val compendiumsMasterToggleTitle = "Enable compendiums"
    override val compendiumsMasterEnabledSubtitle = "Active · Built-in SRD 5.1 & custom packs enabled"
    override val compendiumsMasterDisabledSubtitle = "Disabled · Full manual mode"
    override val compendiumsMasterDescription =
        "When disabled, the app returns to pure manual mode (no compendium pickers, no auto-added features or auto-calculated spell slots). Existing character data and imported packs are kept safe if you turn them back on."
    override val unifiedCompendiumImportButtonUpper = "+ IMPORT COMPENDIUM (JSON)"
    override val unifiedCompendiumImportHint =
        "Select one or more JSON files (spells, classes/races/backgrounds, equipment, or combined packs): types are detected automatically."
    override val unifiedCompendiumInvalidMessage = "No valid compendium found in the selected file(s)."
    override fun unifiedCompendiumBatchImportedMessage(spells: Int, characters: Int, equipment: Int, failed: Int): String {
        val parts = buildList {
            if (spells > 0) add("$spells spells")
            if (characters > 0) add("$characters character")
            if (equipment > 0) add("$equipment equipment")
        }
        val base = "Imported: ${parts.joinToString(", ")}"
        return if (failed > 0) "$base ($failed file(s) skipped)" else base
    }
    override val compendiumTemplatesLabel = "Export sample JSON templates"
    override val compendiumCategorySpellsShort = "Spells"
    override val compendiumCategoryCharacterShort = "Character"
    override val compendiumCategoryEquipmentShort = "Equipment"

    // Feature level thresholds editor
    override val featureThresholdsTitle = "Uses by level thresholds"
    override val featureThresholdsHint = "Set the minimum level and total uses (tap ∞ for unlimited at that level)."
    override val featureThresholdLevelShort = "Lv"
    override val featureThresholdUsesShort = "Uses"
    override val addThresholdUpper = "+ ADD THRESHOLD"

    // Attunement tracker
    override val attunementTitle = "ATTUNEMENT"
    override fun attunementSlotsLabel(used: Int, max: Int) = "$used / $max slots attuned"
    override fun attunementOverLimitWarning(excess: Int) =
        if (excess == 1) "Over attunement limit by 1 item!" else "Over attunement limit by $excess items!"
    override fun attunementArtificerNote(max: Int) = "Magic Item Adept/Savant/Master ($max slots)"
    override val attunementEmptyHint = "No attuned items. Enable \"Requires attunement\" on any item to track slots here."
    override val requiresAttunementCheckLabel = "Requires attunement"
    override val attunedCheckLabel = "Attuned"
    override val attuneUpper = "ATTUNE"
    override val attunedUpper = "ATTUNED ✓"
    override val attunementMetaLabel = "Attunement"

    // Concentration & spell duration tracker
    override val activeSpellsTitle = "ACTIVE SPELLS & CONCENTRATION"
    override val concentrationActiveLabel = "CONCENTRATING ON"
    override val noConcentrationActive = "Not concentrating on any spell."
    override val dropConcentrationUpper = "DROP"
    override val concentrateUpper = "CONCENTRATE"
    override val trackSpellUpper = "ACTIVATE"
    override val activeSpellUpper = "ACTIVE ✓"
    override val replaceConcentrationTitle = "Replace Concentration?"
    override fun replaceConcentrationMessage(oldSpell: String, newSpell: String) =
        "You are already concentrating on \"$oldSpell\". Starting \"$newSpell\" will end your current concentration."
    override val replaceUpper = "REPLACE"
    override fun concentrationDamageBanner(spellName: String, dc: Int) =
        "Concentrating on $spellName — CON save DC $dc on damage."
    override val concentrationCheckTitle = "Concentration Check"
    override fun concentrationCheckMessage(damage: Int, spellName: String, dc: Int) =
        "You took $damage damage while concentrating on \"$spellName\". Make a Constitution saving throw against DC $dc."
    override val concentrationKeptUpper = "CONCENTRATION KEPT"
    override val concentrationLostUpper = "CONCENTRATION LOST"
    override val spellDurationLabel = "Duration (e.g. 1 minute, 1 hour)"
    override val advanceRoundShort = "−1 R"
    override val advanceOneMinShort = "−1m"
    override val advanceTenMinShort = "−10m"
    override val advanceOneHourShort = "−1h"
    override fun roundsShort(n: Int) = "${n}r"
    override fun minutesShort(n: Int) = "${n}m"
    override fun hoursShort(n: Int) = "${n}h"
    override fun daysShort(n: Int) = "${n}d"
    override val noActiveSpellsHint = "Open a spell and cast or activate it to automatically track its duration and concentration."

    // Non-proficient armor penalties
    override fun armorPenaltyBanner(items: String) =
        "Wearing without proficiency ($items): disadvantage on STR/DEX ability checks, saves, and attacks; cannot cast spells."
    override val armorPenaltyNotProficient = "Equipped without proficiency!"
    override val armorPenaltyWeaponDisadv = "Disadvantage (armor non-proficiency)"
    override val armorPenaltySavesHint = "Armor penalty: Disadvantage on STR and DEX saving throws."
    override val armorPenaltySkillsHint = "Armor penalty: Disadvantage on STR and DEX ability checks."
    override fun armorPenaltySpellsBanner(items: String) =
        "Cannot cast spells while wearing armor/shield without proficiency ($items)."
    override val disadvantageShortBadge = "DISADV."
    override val armorMinStrengthLabel = "Minimum Strength (0 = none)"
    override val armorStealthDisadvCheckLabel = "Disadvantage on Stealth"
    override val armorStealthDisadvShort = "Stealth: Disadvantage"
    override fun armorMinStrengthMeta(req: Int) = "Strength required: $req"
    override fun armorMinStrengthPenalty(req: Int, speedDelta: String) =
        "STR $req required (−$speedDelta speed)"
    override fun armorMinStrengthDwarfExempt(req: Int) = "STR $req (no speed penalty · Dwarf)"
    override fun armorStealthSkillsHint(items: String) = "Disadvantage on Stealth ($items)."
    override fun armorStrSpeedPenaltyShort(speedDelta: String) = "−$speedDelta (STR)"

    // Starting equipment & innate spells
    override val applyStartingEquipmentCheckLabel = "Auto-add starting equipment (first class & background)"
    override val autoProficienciesHint = "First class saves and background skills/tools sync automatically on save."
    override val addInnateSpellUpper = "+ INNATE SPELL"

    // Cast spell in details dialog
    override val castSpellUpper = "CAST"
    override val castRitualUpper = "RITUAL"
    override val castAsRitualUpper = "CAST AS RITUAL"
    override val castSpellRitualOnlyHint = "Not prepared: can only be cast as a Ritual."
    override val spellNotPreparedCannotCast = "Spell not prepared."
    override fun castSlotShortLabel(slotLevel: Int) = "Lv. $slotLevel"
    override fun castPactSlotShortLabel(slotLevel: Int) = "Pact Lv. $slotLevel"
    override fun castArcanumShortLabel(level: Int) = "Arcanum $level"
    override fun castSlotsRemainingLabel(remaining: Int) = "Slots remaining: $remaining"
    override val castSpellNoSlotsAvailable = "No available spell slots of this level or higher."
    override fun castSpellWillReplaceConcentration(oldSpell: String) =
        "Will replace active concentration on \"$oldSpell\"."

    // Search & quick filters
    override val searchSpellsPlaceholder = "Search spell by name, school, or text..."
    override val searchEquipmentPlaceholder = "Search item by name, property, or text..."
    override val searchFeaturesPlaceholder = "Search feature by name or description..."
    override val searchNotesPlaceholder = "Search notes across all categories..."
    override val filterPreparedUpper = "PREPARED"
    override val filterConcentrationUpper = "CONCENTRATION"
    override val filterRitualUpper = "RITUAL"
    override val filterEquippedUpper = "EQUIPPED"
    override val filterAttunementUpper = "ATTUNEMENT"
    override val filterWithUsesUpper = "WITH USES"
    override val noSearchMatches = "No items match the current search or filters."
    override val clearFiltersUpper = "CLEAR FILTERS"

    // Duplicate character & full backup
    override val duplicateUpper = "DUPLICATE"
    override fun duplicatedCharacterName(originalName: String) = "$originalName (Copy)"
    override val characterDuplicatedMessage = "Character duplicated."
    override val backupSectionTitle = "BACKUP & RESTORE"
    override val backupSectionDescription =
        "Export or restore a single JSON file containing all characters (with portraits), settings, and custom compendiums."
    override fun backupSummaryCounts(characters: Int, compendiums: Int): String {
        val charLabel = if (characters == 1) "1 character" else "$characters characters"
        val compLabel = if (compendiums == 1) "1 custom compendium" else "$compendiums custom compendiums"
        return "Currently saved: $charLabel · $compLabel"
    }
    override val backupExportUpper = "EXPORT BACKUP"
    override val backupRestoreUpper = "RESTORE BACKUP"
    override val backupRestoreConfirmTitle = "Restore full backup?"
    override val backupRestoreConfirmMessage =
        "Restoring a backup will replace all characters, settings, and custom compendiums currently saved on this device."
    override val backupInvalidMessage = "Invalid backup file: not an Adventure 5e full backup."
    override fun backupRestoredMessage(characters: Int, compendiums: Int) =
        "Backup restored ($characters characters, $compendiums custom compendiums)."

    // Status, senses & defenses dialog
    override val statusUpper = "INFO"
    override val statusDialogTitle = "Info, Senses & Defenses"
    override val statusTabConditions = "CONDITIONS"
    override val statusTabSenses = "SENSES"
    override val statusTabDefenses = "DEFENSES"
    override fun senseName(key: String) = when (key.lowercase()) {
        "darkvision" -> "Darkvision"
        "blindsight" -> "Blindsight"
        "tremorsense" -> "Tremorsense"
        "truesight" -> "Truesight"
        else -> key
    }
    override fun conditionImmunityName(key: String) = when (key) {
        "Disease" -> "Disease"
        "Sleep" -> "Magical Sleep"
        else -> conditions.firstOrNull { it.key == key }?.name ?: key
    }
    override val sensesAutoSectionTitle = "ACTIVE SENSES"
    override val sensesManualHint = "Add extra or temporary sense ranges (e.g. magic items or spells):"
    override val sensesEmptyHint = "No special senses active."
    override val damageResistancesTitle = "DAMAGE RESISTANCES"
    override val damageImmunitiesTitle = "DAMAGE IMMUNITIES"
    override val damageVulnerabilitiesTitle = "DAMAGE VULNERABILITIES"
    override val conditionImmunitiesTitle = "CONDITION IMMUNITIES"
    override val autoFromCompendiumTag = "Auto"
    override val defensesManualHint = "Teal tags come automatically from race, class, or subclass. Tap to toggle manual entries (Gold)."
    override fun activeConditionsCountShort(count: Int) = if (count == 1) "1 Condition" else "$count Conditions"

    // Auto-evolution, custom class & spell slot deltas
    override val autoEvolutionSubtitleOn =
        "Race, background, classes, slots, speeds, and features evolve automatically from the compendium."
    override val autoEvolutionSubtitleOff =
        "Manual mode: enter race, background, and custom classes with no automatic tracking."
    override val customClassUpper = "CUSTOM CLASS"
    override val customClassNotTrackedHint = "Custom Class · not tracked by compendium"
    override val customizeClassUpper = "CUSTOMIZE"
    override val customizedBadgeUpper = "CUSTOMIZED"
    override val resetDefaultsUpper = "RESET"
    override val classCustomizeSectionTitle = "Class customization"
    override fun castingAbilityRemapHint(fromAbility: String, toAbility: String) =
        "Class features scaling on $fromAbility now use $toAbility."
    override fun spellSlotBaseDelta(base: Int, bonusFormatted: String) = "Base $base ($bonusFormatted)"
    override val resetSlotsBaseUpper = "RESET BASE"

    // Automatic AC formulas & enriched PDF export
    override val acBreakdownSectionTitle = "AC BREAKDOWN"
    override fun acBlockedByArmor(label: String) = "$label: inactive (armor equipped)"
    override fun acBlockedByShield(label: String) = "$label: inactive (shield equipped)"
    override fun acBlockedByAttunement(label: String) = "$label: inactive (requires attunement)"
    override val attunementRequiredForMagicHint = "Requires attunement for magic bonuses"
    override val acShieldBonusLabel = "Shield"
    override val pdfSensesPrefix = "Senses"
    override val pdfResistancesPrefix = "Resistances"
    override val pdfImmunitiesPrefix = "Immunities"
    override val pdfVulnerabilitiesPrefix = "Vulnerabilities"
    override val pdfConditionImmunitiesPrefix = "Condition immunities"
    override val pdfConditionsPrefix = "Active conditions"
    override val pdfPassiveInsightShort = "Passive Insight"
    override val pdfPassiveInvestigationShort = "Passive Investigation"
    override val pdfAttunementPrefix = "Attunement"
    override val pdfArmorPenaltyPrefix = "Armor penalty"
    override val pdfStealthDisadvShort = "Stealth disadvantage"
    override val pdfAcFormulaPrefix = "AC"
    override val pdfNotesPrefix = "Notes"

    // Wearable slots & passive item bonuses
    override val wearableSlotLabel = "Wearable slot"
    override val wearableEquippedCheckLabel = "Worn / Equipped"
    override val passiveBonusesSectionTitle = "Passive bonuses (while equipped)"
    override val passiveAcBonusLabel = "AC bonus"
    override val passiveAcUnarmoredOnlyLabel = "Only without armor or shield"
    override val passiveUnarmoredAcBaseLabel = "Unarmored base AC (0 = off)"
    override val passiveAllSavesBonusLabel = "Bonus to all saving throws"
    override val passiveAllChecksBonusLabel = "Bonus to all ability checks"
    override val passiveMinScoreShort = "min"
    override val passiveAllSavesShort = "Saves"
    override val passiveAllChecksShort = "Checks"

    // Jack of All Trades, Powerful Build, Fighting Styles, Rechargeable Charges
    override fun jackOfAllTradesBanner(bonus: Int) = "Jack of All Trades (+$bonus to non-proficient checks)"
    override val powerfulBuildBadge = "Powerful Build (×2)"
    override val fightingStylesActiveTitle = "Fighting Styles"
    override fun fightingStyleName(styleId: String) = when (styleId) {
        "archery" -> "Archery"
        "blind_fighting" -> "Blind Fighting"
        "defense" -> "Defense"
        "dueling" -> "Dueling"
        "great_weapon_fighting" -> "Great Weapon Fighting"
        "interception" -> "Interception"
        "protection" -> "Protection"
        "thrown_weapon_fighting" -> "Thrown Weapon Fighting"
        "two_weapon_fighting" -> "Two-Weapon Fighting"
        "unarmed_fighting" -> "Unarmed Fighting"
        "mariner" -> "Mariner"
        else -> styleId
    }
    override fun fightingStyleInactiveReason(reasonKey: String) = when (reasonKey) {
        "needs_armor" -> "requires armor"
        "needs_ranged" -> "requires ranged weapon"
        "needs_one_hand_melee" -> "requires 1 one-handed melee weapon"
        "needs_two_hand_melee" -> "requires 2H / versatile weapon with free hand"
        "needs_two_weapons" -> "requires 2 melee weapons (no shield)"
        "needs_shield" -> "requires shield"
        "needs_weapon_or_shield" -> "requires weapon or shield"
        "needs_thrown" -> "requires thrown weapon"
        "needs_no_heavy_or_shield" -> "not with heavy armor or shield"
        else -> "requirement not met"
    }
    override fun fightingStyleUnarmedDetail(die: String, handsFree: Boolean) =
        if (handsFree) "$die (hands free)" else "$die (with weapon/shield)"
    override fun fightingStyleThrownHint(bonus: Int) = "+$bonus thrown"
    override val acBlockedNoArmorHint = "requires armor"
    override val acBlockedHeavyOrShieldHint = "inactive with heavy armor or shield"
    override val chargesSectionTitle = "Rechargeable charges"
    override val maxChargesLabel = "Max charges (0 = none)"
    override val chargeRechargeLabel = "Charge recharge"
    override val chargeRechargeFormulaLabel = "Recharge formula (e.g. 1d6+1, optional)"
    override fun chargeRechargeName(key: String) = when (key) {
        "Dawn" -> "Dawn"
        "Long Rest" -> "Long Rest"
        "Short Rest" -> "Short Rest"
        "Never" -> "Never"
        else -> key
    }
    override fun chargesCounterLabel(remaining: Int, max: Int) = "Charges: $remaining / $max"

    // Equipment compendium advanced filters
    override val equipmentFilterCategoryLabel = "Category"
    override val equipmentFilterAttackTypeLabel = "Attack"
    override val equipmentFilterMagicLabel = "Magic"
    override val equipmentFilterStandardOption = "Standard"
    override val equipmentFilterMagicOption = "Magic"
    override val equipmentFilterAttunementLabel = "Attunement"
    override val equipmentFilterRequiresAttunementOption = "Requires attunement"
    override val equipmentFilterNoAttunementOption = "No attunement"
    override val equipmentFilterPropertiesLabel = "Properties"
    override fun weaponPropertyFilterName(key: String) = when (key) {
        "finesse" -> "Finesse"
        "light" -> "Light"
        "heavy" -> "Heavy"
        "two_handed" -> "Two-Handed"
        "versatile" -> "Versatile"
        "thrown" -> "Thrown"
        "reach" -> "Reach"
        "ammunition" -> "Ammunition"
        "loading" -> "Loading"
        "special" -> "Special"
        else -> key
    }
    override fun consumableSubcategoryName(key: String) = when (key) {
        "Potion" -> "Potions"
        "Scroll" -> "Scrolls"
        "Wand" -> "Wands"
        "Staff" -> "Staffs"
        "OtherConsumable" -> "Other"
        else -> key
    }
    override val weaponManualOverrideHint = "Manual override (disables Finesse / Martial Arts auto-scaling)"
    override val resetAutoUpper = "RESET AUTO"
}
