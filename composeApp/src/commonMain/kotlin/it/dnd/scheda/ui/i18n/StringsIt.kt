package it.dnd.scheda.ui.i18n

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.DistanceUnit
import it.dnd.scheda.domain.model.WeightUnit
import it.dnd.scheda.domain.rules.ConditionInfo
import java.util.Locale

object StringsIt : AppStrings {
    override val language: AppLanguage = AppLanguage.ITALIAN

    private val skillNamesList = listOf(
        "Acrobazia", "Addestrare Animali", "Arcano", "Atletica", "Furtività",
        "Indagare", "Inganno", "Intimidire", "Intrattenere", "Intuizione",
        "Medicina", "Natura", "Percezione", "Persuasione", "Rapidità di mano",
        "Religione", "Sopravvivenza", "Storia"
    )

    override fun abilityName(keyOrName: String): String = when (keyOrName.trim().lowercase(Locale.ROOT)) {
        "str", "strength", "for", "forza" -> "Forza"
        "dex", "dexterity", "des", "destrezza" -> "Destrezza"
        "con", "constitution", "cos", "costituzione" -> "Costituzione"
        "int", "intelligence", "intelligenza" -> "Intelligenza"
        "wis", "wisdom", "sag", "saggezza" -> "Saggezza"
        "cha", "charisma", "car", "carisma" -> "Carisma"
        else -> keyOrName
    }

    override fun abilityShort(key: String): String = when (key.trim().lowercase(Locale.ROOT)) {
        "str", "for" -> "FOR"
        "dex", "des" -> "DES"
        "con", "cos" -> "COS"
        "int" -> "INT"
        "wis", "sag" -> "SAG"
        "cha", "car" -> "CAR"
        else -> key.uppercase(locale)
    }

    override fun skillName(index: Int): String = skillNamesList.getOrElse(index) { "" }

    override fun equipmentTypeName(key: String): String = when (key) {
        "Weapon" -> "Arma"
        "Armor" -> "Armatura"
        "Shield" -> "Scudo"
        "Wearable" -> "Indossabile"
        "Consumable" -> "Consumabile"
        "Other" -> "Altro"
        else -> key
    }

    override fun wearableSlotName(slotKey: String): String = when (slotKey) {
        "Armor" -> "Armature"
        "Shield" -> "Scudi"
        "Ring" -> "Anelli"
        "Head" -> "Testa"
        "Neck" -> "Collo"
        "Cloak" -> "Mantelli"
        "Hands" -> "Mani"
        "Feet" -> "Piedi"
        "Waist" -> "Vita"
        "Body" -> "Abiti"
        else -> "Altro"
    }

    override fun weaponCategoryName(key: String): String = when (key) {
        "Simple" -> "Semplice"
        "Martial" -> "Da guerra"
        else -> key
    }

    override fun weaponTypeName(key: String): String = when (key) {
        "Melee" -> "Mischia"
        "Ranged" -> "Distanza"
        else -> key
    }

    override fun armorCategoryName(key: String): String = when (key) {
        "Light" -> "Leggera"
        "Medium" -> "Media"
        "Heavy" -> "Pesante"
        "Special" -> "Speciale"
        "Shield" -> "Scudo"
        "Shields" -> "Scudi"
        else -> key
    }

    override fun armorProficiencyName(key: String): String = when (key) {
        "Light" -> "Leggera"
        "Medium" -> "Media"
        "Heavy" -> "Pesante"
        "Shields" -> "Scudi"
        else -> key
    }

    override fun damageTypeName(key: String): String = when (key) {
        "None" -> "Nessuno"
        "Bludgeoning" -> "Contundente"
        "Slashing" -> "Tagliente"
        "Piercing" -> "Perforante"
        "Acid" -> "Acido"
        "Cold" -> "Freddo"
        "Fire" -> "Fuoco"
        "Force" -> "Forza"
        "Lightning" -> "Fulmine"
        "Necrotic" -> "Necrotico"
        "Poison" -> "Veleno"
        "Psychic" -> "Psichico"
        "Radiant" -> "Radiante"
        "Thunder" -> "Tuono"
        else -> key
    }

    override fun spellSchoolName(key: String): String = when (key) {
        "Abjuration" -> "Abiurazione"
        "Enchantment" -> "Ammaliamento"
        "Divination" -> "Divinazione"
        "Conjuration" -> "Evocazione"
        "Illusion" -> "Illusione"
        "Evocation" -> "Invocazione"
        "Necromancy" -> "Necromanzia"
        "Transmutation" -> "Trasmutazione"
        else -> key
    }

    override fun spellLevelLabel(level: Int): String =
        if (level <= 0) "Trucchetto" else "${level}° livello"

    override fun rechargeName(key: String): String = when (key) {
        "Short Rest" -> "Riposo breve"
        "Long Rest" -> "Riposo lungo"
        "Never" -> "Mai"
        else -> key
    }

    override fun featureCategoryName(key: String): String = when (key) {
        "Class Feature" -> "Capacità di Classe"
        "Racial Trait" -> "Tratto Razziale"
        "Misc" -> "Misc"
        else -> key
    }

    override fun featureCategoryShort(key: String): String = when (key) {
        "Class Feature" -> "Classe"
        "Racial Trait" -> "Razziali"
        else -> key
    }

    override fun featureUseScalingLabel(key: String, useClassLevel: Boolean): String = when (key) {
        "none" -> "Nessuno (solo valore fisso)"
        "proficiency", "pb" -> "+ Bonus di competenza"
        "proficiency_x2", "pb_x2" -> "+ 2 × Bonus di competenza"
        "str" -> "+ Forza"
        "dex" -> "+ Destrezza"
        "con" -> "+ Costituzione"
        "int" -> "+ Intelligenza"
        "wis" -> "+ Saggezza"
        "cha" -> "+ Carisma"
        "level" -> if (useClassLevel) "+ Livello nella classe" else "+ Livello personaggio"
        "half_level" -> if (useClassLevel) "+ Metà livello nella classe (arrotondato per difetto)" else "+ Metà livello personaggio (arrotondato per difetto)"
        "half_level_up" -> if (useClassLevel) "+ Metà livello nella classe (arrotondato per eccesso)" else "+ Metà livello personaggio (arrotondato per eccesso)"
        "level_x5" -> if (useClassLevel) "+ 5 × Livello nella classe" else "+ 5 × Livello personaggio"
        "thresholds" -> if (useClassLevel) "A soglie per livello di classe" else "A soglie per livello personaggio"
        else -> key
    }

    override fun creatureSizeName(key: String): String = when (key) {
        "Tiny" -> "Minuscola"
        "Small" -> "Piccola"
        "Medium" -> "Media"
        "Large" -> "Grande"
        "Huge" -> "Enorme"
        "Gargantuan" -> "Mastodontica"
        else -> key
    }

    override fun coinName(key: String): String = when (key) {
        "bronze" -> "Bronzo"
        "silver" -> "Argento"
        "electrum" -> "Electrum"
        "gold" -> "Oro"
        "platinum" -> "Platino"
        else -> key
    }

    override fun speedLabel(mode: Int): String = when (mode) {
        0 -> "VELOCITÀ · TERRA"
        1 -> "VELOCITÀ · ACQUA"
        2 -> "VELOCITÀ · SCALATA"
        else -> "VELOCITÀ · VOLO"
    }

    override fun noteCategoryName(key: String): String = when (key) {
        "General" -> "Generale"
        "Quests" -> "Missioni"
        "NPCs" -> "PNG"
        "Locations" -> "Luoghi"
        "History & Lore" -> "Storia & Lore"
        "Clues & Items" -> "Indizi & Oggetti"
        else -> key
    }

    override val conditions: List<ConditionInfo> = listOf(
        ConditionInfo(
            key = "Blinded",
            name = "Accecato",
            effect = "• Una creatura accecata non può vedere e fallisce automaticamente qualsiasi prova di caratteristica che richieda la vista.\n" +
                "• I tiri per colpire contro la creatura hanno vantaggio, mentre i tiri per colpire della creatura hanno svantaggio."
        ),
        ConditionInfo(
            key = "Charmed",
            name = "Affascinato",
            effect = "• Una creatura affascinata non può attaccare chi l'ha affascinata né bersagliarlo con capacità o effetti magici nocivi.\n" +
                "• Chi l'ha affascinata ha vantaggio a qualsiasi prova di caratteristica per interagire socialmente con la creatura."
        ),
        ConditionInfo(
            key = "Grappled",
            name = "Afferrato",
            effect = "• La velocità di una creatura afferrata diventa 0 e non può beneficiare di alcun bonus alla sua velocità.\n" +
                "• La condizione termina se chi afferra è incapacitato.\n" +
                "• La condizione termina inoltre se un effetto rimuove la creatura afferrata dalla portata di chi l'afferra o dall'effetto che la trattiene, come quando una creatura viene scagliata via dall'incantesimo Onda Tonante."
        ),
        ConditionInfo(
            key = "Deafened",
            name = "Assordato",
            effect = "• Una creatura assordata non può sentire e fallisce automaticamente qualsiasi prova di caratteristica che richieda l'udito."
        ),
        ConditionInfo(
            key = "Poisoned",
            name = "Avvelenato",
            effect = "• Una creatura avvelenata ha svantaggio ai tiri per colpire e alle prove di caratteristica."
        ),
        ConditionInfo(
            key = "Incapacitated",
            name = "Incapacitato",
            effect = "• Una creatura incapacitata non può effettuare azioni né reazioni."
        ),
        ConditionInfo(
            key = "Exhaustion",
            name = "Indebolimento",
            effect = "Alcune capacità speciali e pericoli ambientali, come la fame e gli effetti a lungo termine di temperature gelide o torride, possono causare una condizione speciale chiamata indebolimento. L'indebolimento si misura in sei livelli. Un effetto può infliggere a una creatura uno o più livelli di indebolimento, come specificato nella descrizione dell'effetto.\n\n" +
                "• Livello 1: Svantaggio alle prove di caratteristica.\n" +
                "• Livello 2: Velocità dimezzata.\n" +
                "• Livello 3: Svantaggio ai tiri per colpire e ai tiri salvezza.\n" +
                "• Livello 4: Punti ferita massimi dimezzati.\n" +
                "• Livello 5: Velocità ridotta a 0.\n" +
                "• Livello 6: Morte.\n\n" +
                "Se una creatura già indebolita subisce un altro effetto che causa indebolimento, il suo livello attuale di indebolimento aumenta della quantità specificata nella descrizione dell'effetto.\n\n" +
                "Una creatura subisce l'effetto del suo livello attuale di indebolimento così come di tutti i livelli inferiori. Per esempio, una creatura con livello 2 di indebolimento ha la velocità dimezzata e svantaggio alle prove di caratteristica.\n\n" +
                "Un effetto che rimuove l'indebolimento ne riduce il livello come specificato nella descrizione dell'effetto; tutti gli effetti dell'indebolimento terminano se il livello di indebolimento di una creatura scende sotto 1.\n\n" +
                "Completare un riposo lungo riduce di 1 il livello di indebolimento di una creatura, purché abbia anche ingerito del cibo e dell'acqua."
        ),
        ConditionInfo(
            key = "Invisible",
            name = "Invisibile",
            effect = "• Una creatura invisibile è impossibile da vedere senza l'ausilio della magia o di un senso speciale. Ai fini di nascondersi, la creatura è considerata pesantemente oscurata. La sua posizione può essere individuata da qualsiasi rumore che produce o dalle tracce che lascia.\n" +
                "• I tiri per colpire contro la creatura hanno svantaggio, mentre i tiri per colpire della creatura hanno vantaggio."
        ),
        ConditionInfo(
            key = "Paralyzed",
            name = "Paralizzato",
            effect = "• Una creatura paralizzata è incapacitata (non può effettuare azioni né reazioni) e non può muoversi né parlare.\n" +
                "• La creatura fallisce automaticamente i tiri salvezza su Forza e Destrezza.\n" +
                "• I tiri per colpire contro la creatura hanno vantaggio.\n" +
                "• Qualsiasi attacco che colpisce la creatura è un colpo critico se l'attaccante si trova entro 1,5 metri (5 piedi) dalla creatura."
        ),
        ConditionInfo(
            key = "Petrified",
            name = "Pietrificato",
            effect = "• Una creatura pietrificata viene trasformata, insieme a qualsiasi oggetto non magico che indossa o trasporta, in una sostanza solida inanimata (solitamente pietra). Il suo peso aumenta di dieci volte e cessa di invecchiare.\n" +
                "• La creatura è incapacitata, non può muoversi né parlare ed è inconsapevole di ciò che la circonda.\n" +
                "• I tiri per colpire contro la creatura hanno vantaggio.\n" +
                "• La creatura fallisce automaticamente i tiri salvezza su Forza e Destrezza.\n" +
                "• La creatura ha resistenza a tutti i danni.\n" +
                "• La creatura è immune al veleno e alle malattie, sebbene un veleno o una malattia già presenti nel suo organismo vengano sospesi, non neutralizzati."
        ),
        ConditionInfo(
            key = "Unconscious",
            name = "Privo di sensi",
            effect = "• Una creatura priva di sensi è incapacitata, non può muoversi né parlare ed è inconsapevole di ciò che la circonda.\n" +
                "• La creatura lascia cadere tutto ciò che sta tenendo in mano e cade prona.\n" +
                "• La creatura fallisce automaticamente i tiri salvezza su Forza e Destrezza.\n" +
                "• I tiri per colpire contro la creatura hanno vantaggio.\n" +
                "• Qualsiasi attacco che colpisce la creatura è un colpo critico se l'attaccante si trova entro 1,5 metri (5 piedi) dalla creatura."
        ),
        ConditionInfo(
            key = "Prone",
            name = "Prono",
            effect = "• L'unica opzione di movimento di una creatura prona è strisciare, a meno che non si alzi in piedi ponendo così fine alla condizione.\n" +
                "• La creatura ha svantaggio ai tiri per colpire.\n" +
                "• Un tiro per colpire contro la creatura ha vantaggio se l'attaccante si trova entro 1,5 metri (5 piedi) dalla creatura. Altrimenti, il tiro per colpire ha svantaggio."
        ),
        ConditionInfo(
            key = "Frightened",
            name = "Spaventato",
            effect = "• Una creatura spaventata ha svantaggio alle prove di caratteristica e ai tiri per colpire mentre la fonte della sua paura è nella sua linea di vista.\n" +
                "• La creatura non può avvicinarsi volontariamente alla fonte della sua paura."
        ),
        ConditionInfo(
            key = "Stunned",
            name = "Stordito",
            effect = "• Una creatura stordita è incapacitata (non può effettuare azioni né reazioni), non può muoversi e può parlare solo a fatica.\n" +
                "• La creatura fallisce automaticamente i tiri salvezza su Forza e Destrezza.\n" +
                "• I tiri per colpire contro la creatura hanno vantaggio."
        ),
        ConditionInfo(
            key = "Restrained",
            name = "Trattenuto",
            effect = "• La velocità di una creatura trattenuta diventa 0 e non può beneficiare di alcun bonus alla sua velocità.\n" +
                "• I tiri per colpire contro la creatura hanno vantaggio, mentre i tiri per colpire della creatura hanno svantaggio.\n" +
                "• La creatura ha svantaggio ai tiri salvezza su Destrezza."
        )
    )

    override fun distanceUnitLabel(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "Celle"
        DistanceUnit.METERS -> "Metri"
        DistanceUnit.FEET -> "Piedi"
    }

    override fun distanceUnitShort(unit: DistanceUnit, singular: Boolean): String = when (unit) {
        DistanceUnit.CELLS -> if (singular) "cella" else "celle"
        DistanceUnit.METERS -> "m"
        DistanceUnit.FEET -> "ft"
    }

    override fun weightUnitLabel(unit: WeightUnit): String = when (unit) {
        WeightUnit.POUNDS -> "Libbre"
        WeightUnit.KILOGRAMS -> "Chilogrammi"
    }

    override fun weightUnitShort(unit: WeightUnit): String = when (unit) {
        WeightUnit.POUNDS -> "lb"
        WeightUnit.KILOGRAMS -> "kg"
    }

    override val casterTypeLabels = listOf("Nessuno", "Incantatore Preparato", "Incantatore Innato")
    override val preparedCasterProgressionLabels = listOf(
        "Full Caster (fino al 9° livello)",
        "Half Caster (fino al 5° livello)"
    )
    override val dexCapNone = "Nessun limite"

    // Common UI
    override val appBrandSubtitle = "ADVENTURE • 5E 2014"
    override val backToCharacters = "‹ PERSONAGGI"
    override val edit = "Modifica"
    override val editUpper = "MODIFICA"
    override val saveUpper = "SALVA"
    override val cancelUpper = "ANNULLA"
    override val delete = "Elimina"
    override val deleteUpper = "ELIMINA"
    override val closeUpper = "CHIUDI"
    override val okUpper = "OK"
    override val addUpper = "+ AGGIUNGI"
    override val yes = "Sì"
    override val no = "No"
    override val showAll = "Mostra tutto"
    override val description = "Descrizione"
    override val name = "Nome"
    override val title = "Titolo"
    override val category = "Categoria"
    override val type = "Tipo"
    override val quantity = "Quantità"
    override val portraitContentDescription = "Ritratto del personaggio"

    // Character list screen
    override val yourCharactersTitle = "I tuoi personaggi"
    override val optionsButton = "⚙ OPZIONI"
    override val savedOnDeviceSubtitle = "Schede salvate su questo dispositivo."
    override val newCharacterShort = "+ NUOVO"
    override val newCharacterFull = "+ NUOVO PERSONAGGIO"
    override val importJsonButton = "IMPORTA JSON"
    override val invalidJsonMessage = "File JSON non valido o formato non supportato."
    override val characterImportedMessage = "Personaggio importato."
    override val noSheetTitle = "NESSUNA SCHEDA"
    override val noSheetEmptyText = "Crea un personaggio per iniziare."
    override val defaultNewCharacterName = "Nuovo personaggio"
    override val defaultCharacterFallbackName = "Personaggio"
    override fun levelLabel(level: Int) = "Livello $level"
    override val openUpper = "APRI"
    override val exportJsonShort = "JSON"
    override val exportJsonFull = "ESPORTA JSON"
    override val exportPdfShort = "PDF"
    override val exportPdfFull = "ESPORTA PDF"
    override val deleteCharacterTitle = "Elimina personaggio"
    override fun deleteCharacterMessage(name: String) = "Eliminare \"$name\" e la relativa scheda?"

    // Options screen
    override val optionsTitle = "Opzioni"
    override val optionsSubtitle = "Preferenze globali della scheda."
    override val languageSectionTitle = "LINGUA"
    override val languageSectionDescription = "Scegli la lingua dell'interfaccia. I file JSON esportati usano un formato standard universale compatibile con qualsiasi lingua."
    override val distanceUnitSectionTitle = "UNITÀ DI DISTANZA"
    override val distanceUnitSectionDescription = "Scegli come visualizzare e inserire velocità, portate e gittate. Internamente tutti i valori sono memorizzati in celle (1 cella = 5 piedi = 1,5 metri)."
    override fun distanceUnitExample(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "Es. movimento standard: 6 celle · portata: 1 cella"
        DistanceUnit.METERS -> "Es. movimento standard: 9 m · portata: 1,5 m"
        DistanceUnit.FEET -> "Es. movimento standard: 30 ft · portata: 5 ft"
    }
    override val weightUnitSectionTitle = "UNITÀ DI PESO"
    override val weightUnitSectionDescription = "Scegli come visualizzare e inserire il peso degli oggetti. Internamente tutti i pesi sono memorizzati in libbre secondo la conversione di D&D (1 kg = 2 lb)."
    override fun weightUnitExample(unit: WeightUnit): String = when (unit) {
        WeightUnit.POUNDS -> "Es. spada lunga: 3 lb · armatura di piastre: 65 lb"
        WeightUnit.KILOGRAMS -> "Es. spada lunga: 1,5 kg · armatura di piastre: 32,5 kg"
    }

    // Tabs & Header
    override val tabCharacter = "Personaggio"
    override val tabEquipment = "Equipaggiamento"
    override val tabFeatures = "Capacità"
    override val tabSpells = "Incantesimi"
    override val tabCompanions = "Companion"
    override val tabNotes = "Note"
    override fun noClassLevel(level: Int) = "Senza classe $level"

    // Combat stats, abilities, saves, skills & dialogs
    override val hitPointsUpper = "PUNTI FERITA"
    override val tempSuffix = "TEMP"
    override val armorClassTwoLines = "CLASSE\nARMATURA"
    override fun baseAcShort(base: Int) = "Base $base"
    override val initiativeUpper = "INIZIATIVA"
    override val passivePerceptionTwoLines = "PERCEZIONE\nPASSIVA"
    override fun passiveSenseTwoLines(mode: Int) = when (mode) {
        0 -> "PERCEZIONE\nPASSIVA"
        1 -> "INTUIZIONE\nPASSIVA"
        else -> "INDAGARE\nPASSIVO"
    }
    override val passivePerceptionShortTwoLines = "PERC.\nPASSIVA"
    override val conditionsUpper = "CONDIZIONI"
    override val proficiencyBonusTwoLines = "BONUS\nCOMPETENZA"
    override val proficiencyShortUpper = "COMP."
    override val inspirationUpper = "ISPIRAZIONE"
    override val abilitiesTitle = "CARATTERISTICHE"
    override val savingThrowsTitle = "TIRI SALVEZZA"
    override val skillsTitle = "ABILITÀ"
    override val skillsEditHint = "Tocca l'indicatore per ciclare: ☆ Nessuna · ½ Mezza · ★ Competenza · ★★ Maestria"
    override val hpDialogTitle = "Punti Ferita"
    override fun hpCurrentLabel(current: Int, max: Int) = "Attuali: $current / $max"
    override fun hpTempLabel(temp: Int) = "Temporanei: $temp"
    override val damageButton = "DANNI (−)"
    override val healButton = "GUARISCI (+)"
    override val addTempHpButton = "AGGIUNGI COME PF TEMPORANEI"
    override val setTempHpButton = "IMPOSTA PF TEMPORANEI"
    override val clearTempHpButton = "AZZERA PF TEMPORANEI"
    override val tempAcDialogTitle = "Modifica temporanea CA"
    override fun tempAcSummary(base: Int, total: Int) = "CA base: $base  ·  CA totale: $total"
    override val tempAcModifierLabel = "Modificatore temporaneo"
    override val quickEffectsUpper = "EFFETTI RAPIDI"
    override val quickShieldOfFaithLabel = "+2 Scudo della fede"
    override val quickShieldOfFaithNote = "Scudo della fede"
    override val quickHalfCoverLabel = "+2 Mezza copertura"
    override val quickHalfCoverNote = "Mezza copertura"
    override val quickShieldSpellLabel = "+5 Scudo"
    override val quickShieldSpellNote = "Scudo"
    override val resetZeroButton = "Azzera (0)"
    override val tempAcNoteLabelFull = "Nota (facoltativa, es. Scudo della fede)"
    override val tempAcNoteLabelSimple = "Nota (facoltativa)"
    override fun tempAbilityDialogTitle(abilityName: String) = "Modifica temporanea $abilityName"
    override fun tempAbilitySummary(base: Int, total: Int, formattedMod: String) =
        "Base: $base  ·  Totale: $total ($formattedMod)"
    override fun baseStatShort(base: Int) = "Base $base"
    override val tempAbilityNoteLabel = "Nota (facoltativa, es. Cintura della Forza)"
    override val conditionsDialogTitle = "Condizioni"
    override fun conditionsCharacterHeader(count: Int) = "Seleziona le condizioni attive sul personaggio ($count):"
    override val conditionActiveSubtitle = "Condizione attiva"
    override val conditionDefaultSubtitle = "Condizione · D&D 5e 2014"
    override val extraInitiativeDialogTitle = "Bonus extra Iniziativa (oltre a DES)"
    override val proficiencyBonusDialogTitle = "Bonus competenza"
    override fun movementSpeedsDialogTitle(unitLabelLower: String) = "Velocità di movimento ($unitLabelLower)"
    override fun groundSpeedLabel(unitShort: String) = "Velocità a terra ($unitShort)"
    override fun swimSpeedLabel(unitShort: String) = "Velocità in acqua ($unitShort)"
    override fun swimSpeedFullLabel(unitShort: String) = "Velocità in acqua / nuoto ($unitShort)"
    override fun climbSpeedLabel(unitShort: String) = "Velocità di scalata ($unitShort)"
    override fun flySpeedLabel(unitShort: String) = "Velocità di volo ($unitShort)"
    override val autoSpeedsCardTitle = "VELOCITÀ (AUTOMATICHE)"
    override val speedBonusesButtonUpper = "BONUS"
    override val speedBonusesHideUpper = "CHIUDI"
    override fun extraWalkBonusLabel(unitShort: String) = "Bonus velocità a terra ($unitShort)"
    override fun extraSwimBonusLabel(unitShort: String) = "Bonus velocità in acqua ($unitShort)"
    override fun extraClimbBonusLabel(unitShort: String) = "Bonus velocità di scalata ($unitShort)"
    override fun extraFlyBonusLabel(unitShort: String) = "Bonus velocità di volo ($unitShort)"
    override fun speedBlockedByArmor(restriction: String) = when (restriction) {
        "unarmored" -> "inattivo (armatura/scudo)"
        "no_heavy" -> "inattivo (armatura pesante)"
        "no_medium_heavy" -> "inattivo (armatura media/pesante)"
        else -> "inattivo"
    }
    override val speedEqualWalkShort = "= terra"
    override val deathSavesTitle = "TIRI SALVEZZA CONTRO MORTE"
    override val deathSaveSuccessesLabel = "Successi"
    override val deathSaveFailuresLabel = "Fallimenti"
    override val deathSaveStabilizedBadge = "STABILIZZATO"
    override val deathSaveDeadBadge = "MORTO"
    override val resetUpper = "AZZERA"
    override val exhaustionLevelTitle = "Livello di Indebolimento"
    override fun exhaustionShortBadge(level: Int) = "Indeb. $level"
    override fun exhaustionEffect(level: Int) = when (level) {
        1 -> "1: Svantaggio alle prove di caratteristica"
        2 -> "2: Velocità dimezzata"
        3 -> "3: Svantaggio ai tiri per colpire e ai tiri salvezza"
        4 -> "4: Punti ferita massimi dimezzati"
        5 -> "5: Velocità ridotta a 0"
        6 -> "6: Morte"
        else -> ""
    }
    override val exhaustionDisadvChecksHint = "Svantaggio alle prove di caratteristica (Indeb. 1+)"
    override val exhaustionDisadvAttacksSavesHint = "Svantaggio ai tiri salvezza (Indeb. 3+)"
    override fun exhaustionHalfHpShort(level: Int) = "Indeb. $level (½ PF)"
    override val exhaustionHalfSpeedShort = "½ Indebolimento"
    override val exhaustionZeroSpeedShort = "0 Indeb. 5+"
    override fun autoInitiativeNote(summary: String) = "Bonus automatici inclusi: $summary"

    // Rests
    override val restsTitle = "RIPOSI"
    override fun shortRestsAvailable(remaining: Int, max: Int) = "Riposi brevi disponibili: $remaining / $max"
    override fun hitDiceAvailable(summary: String) = "Dadi vita disponibili: $summary"
    override val shortRestButton = "Riposo Breve"
    override val longRestButton = "Riposo lungo"
    override fun restsHelpText(maxShortRests: Int) =
        "Puoi effettuare un numero di riposi brevi pari al livello totale ($maxShortRests). Durante il riposo breve puoi scegliere se e quanti dadi vita spendere per ciascun tipo; tiri e punti ferita vanno aggiornati manualmente. Riposi brevi e dadi vita si ricaricano con il riposo lungo."
    override val noShortRestsTitle = "Riposi brevi esauriti"
    override fun noShortRestsMessage(maxShortRests: Int) =
        "Hai già effettuato tutti i $maxShortRests riposi brevi disponibili per il livello totale del personaggio. Effettua un riposo lungo per ricaricarli."
    override val shortRestDialogTitle = "Riposo breve"
    override val shortRestDialogDescription =
        "Verranno ricaricate le capacità configurate per il riposo breve. Puoi scegliere quanti dadi vita spendere (lascia a 0 per non spenderne); l'app non tirerà i dadi e non modificherà i punti ferita."
    override fun hitDiceToSpend(selected: Int) = "Dadi vita da spendere (selezionati: $selected):"
    override fun hitDiceAvailableDetail(available: Int, dieSize: Int, total: Int) =
        "Disponibili: ${available}d${dieSize} (su $total)"
    override val noHitDiceAvailable = "Nessun dado vita disponibile da spendere."
    override val longRestConfirmTitle = "Conferma riposo lungo"
    override val longRestConfirmMessage =
        "Vuoi fare un riposo lungo? Verranno ripristinati PF, slot, capacità, riposi brevi e tutti i dadi vita."
    override val restUpper = "RIPOSA"

    // Proficiencies & languages
    override val languagesAndProficienciesTitle = "LINGUE E COMPETENZE"
    override val languagesUpper = "LINGUE"
    override val weaponsUpper = "ARMI"
    override val armorsAndShieldsUpper = "ARMATURE E SCUDI"
    override val toolsUpper = "STRUMENTI"
    override val noLanguagesAdded = "Nessuna lingua aggiunta"
    override val noWeaponProficiencies = "Nessuna competenza nelle armi"
    override val noArmorProficiencies = "Nessuna competenza in armature o scudi"
    override val noToolsAdded = "Nessuno strumento aggiunto"
    override val languagesPlaceholder = "Es. Comune, Elfico, Draconico"
    override val toolsPlaceholder = "Es. Attrezzi da scasso, Liuto"
    override val toolProficiencyLevelLabel = "Livello competenza"
    override val toolAbilityLabel = "Caratteristica (facoltativa)"
    override val toolAbilityNoneOption = "Nessuna"
    override fun toolProficiencyLevelName(level: Int): String = when (level) {
        1 -> "½ Mezza competenza"
        2 -> "★ Competenza"
        3 -> "★★ Maestria"
        else -> "☆ Nessuna"
    }
    override val specificWeaponsTitle = "ARMI SPECIFICHE (FACOLTATIVE)"
    override val specificWeaponsPlaceholder = "Es. Spada corta, Stocco, Balestra a mano"
    override val specificArmorsTitle = "ARMATURE O SCUDI SPECIFICI (FACOLTATIVI)"
    override val specificArmorsPlaceholder = "Es. Giaco di maglia, Scudo torre"

    // Edit character profile
    override val editProfileDialogTitle = "Scheda personaggio"
    override val choosePhotoUpper = "SCEGLI FOTO"
    override val removePhotoUpper = "RIMUOVI FOTO"
    override val characterNameLabel = "Nome personaggio"
    override val racePlaceholderLabel = "Razza (es. Umano, Elfo Alto, Nano)"
    override val sizeLabel = "Taglia"
    override val hitDiceAndClassesUpper = "DADI VITA E CLASSI"
    override fun totalLevelLabel(level: Int) = "Livello totale: $level"
    override fun classIndexHeader(index: Int) = "CLASSE ${index + 1}"
    override val removeLabel = "Rimuovi"
    override val associatedClassLabel = "Classe associata (es. Mago, Bardo, Ladro)"
    override val hitDieTypeLabel = "Tipo dado vita"
    override val hitDieCountLabel = "Numero di dadi vita (livelli nella classe)"
    override val casterTypeLabel = "Tipo di incantatore"
    override val castingAbilityLabel = "Caratteristica da incantatore"
    override val casterProgressionLabel = "Progressione incantatore"
    override val addClassButton = "+ Aggiungi dado vita / classe"
    override val maxHpLabel = "Punti ferita massimi"
    override val hasCompanionsCheckLabel = "Ha famiglio, compagno o cavalcatura"

    // Equipment, coins, carrying capacity
    override val equipmentTitle = "EQUIPAGGIAMENTO"
    override val equipmentTabWeapons = "Armi"
    override val equipmentTabDefense = "Indossabili"
    override val equipmentTabConsumables = "Consum."
    override val equipmentTabMisc = "Misc"
    override fun totalEquipmentWeight(formatted: String) = "Peso totale equipaggiamento: $formatted"
    override val emptyWeapons = "Nessuna arma"
    override val emptyDefense = "Nessun oggetto indossabile"
    override val emptyConsumables = "Nessun consumabile"
    override val emptyMisc = "Nessun oggetto misc"
    override val addWeaponUpper = "+ AGGIUNGI ARMA"
    override val addDefenseUpper = "+ AGGIUNGI INDOSSABILE"
    override val addConsumableUpper = "+ AGGIUNGI CONSUMABILE"
    override val addMiscUpper = "+ AGGIUNGI MISC"
    override fun usesLabel(total: Int) = "Usi: $total"
    override val useUpper = "USA"
    override fun proficiencyLabel(proficient: Boolean) = "Competenza: ${if (proficient) "★ Sì" else "No"}"
    override fun weightUpperLabel(formatted: String) = "PESO: $formatted"
    override fun consumableMeta(qty: Int, usesPerUnit: Int, weight: String) =
        "Istanze: $qty  ·  Usi/istanza: $usesPerUnit  ·  Peso: $weight"
    override fun otherMeta(weight: String, qty: Int) = "Peso: $weight  ·  Quantità: $qty"
    override val detailWeight = "Peso"
    override val detailInstances = "Istanze"
    override val detailUsesPerInstance = "Usi/istanza"
    override val detailUsesRemaining = "Usi rimanenti"
    override val newItemTitle = "Nuovo oggetto"
    override val editItemTitle = "Modifica oggetto"
    override fun unitWeightLabel(unitShort: String) = "Peso unitario ($unitShort)"
    override val weaponCategoryLabel = "Categoria"
    override val attackTypeLabel = "Tipo attacco"
    override val twoHandedCheckLabel = "Arma a due mani"
    override val manualWeaponProfLabel = "Competenza manuale su questa arma"
    override val weaponPropertiesLabel = "Proprietà (es. Leggera, Accurata)"
    override fun reachLabel(unitShort: String, example: String) = "Portata in $unitShort ($example)"
    override fun rangeLabel(unitShort: String, example: String) = "Gittata in $unitShort ($example)"
    override fun reachExample(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "es. 1 o 2"
        DistanceUnit.METERS -> "es. 1,5 o 3"
        DistanceUnit.FEET -> "es. 5 o 10"
    }
    override fun rangeExample(unit: DistanceUnit): String = when (unit) {
        DistanceUnit.CELLS -> "es. 16/64"
        DistanceUnit.METERS -> "es. 24/96"
        DistanceUnit.FEET -> "es. 80/320"
    }
    override val damageDiceLabel = "Dado danno (es. 1d8)"
    override val attackAbilityLabel = "Caratteristica tiro per colpire"
    override val damageAbilityLabel = "Caratteristica danno"
    override val damageTypeLabel = "Tipo danno"
    override val attackBonusLabel = "Bonus tiro per colpire"
    override val damageBonusLabel = "Bonus danno"
    override val extraDamagesTitle = "Danni aggiuntivi"
    override val extraDiceLabel = "Dado extra (es. 1d6)"
    override val extraDamageTypeLabel = "Tipo danno extra"
    override val removeExtraDamageLabel = "Rimuovi danno extra"
    override val addExtraDamageLabel = "+ Aggiungi danno extra"
    override val armorCategoryLabel = "Categoria armatura"
    override val specialArmorAbilityLabel = "Caratteristica CA (10 + Car. + DES)"
    override val armorBaseLabel = "CA base armatura"
    override val maxDexBonusLabel = "Bonus DES massimo"
    override val extraAcBonusLabel = "Bonus CA aggiuntivo"
    override val equippedLabel = "Equipaggiata"
    override val equippedShieldLabel = "Equipaggiato"
    override val manualProficiencyLabel = "Competenza manuale"
    override val shieldAcBonusLabel = "Bonus CA scudo (es. 2)"
    override val instancesQuantityLabel = "Istanze (quantità)"
    override val usesPerInstanceLabel = "Usi per istanza"
    override val summaryAttack = "Attacco"
    override val summaryDamage = "Danno"
    override val summaryType = "Tipo"
    override val summaryProperties = "Proprietà"
    override val summaryRange = "Gittata"
    override val summaryReach = "Portata"
    override val summaryExtraDamage = "Danno aggiuntivo"
    override val summaryTwoHanded = "A due mani"
    override val summaryBaseAc = "CA base"
    override val summaryMaxDex = "DES max"
    override val summaryUnlimited = "illimitata"
    override val summaryAcBonus = "Bonus CA"
    override val summaryAcShort = "CA"
    override val coinsTitle = "MONETE"
    override fun coinsCurrentLabel(amount: Int) = "Attuali: $amount"
    override val spendButton = "SPENDI (−)"
    override val earnButton = "GUADAGNA (+)"
    override val setUpper = "IMPOSTA"
    override val carryingCapacityTitle = "CAPACITÀ DI CARICO"
    override val carryingCapacityRowLabel = "Capacità di carico"
    override val pushDragLiftRowLabel = "Spingi / Trascina / Solleva"
    override val strengthSizeRowLabel = "Forza · Taglia"
    override val overPushDragLiftWarning =
        "Limite massimo superato: il peso eccede anche ciò che puoi spingere, trascinare o sollevare."
    override fun overCapacityWarning(reducedSpeed: String) =
        "Oltre la capacità di carico: mentre spingi o trascini questo peso, la tua velocità scende a $reducedSpeed."
    override fun carryingCapacityRulesNote(reducedSpeed: String) =
        "Trasporto: 15 × FOR (× taglia). Spinta, trascinamento o sollevamento: fino a 2× la capacità; oltre la capacità di carico la velocità scende a $reducedSpeed."

    // Features
    override val featuresTitle = "CAPACITÀ"
    override fun emptyFeatureCategory(categoryLower: String) = "Nessuna voce in $categoryLower"
    override fun emptyFeaturesForClass(className: String) = "Nessuna capacità di classe per $className"
    override fun classLevelShort(level: Int) = "LV $level"
    override fun addCategoryUpper(categoryUpper: String) = "+ AGGIUNGI ($categoryUpper)"
    override val passiveTypeLabel = "Capacità passiva"
    override val passiveShortLabel = "Passiva"
    override val rechargeLabel = "Ricarica"
    override val usesDetailLabel = "Utilizzi"
    override val unlimitedLabel = "Illimitati"
    override val unlimitedUsesLabel = "Utilizzi illimitati"
    override fun usesRemainingLabel(remaining: Int, max: Int, recharge: String) =
        "Utilizzi Rimasti: $remaining / $max · $recharge"
    override val newFeatureTitle = "Nuova capacità"
    override val editFeatureTitle = "Modifica capacità"
    override val featureNameLabel = "Nome capacità"
    override val passiveCheckLabel = "Capacità passiva (nessun utilizzo o ricarica)"
    override val unlimitedUsesCheckLabel = "Utilizzi illimitati"
    override val baseUsesLabel = "Numero base utilizzi"
    override val useScalingLabel = "Bonus aggiuntivo agli utilizzi"
    override val defaultFeatureName = "Capacità"
    override val featureCurrentValueMetaLabel = "Valore attuale"

    // Spells
    override val spellsTitle = "INCANTESIMI"
    override val notASpellcasterMessage =
        "Questo personaggio non ha nessuna classe impostata come incantatore.\nImposta \"Tipo di incantatore\" su una o più classi da Modifica personaggio per gestire slot, trucchetti e grimorio."
    override val spellStatsTitle = "STATISTICHE INCANTESIMI"
    override val classFieldLabel = "Classe"
    override val casterTypeFieldLabel = "Tipo"
    override val abilityFieldLabel = "Caratteristica"
    override val spellAttackFieldLabel = "Tiro per colpire"
    override val spellDcFieldLabel = "CD"
    override val casterTypePreparedFull = "Preparato (Full Caster)"
    override val casterTypePreparedHalf = "Preparato (Half Caster)"
    override val casterTypeInnate = "Innato"
    override val spellSlotsTitle = "SLOT INCANTESIMO"
    override val spellSlotsEditHint = "Imposta il numero massimo di slot per ciascun livello."
    override val spellSlotsViewHint = "Tocca − per usare uno slot e + per ripristinarlo."
    override fun spellSlotMaxShort(level: Int) = "Max ${level}° liv."
    override fun spellSlotLevel(level: Int) = "${level}° livello"
    override val pactMagicTitle = "MAGIA DEL PATTO (WARLOCK)"
    override fun pactMagicSubtitle(slotLevel: Int, shortRestLabel: String) =
        "${slotLevel}° livello · Ricarica con $shortRestLabel"
    override val standardSlotsHeader = "SLOT STANDARD"
    override val mysticArcanumTitle = "ARCANO MISTICO"
    override val mysticArcanumSubtitle = "1/Riposo Lungo per ciascun livello sbloccato"
    override val arcanumAvailableShort = "Pronto"
    override val arcanumUsedShort = "Usato"
    override val knownSpellsTitle = "INCANTESIMI CONOSCIUTI"
    override fun classSpellsTitle(classUpper: String) = "INCANTESIMI · $classUpper"
    override val cantripsUpper = "TRUCCHETTI"
    override val preparedShortUpper = "PREPARATI"
    override val preparedSpellsUpper = "INCANTESIMI PREPARATI"
    override val knownShortUpper = "CONOSCIUTI"
    override val knownSpellsUpper = "INCANTESIMI CONOSCIUTI"
    override fun overLimitMessage(excess: Int) = "Oltre il limite (+$excess)"
    override fun preparedBaseSubtitle(base: Int, bonusFormatted: String?, alwaysPreparedCount: Int): String =
        buildString {
            append("Base $base")
            if (!bonusFormatted.isNullOrBlank()) append(" ($bonusFormatted)")
            if (alwaysPreparedCount > 0) append(" · +$alwaysPreparedCount sempre")
        }
    override fun alwaysKnownSubtitle(count: Int) = if (count == 1) "+1 sempre conosciuto" else "+$count sempre conosciuti"
    override val noSpellsAdded = "Nessun incantesimo aggiunto."
    override fun noSpellsForClass(className: String) = "Nessun incantesimo aggiunto per $className."
    override val noLevelSelectedMessage =
        "Nessun livello selezionato. Tocca uno o più pulsanti qui sopra per visualizzare gli incantesimi."
    override val addSpellUpper = "+ AGGIUNGI INCANTESIMO"
    override fun addSpellForClassUpper(classUpper: String) = "+ AGGIUNGI INCANTESIMO ($classUpper)"
    override val tagAlwaysPrepared = "★ SEMPRE PREPARATO"
    override val tagAlwaysKnown = "★ SEMPRE CONOSCIUTO"
    override val tagKnown = "★ CONOSCIUTO"
    override val tagPrepared = "★ PREPARATO"
    override val newSpellTitle = "Nuovo incantesimo"
    override val editSpellTitle = "Modifica incantesimo"
    override val casterClassLabel = "Classe incantatore"
    override val levelFieldLabel = "Livello"
    override val spellSchoolLabel = "Scuola di magia"
    override val concentrationCheckLabel = "Richiede concentrazione"
    override val ritualCheckLabel = "Lanciabile come rituale"
    override val alwaysPreparedCheckLabel = "Sempre preparato (non conta nel limite)"
    override val alwaysKnownCheckLabel = "Sempre conosciuto (non conta nel limite)"
    override val concentrationMetaLabel = "Concentrazione"
    override val statusMetaLabel = "Stato"
    override val statusKnown = "Conosciuto"
    override val statusPrepared = "Preparato"
    override val statusAlwaysPrepared = "Sempre preparato"
    override val statusAlwaysKnown = "Sempre conosciuto"
    override val ritualSuffix = "Rituale"
    override val defaultSpellName = "Incantesimo"
    override fun defaultCasterClassName(index: Int) = "Classe ${index + 1}"

    // Companions
    override val noCompanionTitle = "NESSUN COMPANION"
    override val noCompanionDescription =
        "Aggiungi un famiglio, compagno animale, cavalcatura o seguace per gestirne in un'unica schermata punti ferita, caratteristiche, tiri salvezza, abilità, capacità ed equipaggiamento."
    override val addCompanionFullUpper = "+ AGGIUNGI COMPANION"
    override val addCompanionShortUpper = "+ COMPANION"
    override val newCompanionTitle = "Nuovo Companion"
    override val editCompanionTitle = "Modifica Companion"
    override val deleteCompanionTitle = "Elimina companion"
    override fun deleteCompanionMessage(name: String) =
        "Vuoi eliminare \"$name\"? L'operazione non può essere annullata."
    override fun companionHpShort(current: Int, max: Int) = "PF $current/$max"
    override val companionHpDialogTitle = "Punti Ferita Companion"
    override val companionConditionsTitle = "Condizioni Companion"
    override fun companionConditionsHeader(count: Int) = "Condizioni attive ($count):"
    override val companionProfDialogTitle = "Bonus competenza Companion"
    override val companionNameLabel = "Nome companion"
    override val companionRoleLabel = "Tipo / Ruolo (es. Famiglio, Animale Compagno, Cavalcatura)"
    override val companionBaseAcLabel = "CA base senza armatura (10 standard, o armatura naturale)"
    override val weaponProficienciesUpper = "COMPETENZE NELLE ARMI"
    override val armorProficienciesUpper = "COMPETENZE NELLE ARMATURE"
    override val defaultCompanionName = "Companion"

    // Notes
    override val campaignNotesTitle = "NOTE DI CAMPAGNA"
    override fun emptyNotesCategory(categoryLower: String) = "Nessuna nota in $categoryLower"
    override val newNoteTitle = "Nuova nota"
    override val editNoteTitle = "Modifica nota"
    override val newCategoryOption = "+ Nuova categoria..."
    override val newCategoryNameLabel = "Nome nuova categoria"
    override val defaultNoteTitle = "Nota"

    // Platform & PDF
    override val pickPortraitDialogTitle = "Scegli foto personaggio"
    override val exportJsonDialogTitle = "Esporta personaggio JSON"
    override val importJsonDialogTitle = "Importa personaggio JSON"
    override val exportPdfDialogTitle = "Esporta scheda PDF"
    override val jsonExportSuccess = "Personaggio esportato."
    override val jsonExportError = "Errore durante la scrittura del file JSON."
    override val jsonImportError = "Impossibile importare: file JSON non valido o illeggibile."
    override val fileTooLargeError = "File troppo grande"
    override val cannotOpenFileError = "Impossibile aprire il file"
    override val pdfExportSuccess = "Scheda PDF esportata con successo."
    override fun pdfGenerateError(msg: String?) = "Errore generazione PDF: ${msg.orEmpty()}"
    override fun pdfSaveError(msg: String?) = "Errore salvataggio PDF: ${msg.orEmpty()}"
    override val pdfTemplateNotFoundError = "Template PDF non trovato nelle risorse"
    override val pdfLanguagesPrefix = "Lingue"
    override val pdfWeaponsPrefix = "Armi"
    override val pdfArmorsPrefix = "Armature e Scudi"
    override val pdfToolsPrefix = "Strumenti"
    override val pdfCompanionPrefix = "COMPANION"
    override val pdfSwimShort = "Nuoto"
    override val pdfFlyShort = "Volo"
    override val pdfAcShort = "CA"
    override val pdfHpShort = "PF"
    override val pdfSpeedShort = "Vel."
    override val pdfProfShort = "Comp."
    override val pdfSavingThrowsPrefix = "Tiri Salvezza"
    override val pdfSkillsPrefix = "Abilità"
    override val pdfFeaturesPrefix = "Capacità"

    // Spell compendium & legal attribution
    override val addFromCompendiumUpper = "+ DA COMPENDIO"
    override val spellCompendiumTitle = "Compendio incantesimi"
    override fun compendiumSpellCount(count: Int) = if (count == 1) "1 incantesimo" else "$count incantesimi"
    override val compendiumSearchPlaceholder = "Cerca incantesimo per nome..."
    override val compendiumAllFilter = "Tutti"
    override val compendiumSourceLabel = "Compendio"
    override val compendiumClassFilterLabel = "Classe"
    override val compendiumSchoolFilterLabel = "Scuola"
    override val compendiumNoMatches = "Nessun incantesimo corrisponde ai filtri selezionati."
    override val compendiumAddedUpper = "✓ AGGIUNTO"
    override val compendiumImportJsonUpper = "+ IMPORTA JSON"
    override val compendiumExportTemplateUpper = "ESPORTA MODELLO"
    override val compendiumBuiltInBadge = "INTEGRATO"
    override val compendiumCustomBadge = "CUSTOM"
    override val compendiumDefaultCustomName = "Compendio personalizzato"
    override fun compendiumImportedMessage(name: String, count: Int) =
        "Importato \"$name\" ($count incantesimi)."
    override val compendiumInvalidJsonMessage =
        "JSON compendio non valido: atteso un array di incantesimi o un oggetto con lista \"spells\"."
    override fun compendiumDeletedMessage(name: String) = "Compendio \"$name\" rimosso."
    override val compendiumDeleteTitle = "Rimuovi compendio"
    override fun compendiumDeleteMessage(name: String) =
        "Rimuovere il compendio personalizzato \"$name\"? Gli incantesimi già aggiunti ai personaggi resteranno."
    override val compendiumSectionTitle = "COMPENDI INCANTESIMI"
    override val compendiumSectionDescription =
        "Gestisci il compendio integrato SRD 5.1 e importa compendi JSON personalizzati (homebrew o pacchetti personali)."
    override val compendiumEmptyCustomNote =
        "Nessun compendio personalizzato importato. Importa un file JSON oppure esporta il modello di esempio per crearne uno tuo."
    override val legalAttributionSectionTitle = "NOTE LEGALI E LICENZA"
    override val legalAttributionSubtitle = "System Reference Document 5.1 · CC-BY-4.0"
    override val legalAttributionText =
        "Questo lavoro include materiale del System Reference Document 5.1 (“SRD 5.1”) di Wizards of the Coast LLC disponibile al sito https://dnd.wizards.com/it/resources/systems-reference-document. L’SRD 5.1 è concesso in licenza sotto l’Attribuzione 4.0 Internazionale di Creative Commons disponibile al sito https://creativecommons.org/licenses/by/4.0/legalcode.it."
    override fun spellClassDisplayName(classKey: String): String = when (classKey) {
        "Bard" -> "Bardo"
        "Cleric" -> "Chierico"
        "Druid" -> "Druido"
        "Paladin" -> "Paladino"
        "Ranger" -> "Ranger"
        "Sorcerer" -> "Stregone"
        "Warlock" -> "Warlock"
        "Wizard" -> "Mago"
        "Artificer" -> "Artefice"
        else -> classKey
    }

    // Character compendium (races, backgrounds, classes, subclasses)
    override val raceLabel = "Razza"
    override val backgroundLabel = "Background"
    override val backgroundPlaceholderLabel = "Background personalizzato (es. Accolito, Soldato)"
    override val subclassLabel = "Sottoclasse"
    override val subclassPlaceholderLabel = "Sottoclasse personalizzata (es. Campione, Maestro di Battaglia)"
    override val customOptionLabel = "Personalizzata..."
    override val noneOptionLabel = "Nessuno"
    override val autoAddCompendiumFeaturesLabel =
        "Aggiorna automaticamente capacità, bonus competenza, slot e limiti incantesimi da razza, background, classe e sottoclasse"
    override fun compendiumRaceTraitsPreview(count: Int) =
        "Tratti razziali dal compendio: $count"
    override val racePickerTitle = "Scegli Razza"
    override fun racePickerCount(count: Int) = if (count == 1) "1 razza" else "$count razze"
    override val racePickerSearchPlaceholder = "Cerca razza o capacità (es. Elfo, Scurovisione, Volo)..."
    override val racePickerCustomUpper = "PERSONALIZZATA"
    override val racePickerSelectUpper = "SELEZIONA"
    override val racePickerChangeUpper = "SCEGLI"
    override val racePickerNoResults = "Nessuna razza corrisponde alla ricerca."
    override val racePickerTraitsHeader = "CAPACITÀ E TRATTI RAZZIALI"
    override val racePickerNoTraits = "Nessun tratto razziale elencato."
    override val racePickerTapForDetails = "Tocca per leggere tratti e capacità complete"
    override fun racePickerTraitCountShort(count: Int) = if (count == 1) "1 tratto" else "$count tratti"
    override val backgroundPickerTitle = "Scegli Background"
    override fun backgroundPickerCount(count: Int) = if (count == 1) "1 background" else "$count background"
    override val backgroundPickerSearchPlaceholder = "Cerca background, abilità o privilegio..."
    override val backgroundPickerNoneUpper = "NESSUNO"
    override val backgroundPickerCustomUpper = "PERSONALIZZATO"
    override val backgroundPickerNoResults = "Nessun background corrisponde alla ricerca."
    override val backgroundPickerFeaturesHeader = "PRIVILEGI DEL BACKGROUND"
    override val backgroundPickerNoFeatures = "Nessun privilegio elencato."
    override val backgroundPickerTapForDetails = "Tocca per leggere descrizione e privilegi completi"
    override fun featurePoolOptionsCount(count: Int) = if (count == 1) "1 opzione" else "$count opzioni"
    override fun featurePoolCounterLabel(selected: Int, max: Int) = "Conosciute: $selected / $max"
    override fun featurePoolRemainingHint(remaining: Int) =
        if (remaining == 1) "1 scelta disponibile" else "$remaining scelte disponibili"
    override val featurePoolSearchPlaceholder = "Cerca opzione, prerequisito o testo..."
    override fun featurePoolEligibleFilter(level: Int) = "Liv. ≤ $level"
    override val featurePoolNoResults = "Nessuna opzione corrisponde alla ricerca."
    override val featurePoolAddUpper = "+ AGGIUNGI ALLE CAPACITÀ"
    override val featurePoolRemoveUpper = "− RIMUOVI DALLE CAPACITÀ"
    override val featurePoolAddShortUpper = "+ AGGIUNGI"
    override val featurePoolRemoveShortUpper = "RIMUOVI"
    override val classPickerTitle = "Scegli Classe"
    override fun classPickerCount(count: Int) = if (count == 1) "1 classe" else "$count classi"
    override val classPickerSearchPlaceholder = "Cerca classe o capacità di classe..."
    override val classPickerNoResults = "Nessuna classe corrisponde alla ricerca."
    override val classPickerTapForDetails = "Tocca per leggere dettagli e capacità complete"
    override val classPickerSpellcastingLabel = "Incantesimi"
    override val classPickerNonCaster = "Non incantatore"
    override val classPickerHalfCaster = "Semi-incantatore"
    override val classPickerPreparedCaster = "Preparati"
    override val classPickerKnownCaster = "Conosciuti"
    override fun classPickerSubclassAtLevelShort(level: Int) = "Sottoclasse Liv. $level"
    override fun classPickerChoicesSummary(names: String) = "Scelte disponibili: $names"
    override val classPickerFeaturesHeader = "CAPACITÀ DI CLASSE PER LIVELLO"
    override val classPickerNoFeatures = "Nessuna capacità di classe elencata."
    override fun subclassPickerTitle(className: String) = "Scegli Sottoclasse · $className"
    override fun subclassPickerCount(count: Int) = if (count == 1) "1 sottoclasse" else "$count sottoclassi"
    override val subclassPickerNoneUpper = "NESSUNA"
    override val subclassPickerSearchPlaceholder = "Cerca sottoclasse o capacità..."
    override val subclassPickerNoResults = "Nessuna sottoclasse corrisponde alla ricerca."
    override val subclassPickerTapForDetails = "Tocca per leggere tutte le capacità della sottoclasse"
    override val subclassPickerFeaturesHeader = "CAPACITÀ DELLA SOTTOCLASSE"
    override val subclassPickerNoFeatures = "Nessuna capacità di sottoclasse elencata."
    override val subclassPickerCustomTitle = "Sottoclasse Personalizzata"
    override fun subclassPickerFeatureCountShort(count: Int) = if (count == 1) "1 capacità" else "$count capacità"
    override val subclassBannerChangeUpper = "CAMBIA"
    override val subclassVariantDefaultLabel = "Specializzazione"
    override fun subclassVariantPickerTitle(label: String) = "Scegli $label"
    override fun subclassVariantPickerCount(count: Int) = if (count == 1) "1 opzione" else "$count opzioni"
    override val subclassVariantSpellsHeader = "INCANTESIMI SEMPRE PREPARATI"
    override val subclassVariantExpandedHeader = "LISTA INCANTESIMI ESPANSA"
    override fun compendiumBackgroundFeaturesPreview(names: String) =
        "Privilegio background: $names"
    override fun compendiumClassFeaturesPreview(level: Int, classCount: Int, subclassCount: Int) =
        if (subclassCount > 0) {
            "Sbloccate al liv. $level: $classCount di classe + $subclassCount di sottoclasse"
        } else {
            "Sbloccate al liv. $level: $classCount capacità di classe"
        }
    override val characterCompendiumSectionTitle = "COMPENDI PERSONAGGIO (RAZZE, CLASSI, BACKGROUND)"
    override val characterCompendiumSectionDescription =
        "Gestisci razze, background, classi e sottoclassi integrate SRD 5.1 o importa pacchetti JSON personalizzati (homebrew o sottoclassi extra)."
    override val characterCompendiumEmptyCustomNote =
        "Nessun compendio personaggio personalizzato importato. Importa un file JSON oppure esporta il modello di esempio per aggiungere razze, background, classi o sottoclassi."
    override val characterCompendiumDefaultCustomName = "Compendio personaggio personalizzato"
    override fun characterCompendiumCounts(races: Int, backgrounds: Int, classes: Int) =
        "$races razze  ·  $backgrounds background  ·  $classes classi"
    override fun characterCompendiumImportedMessage(name: String, count: Int) =
        "Importato \"$name\" ($count voci)."
    override val characterCompendiumInvalidJsonMessage =
        "JSON compendio personaggio non valido: attese razze, background o classi."

    // Equipment compendium
    override val equipmentCompendiumTitle = "Compendio equipaggiamento"
    override fun equipmentCompendiumCount(count: Int) = if (count == 1) "1 oggetto" else "$count oggetti"
    override val equipmentCompendiumSearchPlaceholder = "Cerca oggetto per nome o proprietà..."
    override val equipmentCompendiumNoMatches = "Nessun oggetto corrisponde ai filtri selezionati."
    override val equipmentCompendiumSectionTitle = "COMPENDI EQUIPAGGIAMENTO"
    override val equipmentCompendiumSectionDescription =
        "Gestisci armi, armature, scudi, consumabili, strumenti e attrezzatura SRD 5.1 o importa pacchetti JSON personalizzati."
    override val equipmentCompendiumEmptyCustomNote =
        "Nessun compendio equipaggiamento personalizzato importato. Importa un file JSON oppure esporta il modello di esempio per aggiungere oggetti custom."
    override val equipmentCompendiumDefaultCustomName = "Compendio equipaggiamento personalizzato"
    override fun equipmentCompendiumImportedMessage(name: String, count: Int) =
        "Importato \"$name\" ($count oggetti)."
    override val equipmentCompendiumInvalidJsonMessage =
        "JSON compendio equipaggiamento non valido: atteso un array di oggetti o un oggetto con lista \"items\"."
    override fun equipmentCompendiumOwnedCount(count: Int) = "×$count"
    override val equipmentCostLabel = "Costo"

    // Compendiums master toggle
    override val compendiumsMasterSectionTitle = "COMPENDI"
    override val compendiumsMasterToggleTitle = "Attiva compendi"
    override val compendiumsMasterEnabledSubtitle = "Attivi · SRD 5.1 integrato e compendi custom abilitati"
    override val compendiumsMasterDisabledSubtitle = "Disattivati · Modalità completamente manuale"
    override val compendiumsMasterDescription =
        "Se disattivati, l'app torna alla modalità manuale pura (nessun selettore da compendio, nessuna aggiunta automatica di capacità o calcolo automatico degli slot). I dati già sulle schede e i compendi custom importati restano salvati se li riattivi."
    override val unifiedCompendiumImportButtonUpper = "+ IMPORTA COMPENDIO (JSON)"
    override val unifiedCompendiumImportHint =
        "Seleziona uno o più file JSON (incantesimi, classi/razze/background, equipaggiamento o pacchetti combinati): il tipo viene riconosciuto automaticamente."
    override val unifiedCompendiumInvalidMessage = "Nessun compendio valido trovato nei file selezionati."
    override fun unifiedCompendiumBatchImportedMessage(spells: Int, characters: Int, equipment: Int, failed: Int): String {
        val parts = buildList {
            if (spells > 0) add("$spells incantesimi")
            if (characters > 0) add("$characters personaggio")
            if (equipment > 0) add("$equipment equipaggiamento")
        }
        val base = "Importati: ${parts.joinToString(", ")}"
        return if (failed > 0) "$base ($failed file ignorati)" else base
    }
    override val compendiumTemplatesLabel = "Esporta modelli JSON di esempio"
    override val compendiumCategorySpellsShort = "Incantesimi"
    override val compendiumCategoryCharacterShort = "Personaggio"
    override val compendiumCategoryEquipmentShort = "Equipaggiamento"

    // Feature level thresholds editor
    override val featureThresholdsTitle = "Soglie utilizzi per livello"
    override val featureThresholdsHint = "Imposta livello minimo e numero di usi (tocca ∞ per usi illimitati da quel livello)."
    override val featureThresholdLevelShort = "Liv"
    override val featureThresholdUsesShort = "Usi"
    override val addThresholdUpper = "+ AGGIUNGI SOGLIA"

    // Attunement tracker
    override val attunementTitle = "SINTONIA"
    override fun attunementSlotsLabel(used: Int, max: Int) = "$used / $max slot in sintonia"
    override fun attunementOverLimitWarning(excess: Int) =
        if (excess == 1) "Limite di sintonia superato di 1 oggetto!" else "Limite di sintonia superato di $excess oggetti!"
    override fun attunementArtificerNote(max: Int) = "Artificiere · Adatto/Esperto/Maestro Oggetti Magici ($max slot)"
    override val attunementEmptyHint = "Nessun oggetto in sintonia. Attiva \"Richiede sintonia\" su un oggetto per tracciarlo qui."
    override val requiresAttunementCheckLabel = "Richiede sintonia"
    override val attunedCheckLabel = "In sintonia"
    override val attuneUpper = "SINTONIZZA"
    override val attunedUpper = "SINTONIZZATO ✓"
    override val attunementMetaLabel = "Sintonia"

    // Concentration & spell duration tracker
    override val activeSpellsTitle = "INCANTESIMI ATTIVI E CONCENTRAZIONE"
    override val concentrationActiveLabel = "IN CONCENTRAZIONE SU"
    override val noConcentrationActive = "Nessuna concentrazione attiva."
    override val dropConcentrationUpper = "INTERROMPI"
    override val concentrateUpper = "CONCENTRA"
    override val trackSpellUpper = "ATTIVA"
    override val activeSpellUpper = "ATTIVO ✓"
    override val replaceConcentrationTitle = "Sostituire Concentrazione?"
    override fun replaceConcentrationMessage(oldSpell: String, newSpell: String) =
        "Sei già in concentrazione su \"$oldSpell\". Attivando \"$newSpell\" perderai la concentrazione attuale."
    override val replaceUpper = "SOSTITUISCI"
    override fun concentrationDamageBanner(spellName: String, dc: Int) =
        "In concentrazione su $spellName — TS su COS CD $dc ai danni."
    override val concentrationCheckTitle = "Tiro Salvezza su Concentrazione"
    override fun concentrationCheckMessage(damage: Int, spellName: String, dc: Int) =
        "Hai subito $damage danni mentre ti concentravi su \"$spellName\". Effettua un TS su Costituzione con CD $dc."
    override val concentrationKeptUpper = "MANTENUTA"
    override val concentrationLostUpper = "PERSA"
    override val spellDurationLabel = "Durata (es. 1 minuto, 1 ora)"
    override val advanceRoundShort = "−1 R"
    override val advanceOneMinShort = "−1m"
    override val advanceTenMinShort = "−10m"
    override val advanceOneHourShort = "−1h"
    override fun roundsShort(n: Int) = "${n}r"
    override fun minutesShort(n: Int) = "${n}m"
    override fun hoursShort(n: Int) = "${n}h"
    override fun daysShort(n: Int) = "${n}g"
    override val noActiveSpellsHint = "Apri un incantesimo e lancialo o attivalo per tracciarne automaticamente durata e concentrazione."

    // Non-proficient armor penalties
    override fun armorPenaltyBanner(items: String) =
        "Indossato senza competenza ($items): svantaggio a prove, TS e attacchi su FOR/DES; impossibile lanciare incantesimi."
    override val armorPenaltyNotProficient = "Indossato senza competenza!"
    override val armorPenaltyWeaponDisadv = "Svantaggio al tiro per colpire (armatura senza competenza)"
    override val armorPenaltySavesHint = "Penalità armatura: Svantaggio ai TS su FOR e DES."
    override val armorPenaltySkillsHint = "Penalità armatura: Svantaggio alle prove su FOR e DES."
    override fun armorPenaltySpellsBanner(items: String) =
        "Impossibile lanciare incantesimi indossando armature/scudi senza competenza ($items)."
    override val disadvantageShortBadge = "SVANT."
    override val armorMinStrengthLabel = "Forza minima richiesta (0 = nessuna)"
    override val armorStealthDisadvCheckLabel = "Svantaggio a Furtività"
    override val armorStealthDisadvShort = "Furtività: Svantaggio"
    override fun armorMinStrengthMeta(req: Int) = "Forza richiesta: $req"
    override fun armorMinStrengthPenalty(req: Int, speedDelta: String) =
        "FOR $req richiesta (−$speedDelta velocità)"
    override fun armorMinStrengthDwarfExempt(req: Int) = "FOR $req (nessun malus velocità · Nano)"
    override fun armorStealthSkillsHint(items: String) = "Svantaggio a Furtività ($items)."
    override fun armorStrSpeedPenaltyShort(speedDelta: String) = "−$speedDelta (FOR)"

    // Starting equipment & innate spells
    override val applyStartingEquipmentCheckLabel = "Aggiungi equipaggiamento iniziale (prima classe e background)"
    override val autoProficienciesHint = "TS della prima classe e abilità/strumenti del background si aggiornano al salvataggio."
    override val addInnateSpellUpper = "+ INCANTESIMO INNATO"

    // Cast spell in details dialog
    override val castSpellUpper = "LANCIA"
    override val castRitualUpper = "RITUALE"
    override val castAsRitualUpper = "LANCIA RITUALE"
    override val castSpellRitualOnlyHint = "Non preparato: può essere lanciato solo come Rituale."
    override val spellNotPreparedCannotCast = "Incantesimo non preparato."
    override fun castSlotShortLabel(slotLevel: Int) = "${slotLevel}° liv."
    override fun castPactSlotShortLabel(slotLevel: Int) = "Patto ${slotLevel}°"
    override fun castArcanumShortLabel(level: Int) = "Arcanum ${level}°"
    override fun castSlotsRemainingLabel(remaining: Int) = "Slot rimanenti: $remaining"
    override val castSpellNoSlotsAvailable = "Nessuno slot disponibile di questo livello o superiore."
    override fun castSpellWillReplaceConcentration(oldSpell: String) =
        "Sostituirà la concentrazione attiva su \"$oldSpell\"."

    // Search & quick filters
    override val searchSpellsPlaceholder = "Cerca incantesimo per nome, scuola o testo..."
    override val searchEquipmentPlaceholder = "Cerca oggetto per nome, proprietà o testo..."
    override val searchFeaturesPlaceholder = "Cerca capacità per nome o descrizione..."
    override val searchNotesPlaceholder = "Cerca tra tutte le categorie di note..."
    override val filterPreparedUpper = "PREPARATI"
    override val filterConcentrationUpper = "CONCENTRAZIONE"
    override val filterRitualUpper = "RITUALE"
    override val filterEquippedUpper = "EQUIPAGGIATI"
    override val filterAttunementUpper = "SINTONIA"
    override val filterWithUsesUpper = "CON USI"
    override val noSearchMatches = "Nessun elemento corrisponde alla ricerca o ai filtri."
    override val clearFiltersUpper = "AZZERA FILTRI"

    // Duplicate character & full backup
    override val duplicateUpper = "DUPLICA"
    override fun duplicatedCharacterName(originalName: String) = "$originalName (Copia)"
    override val characterDuplicatedMessage = "Personaggio duplicato."
    override val backupSectionTitle = "BACKUP E RIPRISTINO"
    override val backupSectionDescription =
        "Esporta o ripristina un unico file JSON contenente tutti i personaggi (con foto), le impostazioni e i compendi custom."
    override fun backupSummaryCounts(characters: Int, compendiums: Int): String {
        val charLabel = if (characters == 1) "1 personaggio" else "$characters personaggi"
        val compLabel = if (compendiums == 1) "1 compendio custom" else "$compendiums compendi custom"
        return "Salvati ora: $charLabel · $compLabel"
    }
    override val backupExportUpper = "ESPORTA BACKUP"
    override val backupRestoreUpper = "RIPRISTINA BACKUP"
    override val backupRestoreConfirmTitle = "Ripristinare il backup completo?"
    override val backupRestoreConfirmMessage =
        "Il ripristino sostituirà tutti i personaggi, le impostazioni e i compendi custom attualmente salvati su questo dispositivo."
    override val backupInvalidMessage = "File di backup non valido: non è un backup completo Adventure 5e."
    override fun backupRestoredMessage(characters: Int, compendiums: Int) =
        "Backup ripristinato ($characters personaggi, $compendiums compendi custom)."

    // Status, senses & defenses dialog
    override val statusUpper = "INFO"
    override val statusDialogTitle = "Info, Sensi e Difese"
    override val statusTabConditions = "CONDIZIONI"
    override val statusTabSenses = "SENSI"
    override val statusTabDefenses = "DIFESE"
    override fun senseName(key: String) = when (key.lowercase()) {
        "darkvision" -> "Scurovisione"
        "blindsight" -> "Vista Cieca"
        "tremorsense" -> "Vista Tellurica"
        "truesight" -> "Visione del Vero"
        else -> key
    }
    override fun conditionImmunityName(key: String) = when (key) {
        "Disease" -> "Malattie"
        "Sleep" -> "Sonno magico"
        else -> conditions.firstOrNull { it.key == key }?.name ?: key
    }
    override val sensesAutoSectionTitle = "SENSI ATTIVI"
    override val sensesManualHint = "Aggiungi portate extra o temporanee (es. oggetti magici o incantesimi):"
    override val sensesEmptyHint = "Nessun senso speciale attivo."
    override val damageResistancesTitle = "RESISTENZE AI DANNI"
    override val damageImmunitiesTitle = "IMMUNITÀ AI DANNI"
    override val damageVulnerabilitiesTitle = "VULNERABILITÀ AI DANNI"
    override val conditionImmunitiesTitle = "IMMUNITÀ A CONDIZIONI"
    override val autoFromCompendiumTag = "Auto"
    override val defensesManualHint = "I tag teal provengono in automatico da razza, classe o sottoclasse. Tocca per attivare/disattivare voci manuali (oro)."
    override fun activeConditionsCountShort(count: Int) = if (count == 1) "1 Condizione" else "$count Condizioni"

    // Auto-evolution, custom class & spell slot deltas
    override val autoEvolutionSubtitleOn =
        "Razza, background, classi, slot, velocità e capacità evolvono automaticamente dal compendio."
    override val autoEvolutionSubtitleOff =
        "Modalità manuale: inserisci razza, background e classi custom senza tracciamento automatico."
    override val customClassUpper = "CLASSE CUSTOM"
    override val customClassNotTrackedHint = "Classe Custom · non tracciata dal compendio"
    override val customizeClassUpper = "CUSTOMIZZA"
    override val customizedBadgeUpper = "CUSTOMIZZATA"
    override val resetDefaultsUpper = "RIPRISTINA"
    override val classCustomizeSectionTitle = "Personalizzazione classe"
    override fun castingAbilityRemapHint(fromAbility: String, toAbility: String) =
        "Le capacità di classe basate su $fromAbility ora usano $toAbility."
    override fun spellSlotBaseDelta(base: Int, bonusFormatted: String) = "Base $base ($bonusFormatted)"
    override val resetSlotsBaseUpper = "RIPRISTINA BASE"

    // Automatic AC formulas & enriched PDF export
    override val acBreakdownSectionTitle = "CALCOLO CA"
    override fun acBlockedByArmor(label: String) = "$label: disattivata (armatura equipaggiata)"
    override fun acBlockedByShield(label: String) = "$label: disattivata (scudo equipaggiato)"
    override fun acBlockedByAttunement(label: String) = "$label: disattivato (richiede sintonia)"
    override val attunementRequiredForMagicHint = "Richiede sintonia per i bonus magici"
    override val acShieldBonusLabel = "Scudo"
    override val pdfSensesPrefix = "Sensi"
    override val pdfResistancesPrefix = "Resistenze"
    override val pdfImmunitiesPrefix = "Immunità"
    override val pdfVulnerabilitiesPrefix = "Vulnerabilità"
    override val pdfConditionImmunitiesPrefix = "Immunità condizioni"
    override val pdfConditionsPrefix = "Condizioni attive"
    override val pdfPassiveInsightShort = "Intuizione passiva"
    override val pdfPassiveInvestigationShort = "Indagare passivo"
    override val pdfAttunementPrefix = "Sintonia"
    override val pdfArmorPenaltyPrefix = "Penalità armatura"
    override val pdfStealthDisadvShort = "Svantaggio Furtività"
    override val pdfAcFormulaPrefix = "CA"
    override val pdfNotesPrefix = "Note"

    // Wearable slots & passive item bonuses
    override val wearableSlotLabel = "Categoria indossabile"
    override val wearableEquippedCheckLabel = "Indossato / Equipaggiato"
    override val passiveBonusesSectionTitle = "Bonus passivi (quando indossato)"
    override val passiveAcBonusLabel = "Bonus CA"
    override val passiveAcUnarmoredOnlyLabel = "Solo senza armatura né scudo"
    override val passiveUnarmoredAcBaseLabel = "CA base senza armatura (0 = disattivata)"
    override val passiveAllSavesBonusLabel = "Bonus a tutti i tiri salvezza"
    override val passiveAllChecksBonusLabel = "Bonus a tutte le prove di abilità"
    override val passiveMinScoreShort = "min"
    override val passiveAllSavesShort = "TS"
    override val passiveAllChecksShort = "Prove"

    // Jack of All Trades, Powerful Build, Fighting Styles, Rechargeable Charges
    override fun jackOfAllTradesBanner(bonus: Int) = "Factotum (+$bonus alle prove senza competenza)"
    override val powerfulBuildBadge = "Corporatura Possente (×2)"
    override val fightingStylesActiveTitle = "Stili di combattimento"
    override fun fightingStyleName(styleId: String) = when (styleId) {
        "archery" -> "Tiro con l'Arco"
        "blind_fighting" -> "Combattere alla Cieca"
        "defense" -> "Difesa"
        "dueling" -> "Duellare"
        "great_weapon_fighting" -> "Armi Possenti"
        "interception" -> "Intercettazione"
        "protection" -> "Protezione"
        "thrown_weapon_fighting" -> "Armi da Lancio"
        "two_weapon_fighting" -> "Due Armi"
        "unarmed_fighting" -> "Combattere Disarmato"
        "mariner" -> "Marinaio"
        else -> styleId
    }
    override fun fightingStyleInactiveReason(reasonKey: String) = when (reasonKey) {
        "needs_armor" -> "richiede armatura"
        "needs_ranged" -> "richiede arma a distanza"
        "needs_one_hand_melee" -> "richiede 1 arma mischia a 1 mano"
        "needs_two_hand_melee" -> "richiede arma a 2 mani / versatile con mano libera"
        "needs_two_weapons" -> "richiede 2 armi mischia (senza scudo)"
        "needs_shield" -> "richiede scudo"
        "needs_weapon_or_shield" -> "richiede arma o scudo"
        "needs_thrown" -> "richiede arma da lancio"
        "needs_no_heavy_or_shield" -> "non con armatura pesante o scudo"
        else -> "vincolo non soddisfatto"
    }
    override fun fightingStyleUnarmedDetail(die: String, handsFree: Boolean) =
        if (handsFree) "$die (mani libere)" else "$die (con arma/scudo)"
    override fun fightingStyleThrownHint(bonus: Int) = "+$bonus lancio"
    override val acBlockedNoArmorHint = "richiede armatura"
    override val acBlockedHeavyOrShieldHint = "disattivo con armatura pesante o scudo"
    override val chargesSectionTitle = "Cariche ricaricabili"
    override val maxChargesLabel = "Cariche massime (0 = nessuna)"
    override val chargeRechargeLabel = "Ricarica cariche"
    override val chargeRechargeFormulaLabel = "Formula ricarica (es. 1d6+1, opzionale)"
    override fun chargeRechargeName(key: String) = when (key) {
        "Dawn" -> "Alba"
        "Long Rest" -> "Riposo Lungo"
        "Short Rest" -> "Riposo Breve"
        "Never" -> "Mai"
        else -> key
    }
    override fun chargesCounterLabel(remaining: Int, max: Int) = "Cariche: $remaining / $max"

    // Equipment compendium advanced filters
    override val equipmentFilterCategoryLabel = "Categoria"
    override val equipmentFilterAttackTypeLabel = "Attacco"
    override val equipmentFilterMagicLabel = "Natura"
    override val equipmentFilterStandardOption = "Standard"
    override val equipmentFilterMagicOption = "Magico"
    override val equipmentFilterAttunementLabel = "Sintonia"
    override val equipmentFilterRequiresAttunementOption = "Richiede sintonia"
    override val equipmentFilterNoAttunementOption = "Senza sintonia"
    override val equipmentFilterPropertiesLabel = "Proprietà"
    override fun weaponPropertyFilterName(key: String) = when (key) {
        "finesse" -> "Accurata"
        "light" -> "Leggera"
        "heavy" -> "Pesante"
        "two_handed" -> "A due mani"
        "versatile" -> "Versatile"
        "thrown" -> "Da lancio"
        "reach" -> "Portata"
        "ammunition" -> "Munizioni"
        "loading" -> "Ricarica"
        "special" -> "Speciale"
        else -> key
    }
    override fun consumableSubcategoryName(key: String) = when (key) {
        "Potion" -> "Pozioni"
        "Scroll" -> "Pergamene"
        "Wand" -> "Bacchette"
        "Staff" -> "Bastoni / Staffe"
        "OtherConsumable" -> "Altro"
        else -> key
    }
    override val weaponManualOverrideHint = "Valore manuale (sovrascrive Accurata / Arti Marziali)"
    override val resetAutoUpper = "RIPRISTINA AUTO"
}
