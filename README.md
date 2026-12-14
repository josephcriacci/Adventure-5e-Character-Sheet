# Adventure — 5e Character Sheet (`DnD-KMP`)

A cross-platform **Dungeons & Dragons 5th Edition (2014)** character sheet application built with **Kotlin Multiplatform** and **Compose Multiplatform** for **Android** and **Desktop (JVM)**.

The app works completely offline with local storage, supports **multiple languages** (English and Italian out of the box, with an extensible i18n architecture), and features a responsive dark interface that adapts seamlessly to phones, tablets, and desktop screens.

---

## Key Features

### Character Roster, Portability & Preferences

- **Multi-character roster**: create, edit, and delete multiple character sheets stored locally on your device, sorted alphabetically and each with a customizable portrait.
- **Universal JSON import/export (Schema v13)**: export and share individual character sheets as `.json` files (including Base64-encoded portraits) using canonical English 5e keys so sheets are portable across languages, with automatic migration from legacy schemas (`v1–v12`).
- **Fillable PDF export**: automatically populates and exports the official 5e fillable character sheet (`5E_CharacterSheet_Fillable.pdf`), including stats, saving throws, skills, AC, languages & proficiencies, spells (with prepared / always-prepared flags), feature names, and companion stat blocks.
- **Multi-language support**: switch instantly at runtime between **English** and **Italian** from **Options** without restarting the app.
- **Configurable units**: choose between **Feet (`ft`)**, **Meters (`m`)**, or **Cells** for speeds, reach, and ranges (stored internally in cells: `1 cell = 5 ft = 1.5 m`, with cell equivalents displayed alongside speed), and between **Pounds (`lb`)** or **Kilograms (`kg`)** for equipment weight (`1 kg = 2 lb`).

### Character Sheet (up to 6 dynamic tabs)

> The **Spells** tab is automatically hidden if the character has no spellcasting class, and the **Companions** tab can be toggled from **Edit Character** (*Has familiar, companion, or mount*).

1. **Character**
   - **Profile & Multiclassing**: character name, race, creature size, portrait, and per-class Hit Dice (`d6`, `d8`, `d10`, `d12`, `d20`) with automatic total level calculation.
   - **Interactive combat stats**: **Hit Points** (current, max, temporary HP, damage/heal dialog), **Armor Class** (auto-calculated from equipped armor/shields with temporary AC modifiers & quick effects), **Initiative**, **Speed** (walk, swim, fly), **Passive Perception**, **Active Conditions** (with full 5e condition descriptions), **Proficiency Bonus**, and **Inspiration**.
   - **Ability Scores** (`STR`, `DEX`, `CON`, `INT`, `WIS`, `CHA`) with D&D-styled tiles and automatic modifiers, **Saving Throws**, and all **18 Skills** (none, half proficiency, proficiency, expertise).
   - **Languages & Proficiencies**: dedicated section for languages, tools (sorted alphabetically), and weapon/armor/shield proficiencies (generic categories first, followed by specific proficiencies in alphabetical order).
   - **Short Rest** (spend Hit Dice by die size and recharge short-rest features) and **Long Rest** (restore HP, spell slots, features, short rests, and all Hit Dice).
2. **Equipment**
   - Organized into **Weapons**, **Defense** (armor & shields), **Consumables**, and **Misc**, with total carried weight calculation.
   - **Weapons**: automatic attack roll & damage calculation (proficiency, ability modifiers, extra damage dice, properties, reach/range, two-handed).
   - **Armor & Shields**: equippable Light, Medium, Heavy, Shields, and **Special** armor (`10 + Ability modifier + DEX modifier`, e.g., Barbarian or Monk *Unarmored Defense*) with automatic AC updates and DEX cap handling.
   - **Consumables**: tracks item count and remaining uses per item.
   - **Carrying Capacity**: automatic 5e encumbrance calculation (`15 × STR`, `2×` for Push/Drag/Lift, creature size multipliers from *Tiny* to *Gargantuan*) with a progress bar, percentage indicator, and overload warnings.
   - **Coins** (Copper, Silver, Electrum, Gold, Platinum) with quick +/- controls and a transaction dialog (spend, gain, set).
3. **Features**
   - Categorized into **Class Features**, **Racial Traits**, and **Misc**.
   - Supports passive features, unlimited-use features, and limited-use features with automatic scaling (fixed base, ability modifier, character level, or half level) and short/long rest recharge.
4. **Spells**
   - **Per-class multiclass spellcasting**: configure each class as **None**, **Prepared Spellcaster**, or **Known / Innate Spellcaster** with its own casting ability (`INT`, `WIS`, `CHA`), Spell Save DC, Spell Attack bonus, and separate spell list.
   - **Prepared Spellcasters**: choose **Full Caster** (`class level + ability mod`) or **Half Caster** (`⌊class level / 2⌋ + ability mod`) automatic base prepared limit with optional manual bonus/malus adjustments, plus **"Always Prepared"** spells (e.g. domain/oath spells) that do not count toward the limit.
   - **Known / Innate Spellcasters**: track known cantrips and leveled spells against editable limits with over-limit red highlighting.
   - Shared **Spell Slots** tracker (1st–9th level) and level-filterable **Spellbook** with magic schools, concentration (`C`), and ritual (`R`) tags.
5. **Companions**
   - Full stat sheets for one or more familiars, animal companions, mounts, or sidekicks — including HP, AC, ability scores, saving throws, skills, conditions, features, and equipment.
6. **Notes**
   - Campaign notes organized into built-in categories (*General*, *Quests*, *NPCs*, *Locations*, *History & Lore*, *Clues & Items*) plus custom user categories.

---

## Tech Stack

| Component | Technology / Version |
| --- | --- |
| Language | Kotlin `2.0.21` (Kotlin Multiplatform) |
| UI | Compose Multiplatform `1.7.0` (Material 3) |
| Serialization | `kotlinx-serialization-json` `1.7.3` |
| Android Target | AGP `8.5.2`, `minSdk 24`, `compileSdk` / `targetSdk 34`, AndroidX Activity Compose `1.9.3` |
| Desktop Target | JVM `17`, `compose.desktop.currentOs` |
| PDF Export | Apache PDFBox `2.0.31` (Desktop) · `pdfbox-android` `2.0.27.0` (Android) |
| Build System | Gradle `8.9` |

---

## Project Structure

```text
DnD-KMP/
├── .github/workflows/
│   └── release.yaml                 # CI/CD pipeline for Android APK and Windows installer (.exe)
├── composeApp/
│   ├── build.gradle.kts             # KMP, Android, and Compose Desktop configuration
│   ├── icons/                       # Application icons (PNG / ICO)
│   └── src/
│       ├── commonMain/
│       │   ├── composeResources/    # Shared Compose resources (app_icon.png)
│       │   └── kotlin/it/dnd/scheda/
│       │       ├── App.kt                          # Compose entry point, theme, i18n provider, navigation
│       │       ├── domain/
│       │       │   ├── model/                      # Data models (CharacterModels, SpellModels, EquipmentModels, FeatureAndNoteModels, AppSettings)
│       │       │   └── rules/                      # 5e constants & rules (DnDConstants, CharacterRules, CompanionRules)
│       │       ├── data/
│       │       │   ├── serialization/              # JSON serialization & v1–v12 → v13 migration (SheetSerializer, SettingsSerializer)
│       │       │   └── pdf/                        # Shared AcroForm field mapper (PdfSheetFieldMapper)
│       │       ├── platform/
│       │       │   └── PlatformBridge.kt           # expect/actual interface for storage, file pickers, and PDF export
│       │       └── ui/
│       │           ├── i18n/                       # Type-safe localization (AppStrings, StringsIt, StringsEn)
│       │           ├── theme/                      # Color palette & custom Canvas tiles (AppColors, CustomCanvas)
│       │           ├── components/                 # Reusable UI (AppButtonsAndCards, AppInputs, AppDialogs, CombatDialogs, StatsSections)
│       │           ├── screens/                    # Top-level screens (CharacterListScreen, CharacterSheetScreen, OptionsScreen)
│       │           └── tabs/
│       │               ├── character/              # Character tab, combat stats, proficiencies, rests, profile editor
│       │               ├── equipment/              # Equipment tab, item form, coins, carrying capacity
│       │               ├── features/               # Features tab & form dialog
│       │               ├── spells/                 # Spells tab, class switcher, spell slots, spellbook, dialogs
│       │               ├── companion/              # Companion tab, combat stats, features, equipment
│       │               └── notes/                  # Campaign notes tab
│       ├── androidMain/
│       │   ├── assets/5E_CharacterSheet_Fillable.pdf
│       │   ├── AndroidManifest.xml
│       │   └── kotlin/it/dnd/scheda/
│       │       ├── MainActivity.kt
│       │       └── platform/
│       │           ├── PlatformStorage.android.kt
│       │           └── PdfSheetExporter.android.kt
│       └── desktopMain/
│           ├── resources/5E_CharacterSheet_Fillable.pdf
│           └── kotlin/it/dnd/scheda/
│               ├── Main.kt
│               └── platform/
│                   ├── PlatformStorage.desktop.kt
│                   └── PdfSheetExporter.desktop.kt
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

### Architecture & Persistence

The shared codebase in `commonMain` is layered into `domain`, `data`, `platform`, and `ui`: all 5e rules, JSON serialization/migrations, and PDF AcroForm mapping live in pure shared Kotlin. Platform-specific capabilities (local storage, image/file pickers, JSON import/export, and PDF generation) are abstracted via `it.dnd.scheda.platform.PlatformBridge`:

- **Desktop**: data is saved in `~/.dnd_sheet/` (`characters.json`, `settings.json`, and `portraits/`), automatically migrating any existing `~/.dnd_scheda/` folder.
- **Android**: data is stored in `SharedPreferences` (`character_roster` and `app_settings`), imported portraits are stored in app-private storage, and JSON/PDF import/export uses Android's Storage Access Framework (`ActivityResultContracts`).

### Adding a New Language

Localization is type-safe and powered by `AppStrings` + `LocalStrings` (`CompositionLocalProvider`):

1. Add a new entry to `AppLanguage` in `domain/model/AppSettings.kt`.
2. Create `Strings<Code>.kt` in `ui/i18n/` implementing `AppStrings` (the Kotlin compiler ensures every string is translated).
3. Register the new language in `stringsFor()` inside `ui/i18n/AppStrings.kt`.

---

## Requirements & Running Locally

### Prerequisites

- **JDK 17** (e.g. Eclipse Temurin 17)
- **Android SDK** with API `34` (required only for building the Android target)

### Run on Desktop (JVM)

```bash
./gradlew :composeApp:run
```

### Build Android APK

Debug APK:

```bash
./gradlew :composeApp:assembleDebug
```

Signed release APK:

```bash
./gradlew :composeApp:assembleRelease
```

> The `release` signing config expects `dnd-sheet.jks` in the project root (alias `release`) and `STORE_PASSWORD` / `KEY_PASSWORD` defined in `local.properties` or as environment variables.

### Build Windows Installer (`.exe`)

On Windows, generate the native installer with:

```powershell
.\gradlew.bat :composeApp:packageExe
```

The installer is output to `composeApp/build/compose/binaries/main/exe/`.

---

## Automated Releases (CI/CD)

The GitHub Actions workflow (`.github/workflows/release.yaml`) triggers automatically when pushing a `v*` tag (e.g. `v1.2.0`):

1. Extracts the version from the tag (`APP_VERSION`).
2. Builds the signed Android APK (`Adventure-5eCharacterSheet.apk`) on `ubuntu-latest` using the `KEYSTORE_BASE64`, `STORE_PASSWORD`, and `KEY_PASSWORD` secrets.
3. Builds the Windows installer (`.exe`) on `windows-latest`.
4. Publishes both artifacts to a **GitHub Release** with auto-generated release notes.

> On CI (`CI=true`), `settings.gradle.kts` automatically uses Google's Maven Central mirror to avoid Maven Central `429 Too Many Requests` rate limiting on shared runner IPs.

---

## Legal Notice & SRD 5.1 Attribution

This work includes material taken from the System Reference Document 5.1 (“SRD 5.1”) by Wizards of the Coast LLC and available at https://dnd.wizards.com/resources/systems-reference-document. The SRD 5.1 is licensed under the Creative Commons Attribution 4.0 International License available at https://creativecommons.org/licenses/by/4.0/legalcode.

*Italiano:* Questo lavoro include materiale del System Reference Document 5.1 (“SRD 5.1”) di Wizards of the Coast LLC disponibile al sito https://dnd.wizards.com/it/resources/systems-reference-document. L’SRD 5.1 è concesso in licenza sotto l’Attribuzione 4.0 Internazionale di Creative Commons disponibile al sito https://creativecommons.org/licenses/by/4.0/legalcode.it.
