package br.com.keeelima.meufinanceiro

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.UUID

private val Bg = Color(0xFF0D1117)
private val Panel = Color(0xFF171E27)
private val Panel2 = Color(0xFF202A36)
private val Accent = Color(0xFF72E0A1)
private val Orange = Color(0xFFFFB45C)
private val Muted = Color(0xFF98A5B5)
private val White = Color(0xFFF3F6FA)

data class Bill(val id: String, val date: String, val name: String, val cents: Long, val reserved: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { FinanceApp(this) }
    }
}

private fun money(cents: Long): String = NumberFormat.getCurrencyInstance(Locale("pt", "BR")).format(cents / 100.0)

private fun loadBills(context: Context): List<Bill> = try {
    val raw = context.getSharedPreferences("financeiro", Context.MODE_PRIVATE).getString("bills", "[]") ?: "[]"
    val array = JSONArray(raw)
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        Bill(o.getString("id"), o.getString("date"), o.getString("name"), o.getLong("cents"), o.getBoolean("reserved"))
    }
} catch (_: Exception) { emptyList() }

private fun saveBills(context: Context, bills: List<Bill>) {
    val array = JSONArray()
    bills.forEach { b -> array.put(JSONObject().put("id", b.id).put("date", b.date).put("name", b.name).put("cents", b.cents).put("reserved", b.reserved)) }
    context.getSharedPreferences("financeiro", Context.MODE_PRIVATE).edit().putString("bills", array.toString()).apply()
}

@Composable
private fun FinanceApp(context: Context) {
    val bills = remember { mutableStateListOf<Bill>().apply { addAll(loadBills(context)) } }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selectedDay by remember { mutableIntStateOf(LocalDate.now().dayOfMonth.coerceAtMost(YearMonth.now().lengthOfMonth())) }
    var editing by remember { mutableStateOf<Bill?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Bill?>(null) }
    val monthBills = bills.filter { runCatching { YearMonth.from(LocalDate.parse(it.date)) == month }.getOrDefault(false) }
    val total = monthBills.sumOf { it.cents }
    val reserved = monthBills.filter { it.reserved }.sumOf { it.cents }
    val pending = total - reserved
    val dayBills = monthBills.filter { LocalDate.parse(it.date).dayOfMonth == selectedDay }.sortedBy { it.name.lowercase() }

    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, surfaceVariant = Panel2, primary = Accent, onPrimary = Bg, onBackground = White, onSurface = White, secondary = Orange)) {
        Scaffold(containerColor = Bg, floatingActionButton = {
            FloatingActionButton(onClick = { editing = null; showDialog = true }, containerColor = Accent, contentColor = Bg) { Icon(Icons.Default.Add, contentDescription = "Adicionar conta") }
        }) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text("MEU FINANCEIRO", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(5.dp))
                    Text("Controle suas contas.", color = White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Organize o que já está separado e o que falta.", color = Muted, fontSize = 13.sp)
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(month.month.getDisplayName(java.time.format.TextStyle.FULL, Locale("pt", "BR")).replaceFirstChar { it.uppercase() } + " ${month.year}", modifier = Modifier.weight(1f), color = White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { month = month.minusMonths(1); selectedDay = 1 }) { Icon(Icons.Default.ArrowBack, "Mês anterior", tint = Muted) }
                        IconButton(onClick = { month = month.plusMonths(1); selectedDay = 1 }) { Icon(Icons.Default.ArrowForward, "Próximo mês", tint = Muted) }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SummaryCard("TOTAL DO MÊS", money(total), White, Modifier.weight(1f))
                        SummaryCard("RESERVADO", money(reserved), Accent, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        SummaryCard("FALTA RESERVAR", money(pending), Orange, Modifier.weight(1f))
                        SummaryCard("CONTAS", monthBills.size.toString(), White, Modifier.weight(1f))
                    }
                }
                item {
                    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(15.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            listOf("D", "S", "T", "Q", "Q", "S", "S").forEach { Text(it, modifier = Modifier.weight(1f), color = Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
                        }
                        Spacer(Modifier.height(10.dp))
                        val offset = month.atDay(1).dayOfWeek.value % 7
                        val days = month.lengthOfMonth()
                        val rows = (offset + days + 6) / 7
                        for (week in 0 until rows) {
                            Row(Modifier.fillMaxWidth()) {
                                for (col in 0..6) {
                                    val day = week * 7 + col - offset + 1
                                    if (day in 1..days) {
                                        val dateKey = month.atDay(day).toString()
                                        val count = monthBills.count { it.date == dateKey }
                                        val hasPending = monthBills.any { it.date == dateKey && !it.reserved }
                                        val chosen = selectedDay == day
                                        Column(
                                            Modifier.weight(1f).padding(vertical = 3.dp).clickable { selectedDay = day }
                                                .background(if (chosen) Panel2 else Color.Transparent, RoundedCornerShape(12.dp)).padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(day.toString(), color = if (chosen) Accent else White, fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal, fontSize = 14.sp)
                                            Spacer(Modifier.height(4.dp))
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (count > 0) Box(Modifier.size(5.dp).background(if (hasPending) Orange else Accent, CircleShape))
                                                if (count > 1) Text(count.toString(), color = Muted, fontSize = 8.sp)
                                            }
                                        }
                                    } else Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Dia $selectedDay", color = White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            Text("${dayBills.size} ${if (dayBills.size == 1) "conta cadastrada" else "contas cadastradas"}", color = Muted, fontSize = 12.sp)
                        }
                        TextButton(onClick = { editing = null; showDialog = true }) { Icon(Icons.Default.Add, null, tint = Accent); Text("Adicionar", color = Accent) }
                    }
                }
                if (dayBills.isEmpty()) {
                    item { Box(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(22.dp), contentAlignment = Alignment.Center) { Text("Nenhuma conta neste dia.", color = Muted, fontSize = 13.sp) } }
                } else {
                    items(dayBills, key = { it.id }) { bill ->
                        BillRow(bill,
                            onToggle = { val index = bills.indexOfFirst { it.id == bill.id }; if (index >= 0) { bills[index] = bill.copy(reserved = !bill.reserved); saveBills(context, bills) } },
                            onEdit = { editing = bill; showDialog = true },
                            onDelete = { deleteTarget = bill })
                    }
                }
                item {
                    Text("RESUMO DO MÊS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    monthBills.sortedBy { it.date }.forEach { bill ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(LocalDate.parse(bill.date).dayOfMonth.toString().padStart(2, '0'), color = Muted, fontSize = 13.sp, modifier = Modifier.width(32.dp))
                            Text(bill.name, color = White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(money(bill.cents), color = White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.size(7.dp).background(if (bill.reserved) Accent else Orange, CircleShape))
                        }
                    }
                }
            }
        }
    }

    if (showDialog) BillDialog(month, selectedDay, editing, onDismiss = { showDialog = false }, onSave = { name, cents, day ->
        val date = month.atDay(day).toString()
        if (editing == null) bills.add(Bill(UUID.randomUUID().toString(), date, name, cents, false))
        else { val index = bills.indexOfFirst { it.id == editing!!.id }; if (index >= 0) bills[index] = editing!!.copy(date = date, name = name, cents = cents) }
        selectedDay = day
        saveBills(context, bills)
        showDialog = false
    })
    deleteTarget?.let { target ->
        AlertDialog(onDismissRequest = { deleteTarget = null }, title = { Text("Excluir conta?") }, text = { Text("A conta ${target.name} será removida.") },
            confirmButton = { TextButton(onClick = { bills.removeAll { it.id == target.id }; saveBills(context, bills); deleteTarget = null }) { Text("Excluir", color = Orange) } },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancelar", color = Muted) } }, containerColor = Panel)
    }
}

@Composable
private fun SummaryCard(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(14.dp)) {
        Text(label, color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(7.dp))
        Text(value, color = valueColor, fontSize = 17.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun BillRow(bill: Bill, onToggle: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(if (bill.reserved) Accent else Orange, CircleShape))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(bill.name, color = White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(money(bill.cents), color = Muted, fontSize = 12.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(if (bill.reserved) "Reservado" else "Pendente", color = if (bill.reserved) Accent else Orange, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Row {
                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Edit, "Editar", tint = Muted, modifier = Modifier.size(16.dp)) }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Delete, "Excluir", tint = Muted, modifier = Modifier.size(16.dp)) }
            }
        }
        Switch(checked = bill.reserved, onCheckedChange = { onToggle() }, modifier = Modifier.height(34.dp), colors = SwitchDefaults.colors(checkedThumbColor = Bg, checkedTrackColor = Accent, uncheckedThumbColor = Muted, uncheckedTrackColor = Panel2))
    }
}

@Composable
private fun BillDialog(month: YearMonth, defaultDay: Int, bill: Bill?, onDismiss: () -> Unit, onSave: (String, Long, Int) -> Unit) {
    var name by remember(bill?.id) { mutableStateOf(bill?.name ?: "") }
    var amount by remember(bill?.id) { mutableStateOf(bill?.let { "%.2f".format(Locale.US, it.cents / 100.0) } ?: "") }
    var dayText by remember(bill?.id) { mutableStateOf((bill?.let { LocalDate.parse(it.date).dayOfMonth } ?: defaultDay).toString()) }
    val day = dayText.toIntOrNull()
    val parsed = amount.replace(",", ".").toDoubleOrNull()
    val valid = name.isNotBlank() && parsed != null && parsed > 0 && day != null && day in 1..month.lengthOfMonth()
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = White,
        unfocusedTextColor = White,
        disabledTextColor = Muted,
        focusedContainerColor = Panel2,
        unfocusedContainerColor = Panel2,
        focusedBorderColor = Accent,
        unfocusedBorderColor = Muted,
        focusedLabelColor = Accent,
        unfocusedLabelColor = Muted,
        cursorColor = Accent
    )
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (bill == null) "Nova conta" else "Editar conta", color = White) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nome da conta") }, singleLine = true, colors = fieldColors)
            OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() || c == ',' || c == '.' } }, label = { Text("Valor (R$)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, colors = fieldColors)
            OutlinedTextField(value = dayText, onValueChange = { dayText = it.filter(Char::isDigit).take(2) }, label = { Text("Dia do mês (1 a ${month.lengthOfMonth()})") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, colors = fieldColors)
        } },
        confirmButton = { TextButton(enabled = valid, onClick = { onSave(name.trim(), (parsed!! * 100).toLong(), day!!) }) { Text("Salvar", color = Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar", color = Muted) } }, containerColor = Panel)
}
