package com.example

import android.content.Context
import android.os.Bundle
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import com.example.audio.RetroAudioEngine
import com.example.ui.theme.*
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    containerColor = MaterialTheme.colorScheme.background
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .themeGeometricBackdrop() // Add Geometric balance dot grid and scanline backdrop
                    ) {
                        // Main Routing
                        when (viewModel.currentScreen) {
                            GameViewModel.Screen.MENU -> MainMenuScreen(viewModel)
                            GameViewModel.Screen.PLAYING -> GameplayScreen(viewModel)
                            GameViewModel.Screen.GAME_OVER -> GameOverScreen(viewModel)
                            GameViewModel.Screen.LEADERBOARDS -> LeaderboardScreen(viewModel)
                        }
                    }
                }
            }
        }
    }
}

// Custom Composable to generate a tactile, heavy 3D physical button mimicking tactile arcade switches
@Composable
fun GeoChunkyButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    depthColor: Color = colorSchemeBorderDarkShadow(primaryColor),
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    
    val targetOffset = if (isPressed || !enabled) 4.dp else 0.dp
    val offsetAnim by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "button_press_offset"
    )
    
    val depthPadding = if (isPressed || !enabled) 2.dp else 6.dp
    
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Disable default glow ripple for crisp snappy physical presses
                enabled = enabled,
                onClick = onClick
            )
    ) {
        // Shadow/Depth layer (rendered flat in bottom background)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(depthColor, RoundedCornerShape(16.dp))
        )
        
        // Front Face / Keycap surface layer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = offsetAnim)
                .padding(bottom = depthPadding)
                .background(if (enabled) primaryColor else Color.Gray.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

// Helper to resolve nice shaded contrast shadow beneath physical surface colors
fun colorSchemeBorderDarkShadow(color: Color): Color = when (color) {
    Color(0xFFFF007F) -> Color(0xFF240046)  // Bottomless Abyssal Violet shadow for GeoPrimary
    Color(0xFF00E5FF) -> Color(0xFF021B35)  // Cyber Blue shadow for GeoSecondary
    Color(0xFF1A0A2D) -> Color(0xFF0C0318)  // Ultra black-indigo shadow for GeoSurface
    else -> color.copy(alpha = 0.6f)
}

// Custom Modifier drawing background + horizontal scanlines + radial dot projection
fun Modifier.themeGeometricBackdrop(): Modifier = this.drawBehind {
    // 1. Fill cosmic space magenta/indigo gradient
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0D031B), Color(0xFF1C063C))
        )
    )

    // 2. Draw neon-cyan pulsing dot grid
    val dotSpacing = 64f
    var x = 0f
    while (x < size.width) {
        var y = 0f
        while (y < size.height) {
            drawCircle(
                color = Color(0xFF00E5FF).copy(alpha = 0.08f),
                radius = 2.5f,
                center = Offset(x, y)
            )
            y += dotSpacing
        }
        x += dotSpacing
    }

    // 3. Draw Scanlines
    val scanlineHeight = 3.5f
    val scanlineGap = 7f
    var slY = 0f
    while (slY < size.height) {
        drawLine(
            color = Color.Black.copy(alpha = 0.16f),
            start = Offset(0f, slY),
            end = Offset(size.width, slY),
            strokeWidth = scanlineHeight
        )
        slY += scanlineGap
    }
}

// Standard helper to execute short vibration burst safely
fun triggerHapticFeedback(context: Context) {
    // Rely on Jetpack Compose's LocalHapticFeedback to trigger standard view-based tactile elements,
    // avoiding system-level background Vibrator audits that cause E/AppOps warnings.
}

fun safeHaptic(haptic: androidx.compose.ui.hapticfeedback.HapticFeedback?) {
    try {
        haptic?.performHapticFeedback(HapticFeedbackType.LongPress)
    } catch (e: Throwable) {
        // Safe fallback in headless or emulator platforms where haptics can crash
    }
}

// --- SCREEN 1: MAIN MENU ---
@Composable
fun MainMenuScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val rawHaptic = LocalHapticFeedback.current
    val haptic = remember(rawHaptic) {
        object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                try {
                    rawHaptic.performHapticFeedback(hapticFeedbackType)
                } catch (e: Throwable) {
                    // Safe fallback
                }
            }
        }
    }
    val focusManager = LocalFocusManager.current
    var inputNick by remember { mutableStateOf(viewModel.nickname) }

    // Floating animation for arcade logo title
    val infiniteTransition = rememberInfiniteTransition(label = "title_float")
    val titleOffsetState by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_offset"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // App Frame Top Badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CABINET: #01",
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            )

            // Audio Mute control
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    triggerHapticFeedback(context)
                    viewModel.toggleMute()
                }
            ) {
                Icon(
                    imageVector = if (viewModel.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                    contentDescription = "Mute audio icon",
                    tint = if (viewModel.isMuted) Color.Gray else MaterialTheme.colorScheme.secondary
                )
            }
        }

        // --- RETRO LOGO DESIGN ---
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.offset(y = titleOffsetState.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                // Background shadow glow blur
                Text(
                    text = "GEO-ARCADE",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.SansSerif,
                    color = MaterialTheme.colorScheme.secondary,
                    letterSpacing = 2.sp,
                    style = LocalTextStyle.current.copy(
                        shadow = Shadow(
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f),
                            offset = Offset(3f, 3f),
                            blurRadius = 15f
                        )
                    )
                )
            }
            
            Text(
                text = "8-BIT TRIVIA SENSATION",
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 4.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Moniker / Nickname Card Bezel
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ENTER HERO NAME (MAX 4 CHARS)",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = inputNick,
                    onValueChange = {
                        val sanitized = it.uppercase().replace(Regex("[^A-Z]"), "")
                        if (sanitized.length <= 4) {
                            inputNick = sanitized
                            viewModel.updateNickname(sanitized)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .testTag("username_input"),
                    textStyle = LocalTextStyle.current.copy(
                        textAlign = TextAlign.Center,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary
                    ),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Ascii,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { focusManager.clearFocus() }
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.secondary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        cursorColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Region Select label
        Text(
            text = "--- SELECT REGION PACK ---",
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Map region packs
        val regions = listOf(
            Pair("GLOBAL", "🌍 GLOBAL MIX"),
            Pair("EUROPE", "🇪🇺 EUROPE ZONE"),
            Pair("ASIA", "🌏 ASIA SECTOR"),
            Pair("AMERICAS", "🌎 AMERICAS GRIDS"),
            Pair("AFRICA", "🌍 AFRICA FRONTIER"),
            Pair("FLAGS", "🏁 FLAG ZONE")
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            regions.forEach { reg ->
                val isSelected = viewModel.selectedRegion == reg.first
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isSelected) GeoDeepPurple.copy(alpha = 0.35f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            triggerHapticFeedback(context)
                            viewModel.selectRegionPack(reg.first)
                        }
                        .padding(vertical = 14.dp, horizontal = 18.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = reg.second,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.secondary else Color.LightGray,
                            fontSize = 14.sp
                        )
                        if (isSelected) {
                            Text(
                                text = "< SELECTED",
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(30.dp))

        // ACTION BUTTON PANEL (3D physical switch style)
        GeoChunkyButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                triggerHapticFeedback(context)
                viewModel.startGame()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .testTag("submit_button"),
            primaryColor = MaterialTheme.colorScheme.primary,
            depthColor = GeoDeepPurple
        ) {
            Text(
                text = "START CAMPAIGN >",
                fontSize = 18.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                color = GeoDeepPurple
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        GeoChunkyButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                triggerHapticFeedback(context)
                viewModel.viewLeaderboards()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            primaryColor = MaterialTheme.colorScheme.surface,
            depthColor = MaterialTheme.colorScheme.outline
        ) {
            Text(
                text = "HIGH SCORES 🏆",
                fontSize = 15.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Device Connection Tag
        Text(
            text = "SYSTEM: READY | CONNECTION: OFFLINE STABLE",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = Color.Gray
        )
    }
}


// --- SCREEN 2: GAMEPLAY SCREEN ---
@Composable
fun GameplayScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val rawHaptic = LocalHapticFeedback.current
    val haptic = remember(rawHaptic) {
        object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                try {
                    rawHaptic.performHapticFeedback(hapticFeedbackType)
                } catch (e: Throwable) {
                    // Safe fallback
                }
            }
        }
    }
    val currentQuest = viewModel.currentQuestion

    // Pulse animation for critical low-time warning
    val infiniteTransition = rememberInfiniteTransition(label = "time_warning")
    val warningAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(250, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "warn_alpha"
    )

    // Escape Mission Confirm Dialog
    if (viewModel.isQuitDialogOpen) {
        AlertDialog(
            onDismissRequest = { viewModel.isQuitDialogOpen = false },
            confirmButton = {
                GeoChunkyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerHapticFeedback(context)
                        viewModel.isQuitDialogOpen = false
                        viewModel.exitToMenu()
                    },
                    modifier = Modifier
                        .width(100.dp)
                        .height(44.dp),
                    primaryColor = Color.Red,
                    depthColor = Color(0xFF8B0000)
                ) {
                    Text(
                        text = "YES",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                GeoChunkyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerHapticFeedback(context)
                        viewModel.isQuitDialogOpen = false
                    },
                    modifier = Modifier
                        .width(100.dp)
                        .height(44.dp),
                    primaryColor = MaterialTheme.colorScheme.surface,
                    depthColor = MaterialTheme.colorScheme.outline
                ) {
                    Text(
                        text = "NO",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            title = {
                Text(
                    text = "⚠️ ESCAPE MISSION?",
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            },
            text = {
                Text(
                    text = "Go back to the main menu?",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = Color.LightGray
                )
            },
            containerColor = GeoSurface,
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // TOP CONTROL CORNER BAR
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GeoSurface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "LIVE MATCH",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    triggerHapticFeedback(context)
                    viewModel.isQuitDialogOpen = true
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GeoSurface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Quit Match",
                    tint = Color.Red,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        // STATE / HUD HEADER
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Player nickname and combo streak multiplier
            Column {
                Text(
                    text = "PILOT: ${viewModel.nickname}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.LightGray
                )
                if (viewModel.comboStreak > 1) {
                    Text(
                        text = "COMBO: ${viewModel.comboStreak}X 🔥",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            // SCORE
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "SCORE",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = Color.Gray
                )
                Text(
                    text = String.format("%05d", viewModel.score),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            // ARCADE LIVES / HEARTS
            Row {
                repeat(3) { index ->
                    val isDead = index >= viewModel.lives
                    Icon(
                        imageVector = if (isDead) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                        contentDescription = "Health Hearts",
                        tint = if (isDead) Color.DarkGray else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // TIMER PROGRESS BAR
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            val isLowTime = viewModel.timeRemaining <= 4 && !viewModel.isTimerFrozen
            val progressColor = when {
                viewModel.isTimerFrozen -> MaterialTheme.colorScheme.primary
                isLowTime -> Color.Red
                else -> MaterialTheme.colorScheme.secondary
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (viewModel.isTimerFrozen) "❄️ CLOCK LOCKED" else "TIMER TRACK",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = progressColor
                )

                Text(
                    text = "${viewModel.timeRemaining}s",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = progressColor,
                    modifier = if (isLowTime) Modifier.drawBehind {
                        drawCircle(color = Color.Red.copy(alpha = warningAlpha * 0.15f), radius = 35f)
                    } else Modifier
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Progress bar mapping time (Chunky 18dp high custom gradient block design)
            val maxDur = when (viewModel.difficultyLevel) {
                3 -> 10f
                2 -> 12f
                else -> 15f
            }
            val fraction = (viewModel.timeRemaining / maxDur).coerceIn(0f, 1f)
            val animatedFraction by animateFloatAsState(
                targetValue = fraction,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "time_fraction"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(18.dp)
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .background(Color(0xFF49454F), RoundedCornerShape(10.dp))
                    .padding(2.dp)
                    .clip(RoundedCornerShape(8.dp))
            ) {
                if (animatedFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFraction)
                            .background(
                                if (isLowTime) {
                                    Brush.horizontalGradient(listOf(Color.Red, Color(0xFF8B0000)))
                                } else {
                                    Brush.horizontalGradient(listOf(GeoPrimary, GeoDeepPurple))
                                }
                            )
                    )
                }
            }
        }

        // ACTIVE QUESTION RENDER PANEL (Sleek Geometric [32px] Surface Bezel)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(min = 180.dp)
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(32.dp))
                .background(GeoSurface, RoundedCornerShape(32.dp))
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Sector label + Difficulty pill (Deep violet container with Lavender tag)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(GeoDeepPurple)
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "SECTOR: ${viewModel.selectedRegion} | LEVEL ${viewModel.difficultyLevel}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GeoPrimary
                )
            }

            if (currentQuest != null) {
                if (currentQuest.region == "FLAGS") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "What country flag is this?",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = Color.LightGray,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = currentQuest.questionText,
                        fontSize = 90.sp,
                        textAlign = TextAlign.Center,
                        style = TextStyle(
                            color = Color.White,
                            fontFamily = FontFamily.Default,
                            lineHeight = 120.sp,
                            platformStyle = PlatformTextStyle(includeFontPadding = true)
                        ),
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        modifier = Modifier.padding(top = 12.dp, bottom = 12.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = currentQuest.questionText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = Color.White,
                        lineHeight = 26.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }

        // --- CORE CHOICES (MULTIPLE CHOICES GRID WITH TACTILE RETRO KEYS) ---
        Spacer(modifier = Modifier.height(12.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            viewModel.options.forEachIndexed { index, option ->
                val isDisabled = viewModel.disabledOptionIndices.contains(index)
                
                // Highlight states
                val isSelected = viewModel.selectedOptionIndex == index
                val correctIdx = currentQuest?.correctAnswerIndex ?: -1
                val isCorrectAnswer = index == correctIdx
                
                // Set layout colors based on tactile palette
                val (primaryKeyColor, depthColor, optionTextColor) = when {
                    viewModel.answerSettled && isCorrectAnswer -> 
                        Triple(GeoSecondary, Color(0xFF007A3E), GeoDarkText) // Laser correct green
                    viewModel.answerSettled && isSelected && !isCorrectAnswer -> 
                        Triple(Color(0xFFFF007F), Color(0xFF8B0043), Color.White) // Neon errors pink
                    isSelected -> 
                        Triple(GeoPrimary, GeoDeepPurple, GeoDeepPurple) // Highlighted lavender key
                    isDisabled -> 
                        Triple(Color.DarkGray.copy(alpha = 0.2f), Color.Black.copy(alpha = 0.3f), Color.Gray) // Excluded choices
                    else -> 
                        Triple(GeoTertiary, GeoOutline, GeoDarkText) // Standard off-white tactile option
                }

                GeoChunkyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerHapticFeedback(context)
                        viewModel.selectOption(index)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    enabled = !viewModel.answerSettled && !isDisabled,
                    primaryColor = primaryKeyColor,
                    depthColor = depthColor
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${index + 1}]  $option",
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            color = optionTextColor,
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                        
                        // Icon indicators
                        if (viewModel.answerSettled && !isDisabled) {
                            if (isCorrectAnswer) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Correct",
                                    tint = optionTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Wrong",
                                    tint = optionTextColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- TRIVIA INFO CARD: Shows fun educational facts on answers ---
        AnimatedVisibility(
            visible = viewModel.answerSettled,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                colors = CardDefaults.cardColors(containerColor = GeoSurface),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "📖 EDUCATION DATA LOG",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = currentQuest?.funFact ?: "Analyzing geographic coordinates...",
                        fontSize = 12.sp,
                        color = Color.LightGray,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- ARCADE POWERUP BAR (Bezel capsule housing tactile switches) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                .background(GeoFooter, RoundedCornerShape(24.dp))
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Powerup 1: CLOCK FREEZE
            val usedFreeze = viewModel.usedPowerUps.contains(GameViewModel.PowerUpType.FREEZE)
            val freezeEnabled = !usedFreeze && !viewModel.answerSettled
            Box(modifier = Modifier.weight(1f)) {
                GeoChunkyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerHapticFeedback(context)
                        viewModel.usePowerUp(GameViewModel.PowerUpType.FREEZE)
                    },
                    enabled = freezeEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    primaryColor = if (freezeEnabled) GeoPrimary else Color.DarkGray.copy(alpha = 0.15f),
                    depthColor = if (freezeEnabled) GeoDeepPurple else Color.Black.copy(alpha = 0.3f)
                ) {
                    Text(
                        text = "❄️ FREEZE",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (freezeEnabled) GeoDeepPurple else Color.Gray
                    )
                }
            }

            // Powerup 2: 50% CUT
            val used5050 = viewModel.usedPowerUps.contains(GameViewModel.PowerUpType.FIFTY_FIFTY)
            val fiftyEnabled = !used5050 && !viewModel.answerSettled
            Box(modifier = Modifier.weight(1f)) {
                GeoChunkyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerHapticFeedback(context)
                        viewModel.usePowerUp(GameViewModel.PowerUpType.FIFTY_FIFTY)
                    },
                    enabled = fiftyEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    primaryColor = if (fiftyEnabled) GeoSecondary else Color.DarkGray.copy(alpha = 0.15f),
                    depthColor = if (fiftyEnabled) Color(0xFF007A3E) else Color.Black.copy(alpha = 0.3f)
                ) {
                    Text(
                        text = "✨ 50% CUT",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (fiftyEnabled) GeoDarkText else Color.Gray
                    )
                }
            }

            // Powerup 3: DOUBLE POINTS
            val usedDouble = viewModel.usedPowerUps.contains(GameViewModel.PowerUpType.DOUBLE_POINTS)
            val doubleEnabled = !usedDouble && !viewModel.answerSettled
            Box(modifier = Modifier.weight(1f)) {
                GeoChunkyButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        triggerHapticFeedback(context)
                        viewModel.usePowerUp(GameViewModel.PowerUpType.DOUBLE_POINTS)
                    },
                    enabled = doubleEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    primaryColor = if (doubleEnabled) GeoPrimary else Color.DarkGray.copy(alpha = 0.15f),
                    depthColor = if (doubleEnabled) GeoDeepPurple else Color.Black.copy(alpha = 0.3f)
                ) {
                    Text(
                        text = "⚡ MULTIPLY",
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = if (doubleEnabled) GeoDeepPurple else Color.Gray
                    )
                }
            }
        }
    }
}


// --- SCREEN 3: GAME OVER / CHALLENGER SCREEN ---
@Composable
fun GameOverScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val rawHaptic = LocalHapticFeedback.current
    val haptic = remember(rawHaptic) {
        object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                try {
                    rawHaptic.performHapticFeedback(hapticFeedbackType)
                } catch (e: Throwable) {
                    // Safe fallback
                }
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "game_over_pulse")
    val textAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flash_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // --- GAME OVER FLASHING HEADER ---
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "GAME OVER",
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary.copy(alpha = textAlpha),
                style = LocalTextStyle.current.copy(
                    shadow = Shadow(
                        color = MaterialTheme.colorScheme.primary,
                        offset = Offset(2f, 2f),
                        blurRadius = 10f
                    )
                ),
                fontFamily = FontFamily.SansSerif,
                letterSpacing = 4.sp,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            
            Text(
                text = "COORDINATE FEED ENCRYPTED",
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                color = Color.Gray,
                letterSpacing = 2.sp
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // PLAYER STATISTICS BEZEL
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = GeoSurface),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "PILOT LOG SUMMARY: [${viewModel.nickname}]",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("FINAL SCORE:", fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color.LightGray)
                    Text(
                        String.format("%05d", viewModel.score),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Divider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("REGION TRAVERSED:", fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color.LightGray)
                    Text(
                        text = viewModel.selectedRegion,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Divider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp, modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MAX LEVEL REACHED:", fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Color.LightGray)
                    Text(
                        text = when (viewModel.difficultyLevel) {
                            3 -> "DIFFICULTY 3 [💀]"
                            2 -> "DIFFICULTY 2 [💥]"
                            else -> "DIFFICULTY 1 [👾]"
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- GEOTRON 9000 CHALLENGER TERMINAL (Gemini Live Engine Response) ---
        Text(
            text = "--- GEOTRON 9000 CHALLENGER TRANSMISSION ---",
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                .height(140.dp),
            colors = CardDefaults.cardColors(containerColor = GeoFooter),
            shape = RoundedCornerShape(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (viewModel.isCommentsLoading) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "POLLING SATELLITE COMMS...",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    Text(
                        text = viewModel.commentsGeotron,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.secondary,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Start,
                        lineHeight = 18.sp,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- ACTION BUTTON PANEL ---
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Integrated Tactical Score Logging System
            if (!viewModel.isScoreLogged) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = GeoSurface),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "🏅 ARCHIVE RETRO SCORE",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Spacer(modifier = Modifier.height(10.dp))
                        
                        var entryNickname by remember { mutableStateOf(viewModel.nickname) }
                        
                        OutlinedTextField(
                            value = entryNickname,
                            onValueChange = {
                                val sanitized = it.uppercase().replace(Regex("[^A-Z]"), "")
                                if (sanitized.length <= 4) {
                                    entryNickname = sanitized
                                }
                            },
                            label = { Text("PILOT MONIKER", fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = MaterialTheme.colorScheme.secondary) },
                            modifier = Modifier.fillMaxWidth(0.81f),
                            textStyle = LocalTextStyle.current.copy(
                                textAlign = TextAlign.Center,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White
                            ),
                            singleLine = true
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        GeoChunkyButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                triggerHapticFeedback(context)
                                viewModel.logScoreDirectly(entryNickname)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            primaryColor = MaterialTheme.colorScheme.secondary,
                            depthColor = Color(0xFF007A3E)
                        ) {
                            Text(
                                text = "LOG HIGH SCORE 💾",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = GeoDarkText
                            )
                        }
                    }
                }
            } else {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, GeoSecondary, RoundedCornerShape(24.dp)),
                    colors = CardDefaults.cardColors(containerColor = GeoSurface),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🎉 SCORE CHRONICLED IN DATABASE!",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = GeoSecondary
                        )
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.weight(1f)) {
                    GeoChunkyButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            triggerHapticFeedback(context)
                            viewModel.startGame()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        primaryColor = MaterialTheme.colorScheme.primary,
                        depthColor = GeoDeepPurple
                    ) {
                        Text(
                            text = "TRY AGAIN",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = GeoDeepPurple
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    GeoChunkyButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            triggerHapticFeedback(context)
                            viewModel.exitToMenu()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp),
                        primaryColor = MaterialTheme.colorScheme.surface,
                        depthColor = MaterialTheme.colorScheme.outline
                    ) {
                        Text(
                            text = "EXIT CABINET",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}


// --- SCREEN 4: LEADERBOARD SCREEN ---
@Composable
fun LeaderboardScreen(viewModel: GameViewModel) {
    val context = LocalContext.current
    val rawHaptic = LocalHapticFeedback.current
    val haptic = remember(rawHaptic) {
        object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: androidx.compose.ui.hapticfeedback.HapticFeedbackType) {
                try {
                    rawHaptic.performHapticFeedback(hapticFeedbackType)
                } catch (e: Throwable) {
                    // Safe fallback
                }
            }
        }
    }
    val highScoresList by viewModel.highScores.collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedLeaderboardRegion by remember { mutableStateOf("GLOBAL") }

    val filteredScores = remember(highScoresList, selectedLeaderboardRegion) {
        if (selectedLeaderboardRegion == "GLOBAL") {
            highScoresList
        } else {
            highScoresList.filter { it.region == selectedLeaderboardRegion }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // HEADER WITH BACK SWITCH
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    triggerHapticFeedback(context)
                    viewModel.exitToMenu()
                },
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(GeoSurface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .size(42.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back icon",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = if (selectedLeaderboardRegion == "GLOBAL") "GLOBAL RANKINGS" else "$selectedLeaderboardRegion STANDINGS",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // HORIZONTAL SCROLLING ARCADE SECTION SWITCHES
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val regions = listOf("GLOBAL", "EUROPE", "ASIA", "AMERICAS", "AFRICA", "FLAGS")
            regions.forEach { reg ->
                val isSelected = selectedLeaderboardRegion == reg
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                            else GeoSurface
                        )
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            triggerHapticFeedback(context)
                            selectedLeaderboardRegion = reg
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = reg,
                        fontFamily = FontFamily.Monospace,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.LightGray,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // LEADERBOARD CONTAINER BEZEL (Geometric Surface of [32px] with outline)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(32.dp)),
            colors = CardDefaults.cardColors(containerColor = GeoSurface),
            shape = RoundedCornerShape(32.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Table Columns Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("RANK / HERO", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.5f))
                    Text("ZONE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                    Text("HIGH SCORE", fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f), textAlign = TextAlign.End)
                }

                Divider(color = MaterialTheme.colorScheme.outline, thickness = 2.dp)

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredScores.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "NO HIGH SCORE LOGS FOUND.",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = Color.DarkGray
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(filteredScores) { index, item ->
                            val rankStr = String.format("%02d", index + 1)
                            val isTopPlayer = index == 0
                            val rowColor = when (index) {
                                0 -> GeoSecondary // Laser Neon Green
                                1 -> GeoPrimary   // Lavender
                                2 -> GeoPrimary.copy(alpha = 0.8f)
                                else -> Color.LightGray
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isTopPlayer) Color.White.copy(alpha = 0.04f) else Color.Transparent)
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Rank & Nick
                                Text(
                                    text = "#$rankStr  ${item.nickname}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = rowColor,
                                    modifier = Modifier.weight(1.5f)
                                )

                                // Zone / Region
                                Text(
                                    text = item.region,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = Color.LightGray,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center
                                )

                                // Final score
                                Text(
                                    text = String.format("%05d", item.score),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = rowColor,
                                    modifier = Modifier.weight(1.2f),
                                    textAlign = TextAlign.End
                                )
                            }
                            Divider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), thickness = 1.dp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Actions Bottom Panel (Physical 3D Chunky Back Switch)
        GeoChunkyButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                triggerHapticFeedback(context)
                viewModel.exitToMenu()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            primaryColor = MaterialTheme.colorScheme.primary,
            depthColor = GeoDeepPurple
        ) {
            Text(
                text = "< BACK TO MAIN SCREEN",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                color = GeoDeepPurple
            )
        }
    }
}
