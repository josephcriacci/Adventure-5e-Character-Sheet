package it.dnd.scheda.data.compendium

import it.dnd.scheda.data.serialization.CharacterCompendiumSerializer
import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.CharacterCompendium
import it.dnd.scheda.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

object BuiltInCharacterCompendium {
    private val cache = mutableMapOf<AppLanguage, CharacterCompendium>()

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(language: AppLanguage): CharacterCompendium? {
        cache[language]?.let { return it }
        val filePath = when (language) {
            AppLanguage.ITALIAN -> "files/character_srd_it.json"
            AppLanguage.ENGLISH -> "files/character_srd_en.json"
        }
        val raw = runCatching {
            Res.readBytes(filePath).decodeToString()
        }.getOrNull() ?: return null

        val id = if (language == AppLanguage.ITALIAN) "builtin_char_srd_it" else "builtin_char_srd_en"
        val parsed = CharacterCompendiumSerializer.decodeBuiltIn(
            raw = raw,
            id = id,
            defaultName = "SRD 5.1"
        ) ?: return null
        cache[language] = parsed
        return parsed
    }

    suspend fun loadAll(): List<CharacterCompendium> {
        return AppLanguage.entries.mapNotNull { load(it) }
    }
}
