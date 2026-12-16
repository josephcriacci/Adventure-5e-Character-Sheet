package it.dnd.scheda.data.serialization

import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.domain.model.CharacterCompendiumLocale
import it.dnd.scheda.domain.model.CompendiumBackground
import it.dnd.scheda.domain.model.CompendiumClass
import it.dnd.scheda.domain.model.CompendiumFeatureOption
import it.dnd.scheda.domain.model.CompendiumFeaturePool
import it.dnd.scheda.domain.model.CompendiumFeatureTemplate
import it.dnd.scheda.domain.model.CompendiumRace
import it.dnd.scheda.domain.model.CompendiumSpeedModifier
import it.dnd.scheda.domain.model.CompendiumSubclass
import it.dnd.scheda.domain.model.CompendiumSubclassSpellGrant
import it.dnd.scheda.domain.rules.DnDConstants
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.UUID

object CharacterCompendiumSerializer {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    private val prettyJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encodeList(compendiums: List<CharacterCompendium>): String = json.encodeToString(compendiums)

    fun decodeList(raw: String): List<CharacterCompendium> {
        return runCatching {
            json.decodeFromString<List<CharacterCompendium>>(raw)
                .map { normalize(it, isBuiltIn = false) }
                .filter { it.totalEntries > 0 }
        }.getOrDefault(emptyList())
    }

    fun decodeBuiltIn(raw: String, id: String, defaultName: String): CharacterCompendium? {
        return runCatching {
            val parsed = json.decodeFromString<CharacterCompendium>(raw)
            normalize(
                parsed.copy(id = id, name = parsed.name.ifBlank { defaultName }),
                isBuiltIn = true
            )
        }.getOrNull()
    }

    fun decodeImported(raw: String, fallbackName: String): CharacterCompendium? {
        return runCatching {
            val parsed = json.decodeFromString<CharacterCompendium>(raw)
            val normalized = normalize(
                parsed.copy(
                    id = UUID.randomUUID().toString(),
                    name = parsed.name.trim().ifBlank { fallbackName }
                ),
                isBuiltIn = false
            )
            if (normalized.totalEntries <= 0) null else normalized
        }.getOrNull()
    }

    private fun normalize(comp: CharacterCompendium, isBuiltIn: Boolean): CharacterCompendium {
        val normalizedLanguages = comp.languages
            .mapNotNull { (rawCode, loc) ->
                val code = rawCode.trim().lowercase(Locale.ROOT)
                if (code.isEmpty()) return@mapNotNull null
                val cleanLoc = CharacterCompendiumLocale(
                    name = loc.name.trim(),
                    source = loc.source.trim(),
                    races = normalizeRaces(loc.races),
                    backgrounds = normalizeBackgrounds(loc.backgrounds),
                    classes = normalizeClasses(loc.classes)
                )
                if (cleanLoc.totalEntries <= 0) null else code to cleanLoc
            }
            .toMap()

        return comp.copy(
            id = comp.id.ifBlank { UUID.randomUUID().toString() },
            name = comp.name.trim(),
            source = comp.source.trim(),
            isBuiltIn = isBuiltIn,
            races = if (normalizedLanguages.isNotEmpty()) emptyList() else normalizeRaces(comp.races),
            backgrounds = if (normalizedLanguages.isNotEmpty()) emptyList() else normalizeBackgrounds(comp.backgrounds),
            classes = if (normalizedLanguages.isNotEmpty()) emptyList() else normalizeClasses(comp.classes),
            languages = normalizedLanguages
        )
    }

    private val VALID_ARMOR_RESTRICTIONS = setOf("none", "unarmored", "no_heavy", "no_medium_heavy")

    private fun normalizeArmorRestriction(raw: String): String {
        val clean = raw.trim().lowercase(Locale.ROOT)
        return if (clean in VALID_ARMOR_RESTRICTIONS) clean else "none"
    }

    private fun normalizeSpeedModifiers(mods: List<CompendiumSpeedModifier>): List<CompendiumSpeedModifier> =
        mods.mapNotNull { mod ->
            val swim = mod.swimSpeedCells.coerceIn(-1, 50)
            val fly = mod.flySpeedCells.coerceIn(-1, 50)
            if (mod.walkBonusCells == 0 && mod.walkBonusByLevel.isEmpty() && swim == 0 && fly == 0) {
                null
            } else {
                mod.copy(
                    minLevel = mod.minLevel.coerceIn(1, 20),
                    label = mod.label.trim(),
                    swimSpeedCells = swim,
                    flySpeedCells = fly,
                    armorRestriction = normalizeArmorRestriction(mod.armorRestriction)
                )
            }
        }

    private fun normalizeRaces(races: List<CompendiumRace>): List<CompendiumRace> =
        races.mapNotNull { r ->
            val cleanName = r.name.trim()
            if (cleanName.isEmpty()) null else r.copy(
                id = r.id.ifBlank { slug(cleanName) },
                name = cleanName,
                size = r.size.takeIf { it in DnDConstants.CREATURE_SIZES } ?: "Medium",
                speedCells = r.speedCells.coerceIn(1, 50),
                swimSpeedCells = r.swimSpeedCells.coerceIn(-1, 50),
                flySpeedCells = r.flySpeedCells.coerceIn(-1, 50),
                flyArmorRestriction = normalizeArmorRestriction(r.flyArmorRestriction),
                traits = r.traits.filter { it.name.isNotBlank() }
            )
        }

    private fun normalizeBackgrounds(backgrounds: List<CompendiumBackground>): List<CompendiumBackground> =
        backgrounds.mapNotNull { bg ->
            val cleanName = bg.name.trim()
            if (cleanName.isEmpty()) null else bg.copy(
                id = bg.id.ifBlank { slug(cleanName) },
                name = cleanName,
                features = bg.features.filter { it.name.isNotBlank() }
            )
        }

    private fun normalizeClasses(classes: List<CompendiumClass>): List<CompendiumClass> =
        classes.mapNotNull { cls ->
            val cleanName = cls.name.trim()
            if (cleanName.isEmpty()) null else cls.copy(
                id = cls.id.ifBlank { slug(cleanName) },
                name = cleanName,
                hitDie = cls.hitDie.takeIf { it in DnDConstants.HIT_DIE_SIZES } ?: 8,
                castingAbility = cls.castingAbility.takeIf { it in DnDConstants.CASTING_ABILITY_KEYS } ?: "int",
                subclassLevel = cls.subclassLevel.coerceIn(1, 20),
                features = cls.features.filter { it.name.isNotBlank() },
                featurePools = normalizePools(cls.featurePools),
                speedModifiers = normalizeSpeedModifiers(cls.speedModifiers),
                subclasses = cls.subclasses.mapNotNull { sub ->
                    val subName = sub.name.trim()
                    if (subName.isEmpty()) null else sub.copy(
                        id = sub.id.ifBlank { slug(subName) },
                        name = subName,
                        features = sub.features.filter { it.name.isNotBlank() },
                        featurePools = normalizePools(sub.featurePools),
                        alwaysPreparedSpells = sub.alwaysPreparedSpells.mapNotNull { grant ->
                            val cleanId = grant.spellId.trim()
                            val cleanName = grant.spellName.trim()
                            if (cleanId.isEmpty() && cleanName.isEmpty()) {
                                null
                            } else {
                                CompendiumSubclassSpellGrant(
                                    minLevel = grant.minLevel.coerceIn(1, 20),
                                    spellId = cleanId,
                                    spellName = cleanName,
                                    spellLevel = if (grant.spellLevel in 0..9) grant.spellLevel else -1
                                )
                            }
                        },
                        expandedSpellList = sub.expandedSpellList
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase(Locale.ROOT) },
                        expandedSpellClasses = sub.expandedSpellClasses
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase(Locale.ROOT) },
                        speedModifiers = normalizeSpeedModifiers(sub.speedModifiers)
                    )
                }
            )
        }

    private fun normalizePools(pools: List<CompendiumFeaturePool>): List<CompendiumFeaturePool> =
        pools.mapNotNull { pool ->
            val poolName = pool.name.trim()
            val cleanOpts = pool.options.mapNotNull { opt ->
                val optName = opt.name.trim()
                if (optName.isEmpty()) null else opt.copy(
                    id = opt.id.trim().ifBlank { slug(optName) },
                    name = optName,
                    minLevel = opt.minLevel.coerceIn(1, 20),
                    prerequisite = opt.prerequisite.trim(),
                    description = opt.description.trim(),
                    speedModifiers = normalizeSpeedModifiers(opt.speedModifiers)
                )
            }
            if (poolName.isEmpty() || cleanOpts.isEmpty()) null else pool.copy(
                id = pool.id.trim().ifBlank { slug(poolName) },
                name = poolName,
                minLevel = pool.minLevel.coerceIn(1, 20),
                options = cleanOpts
            )
        }

    private fun slug(name: String): String =
        name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { UUID.randomUUID().toString() }

    fun sampleTemplateJson(language: AppLanguage): String {
        val sample = if (language == AppLanguage.ITALIAN) {
            CharacterCompendium(
                id = "custom-character-template",
                name = "Il mio compendio personaggio",
                source = "Homebrew",
                isBuiltIn = false,
                races = listOf(
                    CompendiumRace(
                        id = "elfo_silvano_esempio",
                        name = "Elfo dei Boschi (Esempio)",
                        size = "Medium",
                        speedCells = 7,
                        traits = listOf(
                            CompendiumFeatureTemplate(
                                name = "Maschera della Selva",
                                minLevel = 1,
                                description = "Puoi tentare di nasconderti anche quando sei solo leggermente oscurato da fogliame, pioggia intensa o nebbia.",
                                isPassive = true
                            )
                        )
                    )
                ),
                backgrounds = listOf(
                    CompendiumBackground(
                        id = "soldato_esempio",
                        name = "Soldato (Esempio)",
                        description = "Hai servito in un esercito regolare o in una compagnia mercenaria.",
                        features = listOf(
                            CompendiumFeatureTemplate(
                                name = "Grado Militare",
                                minLevel = 1,
                                description = "I soldati fedeli alla tua vecchia organizzazione militare riconoscono ancora la tua autorità e influenza.",
                                isPassive = true
                            )
                        )
                    )
                ),
                classes = listOf(
                    CompendiumClass(
                        id = "fighter",
                        name = "Guerriero",
                        hitDie = 10,
                        isSpellcaster = false,
                        subclassLevel = 3,
                        features = emptyList(),
                        subclasses = listOf(
                            CompendiumSubclass(
                                id = "maestro_battaglia_esempio",
                                name = "Maestro di Battaglia (Esempio)",
                                features = listOf(
                                    CompendiumFeatureTemplate(
                                        name = "Superiorità in Combattimento",
                                        minLevel = 3,
                                        description = "Ottieni 4 dadi di superiorità (d8) da spendere per le manovre; li recuperi con un riposo breve o lungo.",
                                        isPassive = false,
                                        unlimitedUses = false,
                                        baseUses = 4,
                                        useScaling = "none",
                                        recharge = "Short Rest"
                                    )
                                )
                            )
                        )
                    )
                )
            )
        } else {
            CharacterCompendium(
                id = "custom-character-template",
                name = "My Custom Character Compendium",
                source = "Homebrew",
                isBuiltIn = false,
                races = listOf(
                    CompendiumRace(
                        id = "wood_elf_example",
                        name = "Wood Elf (Example)",
                        size = "Medium",
                        speedCells = 7,
                        traits = listOf(
                            CompendiumFeatureTemplate(
                                name = "Mask of the Wild",
                                minLevel = 1,
                                description = "You can attempt to hide even when you are only lightly obscured by foliage, heavy rain, falling snow, mist, and other natural phenomena.",
                                isPassive = true
                            )
                        )
                    )
                ),
                backgrounds = listOf(
                    CompendiumBackground(
                        id = "soldier_example",
                        name = "Soldier (Example)",
                        description = "War has been your life for as long as you care to remember.",
                        features = listOf(
                            CompendiumFeatureTemplate(
                                name = "Military Rank",
                                minLevel = 1,
                                description = "Soldiers loyal to your former military organization still recognize your authority and influence.",
                                isPassive = true
                            )
                        )
                    )
                ),
                classes = listOf(
                    CompendiumClass(
                        id = "fighter",
                        name = "Fighter",
                        hitDie = 10,
                        isSpellcaster = false,
                        subclassLevel = 3,
                        features = emptyList(),
                        subclasses = listOf(
                            CompendiumSubclass(
                                id = "battle_master_example",
                                name = "Battle Master (Example)",
                                features = listOf(
                                    CompendiumFeatureTemplate(
                                        name = "Combat Superiority",
                                        minLevel = 3,
                                        description = "You gain 4 superiority dice (d8) to fuel maneuvers, regained on a short or long rest.",
                                        isPassive = false,
                                        unlimitedUses = false,
                                        baseUses = 4,
                                        useScaling = "none",
                                        recharge = "Short Rest"
                                    )
                                )
                            )
                        )
                    )
                )
            )
        }
        return prettyJson.encodeToString(sample)
    }
}
