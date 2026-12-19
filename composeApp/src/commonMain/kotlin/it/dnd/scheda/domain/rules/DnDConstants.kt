package it.dnd.scheda.domain.rules

object DnDConstants {
    const val CURRENT_SCHEMA_VERSION = 13

    val HIT_DIE_SIZES = listOf(6, 8, 10, 12, 20)
    val HIT_DIE_LABELS = listOf("d6", "d8", "d10", "d12", "d20")

    val CASTING_ABILITY_KEYS = listOf("int", "wis", "cha")

    val SPELL_SCHOOLS = listOf(
        "Abjuration", "Enchantment", "Divination", "Conjuration",
        "Illusion", "Evocation", "Necromancy", "Transmutation"
    )

    val ABILITY_KEYS = listOf("str", "dex", "con", "int", "wis", "cha")
    val ABILITY_NAMES = listOf(
        "Strength", "Dexterity", "Constitution", "Intelligence", "Wisdom", "Charisma"
    )

    // Keep exact 0..17 index ordering for compatibility with saved skill maps.
    val SKILL_NAMES = listOf(
        "Acrobatics", "Animal Handling", "Arcana", "Athletics", "Stealth",
        "Investigation", "Deception", "Intimidation", "Performance", "Insight",
        "Medicine", "Nature", "Perception", "Persuasion", "Sleight of Hand",
        "Religion", "Survival", "History"
    )

    val SKILL_ABILITIES = listOf(
        "dex", "wis", "int", "str", "dex", "int", "cha", "cha", "cha", "wis",
        "wis", "int", "wis", "cha", "dex", "int", "wis", "int"
    )

    const val DAMAGE_TYPE_NONE = "None"
    val DAMAGE_TYPES = listOf(
        "Bludgeoning", "Slashing", "Piercing", "Acid", "Cold", "Fire",
        "Force", "Lightning", "Necrotic", "Poison", "Psychic", "Radiant", "Thunder"
    )
    val SENSE_KEYS = listOf("darkvision", "blindsight", "tremorsense", "truesight")
    val CONDITION_IMMUNITY_KEYS = listOf(
        "Charmed", "Deafened", "Disease", "Exhaustion", "Frightened",
        "Grappled", "Paralyzed", "Petrified", "Poisoned", "Prone",
        "Restrained", "Sleep", "Stunned"
    )

    val EQUIPMENT_TYPES = listOf("Weapon", "Armor", "Shield", "Wearable", "Consumable", "Other")
    val WEARABLE_CATEGORIES = listOf("Ring", "Head", "Neck", "Cloak", "Hands", "Feet", "Waist", "Body", "OtherWearable")
    val WEARABLE_FILTER_SLOTS = listOf("Armor", "Shield") + WEARABLE_CATEGORIES
    val WEAPON_CATEGORIES = listOf("Simple", "Martial")
    val ARMOR_CATEGORIES = listOf("Light", "Medium", "Heavy", "Special")
    val WEAPON_TYPES = listOf("Melee", "Ranged")
    val ARMOR_PROFICIENCY_CATEGORIES = listOf("Light", "Medium", "Heavy", "Shields")

    val ABILITY_RECHARGES = listOf("Short Rest", "Long Rest", "Never")
    val CHARGE_RECHARGE_OPTIONS = listOf("Dawn", "Long Rest", "Short Rest", "Never")
    val FEATURE_CATEGORIES = listOf("Class Feature", "Racial Trait", "Misc")

    val FEATURE_USE_SCALING_KEYS = listOf(
        "none", "proficiency", "proficiency_x2", "str", "dex", "con", "int", "wis", "cha",
        "level", "half_level", "half_level_up", "level_x5", "thresholds"
    )

    val COIN_KEYS = listOf("bronze", "silver", "electrum", "gold", "platinum")
    val SPEED_KEYS = listOf("speed", "swimSpeed", "climbSpeed", "flySpeed")
    val CREATURE_SIZES = listOf("Tiny", "Small", "Medium", "Large", "Huge", "Gargantuan")

    val DEFAULT_NOTE_CATEGORIES = listOf(
        "General",
        "Quests",
        "NPCs",
        "Locations",
        "History & Lore",
        "Clues & Items"
    )

    val CONDITION_KEYS = listOf(
        "Blinded",
        "Charmed",
        "Grappled",
        "Deafened",
        "Poisoned",
        "Incapacitated",
        "Exhaustion",
        "Invisible",
        "Paralyzed",
        "Petrified",
        "Unconscious",
        "Prone",
        "Frightened",
        "Stunned",
        "Restrained"
    )
}

data class ConditionInfo(
    val key: String,
    val name: String,
    val effect: String
)
