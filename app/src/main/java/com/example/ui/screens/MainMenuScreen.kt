package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.SaveGameEntity
import com.example.domain.model.GameMode
import com.example.domain.simulation.RealTimeClock
import com.example.domain.simulation.SimulationEngine
import com.example.ui.theme.*

@Composable
fun MainMenuScreen(
    saves: List<SaveGameEntity>,
    onNewGame: () -> Unit,
    onContinueSave: (String) -> Unit
) {
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_campus_hero) else null
    val crestPreview = if (LocalInspectionMode.current) painterResource(R.drawable.ic_empire_crest) else null

    Box(modifier = Modifier.fillMaxSize().background(EmpireNavy950)) {
        // Full-bleed golden-hour campus hero art
        AsyncImage(
            model = R.drawable.img_campus_hero,
            contentDescription = "Campus universitario Education Empire al atardecer",
            placeholder = heroPreview,
            error = heroPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Cinematic navy atmospheric vignette overlay
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to EmpireNavy950.copy(alpha = 0.72f),
                            0.38f to EmpireNavy950.copy(alpha = 0.42f),
                            0.68f to EmpireNavy950.copy(alpha = 0.88f),
                            1.0f to EmpireNavy950
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(18.dp))

            // Crest emblem
            Surface(
                shape = CircleShape,
                color = EmpireNavy900.copy(alpha = 0.85f),
                border = BorderStroke(2.dp, ImperialGold.copy(alpha = 0.8f)),
                tonalElevation = 8.dp,
                modifier = Modifier.size(92.dp)
            ) {
                AsyncImage(
                    model = R.drawable.ic_empire_crest,
                    contentDescription = "Escudo Education Empire",
                    placeholder = crestPreview,
                    error = crestPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "EDUCATION EMPIRE",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White,
                maxLines = 1
            )
            Text(
                text = "TYCOON 3D · TIEMPO REAL 1:1 OFFLINE",
                style = MaterialTheme.typography.labelLarge,
                color = ImperialGoldLight
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MenuBadge("Primaria → Postdoc")
                MenuBadge("Mundo 3D")
                MenuBadge("Offline 1:1")
            }

            Spacer(modifier = Modifier.weight(1f))

            // Primary New Game Button
            Button(
                onClick = onNewGame,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ImperialGold,
                    contentColor = EmpireNavy950
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("new_game_button")
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "NUEVA PARTIDA",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (saves.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PARTIDAS GUARDADAS (${saves.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmpireSlate200
                    )
                    Text(
                        text = "Toca para continuar",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmpireSlate400
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 260.dp)
                ) {
                    items(saves, key = { it.id }) { save ->
                        SaveSlotCard(save = save, onClick = { onContinueSave(save.id) })
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = HudGlassDark,
                    border = BorderStroke(1.dp, HudBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Funda tu primera institución educativa. El reloj avanzará en tiempo real incluso cuando cierres la aplicación.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = EmpireSlate200,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MenuBadge(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = EmpireNavy900.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, HudBorderGold)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = EmpireIvory50,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SaveSlotCard(save: SaveGameEntity, onClick: () -> Unit) {
    val dt = RealTimeClock.computeGameDateTime(save.realCreatedAtEpochMs, save.startYear, System.currentTimeMillis())
    val modeLabel = runCatching { GameMode.valueOf(save.gameMode).label }.getOrDefault(save.gameMode)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = HudGlassDarkElevated,
        border = BorderStroke(1.dp, HudBorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("save_slot_${save.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(EmpireNavy700)
            ) {
                Icon(Icons.Default.LocationCity, contentDescription = null, tint = ImperialGold)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = save.institutionName,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$modeLabel · ${dt.formattedShortDate} · ${SimulationEngine.formatCurrency(save.cash)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = EmpireSlate200,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = ImperialGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${String.format("%.1f", save.reputation)} rep · Inicio ${save.startYear}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CampusEmeraldSoft
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Continuar partida",
                tint = ImperialGold,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
