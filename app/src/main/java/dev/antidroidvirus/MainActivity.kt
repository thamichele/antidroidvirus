package dev.antidroidvirus

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.core.graphics.drawable.toBitmap
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import android.os.Environment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.text.Collator
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Hardening.protect(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
        }
        setContent {
            AppTheme {
                Surface(Modifier.fillMaxSize(), color = palette().background) { MainScreen() }
            }
        }
    }
}

/** Protezioni della finestra contro overlay malevoli, tapjacking e cattura schermo. */
object Hardening {
    fun protect(activity: Activity) {
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) activity.window.setHideOverlayWindows(true)
        activity.window.decorView.filterTouchesWhenObscured = true
    }
}

fun Perm.icon(): ImageVector = when (this) {
    Perm.LOCATION -> Ico.LocationOn
    Perm.CAMERA -> Ico.PhotoCamera
    Perm.MICROPHONE -> Ico.Mic
    Perm.CONTACTS -> Ico.Contacts
    Perm.CALL_LOG -> Ico.Call
    Perm.SMS -> Ico.Sms
    Perm.CLIPBOARD -> Ico.ContentPaste
    Perm.MEDIA -> Ico.Photo
    Perm.PHONE -> Ico.PhoneAndroid
    Perm.SENSORS -> Ico.Sensors
    Perm.NEARBY -> Ico.Bluetooth
}

private val TITLES = listOf("Stato", "Registro", "Controllo", "Permessi")

@Composable
private fun MainScreen() {
    // Aggiorna stato e registro ogni 2 secondi mentre la schermata è visibile.
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2_000)
            tick++
        }
    }
    var tab by remember { mutableIntStateOf(0) }
    val p = palette()

    Column(Modifier.fillMaxSize()) {
        AppBar(TITLES[tab], tick)
        // Margine laterale 16; lo spazio di 16 sotto la barra sta nel contenitore che scorre di ogni scheda.
        Column(Modifier.weight(1f).imePadding().padding(horizontal = 16.dp)) {
            when (tab) {
                0 -> StatusScreen(tick)
                1 -> EventLog(tick)
                2 -> CheckScreen()
                else -> WhitelistScreen()
            }
        }
        HorizontalDivider(color = p.border)
        // Bottom navigation del kit: voce attiva nel colore di marca, inattive in --text-3, nessun indicatore pieno.
        NavigationBar(containerColor = p.panel, tonalElevation = 0.dp) {
            val items = listOf(Ico.Home, Ico.History, Ico.Policy, Ico.Lock)
            for (i in TITLES.indices) {
                NavigationBarItem(
                    selected = tab == i,
                    onClick = { tab = i },
                    icon = { Icon(items[i], null, modifier = Modifier.size(24.dp)) },
                    label = {
                        Text(
                            TITLES[i], fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = p.accentText, selectedTextColor = p.accentText,
                        unselectedIconColor = p.tertiary, unselectedTextColor = p.tertiary,
                        indicatorColor = Color.Transparent,
                    ),
                )
            }
        }
    }
}

/** App bar del kit: 56dp, titolo su una riga, azioni a destra con area di tocco 48. */
@Composable
private fun AppBar(title: String, tick: Int) {
    val context = LocalContext.current
    val running = remember(tick) { MonitorService.running }
    val p = palette()
    Column(Modifier.fillMaxWidth().background(p.panel)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 56.dp).padding(start = 16.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title, fontSize = 20.sp, fontWeight = FontWeight(650), color = p.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(12.dp))
            Badge(if (running) "attivo" else "spento", if (running) p.ok else p.warn, dot = true)
            Spacer(Modifier.weight(1f))
            var about by remember { mutableStateOf(false) }
            IconButton(onClick = { about = true }) {
                Icon(Ico.Info, "Informazioni", tint = p.secondary)
            }
            if (about) AboutDialog { about = false }
            // Kill switch: un tocco e l'app si spegne del tutto.
            Box(
                Modifier
                    .size(48.dp)
                    .clip(Kit.Sm)
                    .clickable(role = Role.Button, onClickLabel = "Spegni tutto") {
                        (context as? Activity)?.finishAndRemoveTask()
                        KillSwitch.engage(context)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(Kit.Sm)
                        .background(p.error.copy(alpha = 0.10f))
                        .border(1.dp, p.error.copy(alpha = 0.35f), Kit.Sm),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Ico.Power, "Spegni tutto", tint = p.error, modifier = Modifier.size(20.dp))
                }
            }
        }
        HorizontalDivider(color = p.border)
    }
}

/**
 * Marchio del kit: riquadro con sfumatura dal 400 al 600 della marca e scudo nel colore del testo sul pieno.
 * È lo stesso disegno dell'icona sul launcher.
 */
@Composable
private fun AppBadge(size: androidx.compose.ui.unit.Dp) {
    val a = Accent.current
    val shape = RoundedCornerShape(size * 0.32f)
    Box(
        Modifier
            .size(size)
            .shadow(8.dp, shape, ambientColor = a.main, spotColor = a.main)
            .clip(shape)
            .background(Brush.linearGradient(listOf(a.c400, a.c600))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Ico.Shield, null, tint = a.onSolid, modifier = Modifier.size(size * 0.6f))
    }
}

/** Finestra "Informazioni": nome, versione, cosa fa l'app e dove trovarla. */
@Composable
private fun AboutDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val p = palette()
    val version = remember {
        try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
    }
    fun open(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(context, "Nessun browser disponibile", Toast.LENGTH_SHORT).show()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.panel,
        titleContentColor = p.text,
        textContentColor = p.text,
        confirmButton = {
            KitButton("Chiudi", Btn.GHOST, onClick = onDismiss)
        },
        icon = {
            AppBadge(56.dp)
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("AntiDroidVirus", fontSize = 24.sp, fontWeight = FontWeight(650), color = p.text)
                Text("Versione $version", fontSize = 14.sp, color = p.secondary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Registra quali app usano posizione, fotocamera, microfono, contatti, SMS e altri permessi, " +
                        "avvisa per le app fuori whitelist o con comportamenti insoliti, e controlla file scaricati " +
                        "e app appena installate, anche nel profilo di lavoro.",
                    fontSize = 14.sp, color = p.text,
                )
                Text(
                    "Uso personale, senza Play Store. Nessun accesso a internet: tutte le analisi avvengono sul telefono. " +
                        "Permessi avanzati concessi tramite Shizuku.",
                    fontSize = 14.sp, color = p.secondary,
                )
                AboutLink("Codice sorgente", "github.com/thamichele/antidroidvirus") {
                    open("https://github.com/thamichele/antidroidvirus")
                }
                AboutLink("Aggiornamenti (repository F-Droid)", "thamichele.github.io/antidroidvirus/repo") {
                    open("https://thamichele.github.io/antidroidvirus/repo")
                }
                AboutLink("Shizuku", "shizuku.rikka.app") { open("https://shizuku.rikka.app/") }
                Text("Di Michele (thamichele)", fontSize = 12.sp, color = p.secondary)
            }
        },
    )
}

@Composable
private fun AboutLink(title: String, url: String, onClick: () -> Unit) {
    val p = palette()
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(Kit.Sm)
            .background(p.raised)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.text)
            Text(url, fontSize = 12.sp, fontFamily = Mono, color = p.tertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Ico.OpenInNew, null, tint = p.secondary, modifier = Modifier.size(16.dp))
    }
}

private enum class Level { OK, WARN, ERROR }

@Composable
private fun Panel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = palette()
    Column(
        modifier
            .fillMaxWidth()
            .kitShadow(Kit.Md)
            .clip(Kit.Md)
            .background(p.panel)
            .border(1.dp, p.border, Kit.Md)
    ) { content() }
}

/** Ombra calda del kit (--sh-1), mai nera. */
private fun Modifier.kitShadow(shape: androidx.compose.ui.graphics.Shape): Modifier =
    shadow(2.dp, shape, ambientColor = WarmShadow, spotColor = WarmShadow)

private val WarmShadow = Color(0xFF78280A)

/** Interruttore del kit: binario acceso nel colore di marca (--brand-ink), pallino bianco. */
@Composable
private fun kitSwitchColors() = palette().let { p ->
    SwitchDefaults.colors(
        checkedTrackColor = p.accentText, checkedThumbColor = Color.White, checkedBorderColor = p.accentText,
        uncheckedTrackColor = p.borderStrong, uncheckedThumbColor = Color.White, uncheckedBorderColor = p.borderStrong,
    )
}

private enum class Btn { PRIMARY, SECONDARY, GHOST, SOFT, DANGER }

/**
 * Pulsante del kit: testo centrato su entrambi gli assi, altezza minima (mai fissa), raggio 10,
 * interlinea numerica, pressione con scale(.97). Il testo sul pieno viene da onAccent, mai bianco scritto a mano.
 */
@Composable
private fun KitButton(
    text: String,
    kind: Btn = Btn.GHOST,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    small: Boolean = false,
    icon: ImageVector? = null,
    color: Color? = null,
    onClick: () -> Unit,
) {
    val p = palette()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.97f else 1f, tween(120), label = "pressione")
    val ink = color ?: p.accentText
    // Fondo, testo e bordo di ogni variante.
    val (bg, fg, line) = when (kind) {
        Btn.PRIMARY -> Triple(if (pressed) p.accentPressed else p.accent, p.onAccent, Color.Transparent)
        Btn.SECONDARY -> Triple(if (pressed) p.raised else p.panel, color ?: p.text, p.borderStrong)
        Btn.GHOST -> Triple(if (pressed) ink.copy(alpha = 0.10f) else Color.Transparent, ink, Color.Transparent)
        Btn.SOFT -> Triple(p.accentDeep, p.softText, p.accentBorder)
        Btn.DANGER -> Triple(p.error, Color.White, Color.Transparent)
    }
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .alpha(if (enabled) 1f else 0.45f)
            .defaultMinSize(minHeight = if (small) 40.dp else 48.dp)
            .clip(Kit.Sm)
            .background(bg)
            .border(1.dp, line, Kit.Sm)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = if (small) 14.dp else 20.dp, vertical = if (small) 6.dp else 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text, color = fg, fontSize = if (small) 14.sp else 15.sp, fontWeight = FontWeight.SemiBold,
            lineHeight = 1.2.em, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Segmented control del kit: una scelta tra poche, testo sempre centrato e troncato con ellissi.
 */
@Composable
private fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val p = palette()
    Row(
        modifier.clip(Kit.Sm).background(p.raised).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp)
                    .then(if (on) Modifier.kitShadow(RoundedCornerShape(7.dp)) else Modifier)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (on) p.panel else Color.Transparent)
                    .selectable(selected = on, role = Role.Tab) { onSelect(i) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 1.2.em,
                    color = if (on) p.accentText else p.secondary,
                    textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StatusScreen(tick: Int) {
    val context = LocalContext.current
    val p = palette()
    val granted = remember(tick) { AppOpsReader.hasPermission(context) }
    val running = remember(tick) { MonitorService.running }
    val shizukuRunning = remember(tick) { Blocker.shizukuRunning() }
    val shizukuGranted = remember(tick) { Blocker.shizukuGranted() }
    val unrestricted = remember(tick) {
        context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }
    val today = remember(tick) {
        val start = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        EventStore.get(context).recent().filter { it.time >= start }
    }
    val grantCommand = "adb shell pm grant ${context.packageName} ${AppOpsReader.PERMISSION}"
    val usageAccess = remember(tick) { RiskCheck.hasUsageAccess(context) }
    val usageCommand = "adb shell appops set ${context.packageName} GET_USAGE_STATS allow"
    val missing = remember(tick) { Privileges.missing(context) }
    var granting by remember { mutableStateOf(false) }
    var grantResult by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(top = 16.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Usi oggi", today.size.toString(), "registrati", p.text, Modifier.weight(1f))
            StatCard(
                "Avvisi oggi", today.count { !it.trusted }.toString(), "app fuori whitelist",
                if (today.any { !it.trusted }) p.error else p.text, Modifier.weight(1f),
            )
        }
        if (missing && shizukuRunning) {
            Panel {
                StatusRow(
                    Ico.ShieldAlert, "Permessi senza PC",
                    when {
                        granting -> "Concessione in corso…"
                        grantResult != null -> grantResult!!
                        shizukuGranted -> "Shizuku può concedere tutto in un tocco"
                        else -> "Autorizza Shizuku, poi concedi tutto"
                    },
                    if (grantResult != null) Level.ERROR else Level.WARN,
                ) {
                    KitButton(
                        if (shizukuGranted) "Concedi" else "Autorizza",
                        Btn.PRIMARY,
                        small = true,
                        enabled = !granting,
                        onClick = {
                            if (!shizukuGranted) {
                                Shizuku.requestPermission(Blocker.SHIZUKU_REQUEST_CODE)
                            } else {
                                granting = true
                                Thread {
                                    val failed = Privileges.grantAll(context)
                                    (context as? Activity)?.runOnUiThread {
                                        granting = false
                                        grantResult = if (failed.isEmpty()) null else "Non concessi: ${failed.joinToString()}"
                                        // Il servizio riparte per usare subito i nuovi permessi (es. il controllo dei download).
                                        MonitorService.restart(context)
                                    }
                                }.start()
                            }
                        },
                    )
                }
            }
        }
        Panel {
            StatusRow(
                Ico.Shield, "Monitoraggio",
                if (running) "Attivo" else "Spento",
                if (running) Level.OK else Level.WARN,
            ) {
                Switch(
                    checked = running,
                    enabled = granted,
                    onCheckedChange = { on -> if (on) MonitorService.start(context) else MonitorService.stop(context) },
                    colors = kitSwitchColors(),
                )
            }
            Divider()
            StatusRow(
                Ico.Key, "Permesso AppOps",
                if (granted) "Concesso" else "Mancante: usa Shizuku o il comando ADB",
                if (granted) Level.OK else Level.ERROR,
            ) {
                if (!granted) {
                    IconButton(onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("comando", grantCommand))
                    }) { Icon(Ico.ContentCopy, "Copia comando", tint = p.text) }
                }
            }
            if (!granted) {
                Text(
                    grantCommand,
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    color = p.tertiary,
                    modifier = Modifier.padding(start = 70.dp, end = 16.dp, bottom = 12.dp),
                )
            }
            Divider()
            StatusRow(
                Ico.Insights, "Dati di utilizzo",
                if (usageAccess) "Concessi: traffico per app attivo" else "Mancanti: niente traffico per app",
                if (usageAccess) Level.OK else Level.WARN,
            ) {
                if (!usageAccess) {
                    IconButton(onClick = {
                        context.getSystemService(ClipboardManager::class.java)
                            .setPrimaryClip(ClipData.newPlainText("comando", usageCommand))
                    }) { Icon(Ico.ContentCopy, "Copia comando", tint = p.text) }
                }
            }
            if (!usageAccess) {
                Text(
                    usageCommand,
                    fontFamily = Mono,
                    fontSize = 12.sp,
                    color = p.tertiary,
                    modifier = Modifier.padding(start = 70.dp, end = 16.dp, bottom = 12.dp),
                )
            }
            Divider()
            StatusRow(
                Ico.ShieldAlert, "Shizuku per Blocca",
                when {
                    shizukuGranted -> "Attivo"
                    shizukuRunning -> "Da autorizzare"
                    else -> "Spento: Blocca apre le impostazioni"
                },
                if (shizukuGranted) Level.OK else Level.WARN,
            ) {
                if (shizukuRunning && !shizukuGranted) {
                    KitButton("Autorizza", small = true) { Shizuku.requestPermission(Blocker.SHIZUKU_REQUEST_CODE) }
                }
            }
            Divider()
            StatusRow(
                Ico.Battery, "Batteria",
                if (unrestricted) "Senza restrizioni" else "One UI può fermare il servizio",
                if (unrestricted) Level.OK else Level.WARN,
            ) {
                if (!unrestricted) {
                    KitButton("Apri", small = true) {
                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    }
                }
            }
        }
        ProtectionPanel(tick)
        AccentPanel()
        Text(
            "Il pulsante rosso in alto spegne subito tutto: servizio, notifiche e avvio automatico.",
            fontSize = 14.sp, color = p.secondary,
        )
    }
}

@Composable
private fun Divider() = HorizontalDivider(color = palette().border)

/**
 * Selettore di marca del kit: pallini nel 500 di ogni marca, con accanto l'etichetta testuale della marca attiva
 * (il colore da solo non basta). Cambia solo i token di colore e l'icona dell'app, nient'altro si sposta.
 */
@Composable
private fun AccentPanel() {
    val context = LocalContext.current
    val p = palette()
    val current = Accent.current
    Panel {
        Row(
            Modifier.heightIn(min = 72.dp).padding(start = 16.dp, end = 16.dp, top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeadTile(Ico.Palette, p.accentText)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text("Colore principale", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                Text(
                    "Cambia pulsanti, evidenziazioni e icona dell'app",
                    fontSize = 14.sp, color = p.secondary,
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            for (theme in AccentTheme.entries) {
                val selected = theme == current
                Box(
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .selectable(selected = selected, role = Role.RadioButton) { Accent.set(context, theme) }
                        .semantics { contentDescription = "${theme.label} ${theme.hex}" },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(36.dp)
                            .then(if (selected) Modifier.border(2.dp, p.text, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(theme.main)
                                .border(1.dp, Color.Black.copy(alpha = 0.12f), CircleShape),
                        )
                    }
                }
            }
        }
        Text(
            "${current.label} ${current.hex}",
            fontFamily = Mono, fontSize = 12.sp, color = p.tertiary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp),
        )
        Text(
            "L'icona sulla schermata Home potrebbe sparire per qualche secondo: se non torna, rimettila dal cassetto app.",
            fontSize = 12.sp, color = p.secondary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
        )
    }
}

/** Scheda statistica del kit: raggio 20, bordo e ombra calda leggera. */
@Composable
private fun StatCard(title: String, value: String, caption: String, valueColor: Color, modifier: Modifier) {
    val p = palette()
    Column(
        modifier
            .kitShadow(Kit.Lg)
            .clip(Kit.Lg)
            .background(p.panel)
            .border(1.dp, p.border, Kit.Lg)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = p.secondary)
        Text(value, fontSize = 30.sp, lineHeight = 1.2.em, fontWeight = FontWeight(650), color = valueColor)
        Text(caption, fontSize = 12.sp, color = p.tertiary)
    }
}

/** Riquadro iniziale delle righe di lista: 40×40, raggio 12, tinta tenue del colore che porta. */
@Composable
private fun LeadTile(icon: ImageVector, tint: Color) {
    Box(
        Modifier.size(40.dp).clip(Kit.Lead).background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun StatusRow(
    icon: ImageVector,
    title: String,
    detail: String,
    level: Level,
    trailing: @Composable () -> Unit,
) {
    val p = palette()
    val tint = when (level) {
        Level.OK -> p.ok
        Level.WARN -> p.warn
        Level.ERROR -> p.error
    }
    // Riga a due righe del kit: altezza minima 72, mai fissa; il testo si tronca invece di allargare la riga.
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LeadTile(icon, tint)
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(
                title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(detail, fontSize = 14.sp, color = tint, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

/** Chip del kit (pill): tinta tenue di marca quando attivo, contornato altrimenti. */
@Composable
private fun Pill(text: String, selected: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val p = palette()
    Row(
        Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(Kit.Full)
            .background(if (selected) p.accentDeep else p.panel)
            .border(1.dp, if (selected) p.accentBorder else p.borderStrong, Kit.Full)
            .selectable(selected = selected, role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = if (selected) p.accentStrong else p.secondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 1.2.em,
            color = if (selected) p.accentStrong else p.text,
            textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun PermBadge(perm: Perm, tint: Color) {
    Box(
        Modifier.size(40.dp).clip(Kit.Lead).background(tint.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(perm.icon(), perm.title, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun EventLog(tick: Int) {
    val context = LocalContext.current
    val p = palette()
    var onlyAlerts by remember { mutableStateOf(false) }
    val events = remember(tick, onlyAlerts) {
        EventStore.get(context).recent().filter { !onlyAlerts || !it.trusted }
    }
    val time = remember { SimpleDateFormat("HH:mm", Locale.ITALIAN) }
    val scope = rememberCoroutineScope()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(HistoryExport.MIME)) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val rows = withContext(Dispatchers.IO) { HistoryExport.write(context, uri) }
            Toast.makeText(
                context, if (rows < 0) "Esportazione non riuscita" else "Esportati $rows eventi", Toast.LENGTH_SHORT,
            ).show()
        }
    }

    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Segmented(listOf("Tutti", "Solo avvisi"), if (onlyAlerts) 1 else 0, Modifier.weight(1f)) { onlyAlerts = it == 1 }
        // Tutto lo storico (30 giorni) in CSV, non solo gli eventi mostrati.
        KitButton("Esporta", Btn.SECONDARY, small = true, icon = Ico.Download) { export.launch(HistoryExport.fileName()) }
    }
    if (events.isEmpty()) {
        Text(
            "Nessun evento. Alla prima lettura l'app registra solo il punto di partenza.",
            fontSize = 16.sp, color = p.secondary,
        )
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        var lastDay = ""
        for (event in events) {
            val day = dayLabel(event.time)
            if (day != lastDay) {
                lastDay = day
                item(key = "day-$day") {
                    // Intestazione di gruppo come le tabelle del kit: 12, maiuscolo, spaziatura .06em, --text-3.
                    Text(
                        day.uppercase(Locale.ITALIAN),
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.tertiary, letterSpacing = 0.06.em,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
            item {
                val perm = Perm.fromOp(event.op) ?: Perm.LOCATION
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .clip(Kit.Md)
                        .background(p.panel)
                        .border(1.dp, p.border, Kit.Md)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PermBadge(perm, if (event.trusted) p.secondary else p.error)
                    Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                        Text(
                            Alerts.labelOf(context, event.pkg, event.user), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        val where = Monitor.describeFlags(event.flags)
                        Text(
                            "${perm.title} · ${time.format(Date(event.time))}" + if (where.isEmpty()) "" else " · $where",
                            fontSize = 14.sp, color = if (where.isEmpty()) p.secondary else p.warn,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Badge(if (event.trusted) "fidata" else "avviso", if (event.trusted) p.ok else p.error)
                }
            }
        }
    }
}

/** Badge del kit: pill con tinta al 10% e bordo al 25% del colore, punto facoltativo per gli stati. */
@Composable
private fun Badge(text: String, color: Color, dot: Boolean = false) {
    Row(
        Modifier
            .clip(Kit.Full)
            .background(color.copy(alpha = 0.10f))
            .border(1.dp, color.copy(alpha = 0.25f), Kit.Full)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dot) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 1.5.em, color = color, maxLines = 1)
    }
}

private fun dayLabel(time: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = time }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    fun same(a: Calendar, b: Calendar) =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    return when {
        same(cal, today) -> "Oggi"
        same(cal, yesterday) -> "Ieri"
        else -> SimpleDateFormat("EEEE d MMMM", Locale.ITALIAN).format(Date(time))
    }
}

/** In quali profili è installata. La fiducia vale per il pacchetto in tutti i profili. */
private data class AppRow(
    val pkg: String,
    val label: String,
    val system: Boolean,
    val main: Boolean,
    val work: Boolean,
    /** Utente del profilo di lavoro, se l'app c'è. */
    val workUser: Int? = null,
) {
    val where: String get() = when {
        main && work -> "entrambi"
        work -> "lavoro"
        else -> "principale"
    }
}

private enum class PermPage { APPS, VENDORS, REVOKED }

/** Scheda Permessi: elenco delle app con i sottomenu Produttori e Revocati. */
@Composable
private fun WhitelistScreen() {
    var page by remember { mutableStateOf(PermPage.APPS) }
    BackHandler(enabled = page != PermPage.APPS) { page = PermPage.APPS }
    when (page) {
        PermPage.APPS -> AppPermissions { page = it }
        PermPage.VENDORS -> SubPage("Produttori", onBack = { page = PermPage.APPS }) { VendorList() }
        PermPage.REVOKED -> SubPage("Revocati", onBack = { page = PermPage.APPS }) { RevokedList() }
    }
}

@Composable
private fun SubPage(title: String, onBack: () -> Unit, content: @Composable () -> Unit) {
    val p = palette()
    Column(Modifier.padding(top = 16.dp)) {
        Row(
            Modifier
                .heightIn(min = 48.dp)
                .clip(Kit.Sm)
                .clickable(role = Role.Button, onClick = onBack)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Ico.ArrowBack, "Indietro", tint = p.accentText, modifier = Modifier.size(20.dp))
            Text(
                "Permessi › $title", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.accentText,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        content()
    }
}

/** Permessi sorvegliati che Android ha concesso, dai nomi dei permessi runtime. */
private fun permsOf(granted: Set<String>?): Set<Perm> =
    granted?.let { set -> Perm.entries.filter { perm -> perm.permissions.any { it in set } }.toSet() } ?: emptySet()

/**
 * Permessi concessi da Android a ogni app: profilo principale da PackageManager, app solo nel profilo di lavoro
 * via Shizuku. Va chiamato fuori dal main thread.
 */
private fun grantedByApp(context: Context, apps: List<AppRow>): Map<String, Set<String>> {
    val result = HashMap<String, Set<String>>()
    for (app in apps) {
        val user = if (app.main) Profiles.myUserId() else app.workUser ?: continue
        Profiles.grantedPermissions(context, app.pkg, user)?.let { result[app.pkg] = it }
    }
    return result
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppPermissions(onOpen: (PermPage) -> Unit) {
    val context = LocalContext.current
    val p = palette()
    var trustSystem by remember { mutableStateOf(Whitelist.trustSystemApps(context)) }
    var showSystem by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var entries by remember { mutableStateOf(Whitelist.entries(context)) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var help by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var allApps by remember { mutableStateOf(installedApps(context)) }
    var granted by remember { mutableStateOf<Map<String, Set<String>>?>(null) }
    LaunchedEffect(Unit) {
        // Le app del profilo di lavoro e i loro permessi si leggono via Shizuku: fuori dal main thread.
        val apps = withContext(Dispatchers.IO) { installedApps(context, Profiles.apps(context, includeSystem = true)) }
        allApps = apps
        granted = withContext(Dispatchers.IO) { grantedByApp(context, apps) }
    }
    val apps = remember(query, showSystem, allApps) {
        val q = query.trim()
        allApps.filter {
            (showSystem || !it.system) &&
                (q.isEmpty() || it.label.contains(q, ignoreCase = true) || it.pkg.contains(q, ignoreCase = true))
        }
    }
    val firstIndex = remember(apps) {
        LinkedHashMap<Char, Int>().also { map ->
            apps.forEachIndexed { i, app -> map.putIfAbsent(indexLetter(app.label), i) }
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    if (importDialog) {
        AlertDialog(
            onDismissRequest = { importDialog = false },
            containerColor = p.panel, titleContentColor = p.text, textContentColor = p.text,
            title = { Text("Importa da Android") },
            text = {
                Text(
                    "Ogni app diventa fidata sui permessi che Android le ha già concesso (posizione, fotocamera, " +
                        "contatti…). Non toglie niente e non cambia i permessi del telefono: dopo scorri la lista e correggi.",
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                KitButton("Importa", Btn.PRIMARY) {
                    importDialog = false
                    scope.launch {
                        val map = granted ?: withContext(Dispatchers.IO) { grantedByApp(context, allApps) }
                        granted = map
                        val added = withContext(Dispatchers.IO) { Whitelist.importGranted(context, map) }
                        entries = Whitelist.entries(context)
                        Toast.makeText(context, "Aggiunti $added permessi fidati", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            dismissButton = { KitButton("Annulla", color = p.secondary) { importDialog = false } },
        )
    }

    // Pulsanti, interruttore e ricerca scorrono insieme alla lista: tutto lo schermo resta per le app.
    // L'indice delle lettere compare quando l'intestazione è uscita dallo schermo, per non coprirla.
    val headerGone by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "header") {
                Column {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 12.dp),
                    ) {
                        KitButton("Produttori", Btn.SECONDARY, small = true, icon = Ico.Factory) { onOpen(PermPage.VENDORS) }
                        KitButton("Revocati", Btn.SECONDARY, small = true, icon = Ico.Restore) { onOpen(PermPage.REVOKED) }
                        KitButton("Importa da Android", Btn.SECONDARY, small = true, icon = Ico.Import) { importDialog = true }
                        Pill("Come funziona", help, Ico.Lightbulb) { help = !help }
                    }
                    if (help) PermissionsHelp()
                    // Impostazione, non filtro: cambia quali avvisi arrivano.
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .heightIn(min = 72.dp)
                            .clip(Kit.Md)
                            .background(p.panel)
                            .border(1.dp, p.border, Kit.Md)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Fidati delle app di sistema", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text)
                            Text(
                                if (trustSystem) "Le app preinstallate non danno avvisi sui permessi"
                                else "Anche le app preinstallate danno avvisi",
                                fontSize = 12.sp, color = p.secondary,
                            )
                        }
                        Switch(
                            checked = trustSystem,
                            onCheckedChange = { on ->
                                Whitelist.setTrustSystemApps(context, on)
                                trustSystem = on
                            },
                            colors = kitSwitchColors(),
                        )
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Cerca app", fontSize = 16.sp, color = p.tertiary) },
                        leadingIcon = { Icon(Ico.Search, null, tint = p.secondary) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 16.sp, lineHeight = 1.4.em),
                        shape = Kit.Sm,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = p.panel, unfocusedContainerColor = p.panel,
                            focusedBorderColor = p.brand, unfocusedBorderColor = p.borderStrong,
                            focusedTextColor = p.text, unfocusedTextColor = p.text, cursorColor = p.accentText,
                            focusedLeadingIconColor = p.accentText, unfocusedLeadingIconColor = p.secondary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        Modifier.padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Mostra:", fontSize = 14.sp, color = p.secondary)
                        Pill("Anche app di sistema", showSystem) { showSystem = !showSystem }
                    }
                }
            }
            items(apps, key = { it.pkg }) { app ->
                val scopes = entries.filter { it.startsWith("${app.pkg}|") }.map { it.substringAfter('|') }.toSet()
                val androidPerms = permsOf(granted?.get(app.pkg))
                val systemTrusted = trustSystem && app.system
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(end = if (headerGone) 28.dp else 0.dp)
                        .clip(Kit.Md)
                        .background(p.panel)
                        .border(1.dp, if (expanded == app.pkg) p.accentText else p.border, Kit.Md)
                        .clickable { expanded = if (expanded == app.pkg) null else app.pkg }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIcon(app.pkg, Modifier.size(40.dp))
                        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                            Text(
                                app.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                                maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            PermIcons(androidPerms, scopes, systemTrusted, granted != null)
                        }
                        Badge(app.where, if (app.work) p.accentText else p.secondary)
                    }
                    if (expanded == app.pkg) {
                        Text(
                            app.pkg, fontSize = 12.sp, fontFamily = Mono, color = p.secondary,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        Text(
                            if (androidPerms.isEmpty()) "Android non le ha concesso nessuno dei permessi sorvegliati."
                            else "Concessi da Android: " + androidPerms.joinToString(", ") { it.title },
                            fontSize = 12.sp, color = p.secondary,
                        )
                        if (systemTrusted) {
                            Text(
                                "App di sistema: già fidata dall'interruttore in alto.",
                                fontSize = 12.sp, color = p.ok,
                            )
                        }
                        if (app.main && app.work) {
                            Text(
                                "Installata in entrambi i profili: la fiducia vale per tutte e due le copie.",
                                fontSize = 12.sp, color = p.secondary,
                            )
                        }
                        val toggle = { scopeName: String ->
                            val on = scopeName !in scopes
                            Whitelist.setTrusted(context, app.pkg, scopeName, on)
                            if (on) Alerts.dismissAll(context, app.pkg)
                            entries = Whitelist.entries(context)
                        }
                        Text(
                            "Fidata per:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = p.text,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                        ScopePills(scopes, Modifier.padding(top = 6.dp), toggle)
                    }
                }
            }
        }
        if (headerGone) {
            LetterIndex(
                letters = firstIndex.keys.toList(),
                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(24.dp),
            ) { letter ->
                // +1: il primo elemento della lista è l'intestazione.
                firstIndex[letter]?.let { index -> scope.launch { listState.scrollToItem(index + 1) } }
            }
        }
    }
}

/** Pillole degli ambiti di fiducia, uguali per app e produttori. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScopePills(scopes: Set<String>, modifier: Modifier, toggle: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        Pill("Tutti", Whitelist.ALL in scopes, Ico.Shield) { toggle(Whitelist.ALL) }
        for (perm in Perm.entries) {
            Pill(perm.title, perm.name in scopes, perm.icon()) { toggle(perm.name) }
        }
        Pill("Comportamenti insoliti", Whitelist.ANOMALY in scopes, Ico.Night) { toggle(Whitelist.ANOMALY) }
        Pill("Controllo", Whitelist.CHECKS in scopes, Ico.Policy) { toggle(Whitelist.CHECKS) }
    }
}

/** Legenda dei tasti della scheda Permessi. */
@Composable
private fun PermissionsHelp() {
    val p = palette()
    val lines = listOf(
        "Fidati delle app di sistema" to "interruttore: acceso, le app preinstallate (Samsung, Google, Android) non danno avvisi sui permessi.",
        "Anche app di sistema" to "solo un filtro: le mostra nella lista, non cambia gli avvisi.",
        "Icone sotto il nome" to "i permessi che Android ha concesso all'app. Verde: è fidata, nessun avviso. Arancione: concesso ma non fidato, l'uso dà un avviso.",
        "Tocca un'app" to "scegli per cosa è fidata. Tutti: ogni permesso. Un permesso: solo quello. Comportamenti insoliti: niente avvisi per usi di notte o troppo frequenti. Controllo: esclusa dal punteggio di rischio.",
        "Importa da Android" to "rende fidata ogni app sui permessi che le hai già concesso. Poi correggi a mano.",
        "Produttori" to "le app raggruppate per chi le firma (Samsung, Google…): fidati di tutte in un colpo.",
        "Revocati" to "i permessi tolti con Blocca, da ripristinare se un'app smette di funzionare.",
    )
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(Kit.Md)
            .background(p.panel)
            .border(1.dp, p.border, Kit.Md)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for ((title, text) in lines) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = p.text)) { append(title) }
                    append(": $text")
                },
                fontSize = 14.sp, color = p.secondary,
            )
        }
    }
}

/**
 * Icone dei permessi concessi da Android: verdi se fidati, arancioni se danno avvisi. Uno scudo se l'app è fidata
 * su tutto. Finché i permessi non sono letti si vedono solo quelli fidati.
 */
@Composable
private fun PermIcons(androidPerms: Set<Perm>, scopes: Set<String>, systemTrusted: Boolean, loaded: Boolean) {
    val p = palette()
    val all = Whitelist.ALL in scopes || systemTrusted
    val shown = if (loaded) androidPerms else Perm.entries.filter { it.name in scopes }.toSet()
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
        if (all) Icon(Ico.Shield, "Fidata su tutto", tint = p.ok, modifier = Modifier.size(16.dp))
        for (perm in Perm.entries) {
            if (perm !in shown) continue
            val trusted = all || perm.name in scopes
            Icon(perm.icon(), perm.title, tint = if (trusted) p.ok else p.warn, modifier = Modifier.size(16.dp))
        }
        if (loaded && shown.isEmpty() && !all) Text("nessun permesso sorvegliato", fontSize = 12.sp, color = p.secondary)
    }
}

private val iconCache = LruCache<String, ImageBitmap>(400)

/** Icona dell'app, caricata fuori dal main thread e tenuta in memoria. */
@Composable
private fun AppIcon(pkg: String, modifier: Modifier) {
    val context = LocalContext.current
    val p = palette()
    val bitmap by produceState<ImageBitmap?>(iconCache.get(pkg), pkg) {
        if (value == null) value = withContext(Dispatchers.IO) { loadIcon(context, pkg) }
    }
    val image = bitmap
    if (image != null) {
        Image(image, null, modifier.clip(Kit.Lead))
    } else {
        Box(modifier.clip(Kit.Lead).background(p.raised))
    }
}

private fun loadIcon(context: Context, pkg: String): ImageBitmap? = try {
    val pm = context.packageManager
    val info = pm.getApplicationInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES)
    val px = (40 * context.resources.displayMetrics.density).toInt()
    pm.getApplicationIcon(info).toBitmap(px, px).asImageBitmap().also { iconCache.put(pkg, it) }
} catch (e: Exception) {
    null
}

/** Sottomenu Produttori: le app raggruppate per chiave di firma, con la fiducia per tutto il gruppo. */
@Composable
private fun VendorList() {
    val context = LocalContext.current
    val p = palette()
    var vendors by remember { mutableStateOf<List<Vendor>?>(null) }
    var entries by remember { mutableStateOf(Whitelist.entries(context)) }
    var expanded by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        vendors = withContext(Dispatchers.IO) {
            val rows = installedApps(context, Profiles.apps(context, includeSystem = true))
            Vendors.group(context, rows.map { VendorApp(it.pkg, it.label, it.system) })
        }
    }
    val list = vendors
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Text(
                "App raggruppate per chi le ha firmate. Fidarti di un produttore vale per tutte le sue app, anche quelle che " +
                    "installerai poi con la stessa firma. Un'app che si spaccia per un produttore senza averne la firma finisce in un gruppo a parte.",
                fontSize = 14.sp, color = p.secondary,
            )
            if (list == null) Text("Lettura delle firme…", fontSize = 16.sp, color = p.secondary)
        }
        items(list.orEmpty(), key = { it.name }) { vendor ->
            val scopes = Whitelist.vendorScopes(entries, vendor)
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(Kit.Md)
                    .background(p.panel)
                    .border(1.dp, if (expanded == vendor.name) p.accentText else p.border, Kit.Md)
                    .clickable { expanded = if (expanded == vendor.name) null else vendor.name }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(vendor.apps.first().pkg, Modifier.size(40.dp))
                    Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                        Text(
                            vendor.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        val keys = if (vendor.keys.size == 1) "1 firma" else "${vendor.keys.size} firme"
                        Text(
                            "${vendor.apps.size} app · ${vendor.systemCount} di sistema · $keys",
                            fontSize = 12.sp, color = p.secondary,
                        )
                    }
                    PermIcons(emptySet(), scopes, systemTrusted = false, loaded = false)
                }
                if (expanded == vendor.name) {
                    val names = vendor.apps.take(15).joinToString(", ") { it.label }
                    val more = vendor.apps.size - 15
                    Text(
                        names + if (more > 0) " e altre $more" else "",
                        fontSize = 12.sp, color = p.secondary, modifier = Modifier.padding(top = 8.dp),
                    )
                    Text(
                        "Firma " + vendor.keys.joinToString(", ") { it.take(16) },
                        fontSize = 12.sp, fontFamily = Mono, color = p.secondary,
                    )
                    Text(
                        "Tutte le app fidate per:", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = p.text,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                    ScopePills(scopes, Modifier.padding(top = 6.dp)) { scopeName ->
                        val on = scopeName !in scopes
                        Whitelist.setVendorTrusted(context, vendor, scopeName, on)
                        if (on) vendor.apps.forEach { Alerts.dismissAll(context, it.pkg) }
                        entries = Whitelist.entries(context)
                    }
                }
            }
        }
    }
}

@Composable
private fun ListCard(content: @Composable () -> Unit) {
    val p = palette()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(Kit.Md)
            .background(p.panel)
            .border(1.dp, p.border, Kit.Md)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) { content() }
}

/** Nome leggibile di un permesso Android o di un'op AppOps sorvegliati. */
private fun permissionTitle(name: String): String = when {
    name == Manifest.permission.ACCESS_BACKGROUND_LOCATION -> "Posizione sempre"
    else -> Perm.entries.firstOrNull { name in it.permissions || name in it.appOps }?.title ?: name.substringAfterLast('.')
}

/** Sottomenu Revocati: annulla le revoche e ridà ai servizi critici i permessi che mancano. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevokedList() {
    val context = LocalContext.current
    val p = palette()
    val scope = rememberCoroutineScope()
    var log by remember { mutableStateOf(RevokeLog.all(context)) }
    var plan by remember { mutableStateOf<List<Repair>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val shizuku = remember { Blocker.shizukuGranted() }
    val date = remember { SimpleDateFormat("d MMM HH:mm", Locale.ITALIAN) }

    fun act(work: () -> Boolean, done: String, after: () -> Unit) {
        scope.launch {
            val ok = withContext(Dispatchers.IO) { work() }
            Toast.makeText(context, if (ok) done else "Non riuscito: Shizuku è attivo?", Toast.LENGTH_SHORT).show()
            if (ok) after()
        }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            Text(
                "Permessi tolti con il tasto Blocca. Se un'app ha smesso di funzionare (sessione scaduta, account da " +
                    "ricollegare, store che non aggiorna) ripristinali da qui.",
                fontSize = 14.sp, color = p.secondary,
            )
            if (!shizuku) Text("Serve Shizuku attivo per ripristinare.", fontSize = 14.sp, color = p.warn)
        }
        if (log.isEmpty()) {
            item {
                Text(
                    "Nessuna revoca registrata. Quelle fatte con le versioni precedenti non sono qui: usa il controllo qui sotto.",
                    fontSize = 14.sp, color = p.secondary,
                )
            }
        }
        items(log, key = { "${it.time}|${it.pkg}|${it.user}|${it.perm}" }) { r ->
            ListCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(r.pkg, Modifier.size(40.dp))
                    Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                        Text(
                            Alerts.labelOf(context, r.pkg, r.user), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            (r.permissions + r.appOps).map(::permissionTitle).distinct().joinToString(", ") +
                                " · " + date.format(Date(r.time)),
                            fontSize = 12.sp, color = p.secondary,
                        )
                    }
                    KitButton("Ripristina", small = true, enabled = shizuku) {
                        act({ RevokeLog.restore(context, r) }, "Ripristinato") { log = RevokeLog.all(context) }
                    }
                }
            }
        }
        item {
            Text(
                "Servizi Google e Samsung", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text(
                "Cerca tra i servizi da cui dipendono account, store e telefono quelli a cui manca un permesso sorvegliato. " +
                    "Tocca un permesso per ridarlo solo a quel servizio.",
                fontSize = 14.sp, color = p.secondary, modifier = Modifier.padding(vertical = 6.dp),
            )
            KitButton(
                if (searching) "Controllo in corso…" else "Controlla", Btn.SECONDARY,
                small = true, enabled = shizuku && !searching, icon = Ico.Search,
            ) {
                if (!shizuku || searching) return@KitButton
                searching = true
                scope.launch {
                    plan = withContext(Dispatchers.IO) { RevokeLog.repairPlan(context) }
                    searching = false
                }
            }
        }
        val repairs = plan
        if (repairs != null && repairs.isEmpty()) {
            item { Text("Nessun permesso mancante.", fontSize = 14.sp, color = p.ok) }
        }
        items(repairs.orEmpty(), key = { "${it.pkg}@${it.user}" }) { repair ->
            ListCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIcon(repair.pkg, Modifier.size(40.dp))
                    Text(
                        Alerts.labelOf(context, repair.pkg, repair.user), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                        color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    for (permission in repair.permissions) {
                        KitButton(permissionTitle(permission), Btn.SOFT, small = true, icon = Ico.Restore) {
                            val single = Repair(repair.pkg, repair.user, listOf(permission), emptyList())
                            act({ RevokeLog.apply(single) }, "Ridato a ${Apps.label(context, repair.pkg)}") {
                                plan = plan?.mapNotNull {
                                    if (it != repair) it
                                    else it.copy(permissions = it.permissions - permission).takeIf { r -> r.permissions.isNotEmpty() || r.appOps.isNotEmpty() }
                                }
                            }
                        }
                    }
                    for (op in repair.appOps) {
                        KitButton(permissionTitle(op), Btn.SOFT, small = true, icon = Ico.Restore) {
                            val single = Repair(repair.pkg, repair.user, emptyList(), listOf(op))
                            act({ RevokeLog.apply(single) }, "Ridato a ${Apps.label(context, repair.pkg)}") {
                                plan = plan?.mapNotNull {
                                    if (it != repair) it
                                    else it.copy(appOps = it.appOps - op).takeIf { r -> r.permissions.isNotEmpty() || r.appOps.isNotEmpty() }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Colonna di lettere: tocca o trascina per saltare alla prima app con quella iniziale. */
@Composable
private fun LetterIndex(letters: List<Char>, modifier: Modifier, onLetter: (Char) -> Unit) {
    if (letters.isEmpty()) return
    val p = palette()
    val currentOnLetter by rememberUpdatedState(onLetter)
    var active by remember { mutableStateOf<Char?>(null) }
    fun pick(y: Float, height: Int) {
        val i = (y / height * letters.size).toInt().coerceIn(0, letters.size - 1)
        val letter = letters[i]
        if (letter != active) {
            active = letter
            currentOnLetter(letter)
        }
    }
    Column(
        modifier
            .pointerInput(letters) {
                detectTapGestures { offset ->
                    active = null
                    pick(offset.y, size.height)
                }
            }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset -> pick(offset.y, size.height) },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null },
                ) { change, _ -> pick(change.position.y, size.height) }
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        for (letter in letters) {
            Text(
                letter.toString(),
                fontSize = 12.sp,
                fontWeight = if (letter == active) FontWeight.Bold else FontWeight.Medium,
                color = if (letter == active) p.accentText else p.secondary,
            )
        }
    }
}

private fun indexLetter(label: String): Char {
    val first = label.trim().firstOrNull() ?: return '#'
    val base = Normalizer.normalize(first.toString(), Normalizer.Form.NFD).first().uppercaseChar()
    return if (base in 'A'..'Z') base else '#'
}

/** App del profilo principale e, se date, quelle degli altri profili; le copie doppie sono una riga sola. */
private fun installedApps(context: Context, profile: List<ProfileApp> = emptyList()): List<AppRow> {
    val pm = context.packageManager
    val collator = Collator.getInstance(Locale.ITALIAN)
    val work = profile.associate { it.pkg to it.userId }
    val rows = LinkedHashMap<String, AppRow>()
    for (it in pm.getInstalledApplications(0)) {
        if (it.packageName == context.packageName) continue
        rows[it.packageName] = AppRow(
            it.packageName,
            pm.getApplicationLabel(it).toString(),
            it.flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0,
            main = true,
            work = it.packageName in work,
            workUser = work[it.packageName],
        )
    }
    for (app in profile) {
        if (app.pkg == context.packageName || app.pkg in rows) continue
        rows[app.pkg] = AppRow(app.pkg, Apps.label(context, app.pkg), app.system, main = false, work = true, workUser = app.userId)
    }
    return rows.values.sortedWith(compareBy(collator) { it.label })
}

/** Pagina Controllo: app installate dall'utente (anche nel profilo di lavoro) ordinate per rischio, con i motivi. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckScreen() {
    val context = LocalContext.current
    val p = palette()
    var reports by remember { mutableStateOf(RiskCheck.lastReports) }
    var lastRun by remember { mutableStateOf(RiskCheck.lastRun) }
    var running by remember { mutableStateOf(false) }
    var showAll by remember { mutableStateOf(false) }
    var entries by remember { mutableStateOf(Whitelist.entries(context)) }
    var expanded by remember { mutableStateOf<String?>(null) }
    var showFiles by remember { mutableStateOf(false) }

    fun analyze() {
        if (running) return
        running = true
        Thread {
            val result = try {
                RiskCheck.run(context)
            } catch (e: Exception) {
                RiskCheck.lastReports
            }
            (context as? Activity)?.runOnUiThread {
                reports = result
                lastRun = RiskCheck.lastRun
                running = false
            }
        }.start()
    }
    LaunchedEffect(Unit) { if (lastRun == 0L) analyze() }

    Segmented(
        listOf("App", "File scaricati"), if (showFiles) 1 else 0,
        Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 16.dp),
    ) { showFiles = it == 1 }
    if (showFiles) {
        FileList()
        return
    }

    val visible = reports.filter { report ->
        val ignored = "${report.pkg}|${Whitelist.CHECKS}" in entries
        if (showAll) true else !ignored && report.level != RiskLevel.LOW
    }
    val time = remember { SimpleDateFormat("HH:mm", Locale.ITALIAN) }

    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Pill("Da guardare", !showAll) { showAll = false }
        Pill("Tutte", showAll) { showAll = true }
        Spacer(Modifier.weight(1f))
        KitButton(if (running) "Analisi…" else "Analizza", Btn.SOFT, small = true, enabled = !running) { analyze() }
    }
    if (lastRun > 0) {
        Text(
            "Ultima analisi alle ${time.format(Date(lastRun))} · ${reports.count { it.level == RiskLevel.HIGH }} da controllare",
            fontSize = 14.sp, color = p.secondary, modifier = Modifier.padding(bottom = 8.dp),
        )
    }
    if (visible.isEmpty()) {
        Text(
            if (running) "Analisi delle app in corso…" else "Nessuna app con indizi rilevanti.",
            fontSize = 16.sp, color = p.secondary,
        )
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(visible, key = { it.key }) { report ->
            val color = when (report.level) {
                RiskLevel.HIGH -> p.error
                RiskLevel.MEDIUM -> p.warn
                RiskLevel.LOW -> p.secondary
            }
            val ignored = "${report.pkg}|${Whitelist.CHECKS}" in entries
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(Kit.Md)
                    .background(p.panel)
                    .border(1.dp, if (expanded == report.key) p.accentText else p.border, Kit.Md)
                    .clickable { expanded = if (expanded == report.key) null else report.key }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(Kit.Lead).background(color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            report.score.toString(), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                        Text(
                            Apps.label(context, report.pkg), fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                            color = p.text, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            report.findings.first().text, fontSize = 14.sp, color = p.secondary,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Badge(
                        when {
                            report.profileUser == null -> "principale"
                            report.frozen -> "lavoro · congelata"
                            else -> "lavoro"
                        },
                        if (report.profileUser == null) p.secondary else p.accentText,
                    )
                    Spacer(Modifier.width(6.dp))
                    Badge(if (ignored) "va bene" else report.level.title, if (ignored) p.ok else color)
                }
                if (expanded == report.key) {
                    Text(
                        report.pkg, fontSize = 12.sp, fontFamily = Mono, color = p.secondary,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                    for (finding in report.findings) {
                        Text("• ${finding.text}", fontSize = 14.sp, color = p.text, modifier = Modifier.padding(top = 4.dp))
                    }
                    // Permessi concessi a questa copia: le copie nei due profili possono averne di diversi.
                    val granted = report.granted
                    Text(
                        when {
                            granted == null -> "Permessi concessi: serve Shizuku per leggerli nel profilo di lavoro"
                            granted.isEmpty() -> "Nessun permesso sorvegliato concesso"
                            else -> "Permessi concessi: ${granted.joinToString(", ")}"
                        },
                        fontSize = 14.sp, color = p.secondary, modifier = Modifier.padding(top = 8.dp),
                    )
                    FlowRow(
                        Modifier.padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Pill("Va bene così", ignored, Ico.Shield) {
                            Whitelist.setTrusted(context, report.pkg, Whitelist.CHECKS, !ignored)
                            if (!ignored) {
                                RiskCheck.forgetSigner(context, report.pkg)
                                Alerts.dismiss(context, Alerts.checkId(report.key))
                            }
                            entries = Whitelist.entries(context)
                        }
                        KitButton("Impostazioni", Btn.SECONDARY, small = true, icon = Ico.Tune) {
                            val user = report.profileUser
                            if (user == null) {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        android.net.Uri.fromParts("package", report.pkg, null),
                                    )
                                )
                            } else if (!Profiles.openSettings(context, report.pkg, user)) {
                                Toast.makeText(context, "Profilo di lavoro in pausa o non raggiungibile", Toast.LENGTH_SHORT).show()
                            }
                        }
                        val user = report.profileUser
                        if (user != null && Blocker.shizukuGranted()) {
                            // Toglie l'app solo dal profilo di lavoro, senza passare da Shelter.
                            KitButton("Disinstalla", Btn.SECONDARY, small = true, icon = Ico.Delete, color = p.error) {
                                Thread {
                                    val ok = Profiles.uninstall(report.pkg, user)
                                    (context as? Activity)?.runOnUiThread {
                                        Toast.makeText(
                                            context,
                                            if (ok) "Disinstallata dal profilo di lavoro" else "Disinstallazione non riuscita",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                        if (ok) analyze()
                                    }
                                }.start()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Protezione preventiva: download, app nuove e chi può installare app. */
@Composable
private fun ProtectionPanel(tick: Int) {
    val context = LocalContext.current
    val p = palette()
    val filesAccess = remember(tick) { Environment.isExternalStorageManager() }
    var hadFilesAccess by remember { mutableStateOf(filesAccess) }
    LaunchedEffect(filesAccess) {
        // Appena concesso l'accesso ai file, il servizio riparte per iniziare a sorvegliare Download.
        if (filesAccess && !hadFilesAccess) MonitorService.restart(context)
        hadFilesAccess = filesAccess
    }
    var autoSuspend by remember { mutableStateOf(InstallGuard.autoSuspend(context)) }
    val shizuku = remember(tick) { Blocker.shizukuGranted() }
    var allowed by remember { mutableStateOf(InstallGuard.allowedInstallers(context)) }
    var refresh by remember { mutableIntStateOf(0) }
    val installers = remember(tick / 5, refresh) { InstallGuard.currentInstallers(context) }

    Text("Protezione preventiva", fontSize = 18.sp, fontWeight = FontWeight(650), color = p.text)
    Panel {
        StatusRow(
            Ico.Download, "Controllo dei download",
            if (filesAccess) "Attivo sulla cartella Download" else "Serve l'accesso a tutti i file",
            if (filesAccess) Level.OK else Level.WARN,
        ) {
            if (!filesAccess) {
                KitButton("Concedi", small = true) {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                            android.net.Uri.fromParts("package", context.packageName, null),
                        )
                    )
                }
            }
        }
        Divider()
        StatusRow(
            Ico.Pause, "Sospendi app nuove sospette",
            when {
                !autoSuspend -> "Spento: solo avviso"
                shizuku -> "Prima che tu le apra"
                else -> "Serve Shizuku attivo"
            },
            if (autoSuspend && shizuku) Level.OK else Level.WARN,
        ) {
            Switch(
                checked = autoSuspend,
                onCheckedChange = { on ->
                    InstallGuard.setAutoSuspend(context, on)
                    autoSuspend = on
                },
                colors = kitSwitchColors(),
            )
        }
        Divider()
        StatusRow(
            Ico.InstallMobile, "Possono installare app",
            if (installers.isEmpty()) "Nessuna app" else "${installers.size} app",
            if (installers.all { it in allowed }) Level.OK else Level.ERROR,
        ) {}
        for (pkg in installers) {
            val ok = pkg in allowed
            Row(
                Modifier.fillMaxWidth().padding(start = 70.dp, end = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    Apps.label(context, pkg), fontSize = 14.sp, color = p.text,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                if (ok) {
                    Badge("consentita", p.ok)
                } else {
                    KitButton("Consenti", small = true, color = p.secondary) {
                        InstallGuard.setInstallerAllowed(context, pkg, true)
                        allowed = InstallGuard.allowedInstallers(context)
                    }
                }
                KitButton("Togli", small = true, color = p.error) {
                    InstallGuard.setInstallerAllowed(context, pkg, false)
                    allowed = InstallGuard.allowedInstallers(context)
                    if (shizuku) {
                        Thread {
                            InstallGuard.revokeInstaller(pkg)
                            (context as? Activity)?.runOnUiThread { refresh++ }
                        }.start()
                    } else {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                android.net.Uri.fromParts("package", pkg, null),
                            )
                        )
                    }
                }
            }
        }
    }
    Text(
        "Consiglio: lascia il permesso di installare solo a F-Droid e al file manager con cui installi le APK.",
        fontSize = 14.sp, color = p.secondary,
    )
}

/** File scaricati controllati di recente. */
@Composable
private fun FileList() {
    val context = LocalContext.current
    val p = palette()
    var files by remember { mutableStateOf(FileLog.all(context)) }
    var expanded by remember { mutableStateOf<String?>(null) }
    val time = remember { SimpleDateFormat("d MMM HH:mm", Locale.ITALIAN) }
    if (files.isEmpty()) {
        Text(
            if (Environment.isExternalStorageManager()) "Nessun file scaricato da quando il controllo è attivo."
            else "Concedi l'accesso ai file dalla pagina Stato per controllare i download.",
            fontSize = 16.sp, color = p.secondary,
        )
        return
    }
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        items(files, key = { it.path }) { file ->
            val color = when (file.verdict) {
                FileVerdict.DANGEROUS -> p.error
                FileVerdict.SUSPICIOUS -> p.warn
                FileVerdict.OK -> p.ok
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(Kit.Md)
                    .background(p.panel)
                    .border(1.dp, if (expanded == file.path) p.accentText else p.border, Kit.Md)
                    .clickable { expanded = if (expanded == file.path) null else file.path }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            file.name, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = p.text,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${time.format(Date(file.time))} · ${file.findings.firstOrNull()?.text ?: "nessun indizio"}",
                            fontSize = 14.sp, color = p.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Badge(file.verdict.title, color)
                }
                if (expanded == file.path) {
                    for (finding in file.findings) {
                        Text("• ${finding.text}", fontSize = 14.sp, color = p.text, modifier = Modifier.padding(top = 4.dp))
                    }
                    Text(
                        "SHA-256 ${file.sha256}", fontSize = 12.sp, fontFamily = Mono,
                        color = p.secondary, modifier = Modifier.padding(top = 8.dp),
                    )
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        KitButton("Elimina", Btn.SECONDARY, small = true, icon = Ico.Delete, color = p.error) {
                            if (DownloadWatcher.isInDownloads(file.path) && java.io.File(file.path).delete()) {
                                FileLog.remove(context, file.path)
                                files = FileLog.all(context)
                            }
                        }
                        KitButton("Copia hash", Btn.SECONDARY, small = true, icon = Ico.ContentCopy) {
                            context.getSystemService(ClipboardManager::class.java)
                                .setPrimaryClip(ClipData.newPlainText("sha256", file.sha256))
                        }
                    }
                }
            }
        }
    }
}
