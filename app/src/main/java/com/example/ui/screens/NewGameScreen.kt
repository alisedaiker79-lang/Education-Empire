package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.model.AcademicCatalog
import com.example.domain.model.GameMode
import com.example.domain.model.GlobalCityPreset
import com.example.domain.simulation.SimulationEngine
import com.example.ui.theme.*
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewGameScreen(
    onBack: () -> Unit,
    onCreateGame: (institutionName: String, startYear: Int, mode: GameMode, city: GlobalCityPreset) -> Unit
) {
    BackHandler { onBack() }

    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var institutionName by remember { mutableStateOf("Academia Imperial") }
    var startYear by remember { mutableIntStateOf(currentYear) }
    var startYearText by remember { mutableStateOf(currentYear.toString()) }
    var selectedMode by remember { mutableStateOf(GameMode.CAREER) }
    var selectedCity by remember { mutableStateOf(AcademicCatalog.globalCities.first()) }

    val minAllowedYear = 1800
    val maxAllowedYear = 2200
    val parsedYear = startYearText.toIntOrNull()
    val isYearValid = parsedYear != null && parsedYear in minAllowedYear..maxAllowedYear

    val quickYears = remember(currentYear) {
        listOf(1900, 1950, 1970, 1980, 1990, 2000, 2010, 2020, currentYear, 2030, 2050)
            .distinct()
            .sorted()
    }

    Scaffold(
        containerColor = EmpireNavy950,
        topBar = {
            TopAppBar(
                title = { Text("Nueva partida", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("new_game_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = EmpireNavy900,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            ) {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                item {
                    OutlinedTextField(
                        value = institutionName,
                        onValueChange = { institutionName = it },
                        label = { Text("Nombre del centro educativo") },
                        leadingIcon = { Icon(Icons.Default.School, contentDescription = null, tint = ImperialGold) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("institution_name_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ImperialGold,
                            unfocusedBorderColor = EmpireSlate600,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = ImperialGold,
                            unfocusedLabelColor = EmpireSlate200
                        )
                    )
                }

                item {
                    SectionHeader(Icons.Default.CalendarMonth, "Año de inicio (1 de enero)")
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                val next = (startYear - 1).coerceIn(minAllowedYear, maxAllowedYear)
                                startYear = next
                                startYearText = next.toString()
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EmpireNavy800,
                                contentColor = ImperialGoldLight
                            ),
                            modifier = Modifier.size(48.dp).testTag("year_decrement_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Año anterior")
                        }
                        OutlinedTextField(
                            value = startYearText,
                            onValueChange = { raw ->
                                val digitsOnly = raw.filter { it.isDigit() }.take(4)
                                startYearText = digitsOnly
                                digitsOnly.toIntOrNull()?.let { y ->
                                    if (y in minAllowedYear..maxAllowedYear) startYear = y
                                }
                            },
                            label = { Text("Año (ej. 1990, 2010)") },
                            singleLine = true,
                            isError = !isYearValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("start_year_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ImperialGold,
                                unfocusedBorderColor = EmpireSlate600,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = ImperialGold,
                                unfocusedLabelColor = EmpireSlate200,
                                errorBorderColor = AlertCoral,
                                errorLabelColor = AlertCoral,
                                errorTextColor = AlertCoral
                            )
                        )
                        FilledTonalIconButton(
                            onClick = {
                                val next = (startYear + 1).coerceIn(minAllowedYear, maxAllowedYear)
                                startYear = next
                                startYearText = next.toString()
                            },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EmpireNavy800,
                                contentColor = ImperialGoldLight
                            ),
                            modifier = Modifier.size(48.dp).testTag("year_increment_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Año siguiente")
                        }
                    }
                    if (!isYearValid) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Introduce un año válido entre $minAllowedYear y $maxAllowedYear.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AlertCoral
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickYears) { y ->
                            val selected = y == startYear
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    startYear = y
                                    startYearText = y.toString()
                                },
                                label = { Text("$y") },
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "La partida comenzará el 01/01/$startYear con reloj real 1:1 (1 segundo real = 1 segundo de juego).",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmpireSlate400
                    )
                }

                item {
                    SectionHeader(Icons.Default.Public, "Sede fundacional")
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AcademicCatalog.globalCities.take(6)) { city ->
                            val selected = city.city == selectedCity.city
                            FilterChip(
                                selected = selected,
                                onClick = { selectedCity = city },
                                label = { Text("${city.city} · ${city.country}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CampusEmerald,
                                    selectedLabelColor = EmpireNavy950,
                                    containerColor = EmpireNavy800,
                                    labelColor = Color.White
                                ),
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                item {
                    SectionHeader(Icons.Default.CheckCircle, "Modo de juego")
                }

                items(GameMode.entries) { mode ->
                    val selected = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) EmpireNavy700 else EmpireNavy900,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ImperialGold else EmpireSlate600.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedMode = mode }
                            .testTag("mode_card_${mode.name}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (selected) ImperialGoldLight else Color.White
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = EmpireSlate200
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ImperialGold else EmpireNavy800
                            ) {
                                Text(
                                    text = if (mode == GameMode.SANDBOX) "∞ €" else SimulationEngine.formatCurrency(mode.initialCash),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) EmpireNavy950 else CampusEmeraldSoft,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                color = EmpireNavy900,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = {
                            val chosenYear = (startYearText.toIntOrNull() ?: startYear)
                                .coerceIn(minAllowedYear, maxAllowedYear)
                            onCreateGame(institutionName, chosenYear, selectedMode, selectedCity)
                        },
                        enabled = isYearValid,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = EmpireNavy950
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .testTag("start_empire_button")
                    ) {
                        Text(
                            text = "FUNDAR INSTITUCIÓN",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = ImperialGold, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
    }
}
