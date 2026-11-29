package com.fitme.app

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

// ---------- Datos ----------

data class WeightE(val date: String, val kg: Float)
data class Meal(val date: String, val name: String, val kcal: Int)
data class Routine(val name: String, val info: String)

val routines = listOf(
    Routine("Caminata rápida · 30 min", "Ritmo en el que puedas hablar pero no cantar."),
    Routine("HIIT · 15 min", "40 s de esfuerzo y 20 s de descanso: sentadillas, burpees, rodillas al pecho, planchas."),
    Routine("Fuerza cuerpo completo · 30 min", "3 vueltas de 12 repeticiones: sentadillas, flexiones, zancadas, remo con mochila."),
    Routine("Abdomen · 10 min", "Plancha 30 s, bicicleta en el aire 20 rep, elevación de piernas 15 rep. Repite 3 veces."),
    Routine("Bicicleta o trote suave · 30 min", "Mantén un ritmo constante y cómodo."),
    Routine("Estiramientos y yoga · 20 min", "Movilidad de cadera, espalda y piernas. Ideal en días de descanso.")
)

fun today(): String = LocalDate.now().toString()

fun String.num(): Float? = replace(',', '.').toFloatOrNull()

class Store(ctx: Context) {
    private val sp = ctx.getSharedPreferences("fitme", Context.MODE_PRIVATE)

    var name by mutableStateOf(sp.getString("name", "") ?: "")
    var heightCm by mutableStateOf(sp.getFloat("h", 170f))
    var startKg by mutableStateOf(sp.getFloat("s", 0f))
    var goalKg by mutableStateOf(sp.getFloat("g", 0f))
    var kcalGoal by mutableStateOf(sp.getInt("kc", 1800))
    var waterGoal by mutableStateOf(sp.getInt("wg", 2000))
    var fastStart by mutableStateOf(sp.getLong("fs", 0L))
    var fastHours by mutableStateOf(sp.getInt("fh", 16))

    val weights = mutableStateListOf<WeightE>()
    val meals = mutableStateListOf<Meal>()
    val water = mutableStateMapOf<String, Int>()
    val workouts = mutableStateListOf<String>()

    init {
        runCatching {
            val a = JSONArray(sp.getString("w", "[]") ?: "[]")
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                weights.add(WeightE(o.getString("d"), o.getDouble("k").toFloat()))
            }
        }
        runCatching {
            val a = JSONArray(sp.getString("m", "[]") ?: "[]")
            for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                meals.add(Meal(o.getString("d"), o.getString("n"), o.getInt("c")))
            }
        }
        runCatching {
            val o = JSONObject(sp.getString("wa", "{}") ?: "{}")
            o.keys().forEach { water[it] = o.getInt(it) }
        }
        runCatching {
            val a = JSONArray(sp.getString("wo", "[]") ?: "[]")
            for (i in 0 until a.length()) workouts.add(a.getString(i))
        }
    }

    fun save() {
        val w = JSONArray()
        weights.forEach { w.put(JSONObject().put("d", it.date).put("k", it.kg.toDouble())) }
        val m = JSONArray()
        meals.forEach { m.put(JSONObject().put("d", it.date).put("n", it.name).put("c", it.kcal)) }
        val wa = JSONObject()
        water.forEach { (k, v) -> wa.put(k, v) }
        val wo = JSONArray()
        workouts.forEach { wo.put(it) }
        sp.edit()
            .putString("name", name)
            .putFloat("h", heightCm)
            .putFloat("s", startKg)
            .putFloat("g", goalKg)
            .putInt("kc", kcalGoal)
            .putInt("wg", waterGoal)
            .putLong("fs", fastStart)
            .putInt("fh", fastHours)
            .putString("w", w.toString())
            .putString("m", m.toString())
            .putString("wa", wa.toString())
            .putString("wo", wo.toString())
            .apply()
    }
}

fun currentKg(s: Store): Float = s.weights.maxByOrNull { it.date }?.kg ?: s.startKg

// ---------- Actividad ----------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = Store(applicationContext)
        setContent { AppTheme { App(store) } }
    }
}

// ---------- Tema y piezas reutilizables ----------

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Color(0xFF4ADE80),
            onPrimary = Color.Black,
            secondary = Color(0xFFFBBF24),
            background = Color(0xFF0B0F0E),
            onBackground = Color.White,
            surface = Color(0xFF151B19),
            onSurface = Color.White,
            surfaceVariant = Color(0xFF1F2825),
            onSurfaceVariant = Color.White
        ),
        content = content
    )
}

@Composable
fun Page(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content
    )
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun Title(t: String) {
    Text(t, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
}

@Composable
fun Field(
    label: String,
    value: String,
    keyboard: KeyboardType = KeyboardType.Decimal,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun LineChart(values: List<Float>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val mn = values.min()
        val mx = values.max()
        val range = if (mx - mn < 0.1f) 1f else mx - mn
        val stepX = size.width / (values.size - 1)
        val pts = values.mapIndexed { i, v ->
            Offset(i * stepX, size.height - ((v - mn) / range) * size.height)
        }
        val path = Path()
        path.moveTo(pts[0].x, pts[0].y)
        pts.drop(1).forEach { path.lineTo(it.x, it.y) }
        drawPath(path, color, style = Stroke(width = 6f))
        pts.forEach { drawCircle(color, 8f, it) }
    }
}

// ---------- App con barra inferior ----------

@Composable
fun App(s: Store) {
    var tab by remember { mutableIntStateOf(0) }
    var showProfile by remember { mutableStateOf(s.startKg == 0f) }
    val tabs = listOf(
        "Inicio" to "🏠",
        "Peso" to "⚖️",
        "Comidas" to "🍽️",
        "Ayuno" to "⏱️",
        "Ejercicio" to "💪"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Text(t.second) },
                        label = { Text(t.first, fontSize = 10.sp) }
                    )
                }
            }
        }
    ) { pad ->
        Box(modifier = Modifier.padding(pad).fillMaxSize()) {
            when (tab) {
                0 -> Home(s) { showProfile = true }
                1 -> WeightTab(s)
                2 -> MealsTab(s)
                3 -> FastTab(s)
                else -> WorkoutTab(s)
            }
        }
    }

    if (showProfile) ProfileDialog(s) { showProfile = false }
}

// ---------- Inicio ----------

@Composable
fun Home(s: Store, onProfile: () -> Unit) {
    val cur = currentKg(s)
    val span = s.startKg - s.goalKg
    val prog = if (span > 0f) ((s.startKg - cur) / span).coerceIn(0f, 1f) else 0f
    val h = s.heightCm / 100f
    val bmi = if (h > 0f && cur > 0f) cur / (h * h) else 0f
    val eaten = s.meals.filter { it.date == today() }.sumOf { it.kcal }
    val kProg = if (s.kcalGoal > 0) (eaten.toFloat() / s.kcalGoal).coerceIn(0f, 1f) else 0f
    val ml = s.water[today()] ?: 0
    val wProg = if (s.waterGoal > 0) (ml.toFloat() / s.waterGoal).coerceIn(0f, 1f) else 0f
    val doneToday = s.workouts.count { it.startsWith(today()) }

    Page {
        Text(
            if (s.name.isBlank()) "Hola 👋" else "Hola, ${s.name} 👋",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )

        Panel {
            Text("Tu progreso")
            Text(
                "%.1f kg".format(cur),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text("Inicio %.1f kg · Meta %.1f kg".format(s.startKg, s.goalKg))
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { prog }, modifier = Modifier.fillMaxWidth().height(8.dp))
            Spacer(Modifier.height(4.dp))
            Text("${(prog * 100).toInt()}% de tu meta")
            if (bmi > 0f) Text("IMC: %.1f".format(bmi))
        }

        Panel {
            Text("Calorías de hoy")
            Text("$eaten / ${s.kcalGoal} kcal", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { kProg },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = MaterialTheme.colorScheme.secondary
            )
        }

        Panel {
            Text("Agua de hoy 💧")
            Text("$ml / ${s.waterGoal} ml", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { wProg }, modifier = Modifier.fillMaxWidth().height(8.dp))
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { s.water[today()] = ml + 250; s.save() },
                    modifier = Modifier.weight(1f)
                ) { Text("+250") }
                Button(
                    onClick = { s.water[today()] = ml + 500; s.save() },
                    modifier = Modifier.weight(1f)
                ) { Text("+500") }
                OutlinedButton(
                    onClick = { s.water[today()] = 0; s.save() },
                    modifier = Modifier.weight(1f)
                ) { Text("Borrar") }
            }
        }

        Panel {
            Text("Ejercicios completados hoy: $doneToday", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(onClick = onProfile, modifier = Modifier.fillMaxWidth()) {
            Text("Editar perfil y metas")
        }
    }
}

// ---------- Peso ----------

@Composable
fun WeightTab(s: Store) {
    var txt by remember { mutableStateOf("") }
    val sorted = s.weights.sortedBy { it.date }

    Page {
        Title("Registro de peso")

        Panel {
            Field("Peso de hoy (kg)", txt) { txt = it }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val v = txt.num()
                if (v != null && v > 20f && v < 400f) {
                    s.weights.removeAll { it.date == today() }
                    s.weights.add(WeightE(today(), v))
                    s.save()
                    txt = ""
                }
            }) { Text("Guardar") }
        }

        if (sorted.size >= 2) {
            Panel {
                Text("Tendencia")
                LineChart(
                    sorted.map { it.kg },
                    Modifier.fillMaxWidth().height(160.dp).padding(12.dp)
                )
            }
        }

        Panel {
            Text("Historial", fontWeight = FontWeight.Bold)
            sorted.reversed().forEach { e ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${e.date}  —  ${e.kg} kg", modifier = Modifier.weight(1f))
                    TextButton(onClick = { s.weights.remove(e); s.save() }) { Text("Borrar") }
                }
            }
        }
    }
}

// ---------- Comidas ----------

@Composable
fun MealsTab(s: Store) {
    var name by remember { mutableStateOf("") }
    var kc by remember { mutableStateOf("") }
    val todayMeals = s.meals.filter { it.date == today() }
    val total = todayMeals.sumOf { it.kcal }
    val left = s.kcalGoal - total

    Page {
        Title("Comidas de hoy")

        Panel {
            Text("$total / ${s.kcalGoal} kcal", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(if (left >= 0) "Te quedan $left kcal" else "Te pasaste por ${-left} kcal")
        }

        Panel {
            Field("Comida", name, KeyboardType.Text) { name = it }
            Spacer(Modifier.height(8.dp))
            Field("Calorías", kc, KeyboardType.Number) { kc = it }
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val c = kc.toIntOrNull()
                if (name.isNotBlank() && c != null && c > 0) {
                    s.meals.add(Meal(today(), name.trim(), c))
                    s.save()
                    name = ""
                    kc = ""
                }
            }) { Text("Agregar") }
        }

        Panel {
            Text("Registro", fontWeight = FontWeight.Bold)
            todayMeals.forEach { m ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${m.name} · ${m.kcal} kcal", modifier = Modifier.weight(1f))
                    TextButton(onClick = { s.meals.remove(m); s.save() }) { Text("Borrar") }
                }
            }
        }
    }
}

// ---------- Ayuno ----------

fun fmt(ms: Long): String {
    val t = ms / 1000
    return "%02d:%02d:%02d".format(t / 3600, (t % 3600) / 60, t % 60)
}

@Composable
fun FastTab(s: Store) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }

    val running = s.fastStart > 0L
    val goalMs = s.fastHours * 3600000L
    val elapsed = if (running) now - s.fastStart else 0L
    val p = if (running) (elapsed.toFloat() / goalMs).coerceIn(0f, 1f) else 0f

    Page {
        Title("Ayuno intermitente")

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(12, 14, 16, 18, 20).forEach { h ->
                val sel = s.fastHours == h
                Button(
                    onClick = { s.fastHours = h; s.save() },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(0.dp),
                    colors = if (sel) ButtonDefaults.buttonColors()
                    else ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = Color.White
                    )
                ) { Text("${h}h") }
            }
        }

        Panel {
            Text(
                fmt(elapsed),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = { p }, modifier = Modifier.fillMaxWidth().height(8.dp))
            Spacer(Modifier.height(8.dp))
            Text(
                if (!running) "Sin ayuno activo"
                else if (elapsed >= goalMs) "¡Meta cumplida! 🎉"
                else "Faltan ${fmt(goalMs - elapsed)}"
            )
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                s.fastStart = if (running) 0L else System.currentTimeMillis()
                s.save()
            }) { Text(if (running) "Terminar ayuno" else "Iniciar ayuno") }
        }
    }
}

// ---------- Ejercicio ----------

@Composable
fun WorkoutTab(s: Store) {
    Page {
        Title("Ejercicio")
        Text("Marca lo que completes hoy")
        routines.forEach { r ->
            val key = today() + "|" + r.name
            val done = s.workouts.contains(key)
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = done,
                        onCheckedChange = { c ->
                            if (c) s.workouts.add(key) else s.workouts.remove(key)
                            s.save()
                        }
                    )
                    Column {
                        Text(r.name, fontWeight = FontWeight.Bold)
                        Text(r.info, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// ---------- Perfil ----------

@Composable
fun ProfileDialog(s: Store, onClose: () -> Unit) {
    fun f(x: Float) = if (x == 0f) "" else x.toString()

    var n by remember { mutableStateOf(s.name) }
    var h by remember { mutableStateOf(f(s.heightCm)) }
    var sw by remember { mutableStateOf(f(s.startKg)) }
    var gw by remember { mutableStateOf(f(s.goalKg)) }
    var kc by remember { mutableStateOf(s.kcalGoal.toString()) }
    var wg by remember { mutableStateOf(s.waterGoal.toString()) }

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("Tu perfil") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Field("Nombre", n, KeyboardType.Text) { n = it }
                Field("Estatura (cm)", h) { h = it }
                Field("Peso inicial (kg)", sw) { sw = it }
                Field("Peso meta (kg)", gw) { gw = it }
                Field("Meta de calorías al día", kc, KeyboardType.Number) { kc = it }
                Field("Meta de agua (ml)", wg, KeyboardType.Number) { wg = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                s.name = n.trim()
                s.heightCm = h.num() ?: s.heightCm
                val st = sw.num()
                if (st != null) {
                    s.startKg = st
                    if (s.weights.isEmpty()) s.weights.add(WeightE(today(), st))
                }
                s.goalKg = gw.num() ?: s.goalKg
                s.kcalGoal = kc.toIntOrNull() ?: s.kcalGoal
                s.waterGoal = wg.toIntOrNull() ?: s.waterGoal
                s.save()
                onClose()
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onClose) { Text("Cancelar") } }
    )
}
