package dev.antidroidvirus

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Token di "Arancio UI" (direttive del tema #fe4c10): fondi caldi, un solo colore di marca per volta
 * scelto tra sei, testo sul pulsante pieno preso da onAccent, carattere di sistema, interlinea numerica,
 * raggi 6 / 10 / 14 / 20 / 28. Nessun colore va scritto fuori da qui.
 */
data class Palette(
    /** --bg */
    val background: Color,
    /** --surface: card, liste, barre. */
    val panel: Color,
    /** --surface-2: fondi secondari, segnaposto, segmented control. */
    val raised: Color,
    /** --line */
    val border: Color,
    /** --line-strong: bordi dei controlli interattivi. */
    val borderStrong: Color,
    /** --text, --text-2, --text-3 */
    val text: Color,
    val secondary: Color,
    val tertiary: Color,
    /** --brand-500: marchio, indicatori, icone. Mai su superfici grandi. */
    val brand: Color,
    /** --brand-solid: fondo del pulsante pieno, con onAccent sopra. */
    val accent: Color,
    /** --brand-solid-hover: stato premuto del pulsante pieno. */
    val accentPressed: Color,
    /** --on-solid: bianco o scuro a seconda della marca (giallo e verde vogliono testo scuro). */
    val onAccent: Color,
    /** --brand-ink: testo, link e controlli accesi. */
    val accentText: Color,
    /** --brand-ink-strong: testo sopra la tinta tenue. */
    val accentStrong: Color,
    /** Tinta tenue (--brand-50, nel tema scuro la marca al 14%) e il suo bordo (--brand-200 / 30%). */
    val accentDeep: Color,
    val accentBorder: Color,
    /** Testo del pulsante "soft" (--brand-700, nel tema scuro --brand-ink). */
    val softText: Color,
    val ok: Color,
    val info: Color,
    val warn: Color,
    val error: Color,
)

/**
 * Le sei marche ammesse dal kit, con la rampa e i ruoli misurati per il contrasto.
 * Cambiare marca ridefinisce solo questi token: misure e struttura restano identiche.
 */
enum class AccentTheme(
    val label: String,
    val hex: String,
    val c50: Color,
    val c200: Color,
    val c300: Color,
    val c400: Color,
    /** Il 500, colore base della marca. */
    val main: Color,
    val c600: Color,
    val c700: Color,
    val inkLight: Color,
    val inkDark: Color,
    val inkStrongLight: Color,
    val inkStrongDark: Color,
    val solid: Color,
    val solidPressed: Color,
    val onSolid: Color,
    /** Nome dell'activity-alias del launcher che porta l'icona di questa marca. */
    val alias: String,
) {
    ARANCIO(
        "Arancio", "#fe4c10",
        Color(0xFFFFF3EE), Color(0xFFFFC0A6), Color(0xFFFF9A75), Color(0xFFFF7043), Color(0xFFFE4C10), Color(0xFFDB3A06), Color(0xFFB02D05),
        Color(0xFFD63A05), Color(0xFFFF7A4D), Color(0xFFB02D05), Color(0xFFFF7A4D),
        Color(0xFFD63A05), Color(0xFFB02D05), Color.White, "LauncherArancio",
    ),
    VIOLA(
        "Viola", "#6f00ff",
        Color(0xFFE8D6FF), Color(0xFFC08FFF), Color(0xFFA35CFF), Color(0xFF8C33FF), Color(0xFF6F00FF), Color(0xFF5B00D1), Color(0xFF4800A6),
        Color(0xFF6F00FF), Color(0xFFA35CFF), Color(0xFF4800A6), Color(0xFFC08FFF),
        Color(0xFF6F00FF), Color(0xFF5B00D1), Color.White, "LauncherViola",
    ),
    ROSSO(
        "Rosso", "#f80000",
        Color(0xFFFFCFCF), Color(0xFFFF8888), Color(0xFFFF5555), Color(0xFFFF2C2C), Color(0xFFF80000), Color(0xFFCA0000), Color(0xFF9F0000),
        Color(0xFFCA0000), Color(0xFFFF5555), Color(0xFF9F0000), Color(0xFFFF8888),
        Color(0xFFCA0000), Color(0xFF9F0000), Color.White, "LauncherRosso",
    ),
    GIALLO(
        "Giallo", "#f5b800",
        Color(0xFFFFF2CC), Color(0xFFFFE185), Color(0xFFFFD452), Color(0xFFFFCA29), Color(0xFFF5B800), Color(0xFFC79600), Color(0xFF9C7500),
        Color(0xFF8A6700), Color(0xFFFFD452), Color(0xFF785A00), Color(0xFFFFD452),
        Color(0xFFF5B800), Color(0xFFC79600), Color(0xFF1A1512), "LauncherGiallo",
    ),
    BLU(
        "Blu", "#3d8bff",
        Color(0xFFF0F6FF), Color(0xFFCCE0FF), Color(0xFF99C2FF), Color(0xFF66A4FF), Color(0xFF3D8BFF), Color(0xFF0F70FF), Color(0xFF005BE3),
        Color(0xFF005BE3), Color(0xFF99C2FF), Color(0xFF005BE3), Color(0xFFCCE0FF),
        Color(0xFF005BE3), Color(0xFF004DBF), Color.White, "LauncherBlu",
    ),
    VERDE(
        "Verde", "#1fc46e",
        Color(0xFFC4F6DC), Color(0xFF86ECB7), Color(0xFF5AE59C), Color(0xFF37DF87), Color(0xFF1FC46E), Color(0xFF199C58), Color(0xFF137743),
        Color(0xFF137743), Color(0xFF5AE59C), Color(0xFF137743), Color(0xFF86ECB7),
        Color(0xFF1FC46E), Color(0xFF199C58), Color(0xFF1A1512), "LauncherVerde",
    ),
}

/** Marca scelta dall'utente: salvata nelle preferenze, segue anche l'icona dell'app. */
object Accent {
    private const val PREFS = "aspetto"
    private const val KEY = "colore"

    var current by mutableStateOf(AccentTheme.ARANCIO)
        private set

    fun load(context: Context) {
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        current = AccentTheme.entries.firstOrNull { it.name == saved } ?: AccentTheme.ARANCIO
    }

    fun set(context: Context, theme: AccentTheme) {
        if (theme == current) return
        current = theme
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, theme.name).apply()
        // L'icona nel launcher cambia attivando l'alias del nuovo colore e spegnendo gli altri.
        val pm = context.packageManager
        val ordered = listOf(theme) + AccentTheme.entries.filter { it != theme }
        for (t in ordered) {
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, "${context.packageName}.${t.alias}"),
                if (t == theme) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }
}

// Tema chiaro: sfondo #fdfbfa, superficie bianca, testo #1a1512.
private fun light(a: AccentTheme) = Palette(
    background = Color(0xFFFDFBFA),
    panel = Color(0xFFFFFFFF),
    raised = Color(0xFFF7F2EF),
    border = Color(0xFFE8DED8),
    borderStrong = Color(0xFFD6C8C0),
    text = Color(0xFF1A1512),
    secondary = Color(0xFF5C5049),
    tertiary = Color(0xFF8B7D75),
    brand = a.main,
    accent = a.solid,
    accentPressed = a.solidPressed,
    onAccent = a.onSolid,
    accentText = a.inkLight,
    accentStrong = a.inkStrongLight,
    accentDeep = a.c50,
    accentBorder = a.c200,
    softText = a.c700,
    ok = Color(0xFF1F7A4D),
    info = Color(0xFF1A6B8A),
    warn = Color(0xFFA86A00),
    error = Color(0xFFC02A1B),
)

// Tema scuro: sfondo #12100f, superficie #1a1614, testo #f6f1ee; l'ink passa al 300 della marca.
// Il pulsante pieno (solid + onSolid) resta identico: è un'isola colorata sul fondo.
private fun dark(a: AccentTheme) = Palette(
    background = Color(0xFF12100F),
    panel = Color(0xFF1A1614),
    raised = Color(0xFF221C19),
    border = Color(0xFF332B27),
    borderStrong = Color(0xFF453A34),
    text = Color(0xFFF6F1EE),
    secondary = Color(0xFFB9ACA4),
    tertiary = Color(0xFF8A7D76),
    brand = a.main,
    accent = a.solid,
    accentPressed = a.solidPressed,
    onAccent = a.onSolid,
    accentText = a.inkDark,
    accentStrong = a.inkStrongDark,
    accentDeep = a.main.copy(alpha = 0.14f),
    accentBorder = a.main.copy(alpha = 0.30f),
    softText = a.inkDark,
    ok = Color(0xFF4EC98A),
    info = Color(0xFF5CB8D6),
    warn = Color(0xFFE0A63A),
    error = Color(0xFFFF6B57),
)

/** Monospazio di sistema, solo per comandi, hash e nomi di pacchetto. */
val Mono: FontFamily = FontFamily.Monospace

/** Raggi del kit: 6 input piccoli, 10 pulsanti e campi, 14 pannelli, 20 schede, 28 finestre, pill. */
object Kit {
    val Xs = RoundedCornerShape(6.dp)
    val Sm = RoundedCornerShape(10.dp)
    val Md = RoundedCornerShape(14.dp)
    val Lg = RoundedCornerShape(20.dp)
    val Xl = RoundedCornerShape(28.dp)
    val Full = RoundedCornerShape(percent = 50)
    /** Riquadro iniziale delle righe di lista (icona o punteggio). */
    val Lead = RoundedCornerShape(12.dp)
}

// Scala 1,25 con interlinea sempre numerica (em), carattere di sistema.
private fun style(size: Int, line: Float, weight: FontWeight) = TextStyle(
    fontFamily = FontFamily.Default,
    fontSize = size.sp,
    lineHeight = line.em,
    fontWeight = weight,
    letterSpacing = 0.sp,
)

private val SemiBold650 = FontWeight(650)

private val AppTypography = Typography(
    displayLarge = style(48, 1.1f, FontWeight.Bold),
    displayMedium = style(38, 1.15f, FontWeight.Bold),
    displaySmall = style(30, 1.2f, SemiBold650),
    headlineLarge = style(38, 1.15f, FontWeight.Bold),
    headlineMedium = style(30, 1.2f, SemiBold650),
    headlineSmall = style(24, 1.25f, SemiBold650),
    titleLarge = style(20, 1.25f, SemiBold650),
    titleMedium = style(16, 1.4f, FontWeight.SemiBold),
    titleSmall = style(14, 1.4f, FontWeight.SemiBold),
    bodyLarge = style(16, 1.55f, FontWeight.Normal),
    bodyMedium = style(14, 1.5f, FontWeight.Normal),
    bodySmall = style(12, 1.4f, FontWeight.Normal),
    labelLarge = style(16, 1.2f, FontWeight.SemiBold),
    labelMedium = style(14, 1.2f, FontWeight.SemiBold),
    labelSmall = style(12, 1.4f, FontWeight.Medium),
)

private val AppShapes = Shapes(
    extraSmall = Kit.Xs,
    small = Kit.Sm,
    medium = Kit.Md,
    large = Kit.Lg,
    extraLarge = Kit.Xl,
)

@Composable
fun palette(): Palette = if (isSystemInDarkTheme()) dark(Accent.current) else light(Accent.current)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val p = palette()
    val dark = isSystemInDarkTheme()
    val scheme = if (dark) {
        darkColorScheme(
            primary = p.accentText, onPrimary = p.background, primaryContainer = p.accentDeep,
            onPrimaryContainer = p.accentStrong, secondary = p.secondary, background = p.background, onBackground = p.text,
            surface = p.panel, onSurface = p.text, surfaceVariant = p.raised, onSurfaceVariant = p.secondary,
            surfaceContainer = p.panel, surfaceContainerHigh = p.panel, surfaceContainerHighest = p.raised,
            outline = p.borderStrong, outlineVariant = p.border, error = p.error,
            secondaryContainer = p.accentDeep, onSecondaryContainer = p.accentStrong,
        )
    } else {
        lightColorScheme(
            primary = p.accentText, onPrimary = Color.White, primaryContainer = p.accentDeep,
            onPrimaryContainer = p.accentStrong, secondary = p.secondary, background = p.background, onBackground = p.text,
            surface = p.panel, onSurface = p.text, surfaceVariant = p.raised, onSurfaceVariant = p.secondary,
            surfaceContainer = p.panel, surfaceContainerHigh = p.panel, surfaceContainerHighest = p.raised,
            outline = p.borderStrong, outlineVariant = p.border, error = p.error,
            secondaryContainer = p.accentDeep, onSecondaryContainer = p.accentStrong,
        )
    }
    MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
}
