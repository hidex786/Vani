package com.example.ui

import android.app.Activity
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tts.PacerStatus
import com.example.tts.VoiceRegistry
import com.example.tts.WritingAssistHelper
import com.example.ui.components.AddTextSheet
import com.example.ui.components.AvatarSelectorChipsRow
import com.example.ui.components.AvatarSpeaker
import com.example.ui.components.AvatarSquareBox
import com.example.ui.components.HindiQuestionsDialog
import com.example.ui.components.LibraryView
import com.example.ui.components.PacerQuickControlBar
import com.example.ui.components.TextReaderView
import com.example.ui.components.ThreeBoxesDisplay
import com.example.ui.components.VoiceModelSelectorCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ColorPalette
import com.example.ui.theme.ThemeManager
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranscriptionScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val transcriptions by viewModel.transcriptions.collectAsState()
    val selectedItem by viewModel.selectedItem.collectAsState()
    val pacerStatus by viewModel.pacer.status.collectAsState()
    val pacerSettings by viewModel.pacer.settings.collectAsState()
    val currentVoiceModel by viewModel.pacer.currentVoiceModel.collectAsState()
    val showNewItemSheet by viewModel.showNewItemSheet.collectAsState()
    val readerFontSize by viewModel.readerFontSize.collectAsState()
    val currentThemeMode by ThemeManager.themeMode.collectAsState()
    val currentColorPalette by ThemeManager.colorPalette.collectAsState()
    val selectedAvatarType by viewModel.selectedAvatarType.collectAsState()

    val hindiQuizResult by viewModel.hindiQuizResult.collectAsState()
    val isLoadingQuestions by viewModel.isLoadingQuestions.collectAsState()
    val showQuestionsDialog by viewModel.showQuestionsDialog.collectAsState()

    // Fully reactive chunk states so Previous, Present, and Future text boxes update automatically
    val currentChunkIdx by viewModel.pacer.currentChunkIndexFlow.collectAsState()
    val allChunks by viewModel.pacer.chunksFlow.collectAsState()
    val speakingCharIndex by viewModel.pacer.speakingCharIndex.collectAsState()
    val speakingCharRange by viewModel.pacer.speakingCharRange.collectAsState()

    val currentChunk = allChunks.getOrNull(currentChunkIdx)
    val previousChunk = if (currentChunkIdx > 0) allChunks.getOrNull(currentChunkIdx - 1) else null
    val nextChunk = if (currentChunkIdx < allChunks.size - 1) allChunks.getOrNull(currentChunkIdx + 1) else null

    val context = LocalContext.current
    val activity = context as? Activity

    // Writing Assist: Keep screen awake during dictation practice
    LaunchedEffect(pacerSettings.keepScreenAwake) {
        WritingAssistHelper.setKeepScreenOn(activity, pacerSettings.keepScreenAwake)
    }

    val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Navigation Tabs: 0 = Dictation Player, 1 = Settings, 2 = Library & Appearance
    var selectedTab by remember { mutableIntStateOf(0) }
    var showApkDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("transcription_screen_scaffold"),
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Transcription Pacer",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = when (selectedTab) {
                                0 -> "Speech & Dictation Practice"
                                1 -> "Pace, Pauses & Audio Settings"
                                else -> "Offline Library & Themes"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                    }
                },
                actions = {
                    // APK Direct Download helper
                    IconButton(
                        onClick = { showApkDialog = true },
                        modifier = Modifier.testTag("apk_info_button")
                    ) {
                        Text("APK", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }

                    // Quick Dark / Light Mode Toggle
                    IconButton(
                        onClick = {
                            val nextMode = when (currentThemeMode) {
                                ThemeMode.DARK -> ThemeMode.LIGHT
                                ThemeMode.LIGHT -> ThemeMode.DARK
                                ThemeMode.SYSTEM -> ThemeMode.DARK
                            }
                            ThemeManager.setThemeMode(nextMode)
                        },
                        modifier = Modifier.testTag("theme_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (currentThemeMode == ThemeMode.DARK) AppIcons.LightMode else AppIcons.DarkMode,
                            contentDescription = "Toggle Dark/Light mode"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
                    label = { Text("Dictation", fontSize = 11.sp) },
                    modifier = Modifier.testTag("tab_player")
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text("Settings", fontSize = 11.sp) },
                    modifier = Modifier.testTag("tab_settings")
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(AppIcons.LibraryBooks, contentDescription = null) },
                    label = { Text("Library (${transcriptions.size})", fontSize = 11.sp) },
                    modifier = Modifier.testTag("tab_library")
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 2) {
                ExtendedFloatingActionButton(
                    onClick = { viewModel.setShowNewItemSheet(true) },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add Text") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_text")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                // TAB 0: DICTATION PRACTICE (Three Boxes, Spoken Letter Highlighting, Play/Pause/Replay & Teacher Model)
                0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Title bar showing current text title & language
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedItem?.title ?: "Select a text from Library",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "${selectedItem?.wordCount ?: 0} words • ${if (selectedItem?.isHindi == true) "हिंदी Devanagari" else "English"} • 100% Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 10.sp
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    Text(
                                        text = if (allChunks.isNotEmpty()) {
                                            "${currentChunkIdx + 1}/${allChunks.size}"
                                        } else "0/0",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Unified Master Dictation Stage:
                        // Top: Previous Words Box & Next Words Box (Above!)
                        // Core: Original Anime Avatar Square Box on the side & Beside it the Present Spoken Text Box!
                        // Base: Integrated Playback Bar (Prev, Replay, Play/Pause, Next, +3s)
                        // Result: Text Box, Avatar, and Playback buttons ALL show at once in the viewport!
                        ThreeBoxesDisplay(
                            previousChunk = previousChunk,
                            currentChunk = currentChunk,
                            nextChunk = nextChunk,
                            currentChunkIndex = currentChunkIdx,
                            totalChunks = allChunks.size,
                            status = pacerStatus,
                            activeVoiceModel = currentVoiceModel,
                            selectedAvatarType = selectedAvatarType,
                            speechRate = pacerSettings.speechRate,
                            showAvatar = pacerSettings.showAvatar,
                            showSoundWaveVisualizer = pacerSettings.showSoundWaveVisualizer,
                            onAvatarClick = {
                                // Cycle to next anime avatar on tap
                                val allAvatars = com.example.tts.AvatarRegistry.avatars
                                val currentIdx = allAvatars.indexOfFirst { it.characterType == selectedAvatarType }
                                val nextAvatar = allAvatars[(currentIdx + 1) % allAvatars.size]
                                viewModel.selectAvatarType(nextAvatar.characterType)
                            },
                            onToggleAvatar = {
                                viewModel.updateCurrentSettings(showAvatar = !pacerSettings.showAvatar)
                            },
                            onToggleSoundWaveVisualizer = {
                                viewModel.updateCurrentSettings(showSoundWaveVisualizer = !pacerSettings.showSoundWaveVisualizer)
                            },
                            speakingCharIndex = speakingCharIndex,
                            speakingCharRange = speakingCharRange,
                            onRepeatChunk = { viewModel.pacer.repeatCurrentChunk() },
                            onAddExtraPause = { seconds -> viewModel.addExtraPause(seconds) },
                            onPreviousBoxClick = { viewModel.pacer.prevChunk() },
                            onNextBoxClick = { viewModel.pacer.nextChunk() },
                            onTogglePlayPause = { viewModel.pacer.togglePlayPause() },
                            onSpeedCycle = {
                                val rates = listOf(0.8f, 1.0f, 1.2f, 1.5f)
                                val currentRate = pacerSettings.speechRate
                                val nextRate = rates[(rates.indexOfFirst { Math.abs(it - currentRate) < 0.1f } + 1) % rates.size]
                                viewModel.updateCurrentSettings(speechRate = nextRate)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Active Speaking Character Voice & Personality Indicator
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("character_voice_badge")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = currentVoiceModel.flagEmoji,
                                        fontSize = 15.sp
                                    )
                                    Column {
                                        Text(
                                            text = "Voice: ${currentVoiceModel.name}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 11.5.sp
                                        )
                                        Text(
                                            text = currentVoiceModel.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "${currentVoiceModel.gender} • ${String.format(java.util.Locale.US, "%.1f", pacerSettings.speechRate)}x",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 9.5.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Teacher selector strip
                        AvatarSelectorChipsRow(
                            selectedAvatar = selectedAvatarType,
                            onSelectAvatar = { type -> viewModel.selectAvatarType(type) },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Feature: Line-by-Line Hindi Question Generator ("कौन", "कहाँ", "कब", "कितने", "क्या", "क्यों")
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { viewModel.generateQuestionsForCurrent() }
                                .testTag("btn_create_hindi_questions"),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("📝", fontSize = 20.sp)
                                    Column {
                                        Text(
                                            text = "पाठ से हिन्दी प्रश्नोत्तरी बनाएं (Generate Hindi Questions)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "हर पंक्ति से 'कौन', 'कहाँ', 'कब', 'कितने', 'क्या' और 'क्यों' पर प्रश्न",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                            fontSize = 10.sp
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "प्रश्न देखें ✨",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // Quick Dictation Controls: Words vs Sentence (Full Stop), Structure Announcements, In-Line Pause & Accent
                        PacerQuickControlBar(
                            settings = pacerSettings,
                            activeVoiceModel = currentVoiceModel,
                            onToggleReadTillFullStop = { isSentence ->
                                viewModel.updateCurrentSettings(readTillFullStop = isSentence)
                            },
                            onToggleAnnounceStructure = { announce ->
                                viewModel.updateCurrentSettings(announceStructure = announce)
                            },
                            onCycleInLinePause = { pauseSec ->
                                viewModel.updateCurrentSettings(inChunkPunctuationPauseSeconds = pauseSec)
                            },
                            onCycleAccent = {
                                val nextAccent = when (pacerSettings.accentPreference) {
                                    "auto" -> "hi_in"
                                    "hi_in" -> "en_in"
                                    "en_in" -> "en_gb"
                                    "en_gb" -> "en_us"
                                    else -> "auto"
                                }
                                viewModel.updateCurrentSettings(accentPreference = nextAccent)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Teacher Speech Model Selector Card (Guru Ji, Sharma Madam, Steno Examiner, Prof. Raman, Kavya Didi)
                        VoiceModelSelectorCard(
                            currentModel = currentVoiceModel,
                            onSelectModel = { model -> viewModel.selectVoiceModel(model) },
                            onPreviewVoice = { model -> viewModel.previewVoice(model) }
                        )

                        // Full Passage Reader (tap any chunk to jump)
                        TextReaderView(
                            chunks = allChunks,
                            currentChunkIndex = currentChunkIdx,
                            fontSizeSp = readerFontSize,
                            onChunkClick = { chunkIdx ->
                                viewModel.pacer.jumpToChunk(chunkIdx)
                            }
                        )

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                // TAB 1: PACER & AUDIO SETTINGS
                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Dictation Pace & Punctuation Pauses",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )

                        // Card: Sentence Mode & Mid-Sentence In-Line Stop ("Read until Full Stop / Purnviram")
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Read until Full Stop / Purnviram (। / .)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Reads entire sentences until a full stop or Hindi purnviram (।) instead of word chunks",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = pacerSettings.readTillFullStop,
                                        onCheckedChange = { viewModel.updateCurrentSettings(readTillFullStop = it) },
                                        modifier = Modifier.testTag("switch_read_till_fullstop")
                                    )
                                }

                                // Mid-Sentence In-Line Stop
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Mid-Sentence In-Line Stop (Writing Pause)",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Pauses briefly at commas, semicolons, and clauses while reading the line so you have time to write",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = if (pacerSettings.inChunkPunctuationPauseSeconds > 0f)
                                                String.format(java.util.Locale.US, "%.1fs", pacerSettings.inChunkPunctuationPauseSeconds)
                                            else "Off",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(start = 8.dp)
                                        )
                                    }
                                    Slider(
                                        value = pacerSettings.inChunkPunctuationPauseSeconds,
                                        onValueChange = { viewModel.updateCurrentSettings(inChunkPunctuationPauseSeconds = it) },
                                        valueRange = 0.0f..3.0f,
                                        steps = 5,
                                        modifier = Modifier.testTag("slider_inline_pause")
                                    )

                                    // Quick preset buttons for in-line pause
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0.0f to "Off", 0.5f to "0.5s", 1.0f to "1.0s", 1.5f to "1.5s", 2.0f to "2.0s").forEach { (sec, label) ->
                                            val isSelected = Math.abs(pacerSettings.inChunkPunctuationPauseSeconds - sec) < 0.15f
                                            Surface(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(30.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable { viewModel.updateCurrentSettings(inChunkPunctuationPauseSeconds = sec) },
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                border = if (isSelected) androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Card: Document Structure Announcements (Headings, POI, Bullets & Numbering)
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Announce Headings, Points, Bullets & Numbers",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Speaks 'Heading' (शीर्षक), 'Point' (पॉइंट), 'Bullet', or 'Number' before reading headings, POI, bullets, and numbered items",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = pacerSettings.announceStructure,
                                        onCheckedChange = { viewModel.updateCurrentSettings(announceStructure = it) },
                                        modifier = Modifier.testTag("switch_announce_structure")
                                    )
                                }

                                // Visual demonstration badges
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        "📌 HEADING" to MaterialTheme.colorScheme.primaryContainer,
                                        "🎯 POINT / POI" to MaterialTheme.colorScheme.tertiaryContainer,
                                        "• BULLET" to MaterialTheme.colorScheme.secondaryContainer,
                                        "🔢 NUMBERING" to MaterialTheme.colorScheme.surfaceVariant
                                    ).forEach { (badgeText, bgColor) ->
                                        Surface(
                                            modifier = Modifier.weight(1f).height(28.dp),
                                            shape = RoundedCornerShape(6.dp),
                                            color = bgColor
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = badgeText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 8.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Card: Voice Accent & Articulation Fidelity
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Column {
                                    Text(
                                        text = "Voice Accent & Pronunciation",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Select your accent preference for reading lines, paragraphs, and words",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                val accentOptions = listOf(
                                    Triple("auto", "${currentVoiceModel.flagEmoji} Auto", "Voice Default"),
                                    Triple("hi_in", "🇮🇳 Indian", "Bilingual HI/EN"),
                                    Triple("en_in", "🇮🇳 Indian EN", "Court/Steno"),
                                    Triple("en_gb", "🇬🇧 British", "UK RP Oliver"),
                                    Triple("en_us", "🇺🇸 American", "US Sarah/David")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    accentOptions.forEach { (code, title, _) ->
                                        val isSelected = pacerSettings.accentPreference == code
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { viewModel.updateCurrentSettings(accentPreference = code) }
                                                .testTag("accent_opt_$code"),
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else androidx.compose.foundation.BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 2.dp)) {
                                                Text(
                                                    text = title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                    fontSize = 9.sp,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Smooth Continuous Prosody",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "Preserves natural human accent cadences and inflection throughout paragraphs",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = pacerSettings.smoothContinuousReading,
                                        onCheckedChange = { viewModel.updateCurrentSettings(smoothContinuousReading = it) }
                                    )
                                }
                            }
                        }

                        // Chunk Size & Min Alphabets
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Words per Chunk (Chunk Size)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("${pacerSettings.chunkSize} words", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.chunkSize.toFloat(),
                                    onValueChange = { viewModel.updateCurrentSettings(chunkSize = it.toInt()) },
                                    valueRange = 1f..15f,
                                    steps = 13
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Min Alphabets per Chunk", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text("${pacerSettings.minAlphabetsPerChunk} chars", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.minAlphabetsPerChunk.toFloat(),
                                    onValueChange = { viewModel.updateCurrentSettings(minAlphabetsPerChunk = it.toInt()) },
                                    valueRange = 0f..60f,
                                    steps = 12
                                )
                            }
                        }

                        // Writing Pause Durations
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Writing Pauses (Writing Time)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Base Writing Pause", style = MaterialTheme.typography.bodySmall)
                                    Text(String.format(java.util.Locale.US, "%.1fs", pacerSettings.pauseSeconds), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.pauseSeconds,
                                    onValueChange = { viewModel.updateCurrentSettings(pauseSeconds = it) },
                                    valueRange = 0.5f..20f
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Full Stop Extra Pause (। / .)", style = MaterialTheme.typography.bodySmall)
                                    Text(String.format(java.util.Locale.US, "+%.1fs", pacerSettings.fullStopPauseSeconds), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.fullStopPauseSeconds,
                                    onValueChange = { viewModel.updateCurrentSettings(fullStopPauseSeconds = it) },
                                    valueRange = 0f..10f
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Comma Extra Pause (,)", style = MaterialTheme.typography.bodySmall)
                                    Text(String.format(java.util.Locale.US, "+%.1fs", pacerSettings.commaPauseSeconds), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.commaPauseSeconds,
                                    onValueChange = { viewModel.updateCurrentSettings(commaPauseSeconds = it) },
                                    valueRange = 0f..5f
                                )

                                // Word Delay Time (delay between individual words inside a chunk)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Word Delay Time", style = MaterialTheme.typography.bodySmall)
                                    Text(String.format(java.util.Locale.US, "%.2fs", pacerSettings.wordDelaySeconds), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.wordDelaySeconds,
                                    onValueChange = { viewModel.updateCurrentSettings(wordDelaySeconds = it) },
                                    valueRange = 0f..1.5f
                                )
                            }
                        }

                        // Audio Pitch & Speech Speed
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Speech Rate & Pitch", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Speech Rate", style = MaterialTheme.typography.bodySmall)
                                    Text(String.format(java.util.Locale.US, "%.2fx", pacerSettings.speechRate), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.speechRate,
                                    onValueChange = { viewModel.updateCurrentSettings(speechRate = it) },
                                    valueRange = 0.6f..2.0f
                                )

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Speech Pitch", style = MaterialTheme.typography.bodySmall)
                                    Text(String.format(java.util.Locale.US, "%.2fx", pacerSettings.speechPitch), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Slider(
                                    value = pacerSettings.speechPitch,
                                    onValueChange = { viewModel.updateCurrentSettings(speechPitch = it) },
                                    valueRange = 0.7f..1.4f
                                )
                            }
                        }

                        // Toggles: Grammar-Aware, Chime, Keep Awake, Say Symbols
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Grammar-Aware Human Prosody", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("Naturally raises pitch for questions and adjusts for full stops", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = pacerSettings.grammarAwareProsody,
                                        onCheckedChange = { viewModel.updateCurrentSettings(grammarAwareProsody = it) }
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Pre-Speech Ready Alert Chime", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("Plays soft ready tone 0.5s before dictation resumes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = pacerSettings.preSpeechChime,
                                        onCheckedChange = { viewModel.updateCurrentSettings(preSpeechChime = it) }
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Keep Screen Awake", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("Prevents display sleep during transcription writing", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = pacerSettings.keepScreenAwake,
                                        onCheckedChange = { viewModel.updateCurrentSettings(keepScreenAwake = it) }
                                    )
                                }

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Speak Punctuation Names (Say Symbols)", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text("Explicitly pronounces 'पूर्ण विराम', 'comma', etc.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = pacerSettings.saySymbols,
                                        onCheckedChange = { viewModel.updateCurrentSettings(saySymbols = it) }
                                    )
                                }
                            }
                        }

                        // Theme & Colour Change (Dark, Light, System)
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Appearance & Theme Colour", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text("Select the app colour theme mode", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val modes = listOf(
                                        Triple(ThemeMode.LIGHT, "Light", AppIcons.LightMode),
                                        Triple(ThemeMode.DARK, "Dark", AppIcons.DarkMode),
                                        Triple(ThemeMode.SYSTEM, "System", Icons.Default.Settings)
                                    )

                                    modes.forEach { (mode, label, icon) ->
                                        val isSelected = currentThemeMode == mode
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                            onClick = { ThemeManager.setThemeMode(mode) }
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(end = 4.dp)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Accent Colour: ${currentColorPalette.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ColorPalette.values().forEach { palette ->
                                        val isSelected = currentColorPalette == palette
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .background(palette.primaryColor)
                                                .border(
                                                    width = if (isSelected) 3.dp else 1.dp,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else palette.secondaryColor.copy(alpha = 0.5f),
                                                    shape = CircleShape
                                                )
                                                .clickable { ThemeManager.setColorPalette(palette) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = AppIcons.Check,
                                                    contentDescription = "Selected colour",
                                                    tint = androidx.compose.ui.graphics.Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Defaults Management: Save current as default for new transcriptions, and apply to all!
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.saveCurrentAsDefault() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Set as Default", fontSize = 12.sp)
                            }

                            FilledTonalButton(
                                onClick = { viewModel.applyDefaultsToAllTranscriptions() },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Apply to All", fontSize = 12.sp)
                            }
                        }

                        // APK Direct Generation Notice & Export Card
                        Card(
                            modifier = Modifier.fillMaxWidth().testTag("card_apk_in_project"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            ),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("📱", fontSize = 18.sp)
                                        Text(
                                            text = "APK Ready in Project Files",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "DOWNLOADABLE",
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                Text(
                                    text = "Since the Export menu does not have a direct APK download option, your APK file has been generated directly into the project files workspace at:",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Text(
                                            text = "📁 ./TranscriptionPacer.apk (Root)",
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "📁 app/TranscriptionPacer.apk (App Module)",
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }

                                Text(
                                    text = "💡 How to Download: In Google AI Studio, open the File Explorer on the left sidebar, right-click on 'TranscriptionPacer.apk' and select 'Download'.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Button(
                                    onClick = { showApkDialog = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("View Download Instructions", fontSize = 12.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }

                // TAB 2: LIBRARY & APPEARANCE
                2 -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LibraryView(
                            items = transcriptions,
                            selectedItemId = selectedItem?.id,
                            onSelectItem = { item ->
                                viewModel.selectTranscription(item)
                                selectedTab = 0 // Switch to player tab
                            },
                            onDeleteItem = { item ->
                                viewModel.deleteTranscription(item)
                            },
                            onAddNewClick = { viewModel.setShowNewItemSheet(true) },
                            onGenerateQuestions = { item ->
                                viewModel.generateQuestions(item.title, item.content)
                            }
                        )
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet: Add Text with Hindi support & quick commands
    if (showNewItemSheet) {
        AddTextSheet(
            sheetState = addSheetState,
            currentVoiceModel = currentVoiceModel,
            defaultSettings = viewModel.defaultSettingsManager.getDefaults(),
            onDismiss = { viewModel.setShowNewItemSheet(false) },
            onSaveTranscription = { title, content, language, chunkSize, minAlphabets, pauseSec, fullStopSec, commaSec, bracketSec, lineBreakSec, saySymbols, sayParagraphChange, splitOnSymbols, wordDelay, inChunkPunctPause, voiceId ->
                viewModel.saveNewTranscription(
                    title = title,
                    content = content,
                    language = language,
                    chunkSize = chunkSize,
                    minAlphabetsPerChunk = minAlphabets,
                    pauseSeconds = pauseSec,
                    fullStopPauseSeconds = fullStopSec,
                    commaPauseSeconds = commaSec,
                    bracketPauseSeconds = bracketSec,
                    lineBreakPauseSeconds = lineBreakSec,
                    saySymbols = saySymbols,
                    sayParagraphChange = sayParagraphChange,
                    splitOnSymbols = splitOnSymbols,
                    wordDelaySeconds = wordDelay,
                    inChunkPunctuationPauseSeconds = inChunkPunctPause,
                    voiceModelId = voiceId
                )
                selectedTab = 0 // Automatically switch to the Dictation tab as requested!
            }
        )
    }

    // Modal Dialog: Hindi Questions Generator & Practice Quiz
    if (showQuestionsDialog) {
        HindiQuestionsDialog(
            sheetData = hindiQuizResult,
            isLoading = isLoadingQuestions,
            onDismiss = { viewModel.setShowQuestionsDialog(false) },
            onRegenerate = { viewModel.generateQuestionsForCurrent() },
            onSpeakText = { text -> viewModel.pacer.speakText(text) }
        )
    }

    // Modal Dialog: APK Download & Direct Project Files Guide
    if (showApkDialog) {
        val clipboardManager = androidx.compose.ui.platform.LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = { showApkDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("📱", fontSize = 24.sp)
                    Text("APK File in Project Files", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Because Google AI Studio's Export menu does not have an APK download option, your APK is generated directly in the project files workspace:",
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 13.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("📁 TranscriptionPacer.apk (Root)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                            Text("📁 app/TranscriptionPacer.apk (App Module)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Text(
                        text = "📥 How to Download:\n1. Check the File Explorer on the left sidebar in AI Studio.\n2. Locate 'TranscriptionPacer.apk'.\n3. Right-click and click 'Download'.\n4. Install directly on your Android phone!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        clipboardManager.setText(androidx.compose.ui.text.AnnotatedString("/TranscriptionPacer.apk"))
                        android.widget.Toast.makeText(context, "Copied APK path to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                        showApkDialog = false
                    }
                ) {
                    Text("Copy Path & Close")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showApkDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

/**
 * Clean, compact playback and chunk control bar.
 */
@Composable
private fun PlayerControlsBar(
    status: PacerStatus,
    hasPrev: Boolean,
    hasNext: Boolean,
    onTogglePlayPause: () -> Unit,
    onPrevChunk: () -> Unit,
    onNextChunk: () -> Unit,
    onRepeatChunk: () -> Unit,
    onAddExtraPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isPlaying = status is PacerStatus.Speaking || status is PacerStatus.Pausing
    val isSpeaking = status is PacerStatus.Speaking

    val infiniteTransition = rememberInfiniteTransition(label = "controls_anim")
    val playPulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isPlaying) 1.06f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "play_pulse"
    )

    Card(
        modifier = modifier.testTag("player_controls_bar"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Previous chunk
            FilledTonalIconButton(
                onClick = onPrevChunk,
                enabled = hasPrev,
                modifier = Modifier.testTag("btn_prev_chunk")
            ) {
                Icon(
                    imageVector = AppIcons.ArrowBack,
                    contentDescription = "Previous chunk"
                )
            }

            // Replay current chunk
            FilledTonalIconButton(
                onClick = onRepeatChunk,
                modifier = Modifier.testTag("btn_replay_chunk")
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Replay present chunk"
                )
            }

            // Main Play / Pause Animated Button (Right below Avatar)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                contentColor = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
                border = if (isPlaying) androidx.compose.foundation.BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)) else null,
                modifier = Modifier
                    .scale(playPulseScale)
                    .height(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onTogglePlayPause() }
                    .testTag("btn_play_pause")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) AppIcons.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause dictation" else "Start dictation",
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isPlaying) "PAUSE" else "PLAY",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            // Next chunk
            FilledTonalIconButton(
                onClick = onNextChunk,
                enabled = hasNext,
                modifier = Modifier.testTag("btn_next_chunk")
            ) {
                Icon(
                    imageVector = AppIcons.ArrowForward,
                    contentDescription = "Next chunk"
                )
            }

            // +3s quick extra writing time
            OutlinedButton(
                onClick = onAddExtraPause,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.height(36.dp).testTag("btn_extra_pause_quick"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("+3s", fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}
