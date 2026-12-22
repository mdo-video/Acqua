package app.acqua

import com.mdovideo.fluid.FluidEngine

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.material3.RadioButton
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.input.ImeAction
import kotlin.math.sin
import kotlin.math.PI
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.activity.compose.BackHandler
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Shapes
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
private fun AcquaSymbol(name: String, tint: Color, modifier: Modifier = Modifier.size(24.dp)) {
    Canvas(modifier) {
        scale(size.width / 24f, size.height / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(width = 1.65f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            fun line(x: Float,y: Float, x2: Float,y2: Float) = drawLine(tint, Offset(x,y),Offset(x2,y2),strokeWidth=1.65f,cap=StrokeCap.Round)
            fun outline(block: Path.() -> Unit) = drawPath(Path().apply(block), tint, style = stroke)
            fun circle(x: Float,y: Float,r: Float) = drawCircle(tint,r,Offset(x,y),style=stroke)
            when(name) {
                "assistant" -> {
                    outline {
                        moveTo(16.1f,3.8f); cubicTo(9f,0.6f,2.4f,5.7f,2.4f,12f)
                        cubicTo(2.4f,15f,3.4f,17f,5f,18.6f); lineTo(3.9f,22f); lineTo(8f,20.8f)
                        cubicTo(17f,24f,23.5f,15.2f,20.2f,8.5f)
                    }
                    drawPath(Path().apply { moveTo(19.2f,0.8f); quadraticBezierTo(20.3f,4.1f,23.5f,5.2f); quadraticBezierTo(20.3f,6.3f,19.2f,9.5f); quadraticBezierTo(18.1f,6.3f,14.9f,5.2f); quadraticBezierTo(18.1f,4.1f,19.2f,0.8f); close() },tint)
                }
                "home" -> outline { moveTo(2f,11f); lineTo(12f,2.5f); lineTo(22f,11f); moveTo(5f,9f); lineTo(5f,21f); lineTo(10f,21f); lineTo(10f,14f); lineTo(14f,14f); lineTo(14f,21f); lineTo(19f,21f); lineTo(19f,9f) }
                "history" -> { line(5f,20f,5f,13f); line(12f,20f,12f,8f); line(19f,20f,19f,3f) }
                "settings" -> {
                    outline { moveTo(9f,2.5f); lineTo(15f,2.5f); lineTo(15.8f,6f); lineTo(18.5f,7.6f); lineTo(21.6f,6.6f); lineTo(23f,10f); lineTo(20.5f,12f); lineTo(20.5f,14.4f); lineTo(22f,17f); lineTo(19f,20f); lineTo(16f,18.9f); lineTo(14f,20f); lineTo(13.7f,22f); lineTo(9.8f,22f); lineTo(9f,19f); lineTo(6.6f,17.8f); lineTo(3.8f,19f); lineTo(1.7f,15.8f); lineTo(3.8f,13f); lineTo(3.8f,11f); lineTo(1.5f,8.6f); lineTo(4f,5.5f); lineTo(7f,6.5f); lineTo(9f,5f); close() }; circle(12f,12f,3.3f)
                }
                "profile" -> { circle(12f,7f,3.4f); outline { moveTo(4f,21f); lineTo(4f,19f); cubicTo(4f,11f,20f,11f,20f,19f); lineTo(20f,21f); close() } }
                "bell" -> { outline { moveTo(4f,17f); cubicTo(7f,14f,5f,6f,9f,4f); cubicTo(10f,1f,14f,1f,15f,4f); cubicTo(19f,6f,17f,14f,20f,17f); close() }; outline { moveTo(9f,20f); quadraticBezierTo(12f,24f,15f,20f) } }
                "glass" -> { outline { moveTo(4f,3f); lineTo(20f,3f); lineTo(17f,21f); lineTo(7f,21f); close() }; outline { moveTo(6f,10f); quadraticBezierTo(11f,13f,18f,10f) } }
                "bottle" -> outline { moveTo(9f,2f); lineTo(15f,2f); lineTo(15f,6f); lineTo(18f,10f); lineTo(18f,21f); lineTo(6f,21f); lineTo(6f,10f); lineTo(9f,6f); close(); moveTo(6f,12f); lineTo(18f,12f) }
                "drop" -> outline { moveTo(12f,2f); cubicTo(8f,8f,4f,11f,4f,15f); cubicTo(4f,25f,20f,25f,20f,15f); cubicTo(20f,11f,16f,8f,12f,2f); close() }
                "layers" -> { outline { moveTo(2f,7f); lineTo(12f,2f); lineTo(22f,7f); lineTo(12f,12f); close(); moveTo(2f,12f); lineTo(12f,17f); lineTo(22f,12f); moveTo(2f,17f); lineTo(12f,22f); lineTo(22f,17f) } }
                "sun" -> { circle(12f,12f,4.5f); for(i in 0..7) { val a=i*Math.PI/4; val x=kotlin.math.cos(a).toFloat(); val y=kotlin.math.sin(a).toFloat(); line(12+7*x,12+7*y,12+10*x,12+10*y) } }
                "more" -> listOf(5f,12f,19f).forEach { drawCircle(tint,1.5f,Offset(it,12f)) }
                "info" -> { circle(12f,12f,9f); line(12f,11f,12f,17f); drawCircle(tint,1f,Offset(12f,7f)) }
                "theme" -> { circle(12f,12f,9f); drawArc(tint,90f,180f,true,topLeft=Offset(3f,3f),size=Size(18f,18f)) }
            }
        }
    }
}

private val navSymbols = listOf("home","history","assistant","settings")
private val settingsSymbols = listOf("profile","bell","glass","history","layers","sun")

@Composable
private fun AcquaBottomBar(tab: Int, onTab: (Int) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val labels = listOf("Oggi","Storico","Assistente","Opzioni")
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 7.dp)) {
        FluidEngine.Panel(Modifier.fillMaxWidth(),radius=FluidDesign.navigation) {
            Row(Modifier.fillMaxWidth().padding(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                labels.forEachIndexed { index, label ->
                    val active = tab == index
                    val tint = if(active) cs.primary else cs.onSurfaceVariant
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(21.dp))
                        .clickable(role=Role.Tab) { onTab(index) }.semantics { selected=active }
                        .heightIn(min=56.dp).padding(vertical=7.dp),
                        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.width(52.dp).height(28.dp).clip(RoundedCornerShape(16.dp))
                            .background(if(active) cs.primaryContainer else Color.Transparent),contentAlignment=Alignment.Center) {
                            AcquaSymbol(navSymbols[index],tint,Modifier.size(23.dp))
                        }
                        Text(label,style=MaterialTheme.typography.labelSmall,color=tint,fontWeight=if(active) FontWeight.SemiBold else FontWeight.Normal,maxLines=1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(symbol: String, label: String, value: String? = null, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    val cs=MaterialTheme.colorScheme
    val shape=MaterialTheme.shapes.large
    FluidEngine.Panel(Modifier.fillMaxWidth().then(if(onClick!=null) Modifier.clip(shape).clickable { onClick() } else Modifier),radius=18.dp) {
        Row(Modifier.heightIn(min=58.dp).padding(horizontal=13.dp,vertical=9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(cs.primaryContainer),contentAlignment=Alignment.Center) { AcquaSymbol(symbol,cs.primary,Modifier.size(21.dp)) }
            Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium)
            if(value!=null) Text(value,color=cs.onSurfaceVariant,style=MaterialTheme.typography.bodyMedium)
            if(onClick!=null) Text("›",color=cs.onSurfaceVariant,style=MaterialTheme.typography.titleLarge)
            trailing?.invoke()
        }
    }
}

@Composable
fun App(m: Model, a: MainActivity) {
    val dark = when (m.theme) { 1 -> false; 2 -> true; else -> isSystemInDarkTheme() }
    MaterialTheme(colorScheme = if (dark) FluidDesign.dark else FluidDesign.light,
        shapes = FluidDesign.shapes) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            var tab by rememberSaveable { mutableStateOf(0) }
            var optionsRequest by rememberSaveable { mutableStateOf(0) }
            var edit by rememberSaveable { mutableStateOf(false) }
            BackHandler(enabled=tab!=0&&!edit&&m.profileDone) { tab=0 }
            val tabState = rememberSaveableStateHolder()
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                if (!m.profileDone || edit) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.widthIn(max = 560.dp).fillMaxSize()) {
                            Profile(m, first = !m.profileDone) { edit = false }
                        }
                    }
                } else {
                    val destinations = listOf(
                        "Oggi" to Icons.Default.Home,
                        "Storico" to Icons.Default.DateRange,
                        "Assistente" to Icons.Default.Star,
                        "Opzioni" to Icons.Default.Settings
                    )
                    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                    Scaffold(
                        containerColor = MaterialTheme.colorScheme.background,
                        bottomBar = {
                            if (!useRail && (!imeOpen||tab==2)) AcquaBottomBar(tab) { tab = it }
                        }
                    ) { pad ->
                        Row(Modifier.fillMaxSize().padding(pad)) {
                            if (useRail) {
                                NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    windowInsets = WindowInsets(0, 0, 0, 0)) {
                                    Spacer(Modifier.weight(1f))
                                    destinations.forEachIndexed { i, (t, ic) ->
                                        NavigationRailItem(selected = tab == i, onClick = { tab = i },
                                            icon = { AcquaSymbol(navSymbols[i], if(tab == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) },
                                            label = { Text(t, maxLines = 1) },
                                            colors = NavigationRailItemDefaults.colors(
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedTextColor = MaterialTheme.colorScheme.primary))
                                    }
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                                Box(Modifier.widthIn(max = if (tab == 2) 860.dp else 1280.dp).fillMaxSize()) {
                                    tabState.SaveableStateProvider(tab) {
                                        when (tab) {
                                            0 -> Today(m, a)
                                            1 -> History(m, a)
                                            2 -> Assistant(m,a,onExit={tab=0},onConfigure={optionsRequest++;tab=3})
                                            else -> Options(m,a,optionsRequest) { edit=true }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Profile(m: Model, first: Boolean, done: () -> Unit) {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var kg by remember { mutableStateOf(m.weight.toString()) }
    var act by remember { mutableStateOf(m.activity) }
    val w = kg.toIntOrNull()?.coerceIn(30, 200) ?: 70
    var goal by remember { mutableStateOf(if (first) HydrationScience.DEFAULT_GOAL else m.goalMl) }
    Column(
        Modifier.fillMaxSize().systemBarsPadding().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("Il tuo profilo", style = MaterialTheme.typography.headlineMedium)
        Text("Scegli un obiettivo di registrazione, non una prescrizione medica.", color = cs.onSurfaceVariant)
        OutlinedTextField(
            value = kg, onValueChange = { kg = it.filter(Char::isDigit).take(3) },
            label = { Text("Peso (kg)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        Text("Attività fisica (non modifica automaticamente l’obiettivo)")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Bassa", "Media", "Alta").forEachIndexed { i, t ->
                FilterChip(selected = act == i, onClick = { act = i }, label = { Text(t) })
            }
        }
        Text("Riferimenti orientativi per adulti sani", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HydrationScience.referenceGoals.forEach { target ->
                FilterChip(selected = goal == target, onClick = { goal = target }, label = { Text("$target ml") })
            }
        }
        Text("EFSA indica circa 1,5–2 L di acqua da bere al giorno come riferimento generale. Il fabbisogno totale include anche il cibo. Segui eventuali indicazioni cliniche personali.", color = cs.onSurfaceVariant)
        Card(
            colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(24.dp)) {
                Text("Obiettivo giornaliero scelto")
                Text("$goal ml", style = MaterialTheme.typography.displaySmall)
                Text("Modificabile in ogni momento")
            }
        }
        Button(
            onClick = {
                m.weight = w; m.activity = act; m.goalMl = goal; m.profileDone = true
                m.save(); Reminder.schedule(c); done()
            },
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) { Text("Continua") }
        if (first) {
            TextButton(
                onClick = { m.goalMl = HydrationScience.DEFAULT_GOAL; m.profileDone = true; m.save(); Reminder.schedule(c); done() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Salta (usa 1.750 ml)") }
        } else {
            TextButton(onClick = done, modifier = Modifier.fillMaxWidth()) { Text("Annulla") }
        }
    }
}

/** Compact screens keep one continuous scroll; wider windows get independent panes. */
@Composable
private fun AdaptivePanels(
    spacing: Int = 14,
    primary: @Composable ColumnScope.() -> Unit,
    secondary: @Composable ColumnScope.() -> Unit
) {
    val compactScroll = rememberScrollState()
    val firstScroll = rememberScrollState()
    val secondScroll = rememberScrollState()
    val state = rememberSaveableStateHolder()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(firstScroll).padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
                    state.SaveableStateProvider("primary") { primary() }
                }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(secondScroll).padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
                    state.SaveableStateProvider("secondary") { secondary() }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().verticalScroll(compactScroll).padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(spacing.dp)) {
                state.SaveableStateProvider("primary") { primary() }
                state.SaveableStateProvider("secondary") { secondary() }
            }
        }
    }
}

@Composable
fun Today(m: Model, a: MainActivity) {
    val cs = MaterialTheme.colorScheme
    // Ogni minuto aggiorna "adesso", così a mezzanotte la schermata riparte da zero
    var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            nowTick = System.currentTimeMillis()
        }
    }
    val currentTime = maxOf(nowTick, System.currentTimeMillis())
    val s = startOfDay(currentTime)
    val todays = remember(m.entries, s, currentTime / 60_000L) { m.entries.filter { it.ts in s..currentTime } }
    val done = todays.sumOf { it.eff }
    val prog by animateFloatAsState((done.toFloat() / m.goalMl).coerceIn(0f, 1f), label = "p")
    val hm = SimpleDateFormat("HH:mm", Locale.ITALY)
    var editing by remember { mutableStateOf<Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    val rawMl = todays.sumOf { it.ml }
    val milkEntries = todays.filter { it.kind == DrinkCatalog.MILK }
    val remaining = (m.goalMl - done).coerceAtLeast(0)
    var showToday by rememberSaveable { mutableStateOf(false) }
    AdaptivePanels(primary = {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) { AcquaSymbol("drop",cs.primary,Modifier.size(27.dp)); Text("Acqua", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold) }
            Text(SimpleDateFormat("EEEE d MMMM", Locale.ITALY).format(Date(currentTime)).replaceFirstChar { it.uppercase() },
                color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        FluidEngine.Panel(Modifier.fillMaxWidth(),radius=24.dp,hero=true) {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
                val ringSize = (maxWidth * .37f).coerceIn(76.dp,144.dp)
                Row(Modifier.fillMaxWidth().heightIn(min=ringSize+8.dp),verticalAlignment=Alignment.CenterVertically,
                    horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    FluidEngine.Ring(prog,Modifier.size(ringSize)) {
                        Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(2.dp)) {
                            AcquaSymbol("drop",cs.primary,Modifier.size(20.dp))
                            Text(java.text.NumberFormat.getIntegerInstance(Locale.ITALY).format(done)+" ml",
                                style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,maxLines=1)
                            Text("di "+java.text.NumberFormat.getIntegerInstance(Locale.ITALY).format(m.goalMl)+" ml",style=MaterialTheme.typography.labelSmall,color=cs.onSurfaceVariant)
                        }
                    }
                    Box(Modifier.width(1.dp).height(ringSize*.7f).background(cs.outlineVariant))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Text("Obiettivo giornaliero",style=MaterialTheme.typography.labelMedium,color=cs.onSurfaceVariant)
                        Text("${done*100/m.goalMl}%",style=MaterialTheme.typography.headlineLarge,fontWeight=FontWeight.Bold)
                        FluidEngine.Meter(prog,Modifier.fillMaxWidth())
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(cs.primary.copy(alpha=.10f)).padding(8.dp)) {
                            Text(if(remaining==0) "Obiettivo raggiunto" else "Mancano $remaining ml",style=MaterialTheme.typography.labelMedium)
                        }
                        if(rawMl!=done) Text("Totale bevuto: $rawMl ml",style=MaterialTheme.typography.labelSmall,color=cs.onSurfaceVariant)
                    }
                }
            }
        }
        Text("Aggiungi una bevanda",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val perRow=if(maxWidth<270.dp || LocalDensity.current.fontScale>1.3f) 2 else 4
            Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
                listOf(250,500,750,0).mapIndexed { index, ml -> index to ml }.chunked(perRow).forEach { items ->
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                        items.forEach { (index,ml) ->
                            FluidEngine.ActionTile(label=if(ml==0) "Altro" else "+$ml ml",
                                modifier=Modifier.weight(1f),onClick={if(ml==0) adding=true else a.add(ml)}) {
                                AcquaSymbol(listOf("glass","bottle","drop","more")[index],cs.onSurfaceVariant,Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }
        FluidEngine.Panel(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable { showToday=!showToday },radius=18.dp) {
            Row(Modifier.fillMaxWidth().heightIn(min=58.dp).padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(cs.primaryContainer),contentAlignment=Alignment.Center) {
                    AcquaSymbol("history",cs.primary)
                }
                Column(Modifier.weight(1f)) {
                    Text("Oggi",style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
                    Text("${todays.size} registrazioni · $rawMl ml",style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                    if (milkEntries.isNotEmpty()) Text("Latte: ${milkEntries.sumOf { it.ml }} ml · ${milkEntries.sumOf { it.eff }} ml per l’obiettivo",
                        style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                }
                Text(if(showToday) "⌄" else "›",style=MaterialTheme.typography.headlineSmall,color=cs.onSurfaceVariant)
            }
        }
        if (showToday) {
            if(todays.isEmpty()) Text("Nessuna bevuta registrata oggi.",color=cs.onSurfaceVariant)
            todays.sortedByDescending { it.ts }.forEach { e ->
                FluidEngine.Panel(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { editing=e },radius=16.dp) {
                    Row(Modifier.padding(start=12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical=10.dp)) {
                            Text("${e.ml} ml",fontWeight=FontWeight.SemiBold)
                            Text(e.label,color=cs.onSurfaceVariant,style=MaterialTheme.typography.bodySmall)
                            if (e.kind == DrinkCatalog.MILK) Text("${e.eff} ml per l’obiettivo",color=cs.onSurfaceVariant,style=MaterialTheme.typography.labelSmall)
                        }
                        Text(hm.format(Date(e.ts)),color=cs.onSurfaceVariant)
                        IconButton(onClick={a.remove(e)}) { Icon(Icons.Default.Delete,"Elimina") }
                    }
                }
            }
            TextButton(onClick={adding=true}) { Text("Registra a un altro orario") }
        }
        if (m.favs.isNotEmpty()) {
            Text("Preferiti", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            m.favs.chunked(2).forEach { rowFavs ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowFavs.forEach { fv ->
                        Surface(shape = RoundedCornerShape(16.dp), color = cs.surfaceContainer,
                            modifier = Modifier.weight(1f).clickable { a.add(fv.second, kind = fv.kind) }) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(fv.first, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${fv.second} ml · ${DRINKS.getOrElse(fv.kind) { DRINKS[0] }.label}",
                                    color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (rowFavs.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        m.lastAdded?.let { last ->
            LaunchedEffect(last) {
                delay(6000)
                if (m.lastAdded == last) m.lastAdded = null
            }
            Surface(
                shape = RoundedCornerShape(12.dp), color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Aggiunti ${last.ml} ml" + (if (last.kind != 0 || last.productName != null) " (${last.label})" else ""), Modifier.weight(1f))
                    TextButton(onClick = { a.remove(last) }) { Text("Annulla") }
                }
            }
        }
        if (m.notify) {
            val paused = m.snoozeUntil > currentTime
            Surface(shape = RoundedCornerShape(FluidDesign.card), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth(),
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = .55f))) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Promemoria", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(when {
                                remaining == 0 -> "Obiettivo raggiunto"
                                paused -> "In pausa fino alle ${hm.format(Date(m.snoozeUntil))}"
                                else -> "Prossimo previsto: ${Reminder.nextTime(m)}"
                            }, color = cs.onSurfaceVariant)
                        }
                    }
                    if (remaining > 0) {
                        if (paused) TextButton(onClick = { Reminder.resume(a) }) { Text("Riprendi") }
                        else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(15, 30, 60).forEach { minutes ->
                                OutlinedButton(onClick = { Reminder.snooze(a, minutes) },
                                    modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 4.dp)) {
                                    Text("Pausa ${minutes}m", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }, secondary = {
        ContextCard(m, currentTime)
        HydrationCoachCard(m, currentTime)
        TodayWeek(m, currentTime)
        StreakCard(m)
        WeatherCard(m)
    })
        editing?.let { e ->
            EntryDialog(
                initial = e, dayStart = s, onDismiss = { editing = null },
                onSave = { ml, ts, k, name -> a.edit(e, ml, ts, k, name); editing = null },
                onDelete = { a.remove(e); editing = null }
            )
        }
        if (adding) {
            EntryDialog(
                initial = null, dayStart = s, onDismiss = { adding = false },
                onSave = { ml, ts, k, name -> a.add(ml, ts, k, name); adding = false }
            )
        }
}

@Composable
private fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    FluidEngine.Panel(modifier = modifier, radius = FluidDesign.card) {
        Column(Modifier.fillMaxWidth().heightIn(min = 88.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TodayWeek(m: Model, now: Long) {
    val cs = MaterialTheme.colorScheme
    val days = (6 downTo 0).map { offset -> Calendar.getInstance().apply {
        timeInMillis = now; add(Calendar.DAY_OF_YEAR, -offset)
    }.timeInMillis }
    val totals = remember(m.entries, startOfDay(now), now / 60_000L) {
        m.entries.asSequence().filter { it.ts in startOfDay(days.first())..now }
            .groupBy { startOfDay(it.ts) }.mapValues { it.value.sumOf { e -> e.eff } }
    }
    Surface(shape = RoundedCornerShape(22.dp), color = cs.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Ultimi 7 giorni", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                days.forEach { day ->
                    val total = totals[startOfDay(day)] ?: 0
                    val ratio = (total.toFloat() / m.goalAt(day).coerceAtLeast(1)).coerceIn(0f, 1f)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(72.dp).fillMaxWidth(0.65f).clip(RoundedCornerShape(8.dp))
                            .background(cs.primary.copy(alpha = 0.10f)), contentAlignment = Alignment.BottomCenter) {
                            Box(Modifier.fillMaxWidth().fillMaxHeight(ratio).background(cs.primary.copy(alpha = if (day == days.last()) 1f else 0.65f)))
                        }
                        Text(SimpleDateFormat("EE", Locale.ITALY).format(Date(day)).take(2),
                            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            Text("Ogni barra mostra la percentuale dell'obiettivo del giorno.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

// Aggiunge o modifica una bevuta: quantità, tipo di bevanda e orario
@Composable
fun EntryDialog(
    initial: Entry?,
    dayStart: Long,
    onDismiss: () -> Unit,
    onSave: (Int, Long, Int, String?) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val day = if (initial != null) startOfDay(initial.ts) else dayStart
    val now = System.currentTimeMillis()
    val base = initial?.ts ?: if (startOfDay(now) == day) now else day + 12 * 3_600_000L
    val cal = Calendar.getInstance().apply { timeInMillis = base }
    var h by remember { mutableStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
    var mi by remember { mutableStateOf(cal.get(Calendar.MINUTE)) }
    var ml by remember { mutableStateOf((initial?.ml ?: 250).toString()) }
    var kind by remember { mutableStateOf(initial?.kind ?: 0) }
    var product by remember { mutableStateOf(initial?.productName.orEmpty()) }
    val v = ml.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Aggiungi bevuta" else "Modifica bevuta") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = product, onValueChange = { value ->
                        product = value.take(100)
                        kind = if (product.isBlank()) 0 else DrinkCatalog.find(product)?.kind ?: DrinkCatalog.UNKNOWN
                    },
                    label = { Text("Nome bevanda o marca (facoltativo)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (product.isNotBlank()) {
                    DrinkCatalog.search(product).forEach { p ->
                        if (!p.name.equals(product, true)) TextButton(onClick = { product = p.name; kind = p.kind }) { Text(p.name) }
                    }
                }
                OutlinedTextField(
                    value = ml, onValueChange = { ml = it.filter(Char::isDigit).take(4) },
                    label = { Text("Quantità (ml)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                DrinkCategoryPicker(kind, onSelect = { kind = it })
                if (kind != 0) {
                    Text(
                        when (kind) {
                            DrinkCatalog.MILK -> if (v != null && v in 1..5000)
                                "$v ml registrati · ${HydrationScience.countedMl(v, kind)} ml per l’obiettivo (90%). Il latte e le bevande vegetali restano separati dall’acqua."
                            else "Latte e bevande vegetali: 90% del volume per l’obiettivo. Il volume bevuto resta invariato."
                            4, DrinkCatalog.UNKNOWN -> "Registrato nello storico, escluso dall’obiettivo."
                            else -> "Il volume registrato conta per intero. Non significa acqua pura o assorbita."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Step("Ora", "%02d".format(h), { h = (h + 23) % 24 }, { h = (h + 1) % 24 })
                Step("Minuti", "%02d".format(mi), { mi = (mi + 55) % 60 }, { mi = (mi + 5) % 60 })
            }
        },
        confirmButton = {
            TextButton(
                enabled = v != null && v in 1..5000,
                onClick = {
                    val t = Calendar.getInstance().apply {
                        timeInMillis = day
                        set(Calendar.HOUR_OF_DAY, h); set(Calendar.MINUTE, mi)
                        set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    // Non si registra nel futuro
                    onSave(v ?: 0, minOf(t, System.currentTimeMillis()), kind, DrinkCatalog.cleanName(product))
                }
            ) { Text("Salva") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) TextButton(onClick = onDelete) { Text("Elimina") }
                TextButton(onClick = onDismiss) { Text("Annulla") }
            }
        }
    )
}

@Composable
fun History(m: Model, a: MainActivity) {
    val cs = MaterialTheme.colorScheme
    var range by rememberSaveable { mutableStateOf(7) }
    var editing by remember { mutableStateOf<Entry?>(null) }
    var adding by remember { mutableStateOf(false) }
    val f = remember { SimpleDateFormat("yyyyMMdd", Locale.ITALY) }
    var tick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { delay(60_000); tick = System.currentTimeMillis() }
    }
    val now = maxOf(tick, System.currentTimeMillis())
    val days = remember(range, startOfDay(now)) {
        ((range - 1) downTo 0).map { Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, -it) }.time }
    }
    val periodEntries = remember(m.entries, range, now / 60_000L, startOfDay(now)) {
        m.entries.filter { it.ts in startOfDay(days.first().time)..now }
    }
    val byDay = remember(periodEntries) { periodEntries.groupBy { f.format(Date(it.ts)) } }
    val totals = remember(byDay) { byDay.mapValues { en -> en.value.sumOf { it.eff } } }
    val vals = days.map { totals[f.format(it)] ?: 0 }
    // Medie e conteggi partono dal primo giorno in cui hai usato l'app
    val first = m.firstDay()
    val counted = if (first == 0L) 0 else days.count { startOfDay(it.time) >= first }
    val nDays = if (counted == 0) range else counted
    val top = maxOf(1, m.goalMl, vals.max()).toFloat()
    // Giorno toccato nel grafico (-1 = nessuno); si riazzera cambiando periodo
    var sel by rememberSaveable { mutableStateOf(-1) }
    AdaptivePanels(spacing = 0, primary = {
        Text("Statistiche", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Le tue abitudini di idratazione", color = cs.onSurfaceVariant)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(7, 30).forEach { r ->
                FilterChip(selected = range == r, onClick = { range = r; sel = -1 }, label = { Text("$r giorni") })
            }
        }
        FluidEngine.Panel(Modifier.fillMaxWidth().padding(top = 12.dp), radius = 22.dp, hero = true) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
        Text("Idratazione giornaliera", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp).height(166.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            days.forEachIndexed { i, d ->
                Column(
                    Modifier.weight(1f).fillMaxHeight().clickable { sel = if (sel == i) -1 else i },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        Modifier.fillMaxWidth(if (range == 7) 0.6f else 0.7f).height((128f * vals[i] / top).dp + 2.dp)
                            .background(
                                when {
                                    sel == i -> cs.tertiary
                                    vals[i] >= m.goalAt(d.time) -> cs.primary
                                    else -> cs.primary.copy(alpha = 0.45f)
                                },
                                RoundedCornerShape(if (range == 7) 6.dp else 2.dp)
                            )
                    )
                    Text(
                        if (range == 7) SimpleDateFormat("EEE", Locale.ITALY).format(d).take(3)
                        else if (i % 5 == 0) SimpleDateFormat("d", Locale.ITALY).format(d) else " ",
                        color = cs.onSurfaceVariant, softWrap = false, overflow = TextOverflow.Visible,
                        style = if (range == 7) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelSmall
                    )
                }
            }
        }
        }
        }
        if (sel in days.indices) {
            val d = days[sel]
            val goalD = m.goalAt(d.time)
            val key = f.format(d)
            val dayEntries = byDay[key].orEmpty().sortedBy { it.ts }
            val hm = SimpleDateFormat("HH:mm", Locale.ITALY)
            FluidEngine.Panel(radius = 20.dp, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        SimpleDateFormat("EEEE d MMMM", Locale.ITALY).format(d).replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "${litri(vals[sel])} L su ${litri(goalD)} L · ${vals[sel] * 100 / goalD}%",
                        color = if (vals[sel] >= goalD) cs.primary else cs.onSurfaceVariant
                    )
                    if (dayEntries.isEmpty()) {
                        Text("Nessuna bevuta registrata", color = cs.onSurfaceVariant)
                    } else {
                        dayEntries.forEach { e ->
                            Text(
                                "${hm.format(Date(e.ts))}  ·  ${e.ml} ml" + (if (e.kind != 0 || e.productName != null) " · ${e.label}" else "") +
                                    (if (e.kind == DrinkCatalog.MILK) " · ${e.eff} ml per l’obiettivo" else ""),
                                Modifier.fillMaxWidth().clickable { editing = e }.padding(vertical = 6.dp),
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                    TextButton(onClick = { adding = true }) { Text("Aggiungi bevuta") }
                }
            }
            editing?.let { e ->
                EntryDialog(
                    initial = e, dayStart = startOfDay(d.time), onDismiss = { editing = null },
                    onSave = { ml, ts, k, name -> a.edit(e, ml, ts, k, name); editing = null },
                    onDelete = { a.remove(e); editing = null }
                )
            }
            if (adding) {
                EntryDialog(
                    initial = null, dayStart = startOfDay(d.time), onDismiss = { adding = false },
                    onSave = { ml, ts, k, name -> a.add(ml, ts, k, name); adding = false }
                )
            }
        }
        val goalDays = days.indices.count { i -> counted > 0 && startOfDay(days[i].time) >= first && vals[i] >= m.goalAt(days[i].time) }
        val effectiveMl = periodEntries.sumOf { it.eff }
        val totalMl = periodEntries.sumOf { it.ml }
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Media per obiettivo", if (counted == 0) "—" else "${effectiveMl / nDays} ml", Modifier.weight(1f))
            MetricTile("Obiettivi raggiunti", if (counted == 0) "—" else "$goalDays/$nDays", Modifier.weight(1f))
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Totale bevuto", "${litri(totalMl)} L", Modifier.weight(1f))
            MetricTile("Registrazioni", "${periodEntries.size}", Modifier.weight(1f))
        }
        Spacer(Modifier.height(16.dp))
        DrinkBreakdown(periodEntries, range)
    }, secondary = {
        SmartAnalytics(m, a, range)
        BadgesSection(m)
    })
}

@Composable
private fun DrinkBreakdown(entries: List<Entry>, range: Int) {
    val cs = MaterialTheme.colorScheme
    val groups = remember(entries) {
        entries.groupBy { it.kind }.entries
            .filter { it.value.sumOf { e -> e.ml } > 0 }
            .sortedWith(compareByDescending<Map.Entry<Int, List<Entry>>> { it.value.sumOf { e -> e.ml } }.thenBy { it.key })
    }
    val volumes = groups.map { it.value.sumOf { e -> e.ml } }
    val total = volumes.sum()
    val shares = AnalyticsRules.percentShares(volumes)
    val effective = entries.sumOf { it.eff }
    var expanded by rememberSaveable(range) { mutableStateOf<Int?>(null) }
    val palette = listOf(cs.primary, Color(0xFF66A889), Color(0xFFAA8767), Color(0xFFF2BE5E),
        Color(0xFFE39B60), Color(0xFFDA7586), Color(0xFF9B8ED6), Color(0xFF91B7C7),
        Color(0xFFE1D268), Color(0xFF64B8BE), Color(0xFFBD9B76), Color(0xFF9EAD69), cs.outline)
    Sect("Bevande nel periodo") {
        Text("Ultimi $range giorni", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        if (total <= 0) {
            Text("Nessuna bevanda registrata.", color = cs.onSurfaceVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(String.format(Locale.ITALY, "%.2f L", total / 1000.0),
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Liquidi complessivi", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
            Row(Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(8.dp))) {
                groups.forEachIndexed { index, group ->
                    Box(Modifier.weight(volumes[index].toFloat()).fillMaxHeight()
                        .background(palette.getOrElse(group.key) { cs.outline }))
                }
            }
            groups.forEachIndexed { index, group ->
                val label = when (group.key) {
                    4 -> "Bevande alcoliche"
                    else -> DRINKS.getOrNull(group.key)?.label ?: "Non classificata"
                }
                val named = group.value.any { !it.productName.isNullOrBlank() }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val rowModifier = if (named) Modifier.fillMaxWidth().clickable {
                        expanded = if (expanded == group.key) null else group.key
                    } else Modifier.fillMaxWidth()
                    Row(rowModifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(10.dp).background(palette.getOrElse(group.key) { cs.outline }, CircleShape))
                        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Column(horizontalAlignment = Alignment.End) {
                            Text("${volumes[index]} ml", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("${shares[index]}%", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                            if (group.key == DrinkCatalog.MILK) Text("${group.value.sumOf { it.eff }} ml per l’obiettivo", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                        if (named) Text(if (expanded == group.key) "▴" else "▾", color = cs.onSurfaceVariant)
                    }
                    if (named && expanded == group.key) {
                        group.value.groupBy { it.productName?.takeIf { name -> name.isNotBlank() } ?: "Senza nome prodotto" }
                            .entries.sortedByDescending { it.value.sumOf { e -> e.ml } }.forEach { product ->
                                Row(Modifier.fillMaxWidth().padding(start = 18.dp, top = 2.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(product.key, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text("${product.value.sumOf { it.ml }} ml", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                    }
                }
            }
            HorizontalDivider(color = cs.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Volume per l’obiettivo", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                Text(String.format(Locale.ITALY, "%.2f L", effective / 1000.0), fontWeight = FontWeight.Bold)
            }
            if (effective != total) {
                Text("Latte e bevande vegetali: 90% del volume. Alcol e bevande non classificate: 0%.",
                    style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RangeDialog(onDismiss: () -> Unit, onPick: (Long, Long) -> Unit) {
    val st = rememberDateRangePickerState()
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val s0 = st.selectedStartDateMillis
                val e0 = st.selectedEndDateMillis
                if (s0 != null) onPick(s0, e0 ?: s0)
            }) { Text("Conferma") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annulla") } }
    ) {
        DateRangePicker(state = st, modifier = Modifier.height(480.dp))
    }
}

@Composable
fun Sect(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(start = 2.dp)
        )
        FluidEngine.Panel(Modifier.fillMaxWidth(),radius=FluidDesign.card) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Composable
fun Step(label: String, value: String, minus: () -> Unit, plus: () -> Unit, enabled: Boolean = true) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = if (enabled) cs.onSurface else cs.onSurfaceVariant.copy(alpha = 0.5f))
        Surface(shape = RoundedCornerShape(50), color = cs.surfaceVariant.copy(alpha = if (enabled) 0.6f else 0.3f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = minus, enabled = enabled, modifier = Modifier.size(40.dp)) {
                    Text("−", style = MaterialTheme.typography.titleLarge)
                }
                Text(value, Modifier.width(60.dp), textAlign = TextAlign.Center)
                IconButton(onClick = plus, enabled = enabled, modifier = Modifier.size(40.dp)) {
                    Text("+", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun DrinkCategoryPicker(kind: Int, onSelect: (Int) -> Unit, firstIndex: Int = 0) {
    var open by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Categoria", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        Box(Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.small) {
                Text(DRINKS.getOrElse(kind) { DRINKS[DrinkCatalog.UNKNOWN] }.label, Modifier.weight(1f), textAlign = TextAlign.Start)
                Text("▾", style = MaterialTheme.typography.titleMedium)
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false },
                modifier = Modifier.widthIn(min = 220.dp, max = 320.dp).heightIn(max = 360.dp)) {
                DRINKS.forEachIndexed { i, drink ->
                    if (i >= firstIndex) DropdownMenuItem(
                        text = { Text(if (i == DrinkCatalog.MILK) "Latte · 90%" else drink.label, fontWeight = if (i == kind) FontWeight.Bold else FontWeight.Normal) },
                        onClick = { open = false; onSelect(i) })
                }
            }
        }
    }
}

private val settingsLabels = listOf("Profilo", "Promemoria", "Bevande", "Dati", "App", "Giornata")
private val settingsDescriptions = listOf("Obiettivo, aspetto e meteo", "Notifiche e ritmo delle bevute",
    "Preferiti e registrazioni rapide", "Sincronizzazione ed esportazioni", "Assistente AI e aggiornamenti",
    "Routine, attività e Health Connect")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Options(m: Model, a: MainActivity, aiRequest:Int=0, editProfile: () -> Unit) {
    val c = LocalContext.current
    val cs = MaterialTheme.colorScheme
    fun commit() { m.save(); Reminder.schedule(c) }
    val pager = rememberPagerState(pageCount = { settingsLabels.size })
    LaunchedEffect(aiRequest){if(aiRequest>0)pager.scrollToPage(4)}
    val scope = rememberCoroutineScope()
    val pageState = rememberSaveableStateHolder()
    BoxWithConstraints(Modifier.fillMaxSize()) {
    val wide = maxWidth >= 680.dp
    val tabs = rememberLazyListState()
    LaunchedEffect(pager.settledPage,wide) {
        if(!wide) {
            val visible=tabs.layoutInfo.visibleItemsInfo.firstOrNull { it.index==pager.settledPage }
            if(visible==null || visible.offset<tabs.layoutInfo.viewportStartOffset || visible.offset+visible.size>tabs.layoutInfo.viewportEndOffset) tabs.animateScrollToItem(pager.settledPage)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start=20.dp,end=20.dp,top=14.dp,bottom=12.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)) { AcquaSymbol("drop",cs.primary,Modifier.size(20.dp)); Text("Acqua",color=cs.onSurfaceVariant,style=MaterialTheme.typography.titleSmall) }
            Text("Impostazioni",style=MaterialTheme.typography.headlineMedium,fontWeight=FontWeight.Bold)
            Text("Gestisci l’app e la tua routine",style=MaterialTheme.typography.bodyMedium,color=cs.onSurfaceVariant)
        }
        if(!wide) {
            Surface(shape=RoundedCornerShape(23.dp),color=cs.surfaceContainer,border=BorderStroke(1.dp,cs.outlineVariant.copy(alpha=.55f)),
                modifier=Modifier.fillMaxWidth().padding(horizontal=16.dp)) {
                LazyRow(state=tabs,contentPadding=PaddingValues(5.dp),horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                    itemsIndexed(settingsLabels) { index,label ->
                        val active=pager.currentPage==index
                        val tint=if(active) cs.primary else cs.onSurfaceVariant
                        Column(Modifier.clip(RoundedCornerShape(17.dp)).background(if(active) cs.primaryContainer else Color.Transparent)
                            .clickable(role=Role.Tab) { scope.launch { pager.animateScrollToPage(index) } }.semantics { selected=active }
                            .widthIn(min=56.dp).heightIn(min=58.dp).padding(horizontal=9.dp,vertical=7.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(4.dp)) {
                            AcquaSymbol(settingsSymbols[index],tint,Modifier.size(21.dp))
                            Text(label,style=MaterialTheme.typography.labelSmall,color=tint,maxLines=1)
                        }
                    }
                }
            }
        }
        Row(Modifier.weight(1f).fillMaxWidth()) {
            if (wide) {
                Column(Modifier.width(224.dp).fillMaxHeight().verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    settingsLabels.forEachIndexed { index, label ->
                        val active = pager.currentPage == index
                        Surface(shape = MaterialTheme.shapes.medium,
                            color = if (active) cs.primaryContainer else cs.surfaceContainer,
                            contentColor = if (active) cs.onPrimaryContainer else cs.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium)
                                .clickable(role = Role.Tab) { scope.launch { pager.animateScrollToPage(index) } }
                                .semantics { selected = active }) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(settingsDescriptions[index], style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalAlignment = Alignment.Top, userScrollEnabled = true) { section ->
          pageState.SaveableStateProvider(section) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (section == 5) {
            ContextCard(m, System.currentTimeMillis(), compact = false)
            HealthConnectCard()
        }
        if (section == 0) {
            var goalDialog by rememberSaveable { mutableStateOf(false) }
            var manual by remember(m.goalMl) { mutableStateOf(m.goalMl.toString()) }
            SettingsRow("drop","Obiettivo giornaliero",String.format(Locale.ITALY,"%.2f L",m.goalMl/1000.0),onClick={ goalDialog=true })
            if(goalDialog) AlertDialog(onDismissRequest={goalDialog=false},title={Text("Obiettivo giornaliero")},
                text={ Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(manual,{manual=it.filter(Char::isDigit).take(4)},label={Text("Millilitri")},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
                    Text("Riferimento generale: 1.500–2.000 ml. Non è una prescrizione; segui eventuali indicazioni del medico.",style=MaterialTheme.typography.bodySmall)
                } },
                confirmButton={TextButton(enabled=manual.toIntOrNull()?.let { it in 1000..6000 }==true,onClick={m.goalMl=manual.toInt();commit();goalDialog=false}){Text("Salva")}},
                dismissButton={TextButton(onClick={goalDialog=false}){Text("Annulla")}})
            Surface(shape=MaterialTheme.shapes.large,color=cs.surfaceContainer,border=BorderStroke(1.dp,cs.outlineVariant.copy(alpha=.45f))) {
                Column(Modifier.fillMaxWidth().padding(horizontal=13.dp,vertical=9.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(cs.primaryContainer),contentAlignment=Alignment.Center) { AcquaSymbol("theme",cs.primary,Modifier.size(21.dp)) }
                        Text("Tema",style=MaterialTheme.typography.bodyLarge,fontWeight=FontWeight.Medium)
                    }
                    listOf("Sistema","Chiaro","Scuro").forEachIndexed { index,label ->
                        if(index>0) HorizontalDivider(color=cs.outlineVariant)
                        Row(Modifier.fillMaxWidth().heightIn(min=48.dp).clickable { m.theme=index;m.save() },verticalAlignment=Alignment.CenterVertically) {
                            Text(label,Modifier.weight(1f)); RadioButton(selected=m.theme==index,onClick=null)
                        }
                    }
                }
            }
            SettingsRow("sun","Meteo",trailing={Switch(checked=m.weatherOn,onCheckedChange={m.weatherOn=it;m.save();if(it)a.enableWeather()})})
            if(m.wxStatus.isNotEmpty()) Text(m.wxStatus,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
            SettingsRow("profile","Modifica profilo",onClick=editProfile)
            val sourceUri=androidx.compose.ui.platform.LocalUriHandler.current
            SettingsRow("info","Fonte EFSA",onClick={sourceUri.openUri("https://www.efsa.europa.eu/it/safe2eat/your-nutrition-needs")})
            SettingsRow("info","Fonte NHS",onClick={sourceUri.openUri("https://www.nhs.uk/live-well/eat-well/food-guidelines-and-food-labels/water-drinks-nutrition/")})
        }
        if (section == 1) Sect("Piano intelligente") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Suggerimenti adattivi", Modifier.weight(1f))
                Switch(checked = m.coachOn, onCheckedChange = { m.coachOn = it; commit() })
            }
            Text("Per adulti sani, senza limiti di liquidi prescritti. Non forza il recupero e non modifica il tuo obiettivo. Puoi disattivarlo in ogni momento.", color = cs.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Personalizzazione AI automatica", Modifier.weight(1f))
                Switch(checked = m.coachAiAuto, enabled = m.coachOn, onCheckedChange = { m.coachAiAuto = it; commit() })
            }
            Text("Con il tuo consenso, Gemini riceve al massimo una volta al giorno percentuali aggregate per fascia oraria, numero di giorni registrati e ritmo abituale. Non riceve nomi, singole bevute o posizione. Può consumare quota API.", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        if (section == 1) Sect("Promemoria") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Notifiche", Modifier.weight(1f))
                Switch(checked = m.notify, onCheckedChange = { m.notify = it; commit() })
            }
            Text("Orari standard. Per modalità lavoro e riposo usa Giornata.", color = cs.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Step("Dalle", "%02d:00".format(m.startH),
                { if (m.startH > 5) { m.startH--; commit() } },
                { if (m.startH < m.endH - 1) { m.startH++; commit() } }, enabled = m.notify)
            Step("Alle", "%02d:00".format(m.endH),
                { if (m.endH > m.startH + 1) { m.endH--; commit() } },
                { if (m.endH < 23) { m.endH++; commit() } }, enabled = m.notify)
            Step(if (m.coachOn) "Ritmo di base (coach adattivo)" else "Ritmo indicativo", fmtMin(m.everyMin),
                { if (m.everyMin > 30) { m.everyMin -= 30; commit() } },
                { if (m.everyMin < 360) { m.everyMin += 30; commit() } }, enabled = m.notify)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Pausa senza promemoria", Modifier.weight(1f))
                Switch(checked = m.quietOn, onCheckedChange = { m.quietOn = it; commit() }, enabled = m.notify)
            }
            if (m.quietOn) {
                Step("Pausa dalle", "%02d:00".format(m.quietFrom),
                    { if (m.quietFrom > 5) { m.quietFrom--; commit() } },
                    { if (m.quietFrom < 22) { m.quietFrom++; if (m.quietTo <= m.quietFrom) m.quietTo = m.quietFrom + 1; commit() } },
                    enabled = m.notify)
                Step("Pausa alle", "%02d:00".format(m.quietTo),
                    { if (m.quietTo > m.quietFrom + 1) { m.quietTo--; commit() } },
                    { if (m.quietTo < 23) { m.quietTo++; commit() } }, enabled = m.notify)
            }
            if (m.notify) {
                Text("Prossimo promemoria previsto: ${Reminder.nextTime(m)}", color = cs.onSurfaceVariant)
                if (m.snoozeUntil > System.currentTimeMillis()) TextButton(onClick = { Reminder.resume(c) }) { Text("Termina pausa temporanea") }
            }
        }
        if (section == 2) {
            var editingSip by rememberSaveable { mutableStateOf(false) }
            SettingsRow("drop", "Volume per sorso", "${m.sipMl} ml", onClick = { editingSip = true })
            if (editingSip) {
                var draft by rememberSaveable { mutableStateOf(m.sipMl.toString()) }
                val amount = draft.toIntOrNull()?.takeIf { it in AssistantPolicy.SIP_RANGE }
                AlertDialog(
                    onDismissRequest = { editingSip = false },
                    title = { Text("Volume per sorso") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(draft, { if (it.length <= 3 && it.all(Char::isDigit)) draft = it },
                                label = { Text("Millilitri per sorso") }, singleLine = true,
                                isError = amount == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                            Text(if (amount == null) "Inserisci un valore da 1 a 999 ml."
                                else "Con questo valore l’assistente stima ${amount * 10} ml per 10 sorsi.",
                                style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    confirmButton = { TextButton(enabled = amount != null, onClick = {
                        if (amount != null) { m.sipMl = amount; m.save(); editingSip = false }
                    }) { Text("Salva") } },
                    dismissButton = { TextButton(onClick = { editingSip = false }) { Text("Annulla") } }
                )
            }
        }
        if (section == 2) Sect("Bevande preferite") {
            if (m.favs.isEmpty()) {
                Text("Nessuna. Aggiungila qui o chiedilo all'assistente, per esempio: la mia borraccia è da 750 ml.", color = cs.onSurfaceVariant)
            }
            m.favs.forEachIndexed { i, fv ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fv.first + " · " + fv.second + " ml · " + DRINKS[fv.kind].label, Modifier.weight(1f))
                    IconButton(onClick = { m.favs = m.favs.filterIndexed { j, _ -> j != i }; m.save() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Elimina")
                    }
                }
            }
            if (m.favs.size < 6) {
                var fname by remember { mutableStateOf("") }
                var fml by remember { mutableStateOf("") }
                var fkind by remember { mutableStateOf(0) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = fname, onValueChange = { fname = it.take(16) }, label = { Text("Nome") },
                        singleLine = true, modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = fml, onValueChange = { fml = it.filter(Char::isDigit).take(4) }, label = { Text("ml") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                DrinkCategoryPicker(fkind, onSelect = { fkind = it })
                Button(onClick = {
                    val v = fml.toIntOrNull()
                    if (fname.isNotBlank() && v != null && v in 20..5000) {
                        m.favs = m.favs + Favorite(fname.trim(), v, fkind)
                        m.save()
                        fname = ""
                        fml = ""
                    }
                }) { Text("Aggiungi") }
            }
        }
        if (section == 2) Sect("Bevande nelle notifiche") {
            Text("Compaiono col tasto Altro nella notifica (massimo 4). Le quantità sono sempre quelle della notifica.", color = cs.onSurfaceVariant)
            m.liquids.forEachIndexed { i, lq ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(lq.name + " · " + DRINKS.getOrElse(lq.kind) { DRINKS[0] }.label.lowercase(), Modifier.weight(1f))
                    IconButton(onClick = { m.liquids = m.liquids.filterIndexed { j, _ -> j != i }; m.save() }) {
                        Icon(Icons.Default.Delete, contentDescription = "Elimina")
                    }
                }
            }
            if (m.liquids.size < 4) {
                var lname by remember { mutableStateOf("") }
                var lkind by remember { mutableStateOf(1) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = lname, onValueChange = { lname = it.take(16) }, label = { Text("Nome") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                DrinkCategoryPicker(lkind, onSelect = { lkind = it }, firstIndex = 1)
                Button(onClick = {
                    // Senza nome usa l'etichetta del tipo scelto
                    val name = lname.trim().ifBlank { DRINKS.getOrElse(lkind) { DRINKS[0] }.label.substringBefore(" ") }
                    if (m.liquids.size < 4 && name.isNotBlank()) {
                        m.liquids = m.liquids + Liquid(name, 0, lkind)
                        m.save()
                        lname = ""
                    }
                }) { Text("Aggiungi") }
            }
        }
        if (section == 3) Sect("Report") {
            var preset by remember { mutableStateOf(1) }
            var custom by remember { mutableStateOf<Period?>(null) }
            var picker by remember { mutableStateOf(false) }
            val names = listOf("7 giorni", "30 giorni", "Questo mese", "Mese scorso", custom?.label ?: "Personalizzato")
            fun current(): Period = when (preset) {
                0 -> Periods.lastDays(7)
                1 -> Periods.lastDays(30)
                2 -> Periods.thisMonth()
                3 -> Periods.lastMonth()
                else -> custom ?: Periods.lastDays(30)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0..2).forEach { i -> FilterChip(selected = preset == i, onClick = { preset = i }, label = { Text(names[i]) }) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = preset == 3, onClick = { preset = 3 }, label = { Text(names[3]) })
                FilterChip(selected = preset == 4, onClick = { picker = true }, label = { Text(names[4], maxLines = 1, overflow = TextOverflow.Ellipsis) })
            }
            Text("PDF con grafico e dettaglio giorno per giorno, oppure CSV per Excel", color = cs.onSurfaceVariant)
            if (m.reportStatus.isNotEmpty()) Text(m.reportStatus, color = cs.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { a.exportPdf(current()) }) { Text("Esporta PDF") }
                OutlinedButton(onClick = { a.exportCsv(current()) }) { Text("Esporta CSV") }
            }
            OutlinedButton(onClick = { a.exportCsv(current(), detail = true) }) { Text("CSV singole bevute") }
            if (picker) {
                RangeDialog(
                    onDismiss = { picker = false },
                    onPick = { s0, e0 -> custom = Periods.custom(s0, e0); preset = 4; picker = false }
                )
            }
        }
        if (section == 4) Sect("AI locale e Vision") { AcquaLocalAiSettings() }
        if (section == 4) Sect("Assistente AI (Gemini · alternativa cloud)") {
            OutlinedTextField(
                value = m.aiKey, onValueChange = { m.aiKey = it.trim(); m.saveAiSettings() },
                label = { Text("Chiave API") }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = m.aiModel, onValueChange = { m.aiModel = it.trim(); m.saveAiSettings() },
                label = { Text("Modello") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Text("Incolla la chiave API di Google AI Studio. Se il modello non è più disponibile, cambia il nome qui.", color = cs.onSurfaceVariant)
        }
        if (section == 3) Sect("Sincronizzazione Google Drive") {
            if (m.syncStatus.isNotEmpty()) Text(m.syncStatus, color = cs.onSurfaceVariant)
            Button(onClick = { a.startSync() }) { Text(if (m.linked) "Sincronizza ora" else "Accedi e sincronizza") }
        }
        if (section == 4) Sect("App") {
            val p = m.updProgress
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Versione ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyLarge)
                if (p == null && m.updStatus.isNotEmpty()) {
                    Text(m.updStatus, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
            }
            if (p != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (p < 0) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth())
                    }
                    Text(
                        if (p < 0) "Preparazione del download…" else "Download in corso: $p%",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                    )
                }
            }
            OutlinedButton(onClick = { a.checkUpdate() }, enabled = p == null,
                modifier = Modifier.fillMaxWidth()) { Text("Controlla aggiornamenti") }
            if (m.updateUrl != null) Button(onClick = { a.installUpdate() }, enabled = p == null,
                modifier = Modifier.fillMaxWidth()) { Text("Installa aggiornamento") }
        }
        Spacer(Modifier.height(8.dp))
            }
          }
        }
        }
    }
    }
}

@Composable
fun Assistant(m: Model, a: MainActivity,onExit:()->Unit,onConfigure:()->Unit) {
    val cs = MaterialTheme.colorScheme
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        if(drawerOpen)Dialog(onDismissRequest={drawerOpen=false},properties=DialogProperties(usePlatformDefaultWidth=false)){
            BoxWithConstraints(Modifier.fillMaxWidth().padding(20.dp),contentAlignment=Alignment.Center){
            FluidEngine.Panel(Modifier.widthIn(max=480.dp).fillMaxWidth().heightIn(max=maxHeight),radius=26.dp) {
                Column(
                    Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment=Alignment.CenterVertically){Text("Conversazioni",style=MaterialTheme.typography.titleLarge,modifier=Modifier.weight(1f));IconButton(onClick={drawerOpen=false}){Icon(Icons.Default.Close,"Chiudi")}}
                    Button(
                        onClick = { m.newChat(); drawerOpen=false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Nuova chat")
                    }
                    if (m.convs.isEmpty()) Text("Nessuna chat salvata", color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                    m.convs.forEach { cv ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (cv.id == m.curId) cs.primaryContainer else cs.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { m.openChat(cv.id); drawerOpen=false },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(cv.title + (if (m.chatState(cv.id).busy) " · in corso" else if (m.chatState(cv.id).error != null) " · da riprovare" else ""), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            SimpleDateFormat("d MMM HH:mm", Locale.ITALY).format(Date(cv.ts)),
                                            style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                IconButton(onClick = { m.deleteChat(cv.id); if (m.linked) a.startSync() }, enabled = !m.chatState(cv.id).busy) {
                                    Icon(Icons.Default.Delete, contentDescription = "Elimina chat")
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        var text by rememberSaveable(m.curId) { mutableStateOf("") }
        var editIndex by remember(m.curId) { mutableStateOf<Int?>(null) }
        var editText by remember(m.curId) { mutableStateOf("") }
        var zoomPhoto by remember(m.curId) { mutableStateOf<String?>(null) }
        var menu by remember { mutableStateOf(false) }
        val list = rememberLazyListState()
        val messages = m.chat.mapIndexedNotNull { index, (user, raw) ->
            if (!user && AssistantPolicy.isLegacyStatus(raw)) null
            else Triple(index, user, if (user) raw else AssistantPolicy.cleanLegacy(raw)).takeIf { it.third.isNotBlank() }
        }
        val context = LocalContext.current
        fun copyMessage(value: String) {
            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Messaggio", value))
            if (android.os.Build.VERSION.SDK_INT < 33) {
                android.widget.Toast.makeText(context, "Messaggio copiato", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        editIndex?.let { idx ->
            AlertDialog(onDismissRequest = { editIndex = null }, title = { Text("Modifica messaggio") },
                text = { Column {
                    OutlinedTextField(editText, { editText = it }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Text("Se esiste già una risposta, viene creata una nuova conversazione. Le registrazioni già confermate non cambiano.",
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                } },
                confirmButton = { TextButton(onClick = { editIndex = null; a.editChatMessage(idx, editText) },
                    enabled = editText.isNotBlank() || m.chat.getOrNull(idx)?.second?.let(ChatPhotos::id) != null) { Text("Salva e reinvia") } },
                dismissButton = { TextButton(onClick = { editIndex = null }) { Text("Annulla") } })
        }
        zoomPhoto?.let { id ->
            AlertDialog(onDismissRequest = { zoomPhoto = null }, title = { Text("Foto allegata") },
                text = { ChatPhotoView(id, Modifier.fillMaxWidth().heightIn(max = 480.dp), true) },
                confirmButton = { TextButton(onClick = { zoomPhoto = null }) { Text("Chiudi") } })
        }
        val pending = m.proposal != null || m.pendingActions.isNotEmpty() || m.confirmClear
        val hasFeedback = m.chatError != null || pending
        val ready = !m.aiBusy && !pending && (text.isNotBlank() || m.pendingPhotoId != null)
        fun send() { if (ready) { val msg = text.trim(); text = ""; a.askAi(msg) } }
        LaunchedEffect(m.chat.size, m.aiBusy, pending, m.curId, m.chatError) {
            val count = messages.size + (if (m.aiBusy) 1 else 0) + (if (hasFeedback) 1 else 0)
            if (count > 0) list.animateScrollToItem(count - 1)
        }
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick=onExit){Icon(Icons.Default.ArrowBack,"Torna a Oggi")}
                IconButton(onClick = { drawerOpen=true }) { Icon(Icons.Default.Menu, "Conversazioni") }
                AssistantMark()
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text("Assistente", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(if (m.aiBusy) "Elaborazione in corso" else if (AcquaLocalAi.active(a)) "Acqua AI · Gemma locale" else if (AcquaLocalAi.preferred(a)||m.aiKey.isBlank()) "Offline · AI da configurare" else "Acqua AI · Gemini",
                        color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                IconButton(onClick = { m.newChat(); text = "" }) { Icon(Icons.Default.Add, "Nuova chat") }
            }
            HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))
            if (messages.isEmpty() && !m.aiBusy && !hasFeedback) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(24.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    AssistantMark()
                    Text("Come posso aiutarti?", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 12.dp))
                    Text("Registra una bevuta o chiedi informazioni sulla tua giornata.", color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 16.dp))
                    listOf("Quanto dovrei bere?", "Come sto andando oggi?", "Registra una bevuta").forEachIndexed { index, label ->
                        FluidEngine.Panel(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button) { if(index == 2) text = "Ho bevuto " else a.askAi(label) }, radius = 18.dp) {
                            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AcquaSymbol(if(index == 2) navSymbols[0] else navSymbols[2], cs.primary, Modifier.size(24.dp))
                                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                Text("›", color = cs.primary, style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(state = list, modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                     verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(messages) { (index, user, t) ->
                        if (user) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                Column(horizontalAlignment = Alignment.End, modifier = Modifier.widthIn(max = 560.dp)) {
                                    Surface(shape = RoundedCornerShape(topStart=22.dp, topEnd=22.dp, bottomStart=22.dp, bottomEnd=6.dp),
                                        color = cs.primaryContainer, contentColor = cs.onPrimaryContainer) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            ChatPhotos.id(t)?.let { id ->
                                                ChatPhotoView(id, Modifier.fillMaxWidth().heightIn(min = 90.dp, max = 220.dp).clickable { zoomPhoto = id })
                                            }
                                            if (ChatPhotos.caption(t).isNotBlank() || ChatPhotos.id(t) == null)
                                                SelectionContainer { Text(ChatPhotos.shown(t), style = MaterialTheme.typography.bodyLarge) }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.End) {
                                        TextButton(onClick = { copyMessage(ChatPhotos.shown(t)) }) { Text("Copia") }
                                        TextButton(onClick = { editIndex = index; editText = ChatPhotos.caption(t) }, enabled = !m.aiBusy) { Text("Modifica") }
                                    }
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                AssistantMark()
                                FluidEngine.Panel(Modifier.weight(1f), radius = 20.dp) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Acqua", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = cs.primary)
                                    SelectionContainer { Text(t, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface) }
                                    TextButton(onClick = { copyMessage(t) }) { Text("Copia") }
                                }
                                }
                            }
                        }
                    }
                    if (m.aiBusy) item { AssistantTyping() }
                    if (hasFeedback) item(key = "chat-feedback") {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            m.chatError?.let { error ->
                                FluidEngine.Panel(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=4.dp),radius=18.dp){
                                    Column(Modifier.padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                                        Text(if(error.contains("Configura MDO AI")||error.contains("modello leggero"))"Configura assistente" else "Messaggio non completato",fontWeight=FontWeight.SemiBold,color=cs.primary)
                                        Text(error,style=MaterialTheme.typography.bodySmall,color=cs.onSurfaceVariant)
                                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                            Button(onClick=onConfigure){Text("Impostazioni AI")}
                                            TextButton(onClick={a.retryChat()},enabled=!m.aiBusy){Text("Riprova")}
                                        }
                                    }
                                }
                            }
                            m.proposal?.let { pml ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp), color = cs.primaryContainer,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("${pml.ml} ml · ${pml.productName ?: DRINKS[pml.kind].label}", Modifier.weight(1f))
                                        Button(
                                            onClick = { a.add(pml.ml, kind = pml.kind, productName = pml.productName); m.proposal = null; m.addMsg(false, "Registrati ${pml.ml} ml di ${pml.productName ?: DRINKS[pml.kind].label}.") },
                                            contentPadding = PaddingValues(horizontal = 14.dp)
                                        ) { Text("Registra") }
                                        TextButton(onClick = { m.proposal = null }) { Text("Ignora") }
                                    }
                                }
                            }
                            if (m.pendingActions.isNotEmpty()) {
                                Surface(shape = RoundedCornerShape(14.dp), color = cs.primaryContainer, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text("Verifica prima di eseguire", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        m.pendingActions.forEach { action -> Text(actionSummary(action), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 3.dp)) }
                                        Row {
                                            Button(onClick = { a.confirmAiActions() }) { Text("Conferma") }
                                            TextButton(onClick = { m.pendingActions = emptyList() }) { Text("Annulla") }
                                        }
                                    }
                                }
                            }
                            if (m.confirmClear) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp), color = cs.errorContainer,
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                ) {
                                    Row(Modifier.padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Cancellare tutte le bevute di oggi?", Modifier.weight(1f), color = cs.onErrorContainer)
                                        Button(
                                            onClick = { a.clearToday() },
                                            contentPadding = PaddingValues(horizontal = 14.dp)
                                        ) { Text("Cancella") }
                                        TextButton(onClick = { m.confirmClear = false }) { Text("Annulla") }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            m.pendingPhotoId?.let { id ->
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ChatPhotoView(id, Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).clickable { zoomPhoto = id })
                    Text("Foto allegata", Modifier.weight(1f).padding(start = 12.dp), color = cs.onSurfaceVariant)
                    IconButton(onClick = { m.pendingPhotoId = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Rimuovi foto")
                    }
                }
            }
            Surface(color = cs.surface, tonalElevation = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal=12.dp, vertical=8.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                    FluidEngine.Panel(Modifier.fillMaxWidth(), radius = 26.dp) {
                        Column(Modifier.padding(horizontal=10.dp, vertical=5.dp)) {
                            BasicTextField(value=text, onValueChange={text=it}, enabled=!m.aiBusy&&!pending,
                                textStyle=MaterialTheme.typography.bodyLarge.copy(color=cs.onSurface),
                                cursorBrush=SolidColor(cs.primary), maxLines=5,
                                keyboardOptions=KeyboardOptions(imeAction=ImeAction.Send),
                                keyboardActions=KeyboardActions(onSend={send()}),
                                modifier=Modifier.fillMaxWidth().heightIn(min=38.dp,max=130.dp).padding(horizontal=9.dp,vertical=8.dp),
                                decorationBox={inner -> Box {
                                    if(text.isEmpty()) Text(if(pending) "Conferma o annulla l’azione" else if(m.aiBusy) "Attendi la risposta…" else "Scrivi un messaggio",
                                        style=MaterialTheme.typography.bodyLarge,color=cs.onSurfaceVariant)
                                    inner()
                                }})
                            Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                                Box {
                                    IconButton(onClick={menu=true},enabled=!m.aiBusy&&!pending) { Icon(Icons.Default.Add,"Allega foto") }
                                    DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
                                        DropdownMenuItem(text={Text("Scatta una foto")},onClick={menu=false;a.takePhoto()})
                                        DropdownMenuItem(text={Text("Scegli dalla galleria")},onClick={menu=false;a.pickPhoto()})
                                    }
                                }
                                IconButton(onClick={a.listen()},enabled=!m.aiBusy&&!pending) { AssistantMic() }
                                Spacer(Modifier.weight(1f))
                                FilledIconButton(onClick={send()},enabled=ready,modifier=Modifier.size(44.dp)) {
                                    Icon(Icons.Default.Send,"Invia messaggio",modifier=Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                    Text("Consigli orientativi, non prescrizioni mediche.",Modifier.align(Alignment.CenterHorizontally),
                        style=MaterialTheme.typography.labelSmall,color=cs.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ChatPhotoView(id: String, modifier: Modifier, large: Boolean = false) {
    val c = LocalContext.current.applicationContext
    val loaded by produceState<Pair<Boolean, android.graphics.Bitmap?>>(false to null, id, large) {
        value = false to null
        value = true to withContext(Dispatchers.IO) { runCatching { ChatPhotos.read(c, id, if (large) 1600 else 480) }.getOrNull() }
    }
    val b = loaded.second
    if (b != null) Image(b.asImageBitmap(), "Foto allegata", modifier = modifier, contentScale = ContentScale.Fit)
    else Box(modifier, contentAlignment = Alignment.Center) {
        if (loaded.first) Text("Foto non disponibile su questo dispositivo", style = MaterialTheme.typography.labelSmall)
        else CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun AssistantMark() {
    val cs=MaterialTheme.colorScheme
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(cs.primaryContainer),contentAlignment=Alignment.Center) {
        AcquaSymbol("assistant",cs.primary,Modifier.size(23.dp))
    }
}
@Composable
private fun AssistantMic() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(22.dp).semantics { contentDescription="Microfono" }) {
        val w=size.width; val h=size.height; val stroke=1.8.dp.toPx()
        drawRoundRect(color,Offset(w*.34f,h*.08f),Size(w*.32f,h*.55f),CornerRadius(w*.16f),style=Stroke(stroke))
        drawArc(color,0f,180f,false,Offset(w*.17f,h*.33f),Size(w*.66f,h*.47f),style=Stroke(stroke,cap=StrokeCap.Round))
        drawLine(color,Offset(w*.5f,h*.80f),Offset(w*.5f,h*.94f),stroke,StrokeCap.Round)
        drawLine(color,Offset(w*.32f,h*.94f),Offset(w*.68f,h*.94f),stroke,StrokeCap.Round)
    }
}
@Composable
private fun AssistantTyping() {
    val cs=MaterialTheme.colorScheme
    val pulse=rememberInfiniteTransition(label="assistant thinking")
    val phase by pulse.animateFloat(0f,1f,infiniteRepeatable(tween(1100,easing=LinearEasing)),label="dots")
    Row(Modifier.fillMaxWidth().semantics { contentDescription="L'assistente sta elaborando la risposta" },
        verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)) {
        AssistantMark()
        Surface(shape=RoundedCornerShape(18.dp),color=cs.surfaceContainer) {
            Row(Modifier.padding(horizontal=14.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                repeat(3) { index ->
                    val alpha=(0.30+0.70*(sin(phase*2*PI-index*1.1)+1)/2).toFloat()
                    Box(Modifier.size(7.dp).clip(CircleShape).background(cs.primary.copy(alpha=alpha)))
                }
                Spacer(Modifier.width(5.dp))
                Text("Sto elaborando…",color=cs.onSurfaceVariant,style=MaterialTheme.typography.labelMedium)
            }
        }
    }
}
