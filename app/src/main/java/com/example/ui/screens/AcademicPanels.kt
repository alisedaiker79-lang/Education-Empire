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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.*
import com.example.domain.model.*
import com.example.domain.simulation.ScheduleSlot
import com.example.domain.simulation.SimulationEngine
import com.example.ui.theme.*

private enum class AcademicSubTab(val label: String) {
    STUDENTS("Alumnos"),
    STAFF("Personal"),
    STAGES("Niveles"),
    EVALS("Evaluaciones"),
    SCHEDULES("Horarios"),
    ATTENDANCE("Asistencia")
}

@Composable
fun AcademicPanel(
    save: SaveGameEntity,
    students: List<StudentEntity>,
    staff: List<StaffEntity>,
    schedules: List<ScheduleSlot>,
    attendance: List<AttendanceRecordEntity>,
    onEnroll: (Int, EducationStage) -> Unit,
    onPromoteStudent: (StudentEntity) -> Unit,
    onGraduateStudent: (StudentEntity) -> Unit,
    onDropStudent: (StudentEntity) -> Unit,
    onHireStaff: (StaffRole) -> Unit,
    onFireStaff: (StaffEntity) -> Unit,
    onToggleStage: (EducationStage) -> Unit,
    onRunEvaluation: () -> Unit,
    onRegenerateSchedule: () -> Unit,
    onRecordAttendance: () -> Unit
) {
    var subTab by remember { mutableStateOf(AcademicSubTab.STUDENTS) }
    var inspectedStudent by remember { mutableStateOf<StudentEntity?>(null) }
    var showHireDialog by remember { mutableStateOf(false) }
    var enrollStage by remember { mutableStateOf(EducationStage.PRIM_1) }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AcademicSubTab.entries) { t ->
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
            AcademicSubTab.STUDENTS -> {
                val active = students.filter { it.status == "ACTIVE" }
                val alumni = students.count { it.status == "ALUMNI" }
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniStatCard("Activos", "${active.size}", CampusEmerald, Modifier.weight(1f))
                        MiniStatCard("Graduados", "${alumni + save.totalStudentsGraduated}", ImperialGold, Modifier.weight(1f))
                        Button(
                            onClick = { onEnroll(5, enrollStage) },
                            colors = ButtonDefaults.buttonColors(containerColor = CampusEmerald, contentColor = EmpireNavy950),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("enroll_students_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+5")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(
                            listOf(
                                EducationStage.PRIM_1, EducationStage.ESO_1, EducationStage.BACH_1_SCI,
                                EducationStage.FP_SUPERIOR, EducationStage.LANG_A1_B2, EducationStage.UNI_DEGREE,
                                EducationStage.UNI_MASTER, EducationStage.UNI_PHD
                            )
                        ) { st ->
                            FilterChip(
                                selected = st == enrollStage,
                                onClick = { enrollStage = st },
                                label = { Text(st.shortLabel) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(active.take(40), key = { it.id }) { s ->
                            val stageLabel = runCatching { EducationStage.valueOf(s.stage).shortLabel }.getOrDefault(s.stage)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmpireNavy800,
                                border = BorderStroke(1.dp, HudBorderSubtle),
                                modifier = Modifier.fillMaxWidth().clickable { inspectedStudent = s }
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(s.fullName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "$stageLabel · Grupo ${s.groupCode} · ${s.originCountry}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmpireSlate200
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            String.format("%.1f / 10", s.averageGrade),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (s.averageGrade >= 5f) CampusEmerald else AlertCoral
                                        )
                                        Text(
                                            "${s.attendanceRate.toInt()}% asist.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmpireSlate400
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.STAFF -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Plantilla activa: ${staff.size} trabajadores",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = { showHireDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = EmpireNavy950),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("hire_staff_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Contratar")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(staff, key = { it.id }) { m ->
                            val roleLabel = runCatching { StaffRole.valueOf(m.role).label }.getOrDefault(m.role)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = EmpireNavy800,
                                border = BorderStroke(1.dp, HudBorderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.fullName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "$roleLabel · ${m.specialty} · ${m.experienceYears} años",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmpireSlate200
                                        )
                                        Text(
                                            "${SimulationEngine.formatCurrency(m.monthlySalary)}/mes · Prod. ${m.productivity.toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ImperialGoldLight
                                        )
                                    }
                                    IconButton(onClick = { onFireStaff(m) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Despedir", tint = AlertCoral)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.STAGES -> {
                val enabledSet = save.enabledStagesCsv.split(",").filter { it.isNotBlank() }.toSet()
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(EducationGroup.entries) { grp ->
                        Text(grp.label, style = MaterialTheme.typography.titleMedium, color = ImperialGoldLight)
                        Spacer(modifier = Modifier.height(4.dp))
                        val groupStages = EducationStage.entries.filter { it.group == grp }
                        groupStages.forEach { st ->
                            val active = enabledSet.contains(st.name)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) EmpireNavy700 else EmpireNavy900,
                                border = BorderStroke(1.dp, if (active) CampusEmerald else HudBorderSubtle),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp).clickable { onToggleStage(st) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(st.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "Matrícula base: ${SimulationEngine.formatCurrency(st.baseTuitionPerMonth)}/mes",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmpireSlate200
                                        )
                                    }
                                    Switch(checked = active, onCheckedChange = { onToggleStage(st) })
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.EVALS -> {
                val active = students.filter { it.status == "ACTIVE" }
                val avg = if (active.isEmpty()) 0.0 else active.map { it.averageGrade }.average()
                val passed = active.count { it.averageGrade >= 5f }
                val failed = active.size - passed

                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatCard("Media global", String.format("%.2f", avg), ImperialGold, Modifier.weight(1f))
                            MiniStatCard("Aprobados", "$passed", CampusEmerald, Modifier.weight(1f))
                            MiniStatCard("Suspensos", "$failed", AlertCoral, Modifier.weight(1f))
                        }
                    }
                    item {
                        Button(
                            onClick = onRunEvaluation,
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = EmpireNavy950),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("run_evaluation_button")
                        ) {
                            Icon(Icons.Default.FactCheck, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Ejecutar evaluación trimestral", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(EvaluationType.entries) { eval ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmpireNavy800,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(eval.label, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    "Peso ${(eval.defaultWeight * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AcademicSky
                                )
                            }
                        }
                    }
                }
            }

            AcademicSubTab.SCHEDULES -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    Button(
                        onClick = onRegenerateSchedule,
                        colors = ButtonDefaults.buttonColors(containerColor = AcademicSky, contentColor = EmpireNavy950),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Generar horarios automáticamente", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (schedules.isEmpty()) {
                            item {
                                Text(
                                    "Pulsa el botón superior para distribuir grupos, profesores y aulas sin solapamientos.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EmpireSlate200,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        } else {
                            items(schedules) { slot ->
                                Surface(shape = RoundedCornerShape(12.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${slot.dayOfWeek} · ${slot.timeRange}", style = MaterialTheme.typography.labelMedium, color = ImperialGoldLight)
                                            Text(slot.subject, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                            Text("${slot.teacherName} · ${slot.roomName}", style = MaterialTheme.typography.bodySmall, color = EmpireSlate200)
                                        }
                                        Surface(shape = RoundedCornerShape(8.dp), color = EmpireNavy700) {
                                            Text(slot.groupCode, style = MaterialTheme.typography.labelSmall, color = CampusEmeraldSoft, modifier = Modifier.padding(6.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AcademicSubTab.ATTENDANCE -> {
                Column(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                    Button(
                        onClick = onRecordAttendance,
                        colors = ButtonDefaults.buttonColors(containerColor = CampusEmerald, contentColor = EmpireNavy950),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.HowToReg, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Pasar lista hoy", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(attendance, key = { it.id }) { rec ->
                            Surface(shape = RoundedCornerShape(12.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(rec.dateLabel, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text("Justificados: ${rec.justifiedCount}", style = MaterialTheme.typography.bodySmall, color = EmpireSlate400)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text("✓ ${rec.presentCount}", color = CampusEmerald, style = MaterialTheme.typography.labelLarge)
                                        Text("⏱ ${rec.lateCount}", color = AlertAmber, style = MaterialTheme.typography.labelLarge)
                                        Text("✗ ${rec.absentCount}", color = AlertCoral, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedStudent?.let { stu ->
        val stageLabel = runCatching { EducationStage.valueOf(stu.stage).label }.getOrDefault(stu.stage)
        AlertDialog(
            onDismissRequest = { inspectedStudent = null },
            containerColor = EmpireNavy900,
            title = { Text(stu.fullName, color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Etapa: $stageLabel (Grupo ${stu.groupCode})", color = EmpireSlate200)
                    Text("Edad: ${stu.age} · Procedencia: ${stu.originCountry}", color = EmpireSlate200)
                    Text("Tutor/a: ${stu.tutorName}", color = EmpireSlate200)
                    Text("Matrícula: ${SimulationEngine.formatCurrency(stu.tuitionMonthly)}/mes · Beca: ${stu.scholarshipPercent}%", color = ImperialGoldLight)
                    Text("Calificación media: ${String.format("%.2f", stu.averageGrade)} / 10", color = CampusEmeraldSoft)
                    Text("Asistencia: ${stu.attendanceRate.toInt()}% · Satisfacción: ${stu.satisfaction.toInt()}%", color = EmpireSlate200)
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onPromoteStudent(stu); inspectedStudent = null }) { Text("Promocionar", color = AcademicSky) }
                    TextButton(onClick = { onGraduateStudent(stu); inspectedStudent = null }) { Text("Graduar", color = ImperialGold) }
                    TextButton(onClick = { onDropStudent(stu); inspectedStudent = null }) { Text("Baja", color = AlertCoral) }
                }
            },
            dismissButton = {
                TextButton(onClick = { inspectedStudent = null }) { Text("Cerrar", color = EmpireSlate200) }
            }
        )
    }

    if (showHireDialog) {
        AlertDialog(
            onDismissRequest = { showHireDialog = false },
            containerColor = EmpireNavy900,
            title = { Text("Contratar personal", color = Color.White) },
            text = {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.heightIn(max = 360.dp)) {
                    items(StaffRole.entries) { role ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = EmpireNavy800,
                            modifier = Modifier.fillMaxWidth().clickable {
                                onHireStaff(role)
                                showHireDialog = false
                            }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(role.label, color = Color.White, style = MaterialTheme.typography.titleSmall)
                                Text("${SimulationEngine.formatCurrency(role.monthlySalary)}/mes", color = ImperialGoldLight, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showHireDialog = false }) { Text("Cancelar", color = EmpireSlate200) } }
        )
    }
}

@Composable
fun MiniStatCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = EmpireNavy800,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = EmpireSlate200)
            Text(value, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
