package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.BuildingEntity
import com.example.domain.model.*
import com.example.domain.simulation.RealTimeClock
import com.example.domain.simulation.SimulationEngine
import com.example.engine3d.CampusGLView
import com.example.engine3d.CampusSceneState
import com.example.ui.theme.*
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.MainHudTab

@Composable
fun GameHudScreen(viewModel: GameViewModel) {
    val save by viewModel.activeSave.collectAsStateWithLifecycle()
    val campuses by viewModel.campuses.collectAsStateWithLifecycle()
    val plots by viewModel.currentCampusPlots.collectAsStateWithLifecycle()
    val buildings by viewModel.currentCampusBuildings.collectAsStateWithLifecycle()
    val students by viewModel.students.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()
    val events by viewModel.events.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val research by viewModel.research.collectAsStateWithLifecycle()
    val comms by viewModel.communications.collectAsStateWithLifecycle()
    val attendance by viewModel.attendanceRecords.collectAsStateWithLifecycle()
    val schedules by viewModel.generatedSchedule.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val cameraMode by viewModel.cameraMode.collectAsStateWithLifecycle()
    val cameraResetTrigger by viewModel.cameraResetTrigger.collectAsStateWithLifecycle()
    val buildTool by viewModel.buildTool.collectAsStateWithLifecycle()
    val selectedFacility by viewModel.selectedFacility.collectAsStateWithLifecycle()
    val previewX by viewModel.previewGridX.collectAsStateWithLifecycle()
    val previewZ by viewModel.previewGridZ.collectAsStateWithLifecycle()
    val previewRot by viewModel.previewRotation.collectAsStateWithLifecycle()
    val previewValid by viewModel.previewValid.collectAsStateWithLifecycle()
    val selectedBuildingId by viewModel.selectedBuildingId.collectAsStateWithLifecycle()
    val gameDt by viewModel.currentGameDateTime.collectAsStateWithLifecycle()
    val offlineReport by viewModel.offlineReport.collectAsStateWithLifecycle()
    val banner by viewModel.statusBanner.collectAsStateWithLifecycle()

    BackHandler {
        if (activeTab != MainHudTab.CAMPUS) {
            viewModel.selectTab(MainHudTab.CAMPUS)
        } else {
            viewModel.navigateToMainMenu()
        }
    }

    val currentSave = save ?: return
    val weather = runCatching { WeatherType.valueOf(currentSave.weatherType) }.getOrDefault(WeatherType.SUNNY)
    val effectiveHour = if (settings.followSystemTime && gameDt != null) {
        gameDt!!.hour + gameDt!!.minute / 60f
    } else {
        settings.manualHourOverride
    }

    val sceneState = remember(
        buildings, plots, students.size, staff.size, weather, effectiveHour, settings,
        selectedBuildingId, buildTool, selectedFacility, previewX, previewZ, previewRot, previewValid, cameraMode
    ) {
        CampusSceneState(
            buildings = buildings,
            plots = plots,
            studentCount = students.count { it.status == "ACTIVE" },
            staffCount = staff.size,
            weather = weather,
            hourOfDay = effectiveHour,
            quality = settings.graphicQuality,
            shadowsEnabled = settings.shadowsEnabled,
            maxVisibleCharacters = settings.maxVisibleCharacters,
            selectedBuildingId = selectedBuildingId,
            buildTool = buildTool,
            selectedFacility = selectedFacility,
            previewGridX = previewX,
            previewGridZ = previewZ,
            previewRotationDeg = previewRot,
            previewValid = previewValid,
            cameraMode = cameraMode
        )
    }

    val selectedBuilding = buildings.firstOrNull { it.id == selectedBuildingId }
    val activeStudentsCount = students.count { it.status == "ACTIVE" }
    val activeCampus = campuses.firstOrNull { it.id == currentSave.activeCampusId }

    Box(modifier = Modifier.fillMaxSize().background(EmpireNavy950)) {
        // LIVE 3D INTERACTIVE CAMPUS WORLD
        CampusGLView(
            sceneState = sceneState,
            cameraResetTrigger = cameraResetTrigger,
            onCellTapped = { gx, gz -> viewModel.onCampusCellTapped(gx, gz) },
            modifier = Modifier.fillMaxSize()
        )

        // TOP STATUS HUD BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = HudGlassDark,
                border = BorderStroke(1.dp, HudBorderGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1.2f)) {
                        Text(
                            text = if (currentSave.gameMode == GameMode.SANDBOX.name) "∞ €" else SimulationEngine.formatCurrency(currentSave.cash),
                            style = MaterialTheme.typography.titleMedium,
                            color = ImperialGoldLight,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        val net = currentSave.dailyIncomeEstimate - currentSave.dailyExpenseEstimate
                        Text(
                            text = "${if (net >= 0) "+" else ""}${SimulationEngine.formatCurrency(net)}/día",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (net >= 0) CampusEmerald else AlertCoral,
                            maxLines = 1
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        HudMiniPill(Icons.Default.Groups, "$activeStudentsCount", AcademicSky)
                        HudMiniPill(Icons.Default.Star, String.format("%.0f", currentSave.reputation), ImperialGold)
                    }

                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1.1f)) {
                        Text(
                            text = gameDt?.formattedTime ?: "09:00:00",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${gameDt?.formattedShortDate ?: ""} · ${currentSave.temperatureC}°C",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmpireSlate200,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Camera mode + campus badge strip when viewing 3D world
            if (activeTab == MainHudTab.CAMPUS) {
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = HudGlassDarkElevated,
                            border = BorderStroke(1.dp, HudBorderSubtle)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(weatherIcon(weather), contentDescription = null, tint = ImperialGoldLight, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    "${activeCampus?.city ?: "Campus"} · ${weather.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    items(CameraMode.entries) { mode ->
                        val selected = mode == cameraMode
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) ImperialGold else HudGlassDark,
                            border = BorderStroke(1.dp, if (selected) ImperialGoldLight else HudBorderSubtle),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { viewModel.setCameraMode(mode) }
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) EmpireNavy950 else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Toast status banner
            AnimatedVisibility(visible = banner != null, enter = fadeIn(), exit = fadeOut()) {
                banner?.let { msg ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmpireNavy900.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, CampusEmerald),
                        modifier = Modifier.fillMaxWidth().clickable { viewModel.clearBanner() }
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelLarge,
                            color = CampusEmeraldSoft,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // OVERLAY SHEET FOR ACADEMIC / MANAGEMENT / SETTINGS
        if (activeTab in setOf(MainHudTab.ACADEMIC, MainHudTab.MANAGEMENT, MainHudTab.SETTINGS)) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = EmpireNavy950.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, HudBorderGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.76f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 80.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (activeTab) {
                                MainHudTab.ACADEMIC -> "Gestión Académica"
                                MainHudTab.MANAGEMENT -> "Dirección y Economía"
                                MainHudTab.SETTINGS -> "Ajustes del Imperio"
                                else -> ""
                            },
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        IconButton(onClick = { viewModel.selectTab(MainHudTab.CAMPUS) }) {
                            Icon(Icons.Default.Close, contentDescription = "Volver al 3D", tint = EmpireSlate200)
                        }
                    }
                    HorizontalDivider(color = HudBorderSubtle)
                    when (activeTab) {
                        MainHudTab.ACADEMIC -> AcademicPanel(
                            save = currentSave,
                            students = students,
                            staff = staff,
                            schedules = schedules,
                            attendance = attendance,
                            onEnroll = viewModel::enrollStudents,
                            onPromoteStudent = viewModel::promoteStudent,
                            onGraduateStudent = viewModel::graduateStudent,
                            onDropStudent = viewModel::dropStudent,
                            onHireStaff = viewModel::hireStaff,
                            onFireStaff = viewModel::fireStaff,
                            onToggleStage = viewModel::toggleStageEnabled,
                            onRunEvaluation = viewModel::runEvaluationCycle,
                            onRegenerateSchedule = viewModel::regenerateSchedule,
                            onRecordAttendance = viewModel::recordAttendanceToday
                        )
                        MainHudTab.MANAGEMENT -> ManagementPanel(
                            save = currentSave,
                            campuses = campuses,
                            buildings = buildings,
                            students = students,
                            staff = staff,
                            events = events,
                            transactions = transactions,
                            research = research,
                            communications = comms,
                            onTakeLoan = viewModel::takeLoan,
                            onRepayLoan = viewModel::repayLoan,
                            onCreateEvent = viewModel::createAndScheduleEvent,
                            onHoldEvent = viewModel::holdEventNow,
                            onToggleResearch = viewModel::toggleResearchFunding,
                            onOpenGlobalCampus = viewModel::openCampusInCity,
                            onSwitchCampus = viewModel::switchCampus,
                            onMarkCommRead = viewModel::markCommRead,
                            onSendCircular = viewModel::sendCircular
                        )
                        MainHudTab.SETTINGS -> SettingsPanel(
                            settings = settings,
                            currentWeather = weather,
                            onQualityChange = viewModel::updateQuality,
                            onShadowsChange = viewModel::updateShadows,
                            onMaxCharsChange = viewModel::updateMaxCharacters,
                            onDayNightChange = viewModel::updateDayNightOverride,
                            onWeatherChange = viewModel::setWeather,
                            onNotificationToggle = viewModel::updateNotificationPref,
                            onManualSave = viewModel::saveSnapshotNow,
                            onBackToMenu = viewModel::navigateToMainMenu,
                            onResetProgressConfirmed = viewModel::resetActiveProgressCompletely
                        )
                        else -> Unit
                    }
                }
            }
        }

        // CONTEXTUAL BUILDING INSPECTOR (when tapped in 3D)
        if (activeTab == MainHudTab.CAMPUS && selectedBuilding != null) {
            BuildingInspectorCard(
                building = selectedBuilding,
                onAddFloor = { viewModel.addFloorToBuilding(selectedBuilding) },
                onDemolish = { viewModel.demolishBuilding(selectedBuilding) },
                onClose = { viewModel.onCampusCellTapped(-1, -1) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 92.dp)
            )
        }

        // BUILD MODE TOOLBAR
        if (activeTab == MainHudTab.BUILD) {
            BuildToolbarOverlay(
                selectedTool = buildTool,
                selectedFacility = selectedFacility,
                previewValid = previewValid,
                onSelectTool = viewModel::setBuildTool,
                onSelectFacility = viewModel::selectFacility,
                onRotate = viewModel::rotatePreview,
                onConfirmBuild = viewModel::confirmBuildPlacement,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
            )
        }

        // BOTTOM NAVIGATION BAR (respecting navigationBars inset)
        NavigationBar(
            containerColor = EmpireNavy900.copy(alpha = 0.96f),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            NavItem(activeTab == MainHudTab.CAMPUS, "Campus", Icons.Default.ViewInAr, "tab_campus") {
                viewModel.selectTab(MainHudTab.CAMPUS)
            }
            NavItem(activeTab == MainHudTab.BUILD, "Construir", Icons.Default.Construction, "tab_build") {
                viewModel.selectTab(MainHudTab.BUILD)
            }
            NavItem(activeTab == MainHudTab.ACADEMIC, "Académico", Icons.Default.School, "tab_academic") {
                viewModel.selectTab(MainHudTab.ACADEMIC)
            }
            NavItem(activeTab == MainHudTab.MANAGEMENT, "Gestión", Icons.Default.AccountBalance, "tab_management") {
                viewModel.selectTab(MainHudTab.MANAGEMENT)
            }
            NavItem(activeTab == MainHudTab.SETTINGS, "Ajustes", Icons.Default.Settings, "tab_settings") {
                viewModel.selectTab(MainHudTab.SETTINGS)
            }
        }
    }

    // OFFLINE RETURN REPORT DIALOG
    offlineReport?.let { rep ->
        AlertDialog(
            onDismissRequest = viewModel::dismissOfflineReport,
            containerColor = EmpireNavy900,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Update, contentDescription = null, tint = ImperialGold)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Informe al regresar", color = Color.White)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Tiempo ausente: ${RealTimeClock.formatElapsedDuration(rep.elapsedSeconds)} (${rep.daysAdvanced} días)", color = ImperialGoldLight)
                    Text("Ingresos: +${SimulationEngine.formatCurrency(rep.income)}", color = CampusEmerald)
                    Text("Gastos: -${SimulationEngine.formatCurrency(rep.expenses)}", color = AlertCoral)
                    Text("Balance neto: ${SimulationEngine.formatCurrency(rep.netBalance)}", color = Color.White, fontWeight = FontWeight.Bold)
                    HorizontalDivider(color = HudBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    Text("Nuevas matrículas: ${rep.newEnrollments} · Graduaciones: ${rep.graduations}", color = EmpireSlate200)
                    Text("Evaluaciones: ${rep.evaluationsCompleted} · Eventos: ${rep.eventsHeld} · Incidencias: ${rep.incidents}", color = EmpireSlate200)
                    Text("Investigación: +${String.format("%.1f", rep.researchProgressDelta)} pts · Rep: ${String.format("%+.1f", rep.reputationDelta)}", color = AcademicSky)
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::dismissOfflineReport,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialGold, contentColor = EmpireNavy950)
                ) { Text("Continuar") }
            }
        )
    }
}

@Composable
private fun RowScope.NavItem(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = EmpireNavy950,
            selectedTextColor = ImperialGoldLight,
            indicatorColor = ImperialGold,
            unselectedIconColor = EmpireSlate200,
            unselectedTextColor = EmpireSlate400
        ),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
private fun HudMiniPill(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = Color.White)
    }
}

@Composable
private fun BuildingInspectorCard(
    building: BuildingEntity,
    onAddFloor: () -> Unit,
    onDemolish: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val facility = runCatching { FacilityType.valueOf(building.facilityType) }.getOrNull() ?: FacilityType.CLASSROOM
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudGlassDarkElevated,
        border = BorderStroke(1.dp, ImperialGold),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(building.customName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "${facility.label} · ${building.floors}/${facility.maxFloors} plantas · Cap. ${facility.studentCapacity * building.floors.coerceAtLeast(1)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmpireSlate200
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar inspector", tint = EmpireSlate200)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (building.floors < facility.maxFloors) {
                    Button(
                        onClick = onAddFloor,
                        colors = ButtonDefaults.buttonColors(containerColor = CampusEmerald, contentColor = EmpireNavy950),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Planta (${SimulationEngine.formatCurrency(facility.cost * 0.42)})", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onDemolish,
                    border = BorderStroke(1.dp, AlertCoral),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Demoler", tint = AlertCoral)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Demoler", color = AlertCoral)
                }
            }
        }
    }
}

@Composable
private fun BuildToolbarOverlay(
    selectedTool: BuildTool,
    selectedFacility: FacilityType,
    previewValid: Boolean,
    onSelectTool: (BuildTool) -> Unit,
    onSelectFacility: (FacilityType) -> Unit,
    onRotate: () -> Unit,
    onConfirmBuild: () -> Unit,
    modifier: Modifier = Modifier
) {
    var category by remember { mutableStateOf(FacilityCategory.ACADEMIC) }
    val facilities = remember(category) { FacilityType.entries.filter { it.category == category } }

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = HudGlassDarkElevated,
        border = BorderStroke(1.dp, HudBorderGold),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                ToolChip("Edificar", selectedTool == BuildTool.PLACE_BUILDING, Icons.Default.DomainAdd) {
                    onSelectTool(BuildTool.PLACE_BUILDING)
                }
                ToolChip("Terrenos", selectedTool == BuildTool.BUY_LAND, Icons.Default.GridOn) {
                    onSelectTool(BuildTool.BUY_LAND)
                }
                ToolChip("+Planta", selectedTool == BuildTool.ADD_FLOOR, Icons.Default.Layers) {
                    onSelectTool(BuildTool.ADD_FLOOR)
                }
                ToolChip("Demoler", selectedTool == BuildTool.DEMOLISH, Icons.Default.Delete) {
                    onSelectTool(BuildTool.DEMOLISH)
                }
            }

            if (selectedTool == BuildTool.PLACE_BUILDING) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FacilityCategory.entries) { cat ->
                        FilterChip(
                            selected = cat == category,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(facilities) { f ->
                        val selected = f == selectedFacility
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) EmpireNavy700 else EmpireNavy900,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) ImperialGold else HudBorderSubtle),
                            modifier = Modifier.width(142.dp).clickable { onSelectFacility(f) }
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(f.label, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(SimulationEngine.formatCurrency(f.cost), style = MaterialTheme.typography.labelLarge, color = ImperialGoldLight)
                                Text("${f.widthCells}×${f.depthCells} · Cap ${f.studentCapacity}", style = MaterialTheme.typography.labelSmall, color = EmpireSlate400)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onRotate,
                        border = BorderStroke(1.dp, AcademicSky),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.RotateRight, contentDescription = "Rotar 90°", tint = AcademicSky)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rotar", color = AcademicSky)
                    }
                    Button(
                        onClick = onConfirmBuild,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (previewValid) CampusEmerald else AlertCoral,
                            contentColor = EmpireNavy950
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("confirm_build_button")
                    ) {
                        Text(
                            if (previewValid) "Construir aquí (${SimulationEngine.formatCurrency(selectedFacility.cost)})" else "Toca una celda verde",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            } else {
                Text(
                    text = when (selectedTool) {
                        BuildTool.BUY_LAND -> "Toca cualquier parcela dorada del mapa 3D para adquirirla y expandir tu campus."
                        BuildTool.ADD_FLOOR -> "Toca un edificio existente en 3D para construir una planta adicional."
                        BuildTool.DEMOLISH -> "Toca el edificio que deseas demoler (recuperas 35% de su coste)."
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ImperialGoldLight,
                    modifier = Modifier.padding(4.dp)
                )
            }
        }
    }
}

@Composable
private fun RowScope.ToolChip(label: String, selected: Boolean, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ImperialGold else EmpireNavy900,
        border = BorderStroke(1.dp, if (selected) ImperialGoldLight else HudBorderSubtle),
        modifier = Modifier.weight(1f).heightIn(min = 48.dp).clickable(onClick = onClick)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) EmpireNavy950 else Color.White, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) EmpireNavy950 else Color.White, maxLines = 1)
        }
    }
}

private fun weatherIcon(w: WeatherType): ImageVector = when (w) {
    WeatherType.SUNNY -> Icons.Default.WbSunny
    WeatherType.CLOUDY -> Icons.Default.Cloud
    WeatherType.RAIN -> Icons.Default.WaterDrop
    WeatherType.SNOW -> Icons.Default.AcUnit
    WeatherType.FOG -> Icons.Default.CloudQueue
    WeatherType.WIND -> Icons.Default.Air
    WeatherType.STORM -> Icons.Default.Thunderstorm
}
