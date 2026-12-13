package com.example.planner

import androidx.annotation.RawRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.R

/**
 * Typ materiálu povrchu obalu zápisníka.
 */
enum class NotebookMaterialType {
    MATTE_LEATHER,
    CARBON_FIBER,
    SUEDE_VELOUR,
    PEBBLED_MOSS,
    BRUSHED_STEEL,
}

/**
 * Definícia farebnej a materiálovej témy zápisníka.
 */
@Immutable
data class NotebookThemeSpec(
    val id: String,
    val title: String,
    val materialDescription: String,
    val materialType: NotebookMaterialType,
    val obsidianBg: Color,
    val surfaceTop: Color,
    val surfaceMid: Color,
    val surfaceBottom: Color,
    val pageCardTop: Color,
    val pageCardBottom: Color,
    val editorFieldBg: Color,
    val accent: Color,
    val accentMuted: Color,
    val ivoryText: Color,
    val mutedText: Color,
    val divider: Color,
    val stitchColor: Color,
    val spiralDark: Color,
    val spiralMid: Color,
    val spiralHighlight: Color,
)

/**
 * 5 farebných a materiálových variácií v štýle tmavého zápisníka.
 */
val availablePlannerThemes: List<NotebookThemeSpec> = listOf(
    NotebookThemeSpec(
        id = "obsidian_leather",
        title = "OBSIDIÁN · KOŽA",
        materialDescription = "MATNÁ ČIERNA KOŽA S PREŠÍVANÍM",
        materialType = NotebookMaterialType.MATTE_LEATHER,
        obsidianBg = Color(0xFF050505),
        surfaceTop = Color(0xFF212124),
        surfaceMid = Color(0xFF1A1A1C),
        surfaceBottom = Color(0xFF121214),
        pageCardTop = Color(0xFF232326),
        pageCardBottom = Color(0xFF1B1B1E),
        editorFieldBg = Color(0xFF141416),
        accent = Color(0xFFD68D3A),
        accentMuted = Color(0xFF8C5B23),
        ivoryText = Color(0xFFEBE7DF),
        mutedText = Color(0xFF8E8C88),
        divider = Color(0xFF2C2C30),
        stitchColor = Color(0xFF343438),
        spiralDark = Color(0xFF18181A),
        spiralMid = Color(0xFF3E3E44),
        spiralHighlight = Color(0xFF7D7D86),
    ),
    NotebookThemeSpec(
        id = "carbon_titanium",
        title = "KARBÓN · TITÁN",
        materialDescription = "TKANÉ UHLÍKOVÉ VLÁKNO & TITÁN",
        materialType = NotebookMaterialType.CARBON_FIBER,
        obsidianBg = Color(0xFF040608),
        surfaceTop = Color(0xFF1D2126),
        surfaceMid = Color(0xFF16191D),
        surfaceBottom = Color(0xFF0F1215),
        pageCardTop = Color(0xFF1F242B),
        pageCardBottom = Color(0xFF171B20),
        editorFieldBg = Color(0xFF111418),
        accent = Color(0xFF53B8D4),
        accentMuted = Color(0xFF2C6A7D),
        ivoryText = Color(0xFFE6ECF0),
        mutedText = Color(0xFF86919B),
        divider = Color(0xFF282E36),
        stitchColor = Color(0xFF313842),
        spiralDark = Color(0xFF1A1F26),
        spiralMid = Color(0xFF4F5A66),
        spiralHighlight = Color(0xFF98A6B5),
    ),
    NotebookThemeSpec(
        id = "bordeaux_velour",
        title = "BORDÓ · VELÚR",
        materialDescription = "TMAVÝ ZAMAT & MEDENÝ AKCENT",
        materialType = NotebookMaterialType.SUEDE_VELOUR,
        obsidianBg = Color(0xFF080405),
        surfaceTop = Color(0xFF28191D),
        surfaceMid = Color(0xFF1E1316),
        surfaceBottom = Color(0xFF150D10),
        pageCardTop = Color(0xFF2C1D21),
        pageCardBottom = Color(0xFF201518),
        editorFieldBg = Color(0xFF170E11),
        accent = Color(0xFFDC866C),
        accentMuted = Color(0xFF8A4E3C),
        ivoryText = Color(0xFFF0E4E1),
        mutedText = Color(0xFFA08984),
        divider = Color(0xFF38262B),
        stitchColor = Color(0xFF473036),
        spiralDark = Color(0xFF221619),
        spiralMid = Color(0xFF6B473D),
        spiralHighlight = Color(0xFFAE7C6E),
    ),
    NotebookThemeSpec(
        id = "moss_brass",
        title = "MACH · MOSADZ",
        materialDescription = "ZRNO TMAVOZELENEJ KOŽE & MOSADZ",
        materialType = NotebookMaterialType.PEBBLED_MOSS,
        obsidianBg = Color(0xFF040705),
        surfaceTop = Color(0xFF1B231E),
        surfaceMid = Color(0xFF151B17),
        surfaceBottom = Color(0xFF0E1310),
        pageCardTop = Color(0xFF202923),
        pageCardBottom = Color(0xFF171E1A),
        editorFieldBg = Color(0xFF111613),
        accent = Color(0xFFCFA84E),
        accentMuted = Color(0xFF82682D),
        ivoryText = Color(0xFFE7EAE3),
        mutedText = Color(0xFF89948B),
        divider = Color(0xFF27322B),
        stitchColor = Color(0xFF4C442B),
        spiralDark = Color(0xFF231F14),
        spiralMid = Color(0xFF6E5C32),
        spiralHighlight = Color(0xFFB59A5B),
    ),
    NotebookThemeSpec(
        id = "steel_cobalt",
        title = "OCEĽ · KOBALT",
        materialDescription = "BRÚSENÝ TMAVÝ KOV & KOBALT",
        materialType = NotebookMaterialType.BRUSHED_STEEL,
        obsidianBg = Color(0xFF050609),
        surfaceTop = Color(0xFF20242E),
        surfaceMid = Color(0xFF181B23),
        surfaceBottom = Color(0xFF111319),
        pageCardTop = Color(0xFF242935),
        pageCardBottom = Color(0xFF1A1E27),
        editorFieldBg = Color(0xFF13161E),
        accent = Color(0xFF6E97F0),
        accentMuted = Color(0xFF3E5896),
        ivoryText = Color(0xFFE8ECF5),
        mutedText = Color(0xFF8B93A6),
        divider = Color(0xFF2D3342),
        stitchColor = Color(0xFF3C4457),
        spiralDark = Color(0xFF1B1F29),
        spiralMid = Color(0xFF556075),
        spiralHighlight = Color(0xFF9BA8C4),
    ),
)

fun findThemeById(id: String?): NotebookThemeSpec {
    return availablePlannerThemes.firstOrNull { it.id == id } ?: availablePlannerThemes.first()
}

val LocalPlannerTheme = staticCompositionLocalOf { availablePlannerThemes.first() }

/**
 * Farebné štítky pre vizuálne odlíšenie poznámok a úloh.
 */
@Immutable
data class ItemColorTag(
    val key: String,
    val label: String,
    val color: Color,
)

val itemColorTags: List<ItemColorTag> = listOf(
    ItemColorTag(key = "DEFAULT", label = "KLASICKÁ", color = Color(0xFF7B7A77)),
    ItemColorTag(key = "AMBER", label = "JANTÁR", color = Color(0xFFD68D3A)),
    ItemColorTag(key = "CRIMSON", label = "KARMÍN", color = Color(0xFFD05858)),
    ItemColorTag(key = "EMERALD", label = "SMARAGD", color = Color(0xFF4CA87A)),
    ItemColorTag(key = "COBALT", label = "KOBALT", color = Color(0xFF5D8AE0)),
    ItemColorTag(key = "VIOLET", label = "FIALOVÁ", color = Color(0xFF9C72D8)),
    ItemColorTag(key = "BRONZE", label = "BRONZ", color = Color(0xFFB87648)),
)

fun resolveItemColorTag(key: String?): ItemColorTag {
    return itemColorTags.firstOrNull { it.key == key } ?: itemColorTags.first()
}

/**
 * Katalóg 20 sci-fi zvukov pre upozornenia na poznámky.
 */
@Immutable
data class SciFiSoundOption(
    val id: String,
    val name: String,
    @RawRes val rawResId: Int,
)

val sciFiSoundCatalog: List<SciFiSoundOption> = listOf(
    SciFiSoundOption("scifi_01", "01 · KYBER SIGNÁL", R.raw.scifi_01),
    SciFiSoundOption("scifi_02", "02 · WARP JADRO", R.raw.scifi_02),
    SciFiSoundOption("scifi_03", "03 · KVANTOVÝ ZVON", R.raw.scifi_03),
    SciFiSoundOption("scifi_04", "04 · LASER TELEMETRIA", R.raw.scifi_04),
    SciFiSoundOption("scifi_05", "05 · HOLOGRAM ŠTART", R.raw.scifi_05),
    SciFiSoundOption("scifi_06", "06 · IÓNOVÝ MAJÁK", R.raw.scifi_06),
    SciFiSoundOption("scifi_07", "07 · SUBPRIESTOR SONAR", R.raw.scifi_07),
    SciFiSoundOption("scifi_08", "08 · NEURÁLNY LINK", R.raw.scifi_08),
    SciFiSoundOption("scifi_09", "09 · HYPERPOHON ZÁMOK", R.raw.scifi_09),
    SciFiSoundOption("scifi_10", "10 · PLAZMA IMPULZ", R.raw.scifi_10),
    SciFiSoundOption("scifi_11", "11 · ORBITÁLNY RADAR", R.raw.scifi_11),
    SciFiSoundOption("scifi_12", "12 · TACHYÓN ISKRA", R.raw.scifi_12),
    SciFiSoundOption("scifi_13", "13 · KRYO TREZOR", R.raw.scifi_13),
    SciFiSoundOption("scifi_14", "14 · DROID KOMUNIKÁTOR", R.raw.scifi_14),
    SciFiSoundOption("scifi_15", "15 · OZVENA PRÁZDNOTY", R.raw.scifi_15),
    SciFiSoundOption("scifi_16", "16 · MATRIX VÝBOJ", R.raw.scifi_16),
    SciFiSoundOption("scifi_17", "17 · HVIEZDNY KRYŠTÁL", R.raw.scifi_17),
    SciFiSoundOption("scifi_18", "18 · REAKTOR REZONANCIA", R.raw.scifi_18),
    SciFiSoundOption("scifi_19", "19 · GRAVITAČNÁ VLNA", R.raw.scifi_19),
    SciFiSoundOption("scifi_20", "20 · FOTÓNOVÝ ALARM", R.raw.scifi_20),
)

fun findSciFiSound(soundId: String?): SciFiSoundOption {
    return sciFiSoundCatalog.firstOrNull { it.id == soundId } ?: sciFiSoundCatalog.first()
}
