package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import com.example.api.NarrationResult
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.launch

// Custom Theme Colors
val GameBackground = Color(0xFF0F1013)
val GameCardBase = Color(0xFF16191E)
val GameGridBorder = Color(0xFF232832)
val NeonGreen = Color(0xFF00FF88)
val WarnAmber = Color(0xFFFFA200)
val CriticalRed = Color(0xFFFF3366)
val SoftCyan = Color(0xFF33CFFF)
val TextMuted = Color(0xFF8E95A5)

@Composable
fun GameDashboardScreen(
    viewModel: GameViewModel,
    modifier: Modifier = Modifier,
    systemTimeUtc: String = "2026-05-28 08:00:00"
) {
    val player by viewModel.playerState.collectAsState()
    val inventory by viewModel.inventory.collectAsState()
    val facilities by viewModel.facilities.collectAsState()
    val friends by viewModel.friends.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val weather by viewModel.activeWeather.collectAsState()
    val logs by viewModel.activityLogs.collectAsState()
    val isActionLoading by viewModel.isActionLoading.collectAsState()
    val currentNarration by viewModel.currentNarration.collectAsState()
    val popupMessage by viewModel.gameStateMessage.collectAsState()

    var activeTab by remember { mutableStateOf("EXPLORE") } // "EXPLORE", "BASE", "CHAT"

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Trigger feedback when popup messages are set
    LaunchedEffect(popupMessage) {
        if (popupMessage.isNotEmpty()) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    message = popupMessage,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(GameBackground),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(GameBackground)
        ) {
            // 1. TOP STATS BAR & WEATHER CARDS
            GameHeader(
                weather = weather,
                systemTime = systemTimeUtc,
                playerLevel = player.level
            )

            // 2. SURVIVAL METRICS & RESOURCES BOARD
            SurvivalMetricsGrid(player = player)

            // 3. CENTRAL TAB NAVIGATION BAR
            TabNavigationRow(
                activeTab = activeTab,
                onTabChange = { activeTab = it }
            )

            // 4. MAIN INTERACTIVE VIEWS
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (activeTab) {
                    "EXPLORE" -> ExplorationTab(
                        player = player,
                        weather = weather,
                        isActionLoading = isActionLoading,
                        currentNarration = currentNarration,
                        onTravel = { viewModel.travelTo(it) },
                        onAction = { viewModel.runGameAction(it) },
                        onEmergencyRevive = { viewModel.triggerEmergencyRevive() },
                        logs = logs
                    )

                    "BASE" -> BaseBuildingTab(
                        player = player,
                        inventory = inventory,
                        facilities = facilities,
                        recipes = viewModel.recipes,
                        onUpgradeFacility = { viewModel.upgradeFacility(it) },
                        onCraft = { viewModel.craftItem(it) },
                        onBuyRations = { viewModel.buyRations() },
                        onConsume = { viewModel.consumeItem(it) }
                    )

                    "CHAT" -> MultiplayerLobbyTab(
                        friends = friends,
                        chatMessages = chatMessages,
                        onAddFriend = { name, role -> viewModel.addOnlineFriend(name, role) },
                        onHireCrew = { viewModel.hireFriendToCrew(it) },
                        onSendChatMessage = { viewModel.triggerUserChatMessage(it) }
                    )
                }
            }
        }
    }
}

// ======================== SUBCOMPOSABLES ========================

@Composable
fun GameHeader(
    weather: WeatherType,
    systemTime: String,
    playerLevel: Int
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = GameCardBase),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "OUTLAW SURVIVAL NETWORK",
                        color = NeonGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(NeonGreen)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "ONLINE S-1082 / P-NODE Active",
                            color = TextMuted,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "Lvl $playerLevel SURVIVOR",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Dynamic Weather ticker layout
            val weatherColor = Color(android.graphics.Color.parseColor(weather.colorHex))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .border(0.5.dp, weatherColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (weather) {
                        WeatherType.SUNNY -> Icons.Default.Info
                        WeatherType.HEAVY_RAIN -> Icons.Default.Info
                        WeatherType.FOGGY -> Icons.Default.Info
                        WeatherType.SEVERE_STORM -> Icons.Default.Warning
                        WeatherType.ACID_RAIN -> Icons.Default.Warning
                        WeatherType.HEATWAVE -> Icons.Default.Warning
                    },
                    contentDescription = "Weather Icon",
                    tint = weatherColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ATMOSPHERE: ${weather.title} (${weather.description})",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Survival multiplier: ${weather.hazardMultiplier}x damage risks. Scavenge cautiously.",
                        color = TextMuted,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SurvivalMetricsGrid(player: PlayerState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cash counter
            Card(
                modifier = Modifier
                    .weight(1.2f)
                    .height(55.dp)
                    .border(1.dp, GameGridBorder, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CASH", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "$${player.cash}",
                        color = NeonGreen,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Health Card with glowing meter
            Card(
                modifier = Modifier
                    .weight(1.8f)
                    .height(55.dp)
                    .border(1.dp, GameGridBorder, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("VITALITY HP", color = TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${player.health}/100",
                            color = if (player.health < 35) CriticalRed else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    // Progress bar
                    LinearProgressIndicator(
                        progress = player.healthPercent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (player.health < 35) CriticalRed else NeonGreen,
                        trackColor = Color.Black.copy(alpha = 0.5f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Hunger
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .border(1.dp, GameGridBorder, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("NOURISHMENT", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("${player.hunger}%", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = player.hungerPercent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = WarnAmber,
                        trackColor = Color.Black.copy(alpha = 0.5f)
                    )
                }
            }

            // Hydration
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .border(1.dp, GameGridBorder, RoundedCornerShape(8.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("HYDRATION", color = TextMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text("${player.hydration}%", color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = player.hydrationPercent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = SoftCyan,
                        trackColor = Color.Black.copy(alpha = 0.5f)
                    )
                }
            }
        }
    }
}

@Composable
fun TabNavigationRow(
    activeTab: String,
    onTabChange: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 4.dp, start = 12.dp, end = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val tabs = listOf(
            Triple("EXPLORE", "EXPLORATION", Icons.Default.LocationOn),
            Triple("BASE", "SAFENET BASE", Icons.Default.Build),
            Triple("CHAT", "MULTIPLAYER", Icons.Default.Person)
        )

        tabs.forEach { (key, display, icon) ->
            val isSelected = activeTab == key
            Button(
                onClick = { onTabChange(key) },
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .testTag("tab_${key.lowercase()}"),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSelected) NeonGreen else GameCardBase,
                    contentColor = if (isSelected) Color.Black else Color.White
                ),
                contentPadding = PaddingValues(horizontal = 4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        display,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }
    }
}

// ======================== TABS IMPLEMENTATIONS ========================

@Composable
fun ExplorationTab(
    player: PlayerState,
    weather: WeatherType,
    isActionLoading: Boolean,
    currentNarration: NarrationResult?,
    onTravel: (String) -> Unit,
    onAction: (String) -> Unit,
    onEmergencyRevive: () -> Unit,
    logs: List<HistoricalLog>
) {
    val locations = listOf("Oasis Strip", "Downtown", "Sandy Shores", "Industrial Port")
    val listState = rememberLazyListState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sector Travel & Location Selector
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "DISTRICT CHASSIS INDEX",
                        color = TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        locations.forEach { loc ->
                            val isCurrent = player.currentLocation == loc
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isCurrent) NeonGreen.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.3f))
                                    .border(
                                        1.dp,
                                        if (isCurrent) NeonGreen else GameGridBorder,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { onTravel(loc) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    loc.replace(" ", "\n"),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) NeonGreen else Color.White,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }

        // Action Decision Block
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "CURRENT MATCH SECTOR: ${player.currentLocation.uppercase()}",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    
                    val specs = when (player.currentLocation) {
                        "Oasis Strip" -> "Safe zone. Rest up to recover massive HP. Loot yields are zero."
                        "Downtown" -> "High density cash potential. Active police scanners. Lockpick highly recommended."
                        "Sandy Shores" -> "Wasteland salvage index. Great for Metal and Timber scrap. High desert heat risk."
                        "Industrial Port" -> "Shipping compounds. Great electronics and metal. Extreme danger level."
                        else -> "Standard badlands sector"
                    }
                    Text(specs, color = TextMuted, fontSize = 11.sp, modifier = Modifier.padding(vertical = 6.dp))
                    
                    Spacer(modifier = Modifier.height(8.dp))

                    if (player.health <= 0) {
                        // Dead state
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CriticalRed.copy(alpha = 0.15f))
                                .border(1.dp, CriticalRed, RoundedCornerShape(8.dp))
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "WASTED",
                                    color = CriticalRed,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 4.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    "Your vitality depleted to 0. Force medical evacuation to stable.",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                                Button(
                                    onClick = onEmergencyRevive,
                                    colors = ButtonDefaults.buttonColors(containerColor = CriticalRed),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text("SIGNAL EMERGENCY MED-EVAC (Cost: 15% Cash)")
                                }
                            }
                        }
                    } else {
                        // Normal operations
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onAction("SCAVENGE") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("scavenge_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.4f)),
                                border = BorderStroke(1.dp, SoftCyan),
                                shape = RoundedCornerShape(8.dp),
                                enabled = !isActionLoading
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = SoftCyan)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("SCAVENGE", color = SoftCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = { onAction("HEIST") },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("heist_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.4f)),
                                border = BorderStroke(1.dp, WarnAmber),
                                shape = RoundedCornerShape(8.dp),
                                enabled = !isActionLoading && player.currentLocation != "Oasis Strip"
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = WarnAmber)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PULL HEIST", color = WarnAmber, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (isActionLoading) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = NeonGreen)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("COMMUNICATIONS CONNECTING WITH AI DM...", color = NeonGreen, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                }
            }
        }

        // Narrative Cinematic Text Panel (if any)
        if (currentNarration != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, NeonGreen, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.9f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NeonGreen)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "AI GRAND NARRATION DIRECTIVE",
                                color = NeonGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                        
                        Text(
                            text = currentNarration.alertMessage,
                            color = TextMuted,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                        )

                        Text(
                            text = currentNarration.storyText,
                            color = Color.White,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            textAlign = TextAlign.Justify,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        Divider(color = GameGridBorder)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Loots list
                        Text(
                            "SECTOR RECON OUTFLOW:",
                            color = TextMuted,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (currentNarration.cashChange > 0) LootBadge(label = "Cash", count = "+${currentNarration.cashChange}", color = NeonGreen)
                            if (currentNarration.woodChange > 0) LootBadge(label = "Wood", count = "+${currentNarration.woodChange}", color = SoftCyan)
                            if (currentNarration.metalChange > 0) LootBadge(label = "Metal", count = "+${currentNarration.metalChange}", color = Color.White)
                            if (currentNarration.componentsChange > 0) LootBadge(label = "Comps", count = "+${currentNarration.componentsChange}", color = WarnAmber)
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LootBadge(
                                label = "Health", 
                                count = if (currentNarration.healthChange >= 0) "+${currentNarration.healthChange}" else "${currentNarration.healthChange}",
                                color = if (currentNarration.healthChange < 0) CriticalRed else NeonGreen
                            )
                            LootBadge(label = "Food/Water", count = "${currentNarration.hungerChange}%", color = WarnAmber)
                            LootBadge(label = "Reputation Exp", count = "+${currentNarration.expChange} XP", color = Color.Magenta)
                        }
                    }
                }
            }
        }

        // Live Log Feed
        item {
            Text(
                "SECTOR TRACKING HISTORICAL LOGS",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        items(logs) { log ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(GameCardBase)
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            when (log.type) {
                                LogType.EXPLORATION -> SoftCyan
                                LogType.CRAFTING -> Color.White
                                LogType.WEATHER -> WarnAmber
                                LogType.BASE -> NeonGreen
                                LogType.MULTIPLAYER -> Color.Magenta
                                LogType.INFO -> TextMuted
                            }
                        )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = log.message, color = Color.White, fontSize = 11.sp)
                    Text(text = "[${log.timestamp}] Category: ${log.type}", color = TextMuted, fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                }
            }
        }
    }
}

@Composable
fun LootBadge(label: String, count: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color.Black)
            .border(0.5.dp, color, RoundedCornerShape(4.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text("$label: $count", color = color, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
    }
}

@Composable
fun BaseBuildingTab(
    player: PlayerState,
    inventory: List<InventoryItem>,
    facilities: List<BaseFacility>,
    recipes: List<CraftingRecipe>,
    onUpgradeFacility: (String) -> Unit,
    onCraft: (CraftingRecipe) -> Unit,
    onBuyRations: () -> Unit,
    onConsume: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Safehouse Status & pantry
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "SAFESHELT PANTRY & REPAIRS",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Icon(Icons.Default.Build, contentDescription = null, tint = NeonGreen, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        "Maintain physical health and buy nourishment packs using surplus Cash funds directly.",
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onBuyRations,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.4f)),
                            border = BorderStroke(1.dp, NeonGreen)
                        ) {
                            Text("Buy Meals ($75)", color = NeonGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { onConsume("medkit") },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Black.copy(alpha = 0.4f)),
                            border = BorderStroke(1.dp, SoftCyan),
                            enabled = (inventory.firstOrNull { it.id == "medkit" }?.count ?: 0) > 0
                        ) {
                            Text("Use Medkit (${inventory.firstOrNull { it.id == "medkit" }?.count ?: 0})", color = SoftCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Materials Stockpile Panel
        item {
            Text(
                "MATERIALS AND SALVAGE BAR",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    inventory.forEach { item ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.4f))
                                .border(0.5.dp, GameGridBorder, RoundedCornerShape(6.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = item.count.toString(),
                                    color = if (item.count > 0) NeonGreen else TextMuted,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = item.name.substringBefore(" ").uppercase(),
                                    color = TextMuted,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upgradable safehouse facilities
        item {
            Text(
                "SAFEHOUSE FACILITY CHASSIS DEALS",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(facilities) { facility ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, GameGridBorder, RoundedCornerShape(10.dp)),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    facility.name,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Level ${facility.level}/${facility.maxLevel}",
                                    color = NeonGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Text(
                                facility.description,
                                color = TextMuted,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val nextLevel = facility.level + 1
                    val costWood = facility.costWood * nextLevel
                    val costMetal = facility.costMetal * nextLevel
                    val costComp = facility.costComponents * nextLevel

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Yields: ${facility.currentProductionRate}",
                            color = SoftCyan,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )

                        if (facility.level >= facility.maxLevel) {
                            Text("FULLY UPGRADED", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        } else {
                            Button(
                                onClick = { onUpgradeFacility(facility.id) },
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(
                                    "Upgrade: W:$costWood, M:$costMetal, C:$costComp",
                                    color = Color.Black,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Crafting Section
        item {
            Text(
                "COMPACTING RECIPES BENCH",
                color = TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(recipes) { recipe ->
            val hasShotgun = recipe.id == "shotgun" && player.hasShotgun
            val hasArmor = recipe.id == "armor" && player.equippedArmor != "None"
            val hasLockpick = recipe.id == "lockpick" && player.hasLockpick

            val alreadyOwned = hasShotgun || hasArmor || hasLockpick

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (alreadyOwned) NeonGreen.copy(alpha = 0.5f) else GameGridBorder,
                        RoundedCornerShape(10.dp)
                    ),
                colors = CardDefaults.cardColors(containerColor = GameCardBase)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                recipe.resultName,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                recipe.description,
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }

                        if (alreadyOwned) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NeonGreen.copy(alpha = 0.15f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("READY / ACTIVE", color = NeonGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            val reqs = recipe.ingredients.map { "${it.key.uppercase()}: ${it.value}" }.joinToString(", ")
                            Button(
                                onClick = { onCraft(recipe) },
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GameGridBorder),
                                modifier = Modifier.height(30.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text("CRAFT ($reqs)", color = Color.White, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MultiplayerLobbyTab(
    friends: List<Friend>,
    chatMessages: List<ChatRoomMessage>,
    onAddFriend: (String, String) -> Unit,
    onHireCrew: (String) -> Unit,
    onSendChatMessage: (String) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberLazyListState()

    var newFriendName by remember { mutableStateOf("") }
    var newFriendRole by remember { mutableStateOf("Gunman") }
    val roles = listOf("Driver", "Gunman", "Hacker", "Muscle")

    var userChatInput by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current

    // Auto-scroll chat screen to end when messages log upgrades
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            scrollState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        // Chat Box Window
        Card(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxWidth()
                .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.Black.copy(alpha = 0.6f))
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "ONLINE MULTIPLAYER WORLD-CHAT",
                        color = NeonGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(NeonGreen)
                    )
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                Divider(color = GameGridBorder)

                // Conversation Box
                Box(modifier = Modifier.weight(1f)) {
                    LazyColumn(
                        state = scrollState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(chatMessages) { msg ->
                            val isMe = msg.isUser
                            val isSys = msg.isSystem
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = if (isMe) Arrangement.End else Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isSys -> GameGridBorder.copy(alpha = 0.4f)
                                                isMe -> NeonGreen.copy(alpha = 0.15f)
                                                else -> GameCardBase
                                            }
                                        )
                                        .border(
                                            0.5.dp,
                                            if (isMe) NeonGreen else GameGridBorder,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(8.dp)
                                        .widthIn(max = 280.dp)
                                ) {
                                    Column {
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = msg.sender,
                                                color = if (isMe) NeonGreen else if (isSys) WarnAmber else SoftCyan,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = msg.timestamp,
                                                color = TextMuted,
                                                fontSize = 8.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = msg.text,
                                            color = Color.White,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Chat Input box
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = userChatInput,
                        onValueChange = { userChatInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input"),
                        placeholder = { Text("Send survival coordinates...", fontSize = 11.sp, color = TextMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = NeonGreen,
                            unfocusedBorderColor = GameGridBorder,
                            focusedContainerColor = Color.Black,
                            unfocusedContainerColor = Color.Black
                        ),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (userChatInput.isNotBlank()) {
                                onSendChatMessage(userChatInput)
                                userChatInput = ""
                                focusManager.clearFocus()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NeonGreen)
                            .testTag("chat_send_button")
                    ) {
                        Icon(Icons.Default.Send, contentDescription = "Send Message", tint = Color.Black)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Crew Hiring & Friends List View
        Card(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(1.dp, GameGridBorder, RoundedCornerShape(12.dp)),
            colors = CardDefaults.cardColors(containerColor = GameCardBase)
        ) {
            LazyColumn(modifier = Modifier.padding(12.dp)) {
                // Add Online Friend Chassis
                item {
                    Text(
                        "ADD FRIENDS TO SECTOR CHASSIS",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newFriendName,
                            onValueChange = { newFriendName = it },
                            placeholder = { Text("Enter gamer handle...", fontSize = 10.sp, color = TextMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = NeonGreen,
                                unfocusedBorderColor = GameGridBorder,
                                focusedContainerColor = Color.Black,
                                unfocusedContainerColor = Color.Black
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .height(50.dp)
                                .testTag("friend_name_input")
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        // Quick Role select toggle selector
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black)
                                .border(1.dp, GameGridBorder, RoundedCornerShape(4.dp))
                                .clickable {
                                    val nextIndex = (roles.indexOf(newFriendRole) + 1) % roles.size
                                    newFriendRole = roles[nextIndex]
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("CREW ROLE", color = TextMuted, fontSize = 7.sp)
                                Text(newFriendRole, color = SoftCyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Button(
                            onClick = {
                                if (newFriendName.isNotBlank()) {
                                    onAddFriend(newFriendName, newFriendRole)
                                    newFriendName = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonGreen),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .height(50.dp)
                                .weight(0.8f)
                                .testTag("friend_add_button")
                        ) {
                            Text("ADD", color = Color.Black, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(10.dp))
                    Divider(color = GameGridBorder)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Header for friend list
                item {
                    Text(
                        "HIRE CREW FOR HIGH-RISK HEISTS",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                items(friends) { friend ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.3f))
                            .border(
                                1.dp,
                                if (friend.isHired) NeonGreen else GameGridBorder,
                                RoundedCornerShape(8.dp)
                            )
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    friend.name,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (friend.isOnline) NeonGreen else TextMuted)
                                )
                            }
                            Text(
                                "Role: ${friend.role} (Hiring cost: $${friend.ratePerHour} Outlay)",
                                color = TextMuted,
                                fontSize = 10.sp
                            )
                        }

                        Button(
                            onClick = { onHireCrew(friend.id) },
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (friend.isHired) CriticalRed else NeonGreen,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.height(28.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (friend.isHired) "Dismiss" else "Hire Crew",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (friend.isHired) Color.White else Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}
