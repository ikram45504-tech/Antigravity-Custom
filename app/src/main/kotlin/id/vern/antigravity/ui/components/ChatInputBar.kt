package id.vern.antigravity.ui.components

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Check
import id.vern.antigravity.voice.LiveVoiceController
import id.vern.antigravity.voice.LiveVoicePhase
import id.vern.antigravity.voice.LiveVoiceUiState
import id.vern.antigravity.voice.TtsAvailabilityStatus
import id.vern.antigravity.voice.VoiceLanguage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.vern.antigravity.R
import id.vern.antigravity.data.AttachedFile
import id.vern.antigravity.data.QueuedMessage
import id.vern.antigravity.data.RunningTask
import id.vern.antigravity.data.RunningSubagent
import id.vern.antigravity.data.SlashAction
import id.vern.antigravity.ui.theme.AntigravityAmber
import id.vern.antigravity.ui.theme.AntigravityBlue
import id.vern.antigravity.ui.theme.AntigravityGreen
import id.vern.antigravity.ui.theme.AntigravityRed
import kotlin.math.cos
import kotlin.math.sin

private val AuroraColorInts = intArrayOf(
    0xFF4285F4.toInt(),
    0xFF8B5CF6.toInt(),
    0xFFEA4335.toInt(),
    0xFFFBBC05.toInt(),
    0xFF34A853.toInt(),
    0xFF24C6DC.toInt(),
    0xFF4285F4.toInt()
)

private val INPUT_SLASH_REGEX = Regex("""(?:^|\s)(/[A-Za-z][A-Za-z0-9_-]*)(?=\s|$)""")
private val INPUT_MENTION_REGEX = Regex("""(?:^|\s)(@[A-Za-z0-9_./-]+)(?=\s|$)""")

private class ChatPromptVisualTransformation(
    private val slashColor: Color,
    private val slashBackground: Color,
    private val mentionColor: Color,
    private val mentionBackground: Color
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (!raw.contains('/') && !raw.contains('@')) {
            return TransformedText(text, OffsetMapping.Identity)
        }
        val styled = buildAnnotatedString {
            append(raw)
            for (match in INPUT_SLASH_REGEX.findAll(raw)) {
                val group = match.groups[1] ?: continue
                addStyle(
                    SpanStyle(
                        color = slashColor,
                        background = slashBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    ),
                    start = group.range.first,
                    end = group.range.last + 1
                )
            }
            for (match in INPUT_MENTION_REGEX.findAll(raw)) {
                val group = match.groups[1] ?: continue
                addStyle(
                    SpanStyle(
                        color = mentionColor,
                        background = mentionBackground,
                        fontWeight = FontWeight.SemiBold
                    ),
                    start = group.range.first,
                    end = group.range.last + 1
                )
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

private data class MentionItem(
    val token: String,
    val descRes: Int,
    val icon: ImageVector,
    val isFile: Boolean = false
)

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatInputBar(
    isExecuting: Boolean,
    selectedModel: String,
    thinkingBudget: String,
    attachedFiles: List<AttachedFile>,
    queuedMessages: List<QueuedMessage> = emptyList(),
    runningTasks: List<RunningTask> = emptyList(),
    runningSubagents: List<RunningSubagent> = emptyList(),
    taskChecklistSteps: List<id.vern.antigravity.data.TaskChecklistStep> = emptyList(),
    onSendMessage: (String) -> Unit,
    onModelSelectorClick: () -> Unit,
    onAttachFileClick: () -> Unit,
    onCapturePhotoClick: () -> Unit = {},
    onRemoveAttachment: (AttachedFile) -> Unit,
    onVoiceInputClick: (() -> Unit)? = null,
    onStopExecution: () -> Unit = {},
    onProcessQueuedMessageNow: (String) -> Unit = {},
    onEditQueuedMessage: (String) -> QueuedMessage? = { null },
    onRemoveQueuedMessage: (String) -> Unit = {},
    onStopTask: (String) -> Unit = {},
    onTaskClick: (RunningTask) -> Unit = {},
    onSubagentClick: (RunningSubagent) -> Unit = {},
    onStopSubagent: (String) -> Unit = {},
    onGetWorkspaceFiles: (String) -> List<String> = { emptyList() },
    slashActions: List<SlashAction> = emptyList(),
    onSlashMenuOpened: () -> Unit = {},
    externalInputText: String? = null,
    onExternalInputTextConsumed: () -> Unit = {},
    securityPreset: String = "Turbo",
    onSecurityPresetChange: (String) -> Unit = {},
    liveVoiceState: LiveVoiceUiState = LiveVoiceUiState(),
    onToggleLiveVoice: () -> Unit = {},
    onToggleLiveVoiceMute: () -> Unit = {},
    onSkipLiveVoiceSpeaking: () -> Unit = {},
    onRetryLiveVoice: () -> Unit = {},
    voiceLanguage: VoiceLanguage = VoiceLanguage.AUTO,
    onVoiceLanguageChange: (VoiceLanguage) -> Unit = {},
    onToggleVoiceReplyInLanguage: (Boolean) -> Unit = {},
    onVoiceSpeechRateChange: (Float) -> Unit = {},
    voiceOnlyMode: Boolean = true,
    onToggleVoiceOnlyMode: (Boolean) -> Unit = {},
    showGeminiLiveButton: Boolean = true,
    showSpeechToTextButton: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputFieldValue by remember { mutableStateOf(TextFieldValue("")) }
    val inputText = inputFieldValue.text
    var showAttachMenu by remember { mutableStateOf(false) }
    var showModeMenu by remember { mutableStateOf(false) }
    var isQueuedExpanded by remember { mutableStateOf(true) }
    var isTaskRunningExpanded by remember { mutableStateOf(true) }
    var isSubagentRunningExpanded by remember { mutableStateOf(true) }
    var isChecklistExpanded by remember { mutableStateOf(true) }

    fun setInputTextWithCursorAtEnd(text: String) {
        inputFieldValue = TextFieldValue(
            text = text,
            selection = TextRange(text.length)
        )
    }

    LaunchedEffect(externalInputText) {
        if (!externalInputText.isNullOrBlank()) {
            setInputTextWithCursorAtEnd(externalInputText)
            onExternalInputTextConsumed()
        }
    }

    val rotationDegrees: Float
    val pulseGlow: Float
    if (isExecuting) {
        val infiniteTransition = rememberInfiniteTransition(label = "AgentCardAurora")
        rotationDegrees = infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "AuroraRotation"
        ).value
        pulseGlow = infiniteTransition.animateFloat(
            initialValue = 0.88f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "AuroraPulse"
        ).value
    } else {
        rotationDegrees = 0f
        pulseGlow = 1f
    }

    val rotationMatrix = remember { android.graphics.Matrix() }
    val borderStrokePaint = remember {
        Paint().apply {
            asFrameworkPaint().apply {
                isAntiAlias = true
                style = android.graphics.Paint.Style.STROKE
            }
        }
    }

    val voicePrompt = stringResource(R.string.chat_voice_prompt)
    val voiceUnavailableMsg = stringResource(R.string.chat_voice_unavailable, "")

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spokenText.isNullOrBlank()) {
                val updated = if (inputText.isBlank()) spokenText else "$inputText $spokenText"
                setInputTextWithCursorAtEnd(updated)
            }
        }
    }

    val atIndex = inputText.lastIndexOf('@')
    val showMentions = atIndex >= 0 &&
        (atIndex == 0 || inputText[atIndex - 1].isWhitespace()) &&
        !inputText.substring(atIndex + 1).contains(' ') &&
        !inputText.substring(atIndex + 1).contains('\n')
    val atQuery = if (showMentions) inputText.substring(atIndex + 1).lowercase() else ""

    val slashIndex = inputText.lastIndexOf('/')
    val showActions = !showMentions && slashIndex >= 0 &&
        (slashIndex == 0 || inputText[slashIndex - 1].isWhitespace()) &&
        !inputText.substring(slashIndex + 1).contains(' ') &&
        !inputText.substring(slashIndex + 1).contains('\n')
    val slashQuery = if (showActions) inputText.substring(slashIndex + 1).lowercase() else ""

    LaunchedEffect(showActions) {
        if (showActions) onSlashMenuOpened()
    }

    val defaultMentions = listOf(
        MentionItem("workspace", R.string.chat_mention_workspace, Icons.Default.Folder),
        MentionItem("terminal", R.string.chat_mention_terminal, Icons.Default.Terminal),
        MentionItem("git", R.string.chat_mention_git, Icons.Default.History)
    )

    Column(modifier = modifier) {

        AnimatedVisibility(visible = showMentions) {
            val matchingBuiltins = defaultMentions.filter { it.token.contains(atQuery) }
            val matchingFiles = remember(atQuery) {
                onGetWorkspaceFiles(atQuery).take(8).map { path ->
                    MentionItem(path, R.string.chat_mention_file, Icons.Default.Description, isFile = true)
                }
            }
            val allMentions = matchingBuiltins + matchingFiles

            if (allMentions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    tonalElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(
                            text = stringResource(R.string.chat_mentions_header),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                        )
                        LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                            items(allMentions, key = { it.token }) { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val prefix = inputText.substring(0, atIndex)
                                            setInputTextWithCursorAtEnd("$prefix@${item.token} ")
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    if (item.isFile) {
                                        FileBadge(fileName = item.token)
                                    } else {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "@${item.token}",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontFamily = if (item.isFile) FontFamily.Monospace else FontFamily.Default
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = stringResource(item.descRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showActions) {
            val matchingActions = slashActions.filter { it.cmd.contains(slashQuery, ignoreCase = true) }
            if (slashActions.isEmpty() || matchingActions.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                    tonalElevation = 4.dp
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        if (slashActions.isEmpty()) {
                            Text(
                                text = stringResource(R.string.chat_actions_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 200.dp)) {
                                items(matchingActions, key = { "cli-${it.cmd}" }) { item ->
                                    SlashActionRow(
                                        item = item,
                                        onPick = {
                                            val prefix = inputText.substring(0, slashIndex)
                                            setInputTextWithCursorAtEnd("$prefix/${item.cmd} ")
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = liveVoiceState.active) {
            var showVoiceLangMenu by remember { mutableStateOf(false) }
            val phaseLabel = when (liveVoiceState.phase) {
                LiveVoicePhase.LISTENING -> stringResource(R.string.chat_live_voice_listening)
                LiveVoicePhase.THINKING -> stringResource(R.string.chat_live_voice_thinking)
                LiveVoicePhase.SPEAKING -> stringResource(R.string.chat_live_voice_speaking)
                LiveVoicePhase.PAUSED -> stringResource(R.string.chat_live_voice_paused)
                LiveVoicePhase.ERROR -> liveVoiceState.statusDetail.ifBlank { "Voice Error" }
                LiveVoicePhase.IDLE -> ""
            }
            val phaseColor = when (liveVoiceState.phase) {
                LiveVoicePhase.LISTENING -> AntigravityBlue
                LiveVoicePhase.SPEAKING -> AntigravityGreen
                LiveVoicePhase.THINKING -> AntigravityAmber
                LiveVoicePhase.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
                LiveVoicePhase.ERROR -> AntigravityRed
                LiveVoicePhase.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val orbScale = if (
                liveVoiceState.phase == LiveVoicePhase.LISTENING ||
                liveVoiceState.phase == LiveVoicePhase.SPEAKING
            ) pulseGlow else 1f
            val nextRate = when {
                liveVoiceState.speechRate < 0.90f -> 0.95f
                liveVoiceState.speechRate < 1.05f -> 1.15f
                else -> 0.85f
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .border(1.2.dp, phaseColor.copy(alpha = 0.55f), RoundedCornerShape(18.dp)),
                tonalElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .scale(orbScale)
                                .clip(CircleShape)
                                .background(phaseColor.copy(alpha = 0.16f))
                                .border(1.dp, phaseColor.copy(alpha = 0.45f), CircleShape)
                                .clickable {
                                    when (liveVoiceState.phase) {
                                        LiveVoicePhase.SPEAKING -> onSkipLiveVoiceSpeaking()
                                        LiveVoicePhase.ERROR, LiveVoicePhase.PAUSED -> onRetryLiveVoice()
                                        else -> onToggleLiveVoiceMute()
                                    }
                                }
                        ) {
                            Icon(
                                imageVector = when (liveVoiceState.phase) {
                                    LiveVoicePhase.SPEAKING -> Icons.AutoMirrored.Filled.VolumeUp
                                    LiveVoicePhase.PAUSED -> Icons.Default.MicOff
                                    LiveVoicePhase.ERROR -> Icons.Default.Refresh
                                    else -> Icons.Default.GraphicEq
                                },
                                contentDescription = null,
                                tint = phaseColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = phaseLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = phaseColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (liveVoiceState.activeVoiceLabel.isNotBlank() &&
                                    liveVoiceState.ttsAvailability == TtsAvailabilityStatus.READY
                                ) {
                                    Text(
                                        text = "• ${liveVoiceState.activeVoiceLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            val subtitleText = when {
                                liveVoiceState.partialTranscript.isNotBlank() -> liveVoiceState.partialTranscript
                                liveVoiceState.phase == LiveVoicePhase.SPEAKING && liveVoiceState.lastSpokenText.isNotBlank() ->
                                    liveVoiceState.lastSpokenText
                                liveVoiceState.phase == LiveVoicePhase.LISTENING ->
                                    stringResource(R.string.chat_live_voice_speak_now)
                                else -> ""
                            }
                            if (subtitleText.isNotBlank()) {
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (liveVoiceState.phase == LiveVoicePhase.ERROR) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AntigravityBlue.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clickable { onRetryLiveVoice() }
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_live_voice_retry),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AntigravityBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        } else if (liveVoiceState.phase == LiveVoicePhase.SPEAKING) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clickable { onSkipLiveVoiceSpeaking() }
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_live_voice_skip),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onToggleLiveVoiceMute,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (liveVoiceState.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = null,
                                tint = if (liveVoiceState.isMuted) AntigravityAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AntigravityRed.copy(alpha = 0.16f),
                            modifier = Modifier.clickable { onToggleLiveVoice() }
                        ) {
                            Text(
                                text = stringResource(R.string.chat_live_voice_end),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = AntigravityRed,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        Box {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                                modifier = Modifier.clickable { showVoiceLangMenu = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Language,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = voiceLanguage.shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            DropdownMenu(
                                expanded = showVoiceLangMenu,
                                onDismissRequest = { showVoiceLangMenu = false },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            ) {
                                VoiceLanguage.entries.forEach { lang ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "${lang.displayName} (${lang.shortLabel})",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        },
                                        trailingIcon = if (lang == voiceLanguage) {
                                            {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            onVoiceLanguageChange(lang)
                                            showVoiceLangMenu = false
                                        }
                                    )
                                }
                            }
                        }

                        if (voiceLanguage.isUrdu) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (liveVoiceState.replyInLanguage) {
                                    AntigravityGreen.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                },
                                modifier = Modifier.clickable {
                                    onToggleVoiceReplyInLanguage(!liveVoiceState.replyInLanguage)
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_live_voice_urdu_reply),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (liveVoiceState.replyInLanguage) AntigravityGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (voiceOnlyMode) {
                                AntigravityBlue.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                            },
                            modifier = Modifier.clickable { onToggleVoiceOnlyMode(!voiceOnlyMode) }
                        ) {
                            Text(
                                text = stringResource(
                                    if (voiceOnlyMode) R.string.chat_live_voice_only_on else R.string.chat_live_voice_only_off
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (voiceOnlyMode) AntigravityBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            modifier = Modifier.clickable { onVoiceSpeechRateChange(nextRate) }
                        ) {
                            Text(
                                text = "${liveVoiceState.speechRate}x",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (voiceLanguage.isUrdu && (
                            liveVoiceState.ttsAvailability == TtsAvailabilityStatus.MISSING_DATA ||
                            liveVoiceState.ttsAvailability == TtsAvailabilityStatus.NOT_SUPPORTED
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AntigravityAmber.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.chat_live_voice_tts_missing),
                                style = MaterialTheme.typography.labelSmall,
                                color = AntigravityAmber,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = AntigravityAmber.copy(alpha = 0.25f),
                                modifier = Modifier.clickable {
                                    LiveVoiceController.openTtsVoiceInstaller(context)
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_live_voice_install_tts),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = queuedMessages.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                            .clickable { isQueuedExpanded = !isQueuedExpanded }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.chat_queued_messages_title),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "${queuedMessages.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.chat_queued_messages_subtitle),
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isQueuedExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.chat_expand_collapse),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isQueuedExpanded) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            queuedMessages.forEach { qm ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = qm.content,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))

                                    IconButton(
                                        onClick = { onProcessQueuedMessageNow(qm.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = stringResource(R.string.chat_queued_btn_process_now),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            val item = onEditQueuedMessage(qm.id)
                                            if (item != null) {
                                                setInputTextWithCursorAtEnd(item.content)
                                            }
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = stringResource(R.string.chat_queued_btn_edit),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { onRemoveQueuedMessage(qm.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.chat_queued_btn_delete),
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = isExecuting && taskChecklistSteps.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val doneCount = taskChecklistSteps.count { it.status == "done" }
                    val failedCount = taskChecklistSteps.count { it.status == "failed" }
                    val skippedCount = taskChecklistSteps.count { it.status == "skipped" }
                    val suffixParts = buildList {
                        if (failedCount > 0) add("$failedCount failed")
                        if (skippedCount > 0) add("$skippedCount skipped")
                    }
                    val suffix = if (suffixParts.isNotEmpty()) " (${suffixParts.joinToString(", ")})" else ""
                    val headerText = "Progress · $doneCount/${taskChecklistSteps.size} steps$suffix"

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { isChecklistExpanded = !isChecklistExpanded }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (isChecklistExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.chat_expand_collapse),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isChecklistExpanded) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            taskChecklistSteps.take(7).forEach { step ->
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    when (step.status) {
                                        "done" -> Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = AntigravityGreen,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        "in_progress" -> CircularProgressIndicator(
                                            modifier = Modifier.size(12.dp),
                                            strokeWidth = 2.dp,
                                            color = AntigravityBlue
                                        )
                                        "failed" -> Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = null,
                                            tint = AntigravityRed,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        else -> Text(
                                            text = if (step.status == "skipped") "–" else "○",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                            modifier = Modifier.width(13.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = step.title,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (step.status == "in_progress") FontWeight.SemiBold else FontWeight.Normal,
                                        color = when (step.status) {
                                            "done", "skipped" -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                            "failed" -> AntigravityRed
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (taskChecklistSteps.size > 7) {
                                Text(
                                    text = "+${taskChecklistSteps.size - 7} more steps",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = runningSubagents.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val subagentCount = runningSubagents.size
                    val headerText = if (subagentCount == 1) {
                        stringResource(R.string.chat_subagent_running, 1)
                    } else {
                        stringResource(R.string.chat_subagents_running, subagentCount)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { isSubagentRunningExpanded = !isSubagentRunningExpanded }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (isSubagentRunningExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.chat_expand_collapse),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isSubagentRunningExpanded) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            runningSubagents.forEach { subagent ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSubagentClick(subagent) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = AntigravityBlue
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = subagent.role.ifEmpty { subagent.typeName.ifEmpty { stringResource(R.string.subagent_default_title) } },
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { onStopSubagent(subagent.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = stringResource(R.string.chat_subagent_stop),
                                            tint = AntigravityRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = runningTasks.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    val taskCount = runningTasks.size
                    val headerText = if (taskCount == 1) {
                        stringResource(R.string.chat_task_running, 1)
                    } else {
                        stringResource(R.string.chat_tasks_running, taskCount)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { isTaskRunningExpanded = !isTaskRunningExpanded }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = headerText,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = if (isTaskRunningExpanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.chat_expand_collapse),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (isTaskRunningExpanded) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            thickness = 0.6.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                        )
                        Column(modifier = Modifier.padding(vertical = 2.dp)) {
                            runningTasks.forEach { task ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onTaskClick(task) }
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(13.dp),
                                        strokeWidth = 2.dp,
                                        color = AntigravityBlue
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = task.command,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = { onStopTask(task.id) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Stop,
                                            contentDescription = stringResource(R.string.chat_task_stop),
                                            tint = AntigravityRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isExecuting) {
                val surfaceColor = MaterialTheme.colorScheme.surfaceContainerHigh
                val isDark = surfaceColor.luminance() < 0.5f
                val baseAlpha = (if (isDark) 0.52f else 0.40f) * 1.25f

                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                Modifier.blur(radius = 24.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded)
                            } else {
                                Modifier
                            }
                        )
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f

                    val rx = (w / 2f) * 0.94f
                    val ry = (h / 2f) * 0.88f
                    val spotRadius = maxOf(h * 0.95f, 65.dp.toPx()) * pulseGlow

                    val glowNodes = listOf(
                        Pair(Color(0xFF4285F4), 0f),
                        Pair(Color(0xFF8B5CF6), 60f),
                        Pair(Color(0xFFEA4335), 120f),
                        Pair(Color(0xFFFBBC05), 180f),
                        Pair(Color(0xFF34A853), 240f),
                        Pair(Color(0xFF24C6DC), 300f)
                    )

                    for ((color, angleOffset) in glowNodes) {
                        val rad = (rotationDegrees + angleOffset) * (Math.PI.toFloat() / 180f)
                        val px = cx + rx * cos(rad)
                        val py = cy + ry * sin(rad)

                        val radialBrush = Brush.radialGradient(
                            colors = listOf(
                                color.copy(alpha = (baseAlpha * pulseGlow).coerceIn(0f, 1f)),
                                color.copy(alpha = (baseAlpha * 0.45f * pulseGlow).coerceIn(0f, 1f)),
                                Color.Transparent
                            ),
                            center = Offset(px, py),
                            radius = spotRadius
                        )

                        drawCircle(
                            brush = radialBrush,
                            radius = spotRadius,
                            center = Offset(px, py)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isExecuting) {
                            Modifier.drawWithContent {
                                drawContent()

                                val strokeWidth = 1.35.dp.toPx()
                                val halfStroke = strokeWidth / 2f
                                val cornerRadius = 22.dp.toPx()

                                val sweepShader = android.graphics.SweepGradient(
                                    size.width / 2f,
                                    size.height / 2f,
                                    AuroraColorInts,
                                    null
                                )
                                rotationMatrix.reset()
                                rotationMatrix.postRotate(rotationDegrees, size.width / 2f, size.height / 2f)
                                sweepShader.setLocalMatrix(rotationMatrix)

                                borderStrokePaint.asFrameworkPaint().strokeWidth = strokeWidth
                                borderStrokePaint.asFrameworkPaint().shader = sweepShader

                                drawIntoCanvas { canvas ->
                                    canvas.drawRoundRect(
                                        left = halfStroke,
                                        top = halfStroke,
                                        right = size.width - halfStroke,
                                        bottom = size.height - halfStroke,
                                        radiusX = cornerRadius - halfStroke,
                                        radiusY = cornerRadius - halfStroke,
                                        paint = borderStrokePaint
                                    )
                                }
                            }
                        } else {
                            Modifier.border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(22.dp)
                            )
                        }
                    ),
                tonalElevation = 2.dp
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {

                AnimatedVisibility(visible = attachedFiles.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        attachedFiles.forEach { file ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                tonalElevation = 1.dp
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        modifier = Modifier.widthIn(max = 140.dp)
                                    )
                                    IconButton(
                                        onClick = { onRemoveAttachment(file) },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.chat_attachment_remove),
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 32.dp, max = 120.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (inputText.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_input_placeholder),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                fontSize = 14.sp
                            ),
                            modifier = Modifier.padding(start = 2.dp)
                        )
                    }

                    val promptVisualTransformation = remember(AntigravityBlue, AntigravityGreen) {
                        ChatPromptVisualTransformation(
                            slashColor = AntigravityBlue,
                            slashBackground = AntigravityBlue.copy(alpha = 0.14f),
                            mentionColor = AntigravityGreen,
                            mentionBackground = AntigravityGreen.copy(alpha = 0.14f)
                        )
                    }

                    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

                    BasicTextField(
                        value = inputFieldValue,
                        onValueChange = { newValue ->
                            inputFieldValue = newValue
                        },
                        onTextLayout = { textLayoutResult = it },
                        textStyle = TextStyle(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        visualTransformation = promptVisualTransformation,
                        cursorBrush = SolidColor(AntigravityBlue),
                        singleLine = false,
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (inputText.isNotBlank() || attachedFiles.isNotEmpty()) {
                                    val text = inputText
                                    inputFieldValue = TextFieldValue("")
                                    onSendMessage(text)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onDoubleTap = { tapOffset ->
                                        val layout = textLayoutResult ?: return@detectTapGestures
                                        val text = inputFieldValue.text
                                        if (text.isEmpty()) return@detectTapGestures
                                        val rawOffset = layout.getOffsetForPosition(tapOffset).coerceIn(0, text.length)
                                        var probe = if (rawOffset == text.length) rawOffset - 1 else rawOffset
                                        if (text[probe].isWhitespace() && probe > 0 && !text[probe - 1].isWhitespace()) {
                                            probe -= 1
                                        }
                                        val iterator = java.text.BreakIterator.getWordInstance()
                                        iterator.setText(text)
                                        val start = iterator.preceding(probe + 1)
                                        val end = iterator.following(probe)
                                        if (start != java.text.BreakIterator.DONE &&
                                            end != java.text.BreakIterator.DONE &&
                                            start < end
                                        ) {
                                            inputFieldValue = inputFieldValue.copy(selection = TextRange(start, end))
                                        }
                                    }
                                )
                            }
                            .padding(horizontal = 2.dp, vertical = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    val canAddMoreAttachments = attachedFiles.size < 5
                    Box {
                        Box(
                            modifier = Modifier
                                .requiredSize(34.dp)
                                .clip(CircleShape)
                                .clickable(enabled = canAddMoreAttachments) { showAttachMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.chat_attachment_add),
                                tint = if (canAddMoreAttachments) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showAttachMenu,
                            onDismissRequest = { showAttachMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attachment_take_photo)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.PhotoCamera,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showAttachMenu = false
                                    onCapturePhotoClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.chat_attachment_choose_file)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.AttachFile,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showAttachMenu = false
                                    onAttachFileClick()
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    val shortModelName = remember(selectedModel) {
                        selectedModel
                            .replace(Regex("^(Gemini|Claude|Anthropic|OpenAI)\\s+", RegexOption.IGNORE_CASE), "")
                            .trim()
                    }
                    val pillText = when {
                        shortModelName.isBlank() -> stringResource(R.string.chat_model_select)
                        thinkingBudget.isNotBlank() -> "$shortModelName $thinkingBudget"
                        else -> shortModelName
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .widthIn(max = 155.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onModelSelectorClick() }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = stringResource(R.string.chat_model_select),
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(5.dp))

                    val modeDisplayLabel = when (securityPreset.lowercase()) {
                        "request review", "request_review", "plan", "plan mode" -> "Plan"
                        "default", "standard" -> "Review"
                        else -> "Auto"
                    }
                    val modeColor = when (modeDisplayLabel) {
                        "Plan" -> AntigravityBlue
                        "Review" -> AntigravityAmber
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showModeMenu = true }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = modeDisplayLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = modeColor,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Execution mode",
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showModeMenu,
                            onDismissRequest = { showModeMenu = false }
                        ) {
                            listOf(
                                Triple("Turbo", "Auto", "Run edits & commands automatically"),
                                Triple("Request Review", "Plan", "Plan carefully & ask before executing"),
                                Triple("Default", "Review", "Accept edits, ask before commands")
                            ).forEach { (presetKey, label, desc) ->
                                val isCurrent = modeDisplayLabel == label
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(
                                                text = label,
                                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isCurrent) AntigravityBlue else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = desc,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    trailingIcon = if (isCurrent) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = AntigravityBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        showModeMenu = false
                                        onSecurityPresetChange(presetKey)
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (showGeminiLiveButton) {
                        Box(
                            modifier = Modifier
                                .requiredSize(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (liveVoiceState.active) AntigravityBlue.copy(alpha = 0.28f)
                                    else AntigravityBlue.copy(alpha = 0.16f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = AntigravityBlue.copy(alpha = if (liveVoiceState.active) 0.55f else 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { onToggleLiveVoice() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_live_sparkle),
                                contentDescription = stringResource(R.string.chat_live_voice_btn),
                                tint = AntigravityBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    if (showSpeechToTextButton) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .requiredSize(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (onVoiceInputClick != null) {
                                        onVoiceInputClick()
                                    } else {
                                        try {
                                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
                                                val bcp47 = voiceLanguage.bcp47Tag
                                                if (!bcp47.isNullOrBlank()) {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, bcp47)
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, bcp47)
                                                    putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, bcp47)
                                                }
                                            }
                                            speechLauncher.launch(intent)
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "$voiceUnavailableMsg: ${e.message}", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = stringResource(R.string.chat_voice_input),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    val hasInput = inputText.isNotBlank() || attachedFiles.isNotEmpty()
                    if (isExecuting && !hasInput) {

                        Box(
                            modifier = Modifier
                                .requiredSize(42.dp)
                                .clip(CircleShape)
                                .background(AntigravityRed.copy(alpha = 0.2f))
                                .clickable { onStopExecution() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = stringResource(R.string.chat_btn_stop),
                                tint = AntigravityRed,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    } else {

                        val canSend = hasInput
                        Box(
                            modifier = Modifier
                                .requiredSize(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canSend) AntigravityBlue
                                    else AntigravityBlue.copy(alpha = 0.28f)
                                )
                                .clickable(enabled = canSend) {
                                    val text = inputText
                                    inputFieldValue = TextFieldValue("")
                                    onSendMessage(text)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = stringResource(R.string.chat_btn_send),
                                tint = if (canSend) Color.White else Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun SlashActionRow(item: SlashAction, onPick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Terminal,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "/${item.cmd}",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            val desc = item.descText?.takeIf { it.isNotBlank() }.orEmpty()
            if (desc.isNotBlank()) {
                Text(
                    text = desc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
    }
}

