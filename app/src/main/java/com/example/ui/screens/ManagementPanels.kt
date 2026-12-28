package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.*
import com.example.domain.model.*
import com.example.domain.simulation.SimulationEngine
import com.example.ui.theme.*

private enum class MgmtSubTab(val label: String) {
    ECONOMY("Economía"),
    EVENTS("Eventos"),
    RESEARCH("Investigación"),
    WORLD("Expansión"),
    COMMS("Avisos"),
    STATS("Estadísticas")
}

@Composable
fun ManagementPanel(
    save: SaveGameEntity,
    campuses: List<CampusEntity>,
    buildings: List<BuildingEntity>,
    students: List<StudentEntity>,
    staff: List<StaffEntity>,
    events: List<AcademicEventEntity>,
    transactions: List<TransactionEntity>,
    research: List<ResearchProjectEntity>,
    communications: List<CommunicationEntity>,
    onTakeLoan: (Double) -> Unit,
    onRepayLoan: (Double) -> Unit,
    onCreateEvent: (String, EventCategory, Double, String) -> Unit,
    onHoldEvent: (AcademicEventEntity) -> Unit,
    onToggleResearch: (ResearchProjectEntity, ResearchNode) -> Unit,
    onOpenGlobalCampus: (GlobalCityPreset) -> Unit,
    onSwitchCampus: (String) -> Unit,
    onMarkCommRead: (String) -> Unit,
    onSendCircular: (String, String) -> Unit
) {
    var subTab by remember { mutableStateOf(MgmtSubTab.ECONOMY) }
    var showCreateEvent by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(MgmtSubTab.entries) { t ->
                FilterChip(
                    selected = t == subTab,
                    onClick = { subTab = t },
                    label = { Text(t.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ImperialGold,
                        selectedLabelColor = EmpireNavy950,
                        containerColor = EmpireNavy800,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        when (subTab) {
            MgmtSubTab.ECONOMY -> {
                val netDay = save.dailyIncomeEstimate - save.dailyExpenseEstimate
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatCard("Ingresos/día", "+${SimulationEngine.formatCurrency(save.dailyIncomeEstimate)}", CampusEmerald, Modifier.weight(1f))
                            MiniStatCard("Gastos/día", "-${SimulationEngine.formatCurrency(save.dailyExpenseEstimate)}", AlertCoral, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatCard("Balance diario", SimulationEngine.formatCurrency(netDay), if (netDay >= 0) CampusEmerald else AlertCoral, Modifier.weight(1f))
                            MiniStatCard("Deuda bancaria", SimulationEngine.formatCurrency(save.loanBalance), AlertAmber, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onTakeLoan(50_000.0) },
                                colors = ButtonDefaults.buttonColors(containerColor = EmpireNavy700, contentColor = ImperialGoldLight),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Pedir 50k€") }
                            Button(
                                onClick = { onRepayLoan(50_000.0) },
                                enabled = save.loanBalance > 0,
                                colors = ButtonDefaults.buttonColors(containerColor = CampusEmerald, contentColor = EmpireNavy950),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) { Text("Amortizar 50k€") }
                        }
                    }
                    item {
                        Text("Libro contable reciente", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    items(transactions.take(40), key = { it.id }) { tx ->
                        Surface(shape = RoundedCornerShape(12.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tx.category, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(tx.description, style = MaterialTheme.typography.bodySmall, color = EmpireSlate400)
                                }
                                Text(
                                    (if (tx.amount >= 0) "+" else "") + SimulationEngine.formatCurrency(tx.amount),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (tx.amount >= 0) CampusEmerald else AlertCoral,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            MgmtSubTab.EVENTS -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    Button(
                        onClick = { showCreateEvent = true },
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = EmpireNavy950),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("create_event_button")
                    ) {
                        Icon(Icons.Default.Event, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Crear evento personalizado", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                        items(events, key = { it.id }) { ev ->
                            val catLabel = runCatching { EventCategory.valueOf(ev.category).label }.getOrDefault(ev.category)
                            val done = ev.status == "COMPLETED"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (done) EmpireNavy900 else EmpireNavy800,
                                border = BorderStroke(1.dp, if (done) CampusEmerald.copy(alpha = 0.4f) else HudBorderGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ev.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("$catLabel · ${ev.locationName} · ${ev.participantsCount} asistentes", style = MaterialTheme.typography.bodySmall, color = EmpireSlate200)
                                        Text("Presupuesto: ${SimulationEngine.formatCurrency(ev.budget)}", style = MaterialTheme.typography.labelSmall, color = ImperialGoldLight)
                                    }
                                    if (!done) {
                                        Button(
                                            onClick = { onHoldEvent(ev) },
                                            colors = ButtonDefaults.buttonColors(containerColor = CampusEmerald, contentColor = EmpireNavy950),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Celebrar") }
                                    } else {
                                        Icon(Icons.Default.CheckCircle, contentDescription = "Completado", tint = CampusEmerald)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MgmtSubTab.RESEARCH -> {
                val rPower = SimulationEngine.calculateResearchPower(buildings, staff)
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        MiniStatCard("Potencia científica actual", "${String.format("%.1f", rPower)} pts/ciclo", AcademicSky, Modifier.fillMaxWidth())
                    }
                    items(AcademicCatalog.researchTree) { node ->
                        val proj = research.firstOrNull { it.nodeId == node.id }
                        val progress = ((proj?.progressPoints ?: 0.0) / node.requiredPoints).toFloat().coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = EmpireNavy800,
                            border = BorderStroke(1.dp, if (proj?.completed == true) CampusEmerald else HudBorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(node.area.uppercase(), style = MaterialTheme.typography.labelSmall, color = AcademicSky)
                                        Text(node.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    }
                                    if (proj?.completed == true) {
                                        Icon(Icons.Default.Verified, contentDescription = "Completada", tint = CampusEmerald)
                                    }
                                }
                                Text(node.benefitSummary, style = MaterialTheme.typography.bodySmall, color = EmpireSlate200)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = if (proj?.completed == true) CampusEmerald else ImperialGold,
                                    trackColor = EmpireNavy700,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "${(progress * 100).toInt()}% · Subvención: ${SimulationEngine.formatCurrency(node.grantReward)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmpireSlate200
                                    )
                                    if (proj != null && !proj.completed) {
                                        Button(
                                            onClick = { onToggleResearch(proj, node) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (proj.funded) AcademicSky else ImperialGold,
                                                contentColor = EmpireNavy950
                                            ),
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Text(if (proj.funded) "Impulsar" else "Financiar ${SimulationEngine.formatCurrency(node.cost)}")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            MgmtSubTab.WORLD -> {
                val mapPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_world_expansion) else null
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(18.dp))
                        ) {
                            AsyncImage(
                                model = R.drawable.img_world_expansion,
                                contentDescription = "Mapa mundial de expansión educativa",
                                placeholder = mapPreview,
                                error = mapPreview,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = HudGlassDark,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                            ) {
                                Text(
                                    "Red internacional: ${campuses.size} campus activos",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ImperialGoldLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    item { Text("Tus campus", style = MaterialTheme.typography.titleMedium, color = Color.White) }
                    items(campuses, key = { it.id }) { cmp ->
                        val active = cmp.id == save.activeCampusId
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) EmpireNavy700 else EmpireNavy800,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) ImperialGold else HudBorderSubtle),
                            modifier = Modifier.fillMaxWidth().clickable { onSwitchCampus(cmp.id) }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Public, contentDescription = null, tint = if (active) ImperialGold else AcademicSky)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cmp.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("${cmp.city}, ${cmp.country} · Rep ${String.format("%.1f", cmp.reputation)}", style = MaterialTheme.typography.bodySmall, color = EmpireSlate200)
                                }
                                if (active) {
                                    Text("ACTIVO", style = MaterialTheme.typography.labelSmall, color = ImperialGoldLight)
                                }
                            }
                        }
                    }
                    item { Text("Abrir nueva sede internacional", style = MaterialTheme.typography.titleMedium, color = Color.White) }
                    items(AcademicCatalog.globalCities.filter { preset -> campuses.none { it.city == preset.city } }) { city ->
                        Surface(shape = RoundedCornerShape(14.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${city.city}, ${city.country}", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text("Matrícula ×${city.tuitionFactor} · Demanda +${city.demandBonus}%", style = MaterialTheme.typography.bodySmall, color = CampusEmeraldSoft)
                                }
                                Button(
                                    onClick = { onOpenGlobalCampus(city) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = EmpireNavy950),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(SimulationEngine.formatCurrency(city.openCost))
                                }
                            }
                        }
                    }
                }
            }

            MgmtSubTab.COMMS -> {
                var circularTitle by remember { mutableStateOf("") }
                var circularBody by remember { mutableStateOf("") }
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        OutlinedTextField(
                            value = circularTitle,
                            onValueChange = { circularTitle = it },
                            label = { Text("Asunto de la circular") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = circularBody,
                            onValueChange = { circularBody = it },
                            label = { Text("Mensaje para familias y personal") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                onSendCircular(circularTitle, circularBody)
                                circularTitle = ""
                                circularBody = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AcademicSky, contentColor = EmpireNavy950),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        ) { Text("Enviar comunicado interno", fontWeight = FontWeight.Bold) }
                    }
                    items(communications, key = { it.id }) { c ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (c.isRead) EmpireNavy900 else EmpireNavy800,
                            border = BorderStroke(1.dp, if (c.isRead) HudBorderSubtle else ImperialGold),
                            modifier = Modifier.fillMaxWidth().clickable { onMarkCommRead(c.id) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(c.type, style = MaterialTheme.typography.labelSmall, color = ImperialGoldLight)
                                Text(c.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(c.body, style = MaterialTheme.typography.bodySmall, color = EmpireSlate200)
                            }
                        }
                    }
                }
            }

            MgmtSubTab.STATS -> {
                val cap = SimulationEngine.calculateStudentCapacity(buildings).coerceAtLeast(1)
                val activeStu = students.count { it.status == "ACTIVE" }
                val occupancy = (activeStu * 100f / cap).coerceIn(0f, 100f)
                val completedRes = research.count { it.completed }
                LazyColumn(contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatCard("Ocupación", "${occupancy.toInt()}%", AcademicSky, Modifier.weight(1f))
                            MiniStatCard("Capacidad", "$cap plazas", CampusEmerald, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatCard("Edificios", "${buildings.size}", ImperialGold, Modifier.weight(1f))
                            MiniStatCard("Campus red", "${campuses.size}", RoyalIndigo, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatCard("Eventos", "${save.totalEventsHeld}", CampusEmeraldSoft, Modifier.weight(1f))
                            MiniStatCard("Patentes / Inv.", "$completedRes", ImperialGoldLight, Modifier.weight(1f))
                        }
                    }
                    item {
                        Text("Departamentos institucionales (${DepartmentType.entries.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    items(DepartmentType.entries) { dept ->
                        Surface(shape = RoundedCornerShape(12.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(dept.label, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                Text(SimulationEngine.formatCurrency(dept.baseBudget) + "/mes", color = EmpireSlate200, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateEvent) {
        var title by remember { mutableStateOf("") }
        var loc by remember { mutableStateOf("Auditorio / Plaza") }
        var cat by remember { mutableStateOf(EventCategory.CULTURAL) }
        AlertDialog(
            onDismissRequest = { showCreateEvent = false },
            containerColor = EmpireNavy900,
            title = { Text("Nuevo evento", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Nombre del evento") })
                    OutlinedTextField(value = loc, onValueChange = { loc = it }, label = { Text("Ubicación") })
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(EventCategory.entries) { c ->
                            FilterChip(selected = c == cat, onClick = { cat = c }, label = { Text(c.label) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateEvent(title, cat, 1_500.0, loc)
                    showCreateEvent = false
                }) { Text("Programar") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateEvent = false }) { Text("Cancelar") }
            }
        )
    }
}
