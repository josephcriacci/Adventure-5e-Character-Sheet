package it.dnd.scheda.data.pdf

import it.dnd.scheda.domain.model.CharacterSheet
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.rules.CharacterCompendiumSync
import it.dnd.scheda.domain.rules.CharacterRules
import it.dnd.scheda.domain.rules.CompanionRules
import it.dnd.scheda.domain.rules.DnDConstants
import it.dnd.scheda.domain.rules.MergedCharacterCatalog
import it.dnd.scheda.domain.rules.SpellcastingProgression
import it.dnd.scheda.ui.i18n.AppStrings
import it.dnd.scheda.ui.i18n.StringsEn
import java.text.Normalizer

data class PdfFormValues(
    val textFields: Map<String, String>,
    val checkBoxes: Map<String, Boolean>
)

object PdfSheetFieldMapper {

    fun sanitizeForPdfWinAnsi(raw: String): String {
        if (raw.isEmpty()) return ""
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n').replace("\t", "  ")
        val sb = StringBuilder(normalized.length)
        for (ch in normalized) {
            when (ch) {
                '\n' -> sb.append('\n')
                '\u00A0', in '\u2000'..'\u200A', '\u202F', '\u205F' -> sb.append(' ')
                '\u200B', '\u200C', '\u200D', '\uFEFF', '\u00AD' -> Unit
                '\u2010', '\u2011', '\u2012', '\u2212' -> sb.append('-')
                '\u2018', '\u2019', '\u201A', '\u2032' -> sb.append('\'')
                '\u201C', '\u201D', '\u201E', '\u2033' -> sb.append('"')
                '\u2026' -> sb.append("...")
                '\u2308', '\u230A' -> sb.append('[')
                '\u2309', '\u230B' -> sb.append(']')
                '\u2192' -> sb.append("->")
                '\u2190' -> sb.append("<-")
                '\u2194' -> sb.append("<->")
                '\u2264' -> sb.append("<=")
                '\u2265' -> sb.append(">=")
                '\u2260' -> sb.append("!=")
                '\u221E' -> sb.append("inf")
                '\u00BD' -> sb.append("1/2")
                '\u00BC' -> sb.append("1/4")
                '\u00BE' -> sb.append("3/4")
                '\u2153' -> sb.append("1/3")
                '\u2605', '\u2606', '\u2726', '\u2727' -> sb.append('*')
                '\u26A0' -> sb.append('!')
                '\u2713', '\u2714' -> sb.append('v')
                '\u2715', '\u2716' -> sb.append('x')
                '\u2022', '\u2013', '\u2014', '\u20AC' -> sb.append(ch)
                else -> {
                    val code = ch.code
                    if (code in 0x20..0x7E || (code in 0xA1..0xFF && code != 0xAD)) {
                        sb.append(ch)
                    } else if (!ch.isSurrogate()) {
                        val decomp = Normalizer.normalize(ch.toString(), Normalizer.Form.NFD)
                        for (d in decomp) {
                            if (d.code in 0x20..0x7E) sb.append(d)
                        }
                    }
                }
            }
        }
        return sb.toString()
    }

    fun sanitizeForPdfAscii(raw: String): String {
        val winAnsi = sanitizeForPdfWinAnsi(raw)
            .replace('\u2022', '-')
            .replace('\u00B7', '|')
            .replace('\u2013', '-')
            .replace('\u2014', '-')
            .replace('\u00D7', 'x')
            .replace('\u00B0', 'o')
        val decomp = Normalizer.normalize(winAnsi, Normalizer.Form.NFD)
        val sb = StringBuilder(decomp.length)
        for (ch in decomp) {
            if (ch == '\n' || ch.code in 0x20..0x7E) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private data class SkillPdfMapping(
        val index: Int,
        val textField: String,
        val checkBoxField: String
    )

    // Matches DnDConstants.SKILL_NAMES indices (0..17) to official 5e fillable PDF field names.
    private val SKILLS_MAPPING = listOf(
        SkillPdfMapping(0,  "Acrobatics",    "Check Box 23"),
        SkillPdfMapping(1,  "Animal",        "Check Box 24"),
        SkillPdfMapping(2,  "Arcana",        "Check Box 25"),
        SkillPdfMapping(3,  "Athletics",     "Check Box 26"),
        SkillPdfMapping(6,  "Deception ",    "Check Box 27"),
        SkillPdfMapping(17, "History ",      "Check Box 28"),
        SkillPdfMapping(9,  "Insight",       "Check Box 29"),
        SkillPdfMapping(7,  "Intimidation",  "Check Box 30"),
        SkillPdfMapping(5,  "Investigation ","Check Box 31"),
        SkillPdfMapping(10, "Medicine",      "Check Box 32"),
        SkillPdfMapping(11, "Nature",        "Check Box 33"),
        SkillPdfMapping(12, "Perception ",   "Check Box 34"),
        SkillPdfMapping(8,  "Performance",   "Check Box 35"),
        SkillPdfMapping(13, "Persuasion",    "Check Box 36"),
        SkillPdfMapping(15, "Religion",      "Check Box 37"),
        SkillPdfMapping(14, "SleightofHand", "Check Box 38"),
        SkillPdfMapping(4,  "Stealth ",      "Check Box 39"),
        SkillPdfMapping(16, "Survival",      "Check Box 40")
    )

    private data class SpellLevelBlock(
        val totalField: String?,
        val remainingField: String?,
        val spellFields: List<String>,
        val prepCheckBoxes: List<String>
    )

    private val SPELL_LEVEL_BLOCKS: Map<Int, SpellLevelBlock> = mapOf(
        0 to SpellLevelBlock(
            totalField = null,
            remainingField = null,
            spellFields = listOf(
                "Spells 1014", "Spells 1016", "Spells 1017", "Spells 1018",
                "Spells 1019", "Spells 1020", "Spells 1021", "Spells 1022"
            ),
            prepCheckBoxes = emptyList()
        ),
        1 to SpellLevelBlock(
            totalField = "SlotsTotal 19",
            remainingField = "SlotsRemaining 19",
            spellFields = listOf(
                "Spells 1015", "Spells 1023", "Spells 1024", "Spells 1025", "Spells 1026",
                "Spells 1027", "Spells 1028", "Spells 1029", "Spells 1030", "Spells 1031",
                "Spells 1032", "Spells 1033"
            ),
            prepCheckBoxes = listOf(
                "Check Box 251", "Check Box 309", "Check Box 3010", "Check Box 3011",
                "Check Box 3012", "Check Box 3013", "Check Box 3014", "Check Box 3015",
                "Check Box 3016", "Check Box 3017", "Check Box 3018", "Check Box 3019"
            )
        ),
        2 to SpellLevelBlock(
            totalField = "SlotsTotal 20",
            remainingField = "SlotsRemaining 20",
            spellFields = listOf(
                "Spells 1046", "Spells 1034", "Spells 1035", "Spells 1036", "Spells 1037",
                "Spells 1038", "Spells 1039", "Spells 1040", "Spells 1041", "Spells 1042",
                "Spells 1043", "Spells 1044", "Spells 1045"
            ),
            prepCheckBoxes = listOf(
                "Check Box 313", "Check Box 310", "Check Box 3020", "Check Box 3021",
                "Check Box 3022", "Check Box 3023", "Check Box 3024", "Check Box 3025",
                "Check Box 3026", "Check Box 3027", "Check Box 3028", "Check Box 3029",
                "Check Box 3030"
            )
        ),
        3 to SpellLevelBlock(
            totalField = "SlotsTotal 21",
            remainingField = "SlotsRemaining 21",
            spellFields = listOf(
                "Spells 1059", "Spells 1047", "Spells 1048", "Spells 1049", "Spells 1050",
                "Spells 1051", "Spells 1052", "Spells 1053", "Spells 1054", "Spells 1055",
                "Spells 1056", "Spells 1057", "Spells 1058"
            ),
            prepCheckBoxes = listOf(
                "Check Box 315", "Check Box 314", "Check Box 3031", "Check Box 3032",
                "Check Box 3033", "Check Box 3034", "Check Box 3035", "Check Box 3036",
                "Check Box 3037", "Check Box 3038", "Check Box 3039", "Check Box 3040",
                "Check Box 3041"
            )
        ),
        4 to SpellLevelBlock(
            totalField = "SlotsTotal 22",
            remainingField = "SlotsRemaining 22",
            spellFields = listOf(
                "Spells 1072", "Spells 1060", "Spells 1061", "Spells 1062", "Spells 1063",
                "Spells 1064", "Spells 1065", "Spells 1066", "Spells 1067", "Spells 1068",
                "Spells 1069", "Spells 1070", "Spells 1071"
            ),
            prepCheckBoxes = listOf(
                "Check Box 317", "Check Box 316", "Check Box 3042", "Check Box 3043",
                "Check Box 3044", "Check Box 3045", "Check Box 3046", "Check Box 3047",
                "Check Box 3048", "Check Box 3049", "Check Box 3050", "Check Box 3051",
                "Check Box 3052"
            )
        ),
        5 to SpellLevelBlock(
            totalField = "SlotsTotal 23",
            remainingField = "SlotsRemaining 23",
            spellFields = listOf(
                "Spells 1081", "Spells 1073", "Spells 1074", "Spells 1075", "Spells 1076",
                "Spells 1077", "Spells 1078", "Spells 1079", "Spells 1080"
            ),
            prepCheckBoxes = listOf(
                "Check Box 319", "Check Box 318", "Check Box 3053", "Check Box 3054",
                "Check Box 3055", "Check Box 3056", "Check Box 3057", "Check Box 3058",
                "Check Box 3059"
            )
        ),
        6 to SpellLevelBlock(
            totalField = "SlotsTotal 24",
            remainingField = "SlotsRemaining 24",
            spellFields = listOf(
                "Spells 1090", "Spells 1082", "Spells 1083", "Spells 1084", "Spells 1085",
                "Spells 1086", "Spells 1087", "Spells 1088", "Spells 1089"
            ),
            prepCheckBoxes = listOf(
                "Check Box 321", "Check Box 320", "Check Box 3060", "Check Box 3061",
                "Check Box 3062", "Check Box 3063", "Check Box 3064", "Check Box 3065",
                "Check Box 3066"
            )
        ),
        7 to SpellLevelBlock(
            totalField = "SlotsTotal 25",
            remainingField = "SlotsRemaining 25",
            spellFields = listOf(
                "Spells 1099", "Spells 1091", "Spells 1092", "Spells 1093", "Spells 1094",
                "Spells 1095", "Spells 1096", "Spells 1097", "Spells 1098"
            ),
            prepCheckBoxes = listOf(
                "Check Box 323", "Check Box 322", "Check Box 3067", "Check Box 3068",
                "Check Box 3069", "Check Box 3070", "Check Box 3071", "Check Box 3072",
                "Check Box 3073"
            )
        ),
        8 to SpellLevelBlock(
            totalField = "SlotsTotal 26",
            remainingField = "SlotsRemaining 26",
            spellFields = listOf(
                "Spells 10106", "Spells 10100", "Spells 10101", "Spells 10102",
                "Spells 10103", "Spells 10104", "Spells 10105"
            ),
            prepCheckBoxes = listOf(
                "Check Box 325", "Check Box 324", "Check Box 3074", "Check Box 3075",
                "Check Box 3076", "Check Box 3077", "Check Box 3078"
            )
        ),
        9 to SpellLevelBlock(
            totalField = "SlotsTotal 27",
            remainingField = "SlotsRemaining 27",
            spellFields = listOf(
                "Spells 101013", "Spells 10107", "Spells 10108", "Spells 10109",
                "Spells 101010", "Spells 101011", "Spells 101012"
            ),
            prepCheckBoxes = listOf(
                "Check Box 327", "Check Box 326", "Check Box 3079", "Check Box 3080",
                "Check Box 3081", "Check Box 3082", "Check Box 3083"
            )
        )
    )

    fun map(
        sheet: CharacterSheet,
        strings: AppStrings = StringsEn,
        characterCatalog: MergedCharacterCatalog = MergedCharacterCatalog(),
        distanceUnit: DistanceUnit = DistanceUnit.FEET
    ): PdfFormValues {
        val textFields = linkedMapOf<String, String>()
        val checkBoxes = linkedMapOf<String, Boolean>()

        fun setText(fieldName: String, value: String) {
            textFields[fieldName] = sanitizeForPdfWinAnsi(value)
        }

        fun setCheck(fieldName: String, checked: Boolean) {
            checkBoxes[fieldName] = checked
        }

        val effectiveAc = CharacterCompendiumSync.computeEffectiveArmorClass(sheet, characterCatalog)
        val effectiveSpeeds = CharacterCompendiumSync.computeEffectiveSpeeds(sheet, characterCatalog)
        val effectiveInit = CharacterCompendiumSync.computeEffectiveInitiative(sheet, characterCatalog)
        val saveModifiers = CharacterCompendiumSync.computeEffectiveSaveModifiers(sheet, characterCatalog)
        val effectiveStatus = CharacterCompendiumSync.computeEffectiveStatus(sheet, characterCatalog)

        val abilityMod: (Int) -> Int = CharacterRules::modifier
        val formatMod: (Int) -> String = CharacterRules::formatModifier

        // 1. Header
        val classLevelStr = if (sheet.effectiveHitDice.isNotEmpty()) {
            sheet.effectiveHitDice.joinToString(" / ") { entry ->
                val baseName = entry.className.ifBlank { strings.classFieldLabel }
                val sub = entry.subclassName.trim()
                if (sub.isNotEmpty()) "$baseName ($sub) ${entry.count}" else "$baseName ${entry.count}"
            }
        } else {
            "${sheet.className} ${sheet.level}".trim()
        }
        setText("CharacterName", sheet.name)
        setText("CharacterName 2", sheet.name)
        if (sheet.race.isNotBlank()) {
            setText("Race ", sheet.race)
        }
        if (sheet.background.isNotBlank()) {
            setText("Background", sheet.background)
        }
        setText("ClassLevel", classLevelStr)
        setText("ProfBonus", formatMod(sheet.proficiency))
        setText("Inspiration", if (sheet.inspiration) "1" else "")

        // 2. Ability Scores
        val statFields = listOf(
            Triple("str", "STR", "STRmod"),
            Triple("dex", "DEX", "DEXmod "),
            Triple("con", "CON", "CONmod"),
            Triple("int", "INT", "INTmod"),
            Triple("wis", "WIS", "WISmod"),
            Triple("cha", "CHA", "CHamod")
        )
        statFields.forEach { (key, scoreField, modField) ->
            val score = CharacterRules.effectiveAbilityScore(sheet, key)
            setText(scoreField, score.toString())
            setText(modField, formatMod(abilityMod(score)))
        }

        // 3. Saving Throws
        val saveFields = listOf(
            Triple("str", "ST Strength",     "Check Box 11"),
            Triple("dex", "ST Dexterity",    "Check Box 18"),
            Triple("con", "ST Constitution", "Check Box 19"),
            Triple("int", "ST Intelligence", "Check Box 20"),
            Triple("wis", "ST Wisdom",       "Check Box 21"),
            Triple("cha", "ST Charisma",     "Check Box 22")
        )
        saveFields.forEach { (key, textField, checkField) ->
            val isProf = saveModifiers.grantAllProficiencies || sheet.saves[key] == true
            val baseTotal = CharacterRules.abilityModifier(sheet, key) + (if (isProf) sheet.proficiency else 0)
            val total = baseTotal + saveModifiers.allSavesBonus
            setCheck(checkField, isProf)
            setText(textField, formatMod(total))
        }

        // 4. Skills and Passive Perception
        SKILLS_MAPPING.forEach { skill ->
            val level = CharacterRules.skillProficiencyLevel(sheet, skill.index)
            val total = CharacterRules.skillBonus(sheet, skill.index)
            setCheck(skill.checkBoxField, level > 0)
            setText(skill.textField, formatMod(total))
        }
        setText("Passive", CharacterRules.passivePerception(sheet).toString())

        // 5. AC, Initiative, Speed, HP, Hit Dice, Death Saves
        val speedSummary = buildList {
            add(distanceUnit.format(effectiveSpeeds.walkCells, includeUnit = true, strings = strings))
            if (effectiveSpeeds.swimCells > 0) {
                add("${strings.pdfSwimShort} ${distanceUnit.format(effectiveSpeeds.swimCells, includeUnit = true, strings = strings)}")
            }
            if (effectiveSpeeds.climbCells > 0) {
                val climbLabel = strings.speedLabel(2).substringAfter("· ").trim()
                add("$climbLabel ${distanceUnit.format(effectiveSpeeds.climbCells, includeUnit = true, strings = strings)}")
            }
            if (effectiveSpeeds.flyCells > 0) {
                add("${strings.pdfFlyShort} ${distanceUnit.format(effectiveSpeeds.flyCells, includeUnit = true, strings = strings)}")
            }
        }.joinToString(" · ")
        setText("AC", effectiveAc.totalAc.toString())
        setText("Initiative", formatMod(effectiveInit.total))
        setText("Speed", speedSummary)

        setText("HPMax", CharacterRules.effectiveHpMax(sheet).toString())
        setText("HPCurrent", sheet.hpCurrent.toString())
        setText("HPTemp", sheet.tempHp.takeIf { it > 0 }?.toString().orEmpty())
        val hitDiceBySize = CharacterRules.hitDiceTotalsBySize(sheet)
        val hdTotalStr = if (hitDiceBySize.isNotEmpty()) {
            hitDiceBySize.entries.joinToString(" + ") { (size, count) -> "${count}d$size" }
        } else {
            "${sheet.totalLevel}d${sheet.hitDie}"
        }
        setText("HDTotal", hdTotalStr)
        setText("HD", CharacterRules.hitDiceAvailable(sheet).toString())

        val deathSuccesses = sheet.deathSaveSuccesses.coerceIn(0, 3)
        val deathFailures = sheet.deathSaveFailures.coerceIn(0, 3)
        setCheck("Check Box 12", deathSuccesses >= 1)
        setCheck("Check Box 13", deathSuccesses >= 2)
        setCheck("Check Box 14", deathSuccesses >= 3)
        setCheck("Check Box 15", deathFailures >= 1)
        setCheck("Check Box 16", deathFailures >= 2)
        setCheck("Check Box 17", deathFailures >= 3)

        // 6. Weapons (first 3)
        val weapons = sheet.equipment.filter { it.type == "Weapon" }
        val wpnSlots = listOf(
            Triple("Wpn Name",   "Wpn1 AtkBonus",  "Wpn1 Damage"),
            Triple("Wpn Name 2", "Wpn2 AtkBonus ", "Wpn2 Damage "),
            Triple("Wpn Name 3", "Wpn3 AtkBonus  ","Wpn3 Damage ")
        )
        weapons.take(3).forEachIndexed { idx, wpn ->
            val (nameF, atkF, dmgF) = wpnSlots[idx]
            val isProf = CharacterRules.isWeaponProficient(sheet, wpn)
            val magicActive = CharacterRules.isItemAttunementSatisfied(wpn)
            val isUnarmed = CharacterRules.isUnarmedStrike(wpn)
            val unarmedProfile = if (isUnarmed) CharacterRules.effectiveUnarmedStrikeProfile(sheet, wpn) else null
            val effAtkAbility = unarmedProfile?.attackAbility ?: wpn.attackAbility
            val effDmgAbility = unarmedProfile?.damageAbility ?: wpn.damageAbility
            val effDice = unarmedProfile?.dice ?: wpn.dice
            val effDmgType = unarmedProfile?.damageType ?: wpn.damageType
            val styleBonus = CharacterRules.weaponFightingStyleBonus(sheet, wpn)
            val atkTotal = CharacterRules.abilityModifierByName(sheet, effAtkAbility) +
                (if (magicActive) wpn.attackBonus else 0) + (if (isProf) sheet.proficiency else 0) +
                styleBonus.attackBonus
            val dmgTotal = CharacterRules.abilityModifierByName(sheet, effDmgAbility) +
                (if (magicActive) wpn.damageBonus else 0) + styleBonus.damageBonus

            setText(nameF, wpn.name)
            setText(atkF, formatMod(atkTotal))
            val dmgModStr = when {
                dmgTotal > 0 -> "+$dmgTotal"
                dmgTotal < 0 -> "$dmgTotal"
                else -> ""
            }
            val dmgTypeStr = if (effDmgType == DnDConstants.DAMAGE_TYPE_NONE) {
                ""
            } else {
                strings.damageTypeName(effDmgType)
            }
            val dmgText = if (isUnarmed && effDice == "1") {
                "${maxOf(0, 1 + dmgTotal)} $dmgTypeStr".trim()
            } else {
                "$effDice$dmgModStr $dmgTypeStr".trim()
            }
            setText(dmgF, dmgText)
        }

        // 7. Coins & Equipment
        setText("CP", sheet.bronze.toString())
        setText("SP", sheet.silver.toString())
        setText("EP", sheet.electrum.toString())
        setText("GP", sheet.gold.toString())
        setText("PP", sheet.platinum.toString())

        val equipLines = sheet.equipment.joinToString("\n") { item ->
            val qty = if (item.quantity > 1) " (x${item.quantity})" else ""
            val desc = if (item.description.isNotBlank()) " - ${item.description.replace("\n", " ")}" else ""
            "• ${item.name}$qty$desc"
        }
        setText("Equipment", equipLines)

        // 8. Languages & Proficiencies
        val profLines = buildList {
            val langs = CharacterRules.sortStringsByLocale(
                sheet.languages.map { it.trim() }.filter { it.isNotBlank() },
                strings.locale
            )
            if (langs.isNotEmpty()) add("${strings.pdfLanguagesPrefix}: ${langs.joinToString(", ")}")

            val wProfs = DnDConstants.WEAPON_CATEGORIES
                .filter { sheet.weaponProficiencies[it] == true }
                .map { strings.weaponCategoryName(it) } +
                CharacterRules.sortStringsByLocale(
                    sheet.otherWeaponProficiencies.map { it.trim() }.filter { it.isNotBlank() },
                    strings.locale
                )
            if (wProfs.isNotEmpty()) add("${strings.pdfWeaponsPrefix}: ${wProfs.joinToString(", ")}")

            val armorAndShields = DnDConstants.ARMOR_PROFICIENCY_CATEGORIES
                .filter { sheet.armorProficiencies[it] == true }
                .map { strings.armorProficiencyName(it) } +
                CharacterRules.sortStringsByLocale(
                    sheet.otherArmorProficiencies.map { it.trim() }.filter { it.isNotBlank() },
                    strings.locale
                )
            if (armorAndShields.isNotEmpty()) add("${strings.pdfArmorsPrefix}: ${armorAndShields.joinToString(", ")}")

            val effectiveTools = sheet.effectiveToolProficiencies
            val tools = CharacterRules.sortByLocaleName(
                effectiveTools.map { it.name },
                strings.locale
            ).map { idx ->
                val tool = effectiveTools[idx]
                val hasAbility = tool.abilityKey in DnDConstants.ABILITY_KEYS
                val bonus = CharacterRules.formatModifier(CharacterRules.toolProficiencyBonus(sheet, tool))
                when {
                    hasAbility -> "${tool.name} (${strings.abilityShort(tool.abilityKey)} $bonus)"
                    tool.proficiencyLevel > 0 -> "${tool.name} ($bonus)"
                    else -> tool.name
                }
            }
            if (tools.isNotEmpty()) add("${strings.pdfToolsPrefix}: ${tools.joinToString(", ")}")

            add(
                "${strings.pdfPassiveInsightShort} ${CharacterRules.passiveInsight(sheet)} · " +
                    "${strings.pdfPassiveInvestigationShort} ${CharacterRules.passiveInvestigation(sheet)}"
            )

            if (effectiveStatus.senses.isNotEmpty()) {
                val sensesStr = effectiveStatus.senses.joinToString(", ") { sense ->
                    "${strings.senseName(sense.senseKey)} ${distanceUnit.format(sense.rangeCells, includeUnit = true, strings = strings)}"
                }
                add("${strings.pdfSensesPrefix}: $sensesStr")
            }
            if (effectiveStatus.resistances.isNotEmpty()) {
                val resStr = effectiveStatus.resistances.joinToString(", ") { strings.damageTypeName(it.value) }
                add("${strings.pdfResistancesPrefix}: $resStr")
            }
            if (effectiveStatus.immunities.isNotEmpty()) {
                val immStr = effectiveStatus.immunities.joinToString(", ") { strings.damageTypeName(it.value) }
                add("${strings.pdfImmunitiesPrefix}: $immStr")
            }
            if (effectiveStatus.vulnerabilities.isNotEmpty()) {
                val vulStr = effectiveStatus.vulnerabilities.joinToString(", ") { strings.damageTypeName(it.value) }
                add("${strings.pdfVulnerabilitiesPrefix}: $vulStr")
            }
            if (effectiveStatus.conditionImmunities.isNotEmpty()) {
                val ciStr = effectiveStatus.conditionImmunities.joinToString(", ") { strings.conditionImmunityName(it.value) }
                add("${strings.pdfConditionImmunitiesPrefix}: $ciStr")
            }
            val activeConds = buildList {
                sheet.conditions.filter { it != "Exhaustion" }.forEach { key ->
                    val condName = strings.conditions.firstOrNull { it.key == key }?.name ?: key
                    add(condName)
                }
                if (sheet.exhaustionLevel > 0) {
                    add(strings.exhaustionShortBadge(sheet.exhaustionLevel))
                }
            }
            if (activeConds.isNotEmpty()) {
                add("${strings.pdfConditionsPrefix}: ${activeConds.joinToString(", ")}")
            }
        }.joinToString("\n")
        setText("ProficienciesLang", profLines)

        val pactInfo = SpellcastingProgression.effectivePactMagicInfo(sheet, characterCatalog)
        val arcanumLevels = SpellcastingProgression.mysticArcanumLevels(sheet.effectiveHitDice, characterCatalog)

        val attacksNotes = buildList {
            if (effectiveAc.breakdown.isNotEmpty()) {
                val activeAcParts = effectiveAc.breakdown
                    .filter { it.blockedReason.isEmpty() }
                    .map { entry ->
                        val label = if (entry.source == "Shield") strings.acShieldBonusLabel else entry.source
                        if (entry.formulaText.isNotBlank()) "$label (${entry.formulaText})" else "$label ${formatMod(entry.flatBonus)}"
                    }
                if (activeAcParts.isNotEmpty()) {
                    add("${strings.pdfAcFormulaPrefix}: ${activeAcParts.joinToString(" + ")}")
                }
            }
            if (sheet.tempAcBonus != 0) {
                val notePart = if (sheet.tempAcNote.isNotBlank()) " (${sheet.tempAcNote})" else ""
                add("${strings.tempAcModifierLabel}: ${formatMod(sheet.tempAcBonus)}$notePart")
            }
            val nonProfArmors = CharacterRules.nonProficientEquippedArmor(sheet)
            if (nonProfArmors.isNotEmpty()) {
                add("${strings.pdfArmorPenaltyPrefix}: ${nonProfArmors.joinToString(", ") { it.name }}")
            }
            if (CharacterRules.hasArmorStealthDisadvantage(sheet)) {
                add(strings.pdfStealthDisadvShort)
            }
            val attuned = CharacterRules.attunedItems(sheet)
            if (attuned.isNotEmpty()) {
                val maxAtt = CharacterRules.maxAttunementSlots(sheet)
                add("${strings.pdfAttunementPrefix} (${attuned.size}/$maxAtt): ${attuned.joinToString(", ") { it.name }}")
            }
            if (pactInfo != null) {
                add("${strings.pactMagicTitle}: ${pactInfo.maxSlots} (${strings.spellLevelLabel(pactInfo.slotLevel)})")
            }
            if (arcanumLevels.isNotEmpty()) {
                add("${strings.mysticArcanumTitle}: ${arcanumLevels.joinToString(", ") { "${it}°" }}")
            }
        }
        if (attacksNotes.isNotEmpty()) {
            setText("AttacksSpellcasting", attacksNotes.joinToString("\n"))
        }

        if (sheet.notes.isNotEmpty()) {
            val notesText = sheet.notes.joinToString("\n\n") { note ->
                val header = if (note.category.isNotBlank()) "[${note.category}] ${note.title}" else note.title
                if (note.description.isNotBlank()) "• $header\n${note.description}" else "• $header"
            }
            setText("Backstory", notesText)
        }

        // 9. Features & Traits (names only)
        val featuresList = sheet.features.map { "• ${it.name}" }
        val midpoint = (featuresList.size + 1) / 2
        setText("Features and Traits", featuresList.take(midpoint).joinToString("\n"))
        setText("Feat+Traits", featuresList.drop(midpoint).joinToString("\n"))

        // 10. Companions / Familiars
        if (sheet.effectiveHasCompanions && sheet.companions.isNotEmpty()) {
            val emptyCatalog = MergedCharacterCatalog()
            val alliesText = sheet.companions.joinToString("\n\n") { comp ->
                val compSheet = comp.toCharacterSheet()
                val compStatus = CharacterCompendiumSync.computeEffectiveStatus(compSheet, emptyCatalog)
                val compSpeeds = CharacterCompendiumSync.computeEffectiveSpeeds(compSheet, emptyCatalog)
                val compSaveMods = CharacterCompendiumSync.computeEffectiveSaveModifiers(compSheet, emptyCatalog)
                val compHpMax = CharacterRules.effectiveHpMax(compSheet)
                val compHpCur = minOf(comp.hpCurrent, compHpMax)

                val header = if (comp.roleOrType.isNotBlank()) {
                    "${strings.pdfCompanionPrefix}: ${comp.name} (${comp.roleOrType})"
                } else {
                    "${strings.pdfCompanionPrefix}: ${comp.name}"
                }

                val speedParts = buildList {
                    add(distanceUnit.format(compSpeeds.walkCells, includeUnit = true, strings = strings))
                    if (compSpeeds.swimCells > 0) add("${strings.pdfSwimShort} ${distanceUnit.format(compSpeeds.swimCells, includeUnit = true, strings = strings)}")
                    if (compSpeeds.climbCells > 0) add("${strings.speedLabel(2).substringAfter("· ").trim()} ${distanceUnit.format(compSpeeds.climbCells, includeUnit = true, strings = strings)}")
                    if (compSpeeds.flyCells > 0) add("${strings.pdfFlyShort} ${distanceUnit.format(compSpeeds.flyCells, includeUnit = true, strings = strings)}")
                }.joinToString(", ")

                val hpText = if (comp.tempHp > 0) {
                    "$compHpCur/$compHpMax (+${comp.tempHp} ${strings.tempSuffix.lowercase(strings.locale)})"
                } else {
                    "$compHpCur/$compHpMax"
                }

                val statEntries = DnDConstants.ABILITY_KEYS.map { key ->
                    val score = CharacterRules.effectiveAbilityScore(compSheet, key)
                    "${strings.abilityShort(key)} $score (${formatMod(abilityMod(score))})"
                }
                val statsLine1 = statEntries.take(3).joinToString(" | ")
                val statsLine2 = statEntries.drop(3).joinToString(" | ")

                val proficientSaves = DnDConstants.ABILITY_KEYS
                    .filter { comp.saves[it] == true || compSaveMods.grantAllProficiencies }
                    .map { key ->
                        val isProf = comp.saves[key] == true || compSaveMods.grantAllProficiencies
                        val total = CharacterRules.abilityModifier(compSheet, key) +
                            (if (isProf) comp.proficiency else 0) + compSaveMods.allSavesBonus
                        "${strings.abilityShort(key)} ${formatMod(total)}"
                    }

                val proficientSkills = DnDConstants.SKILL_NAMES.indices
                    .filter { idx -> CharacterRules.skillProficiencyLevel(compSheet, idx) > 0 }
                    .map { idx ->
                        val total = CharacterRules.skillBonus(compSheet, idx)
                        "${strings.skillName(idx)} ${formatMod(total)}"
                    }

                val compActiveConds = buildList {
                    comp.conditions.filter { it != "Exhaustion" }.forEach { key ->
                        val condName = strings.conditions.firstOrNull { it.key == key }?.name ?: key
                        add(condName)
                    }
                    if (comp.exhaustionLevel > 0) {
                        add(strings.exhaustionShortBadge(comp.exhaustionLevel))
                    }
                }

                buildList {
                    add(header)
                    add("${strings.pdfAcShort} ${CompanionRules.armorClassTotal(comp)} | ${strings.pdfHpShort} $hpText | ${strings.pdfSpeedShort} $speedParts | ${strings.pdfProfShort} ${formatMod(comp.proficiency)}")
                    add(statsLine1)
                    add(statsLine2)
                    if (proficientSaves.isNotEmpty()) {
                        add("${strings.pdfSavingThrowsPrefix}: ${proficientSaves.joinToString(", ")}")
                    }
                    if (proficientSkills.isNotEmpty()) {
                        add("${strings.pdfSkillsPrefix}: ${proficientSkills.joinToString(", ")}")
                    }
                    if (compStatus.senses.isNotEmpty()) {
                        val sensesStr = compStatus.senses.joinToString(", ") { sense ->
                            "${strings.senseName(sense.senseKey)} ${distanceUnit.format(sense.rangeCells, includeUnit = true, strings = strings)}"
                        }
                        add("${strings.pdfSensesPrefix}: $sensesStr")
                    }
                    if (compStatus.resistances.isNotEmpty()) {
                        val resStr = compStatus.resistances.joinToString(", ") { strings.damageTypeName(it.value) }
                        add("${strings.pdfResistancesPrefix}: $resStr")
                    }
                    if (compStatus.immunities.isNotEmpty()) {
                        val immStr = compStatus.immunities.joinToString(", ") { strings.damageTypeName(it.value) }
                        add("${strings.pdfImmunitiesPrefix}: $immStr")
                    }
                    if (compStatus.vulnerabilities.isNotEmpty()) {
                        val vulStr = compStatus.vulnerabilities.joinToString(", ") { strings.damageTypeName(it.value) }
                        add("${strings.pdfVulnerabilitiesPrefix}: $vulStr")
                    }
                    if (compStatus.conditionImmunities.isNotEmpty()) {
                        val ciStr = compStatus.conditionImmunities.joinToString(", ") { strings.conditionImmunityName(it.value) }
                        add("${strings.pdfConditionImmunitiesPrefix}: $ciStr")
                    }
                    if (compActiveConds.isNotEmpty()) {
                        add("${strings.pdfConditionsPrefix}: ${compActiveConds.joinToString(", ")}")
                    }
                    if (comp.features.isNotEmpty()) {
                        add("${strings.pdfFeaturesPrefix}:")
                        comp.features.forEach { feature ->
                            add("- ${feature.name}")
                        }
                    }
                }.joinToString("\n")
            }
            setText("Allies", alliesText)
        }

        // 11. Spells
        val casters = sheet.spellcastingClasses
        if (casters.isNotEmpty()) {
            val casterNames = casters.mapIndexed { idx, entry ->
                CharacterRules.casterClassDisplayName(entry, idx, strings)
            }
            val distinctAbilities = casters
                .map { it.castingAbility.ifBlank { "int" } }
                .distinct()
            val casterNameById = casters.mapIndexed { idx, entry ->
                entry.id to CharacterRules.casterClassDisplayName(entry, idx, strings)
            }.toMap()

            setText(
                "Spellcasting Class 2",
                casterNames.joinToString(" / ").ifBlank { sheet.className }
            )
            setText(
                "SpellcastingAbility 2",
                distinctAbilities.joinToString(" / ") { strings.abilityShort(it) }
            )
            setText(
                "SpellSaveDC  2",
                distinctAbilities.joinToString(" / ") { abil ->
                    val mod = CharacterRules.abilityModifier(sheet, abil)
                    (8 + sheet.proficiency + mod).toString()
                }
            )
            setText(
                "SpellAtkBonus 2",
                distinctAbilities.joinToString(" / ") { abil ->
                    val mod = CharacterRules.abilityModifier(sheet, abil)
                    formatMod(sheet.proficiency + mod)
                }
            )

            val casterById = casters.associateBy { it.id }
            val spellsByLevel = sheet.spells
                .filter { CharacterRules.effectiveSpellCasterClassId(sheet, it) in casterById }
                .groupBy { it.level }
            SPELL_LEVEL_BLOCKS.forEach { (lvl, block) ->
                if (lvl > 0 && block.totalField != null && block.remainingField != null) {
                    val slotInfo = sheet.slots[lvl.toString()]
                    val stdMax = slotInfo?.max ?: 0
                    val stdUsed = slotInfo?.used ?: 0
                    val pactMaxForLevel = if (pactInfo != null && pactInfo.slotLevel == lvl) pactInfo.maxSlots else 0
                    val pactUsedForLevel = if (pactMaxForLevel > 0) sheet.pactSlotUsed.coerceIn(0, pactMaxForLevel) else 0
                    val totalMax = stdMax + pactMaxForLevel
                    if (totalMax > 0) {
                        setText(block.totalField, totalMax.toString())
                        val rem = (stdMax - stdUsed).coerceAtLeast(0) + (pactMaxForLevel - pactUsedForLevel).coerceAtLeast(0)
                        setText(block.remainingField, rem.toString())
                    }
                }

                val levelSpells = spellsByLevel[lvl].orEmpty()
                levelSpells.take(block.spellFields.size).forEachIndexed { idx, spell ->
                    val cId = CharacterRules.effectiveSpellCasterClassId(sheet, spell)
                    val spellCaster = casterById[cId]
                    val label = if (casters.size > 1) {
                        val cName = casterNameById[cId].orEmpty()
                        if (cName.isNotBlank()) "${spell.name} ($cName)" else spell.name
                    } else {
                        spell.name
                    }
                    setText(block.spellFields[idx], label)
                    if (lvl > 0 && idx < block.prepCheckBoxes.size) {
                        setCheck(
                            block.prepCheckBoxes[idx],
                            (spellCaster?.isPreparedCaster ?: true) && (spell.alwaysPrepared || spell.prepared)
                        )
                    }
                }
            }
        }

        return PdfFormValues(textFields = textFields, checkBoxes = checkBoxes)
    }
}
