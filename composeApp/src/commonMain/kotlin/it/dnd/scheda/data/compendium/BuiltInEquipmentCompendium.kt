package it.dnd.scheda.data.compendium

import it.dnd.scheda.data.serialization.EquipmentCompendiumSerializer
import it.dnd.scheda.domain.model.AppLanguage
import it.dnd.scheda.domain.model.EquipmentCompendium
import it.dnd.scheda.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

object BuiltInEquipmentCompendium {
    private val cache = mutableMapOf<AppLanguage, EquipmentCompendium>()

    @OptIn(ExperimentalResourceApi::class)
    suspend fun load(language: AppLanguage): EquipmentCompendium? {
        cache[language]?.let { return it }
        val filePath = when (language) {
            AppLanguage.ITALIAN -> "files/equipment_srd_it.json"
            AppLanguage.ENGLISH -> "files/equipment_srd_en.json"
        }
        val raw = runCatching {
            Res.readBytes(filePath).decodeToString()
        }.getOrNull() ?: return null

        val id = if (language == AppLanguage.ITALIAN) "builtin_equip_srd_it" else "builtin_equip_srd_en"
        val parsed = EquipmentCompendiumSerializer.decodeBuiltIn(
            raw = raw,
            id = id,
            defaultName = "SRD 5.1"
        ) ?: return null
        cache[language] = parsed
        return parsed
    }

    suspend fun loadAll(): List<EquipmentCompendium> {
        return AppLanguage.entries.mapNotNull { load(it) }
    }
}
