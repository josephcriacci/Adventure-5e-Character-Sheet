package it.dnd.scheda.data.compendium

import it.dnd.scheda.data.serialization.SpellCompendiumSerializer
import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.SpellCompendium
import it.dnd.scheda.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

object BuiltInSpellCompendium {
    private val cache = mutableMapOf<AppLanguage, SpellCompendium>()

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(language: AppLanguage): SpellCompendium? {
        cache[language]?.let { return it }
        val filePath = when (language) {
            AppLanguage.ITALIAN -> "files/spells_srd_it.json"
            AppLanguage.ENGLISH -> "files/spells_srd_en.json"
        }
        val raw = runCatching {
            Res.readBytes(filePath).decodeToString()
        }.getOrNull() ?: return null

        val id = if (language == AppLanguage.ITALIAN) "builtin_srd_it" else "builtin_srd_en"
        val parsed = SpellCompendiumSerializer.decodeBuiltIn(
            raw = raw,
            id = id,
            defaultName = "SRD 5.1"
        ) ?: return null
        cache[language] = parsed
        return parsed
    }

    suspend fun loadAll(): List<SpellCompendium> {
        return AppLanguage.entries.mapNotNull { load(it) }
    }
}
