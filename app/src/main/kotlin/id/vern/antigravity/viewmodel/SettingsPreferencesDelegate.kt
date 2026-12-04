package id.vern.antigravity.viewmodel

import android.content.Context
import android.widget.Toast
import id.vern.antigravity.R
import id.vern.antigravity.oauth.OAuthManager
import id.vern.antigravity.service.McpConfigService
import id.vern.antigravity.service.McpServerItem
import id.vern.antigravity.service.PermissionConfigService
import id.vern.antigravity.service.PermissionGrantsState
import id.vern.antigravity.service.PermissionRule
import id.vern.antigravity.service.RuleConfigService
import id.vern.antigravity.service.RuleItem
import id.vern.antigravity.data.AccentColor
import id.vern.antigravity.data.AppearanceConfig
import id.vern.antigravity.data.ModelAvailability
import id.vern.antigravity.data.ThemeMode
import id.vern.antigravity.data.ThemePreset
import id.vern.antigravity.data.UserQuotaSummary
import id.vern.antigravity.service.AgyModelsService
import id.vern.antigravity.service.CliModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class SettingsPreferencesDelegate {
    private val mutableAppearanceConfig = MutableStateFlow(
        AppearanceConfig(
            themeMode = ThemeMode.SYSTEM,
            accentColor = AccentColor.BLUE
        )
    )
    val appearanceConfig: StateFlow<AppearanceConfig> = mutableAppearanceConfig.asStateFlow()

    private val mutableSelectedModel = MutableStateFlow("")
    val selectedModel: StateFlow<String> = mutableSelectedModel.asStateFlow()

    private val mutableSelectedModelCliId = MutableStateFlow<String?>(null)
    val selectedModelCliId: StateFlow<String?> = mutableSelectedModelCliId.asStateFlow()

    private val mutableThinkingBudget = MutableStateFlow("")
    val thinkingBudget: StateFlow<String> = mutableThinkingBudget.asStateFlow()

    private val mutableVerboseThinking = MutableStateFlow(false)
    val verboseThinking: StateFlow<Boolean> = mutableVerboseThinking.asStateFlow()

    private val mutableConversationWidth = MutableStateFlow("Default")
    val conversationWidth: StateFlow<String> = mutableConversationWidth.asStateFlow()

    private val mutableThemePreset = MutableStateFlow("Default Dark")
    val themePreset: StateFlow<String> = mutableThemePreset.asStateFlow()

    private val mutableCustomThemeBg = MutableStateFlow("#101010")
    val customThemeBg: StateFlow<String> = mutableCustomThemeBg.asStateFlow()

    private val mutableCustomThemeFg = MutableStateFlow("#CCCCCC")
    val customThemeFg: StateFlow<String> = mutableCustomThemeFg.asStateFlow()

    private val mutableCustomThemeAccent = MutableStateFlow("#1A73E8")
    val customThemeAccent: StateFlow<String> = mutableCustomThemeAccent.asStateFlow()

    private val mutableEditorWordWrap = MutableStateFlow(true)
    val editorWordWrap: StateFlow<Boolean> = mutableEditorWordWrap.asStateFlow()

    private val mutableEditorLineNumbers = MutableStateFlow(true)
    val editorLineNumbers: StateFlow<Boolean> = mutableEditorLineNumbers.asStateFlow()

    private val mutableEditorFontSize = MutableStateFlow(13)
    val editorFontSize: StateFlow<Int> = mutableEditorFontSize.asStateFlow()

    private val mutableSkipPermissions = MutableStateFlow(true)
    val skipPermissions: StateFlow<Boolean> = mutableSkipPermissions.asStateFlow()

    private val mutableQueuedMessagesMode = MutableStateFlow("Queue")
    val queuedMessagesMode: StateFlow<String> = mutableQueuedMessagesMode.asStateFlow()

    private val mutableSecurityPreset = MutableStateFlow("Turbo Mode")
    val securityPreset: StateFlow<String> = mutableSecurityPreset.asStateFlow()

    private val mutablePlanReviewPolicy = MutableStateFlow("Always Ask")
    val planReviewPolicy: StateFlow<String> = mutablePlanReviewPolicy.asStateFlow()

    private val mutableBrowserJsPolicy = MutableStateFlow("Request Review")
    val browserJsPolicy: StateFlow<String> = mutableBrowserJsPolicy.asStateFlow()

    private val mutableEnableCreditOverages = MutableStateFlow(false)
    val enableCreditOverages: StateFlow<Boolean> = mutableEnableCreditOverages.asStateFlow()

    private val mutablePermissionState = MutableStateFlow(PermissionGrantsState())
    val permissionState: StateFlow<PermissionGrantsState> = mutablePermissionState.asStateFlow()

    private val mutableInstalledRulesList = MutableStateFlow<List<RuleItem>>(emptyList())
    val installedRulesList: StateFlow<List<RuleItem>> = mutableInstalledRulesList.asStateFlow()

    private val mutableMcpServers = MutableStateFlow<List<McpServerItem>>(emptyList())
    val mcpServers: StateFlow<List<McpServerItem>> = mutableMcpServers.asStateFlow()

    private val mutableCompletionNotificationEnabled = MutableStateFlow(true)
    val completionNotificationEnabled: StateFlow<Boolean> = mutableCompletionNotificationEnabled.asStateFlow()

    private val mutableCompletionBuzzType = MutableStateFlow(id.vern.antigravity.service.PromptCompletionNotifier.BUZZ_GENTLE)
    val completionBuzzType: StateFlow<String> = mutableCompletionBuzzType.asStateFlow()

    private val mutableCompletionSoundType = MutableStateFlow(id.vern.antigravity.service.PromptCompletionNotifier.SOUND_SIMPLE)
    val completionSoundType: StateFlow<String> = mutableCompletionSoundType.asStateFlow()

    private val mutableCompletionCustomSoundUri = MutableStateFlow<String?>(null)
    val completionCustomSoundUri: StateFlow<String?> = mutableCompletionCustomSoundUri.asStateFlow()

    private val mutableCompletionCustomSoundTitle = MutableStateFlow("Phone Default")
    val completionCustomSoundTitle: StateFlow<String> = mutableCompletionCustomSoundTitle.asStateFlow()

    private val mutableVoiceLanguage = MutableStateFlow(id.vern.antigravity.voice.VoiceLanguage.AUTO)
    val voiceLanguage: StateFlow<id.vern.antigravity.voice.VoiceLanguage> = mutableVoiceLanguage.asStateFlow()

    private val mutableVoiceReplyInLanguage = MutableStateFlow(true)
    val voiceReplyInLanguage: StateFlow<Boolean> = mutableVoiceReplyInLanguage.asStateFlow()

    private val mutableVoiceSpeechRate = MutableStateFlow(0.95f)
    val voiceSpeechRate: StateFlow<Float> = mutableVoiceSpeechRate.asStateFlow()

    private val mutableVoiceOnlyMode = MutableStateFlow(true)
    val voiceOnlyMode: StateFlow<Boolean> = mutableVoiceOnlyMode.asStateFlow()

    private val mutableLiveUseCliFallback = MutableStateFlow(false)
    val liveUseCliFallback: StateFlow<Boolean> = mutableLiveUseCliFallback.asStateFlow()

    private val mutableGeminiLiveApiKey = MutableStateFlow("")
    val geminiLiveApiKey: StateFlow<String> = mutableGeminiLiveApiKey.asStateFlow()

    private val mutableGeminiLiveVertexProject = MutableStateFlow("")
    val geminiLiveVertexProject: StateFlow<String> = mutableGeminiLiveVertexProject.asStateFlow()

    private val mutableShowGeminiLiveButton = MutableStateFlow(true)
    val showGeminiLiveButton: StateFlow<Boolean> = mutableShowGeminiLiveButton.asStateFlow()

    private val mutableShowSpeechToTextButton = MutableStateFlow(false)
    val showSpeechToTextButton: StateFlow<Boolean> = mutableShowSpeechToTextButton.asStateFlow()

    fun loadPreferences(
        context: Context,
        onCliModelsDecoded: (List<CliModel>) -> Unit,
        onWorkspaceLoaded: (String) -> Unit
    ) {
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        val themeName = prefs.getString(AntigravityViewModel.KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        val themeMode = try { ThemeMode.valueOf(themeName) } catch (_: Exception) { ThemeMode.SYSTEM }
        val accentName = prefs.getString(AntigravityViewModel.KEY_ACCENT_COLOR, AccentColor.BLUE.name) ?: AccentColor.BLUE.name
        val accentColor = try { AccentColor.valueOf(accentName) } catch (_: Exception) { AccentColor.BLUE }
        val savedWorkspace = prefs.getString(AntigravityViewModel.KEY_WORKSPACE_PATH, null)
        val savedModel = prefs.getString(AntigravityViewModel.KEY_SELECTED_MODEL, "") ?: ""

        val budget = prefs.getString(AntigravityViewModel.KEY_THINKING_BUDGET, "") ?: ""
        val verbose = prefs.getBoolean(AntigravityViewModel.KEY_VERBOSE_THINKING, false)
        val width = prefs.getString(AntigravityViewModel.KEY_CONVERSATION_WIDTH, "Default") ?: "Default"
        val preset = prefs.getString(AntigravityViewModel.KEY_THEME_PRESET, if (themeMode == ThemeMode.LIGHT) "Default Light" else "Default Dark") ?: "Default Dark"
        val customBg = prefs.getString(AntigravityViewModel.KEY_CUSTOM_THEME_BG, "#101010") ?: "#101010"
        val customFg = prefs.getString(AntigravityViewModel.KEY_CUSTOM_THEME_FG, "#CCCCCC") ?: "#CCCCCC"
        val customAccent = prefs.getString(AntigravityViewModel.KEY_CUSTOM_THEME_ACCENT, "#1A73E8") ?: "#1A73E8"
        val wrap = prefs.getBoolean(AntigravityViewModel.KEY_EDITOR_WORD_WRAP, true)
        val lineNums = prefs.getBoolean(AntigravityViewModel.KEY_EDITOR_LINE_NUMBERS, true)
        val fontSize = prefs.getInt(AntigravityViewModel.KEY_EDITOR_FONT_SIZE, 13)
        val skipPerms = prefs.getBoolean(AntigravityViewModel.KEY_SKIP_PERMISSIONS, true)
        val queued = prefs.getString(AntigravityViewModel.KEY_QUEUED_MESSAGES_MODE, "Queue") ?: "Queue"
        val secPreset = prefs.getString(AntigravityViewModel.KEY_SECURITY_PRESET, "Turbo Mode") ?: "Turbo Mode"
        val planReview = prefs.getString(AntigravityViewModel.KEY_PLAN_REVIEW_POLICY, "Always Ask") ?: "Always Ask"
        val browserJs = prefs.getString(AntigravityViewModel.KEY_BROWSER_JS_POLICY, "Request Review") ?: "Request Review"
        val creditOverages = prefs.getBoolean(AntigravityViewModel.KEY_ENABLE_CREDIT_OVERAGES, false)
        val notifEnabled = prefs.getBoolean(AntigravityViewModel.KEY_COMPLETION_NOTIFICATION_ENABLED, true)
        val buzzType = prefs.getString(AntigravityViewModel.KEY_COMPLETION_BUZZ_TYPE, id.vern.antigravity.service.PromptCompletionNotifier.BUZZ_GENTLE) ?: id.vern.antigravity.service.PromptCompletionNotifier.BUZZ_GENTLE
        val soundType = prefs.getString(AntigravityViewModel.KEY_COMPLETION_SOUND_TYPE, id.vern.antigravity.service.PromptCompletionNotifier.SOUND_SIMPLE) ?: id.vern.antigravity.service.PromptCompletionNotifier.SOUND_SIMPLE
        val customUri = prefs.getString(AntigravityViewModel.KEY_COMPLETION_CUSTOM_SOUND_URI, null)
        val customTitle = prefs.getString(AntigravityViewModel.KEY_COMPLETION_CUSTOM_SOUND_TITLE, "Phone Default") ?: "Phone Default"

        mutableCompletionNotificationEnabled.value = notifEnabled
        mutableCompletionBuzzType.value = buzzType
        mutableCompletionSoundType.value = soundType
        mutableCompletionCustomSoundUri.value = customUri
        mutableCompletionCustomSoundTitle.value = customTitle

        val savedVoiceLang = prefs.getString(AntigravityViewModel.KEY_VOICE_LANGUAGE, id.vern.antigravity.voice.VoiceLanguage.AUTO.key)
        mutableVoiceLanguage.value = id.vern.antigravity.voice.VoiceLanguage.fromKey(savedVoiceLang)
        mutableVoiceReplyInLanguage.value = prefs.getBoolean(AntigravityViewModel.KEY_VOICE_REPLY_IN_LANGUAGE, true)
        mutableVoiceSpeechRate.value = prefs.getFloat(AntigravityViewModel.KEY_VOICE_SPEECH_RATE, 0.95f).coerceIn(0.6f, 1.6f)
        mutableVoiceOnlyMode.value = prefs.getBoolean(AntigravityViewModel.KEY_VOICE_ONLY_MODE, true)
        mutableLiveUseCliFallback.value = prefs.getBoolean(AntigravityViewModel.KEY_LIVE_USE_CLI_FALLBACK, false)
        mutableGeminiLiveApiKey.value = prefs.getString(AntigravityViewModel.KEY_GEMINI_LIVE_API_KEY, "") ?: ""
        mutableGeminiLiveVertexProject.value = prefs.getString(AntigravityViewModel.KEY_GEMINI_LIVE_VERTEX_PROJECT, "") ?: ""
        mutableShowGeminiLiveButton.value = prefs.getBoolean(AntigravityViewModel.KEY_SHOW_GEMINI_LIVE_BTN, true)
        mutableShowSpeechToTextButton.value = prefs.getBoolean(AntigravityViewModel.KEY_SHOW_SPEECH_TO_TEXT_BTN, false)

        mutableAppearanceConfig.value = AppearanceConfig(
            themeMode = themeMode,
            accentColor = accentColor
        )
        loadSavedModelFromPrefs(prefs, savedModel, budget)
        val cachedCliJson = prefs.getString(AntigravityViewModel.KEY_CLI_MODELS_JSON, null)
        if (!cachedCliJson.isNullOrBlank()) {
            onCliModelsDecoded(AgyModelsService.decodeCliModels(cachedCliJson))
        }
        mutableVerboseThinking.value = verbose
        mutableConversationWidth.value = width
        mutableThemePreset.value = preset
        mutableCustomThemeBg.value = customBg
        mutableCustomThemeFg.value = customFg
        mutableCustomThemeAccent.value = customAccent
        mutableEditorWordWrap.value = wrap
        mutableEditorLineNumbers.value = lineNums
        mutableEditorFontSize.value = fontSize
        mutableSkipPermissions.value = skipPerms
        mutableQueuedMessagesMode.value = queued
        mutableSecurityPreset.value = secPreset
        mutablePlanReviewPolicy.value = planReview
        mutableBrowserJsPolicy.value = browserJs
        mutableEnableCreditOverages.value = creditOverages

        if (!savedWorkspace.isNullOrBlank() && File(savedWorkspace).exists()) {
            onWorkspaceLoaded(savedWorkspace)
        } else {
            onWorkspaceLoaded("")
        }
    }

    fun setModel(
        context: Context,
        model: String,
        budget: String = mutableThinkingBudget.value,
        cliId: String? = null,
        userQuotaSummary: UserQuotaSummary?,
        onLog: (String, String) -> Unit,
        persistAsDefault: Boolean = true
    ): Boolean {
        val availability = userQuotaSummary?.availableModels?.firstOrNull { it.matches(model) }?.availability ?: ModelAvailability.UNKNOWN

        if (availability == ModelAvailability.UNAVAILABLE) {
            val unavailMsg = context.getString(R.string.model_toast_not_available, model)
            onLog("Model", unavailMsg)
            Toast.makeText(context, unavailMsg, Toast.LENGTH_SHORT).show()
            return false
        }
        val cleanCliId = cliId?.let { AgyModelsService.cleanModelId(it) }
        val effectiveBudget = sanitizeBudgetForCliId(cleanCliId, budget)
        mutableSelectedModel.value = model
        mutableThinkingBudget.value = effectiveBudget
        mutableSelectedModelCliId.value = cleanCliId
        if (persistAsDefault) {
            val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit().putString(AntigravityViewModel.KEY_SELECTED_MODEL, model).putString(AntigravityViewModel.KEY_THINKING_BUDGET, effectiveBudget)
            if (cleanCliId != null) editor.putString(AntigravityViewModel.KEY_SELECTED_MODEL_CLI_ID, cleanCliId) else editor.remove(AntigravityViewModel.KEY_SELECTED_MODEL_CLI_ID)
            editor.apply()
        }
        val thinkingDesc = if (effectiveBudget.isNotBlank()) "$effectiveBudget Thinking" else "Default"
        onLog("Model", "Selected model: $model ($thinkingDesc)")
        return true
    }

    fun applyConversationModel(
        context: Context?,
        modelName: String?,
        cliId: String?,
        budget: String?
    ) {
        if (!modelName.isNullOrBlank()) {
            val cleanCliId = cliId?.let { AgyModelsService.cleanModelId(it) }
            val effectiveBudget = sanitizeBudgetForCliId(cleanCliId, budget.orEmpty())
            mutableSelectedModel.value = modelName
            mutableSelectedModelCliId.value = cleanCliId
            mutableThinkingBudget.value = effectiveBudget
        } else if (context != null) {
            restoreDefaultModel(context)
        }
    }

    fun restoreDefaultModel(context: Context) {
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        val savedModel = prefs.getString(AntigravityViewModel.KEY_SELECTED_MODEL, "") ?: ""
        val budget = prefs.getString(AntigravityViewModel.KEY_THINKING_BUDGET, "") ?: ""
        loadSavedModelFromPrefs(prefs, savedModel, budget)
    }

    private fun loadSavedModelFromPrefs(
        prefs: android.content.SharedPreferences,
        savedModel: String,
        budget: String
    ) {
        mutableSelectedModel.value = savedModel
        val savedCliId = prefs.getString(AntigravityViewModel.KEY_SELECTED_MODEL_CLI_ID, null)
        val cleanSavedCliId = savedCliId?.let { AgyModelsService.cleanModelId(it) }
        val sanitizedBudget = sanitizeBudgetForCliId(cleanSavedCliId, budget)
        mutableSelectedModelCliId.value = cleanSavedCliId
        mutableThinkingBudget.value = sanitizedBudget
        if (savedCliId != cleanSavedCliId || sanitizedBudget != budget) {
            val prefEditor = prefs.edit()
            if (cleanSavedCliId != null) {
                prefEditor.putString(AntigravityViewModel.KEY_SELECTED_MODEL_CLI_ID, cleanSavedCliId)
            } else {
                prefEditor.remove(AntigravityViewModel.KEY_SELECTED_MODEL_CLI_ID)
            }
            if (sanitizedBudget != budget) {
                prefEditor.putString(AntigravityViewModel.KEY_THINKING_BUDGET, sanitizedBudget)
            }
            prefEditor.apply()
        }
    }

    fun setThinkingBudget(context: Context, budget: String, persistAsDefault: Boolean = true) {
        mutableThinkingBudget.value = budget
        if (persistAsDefault) {
            val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(AntigravityViewModel.KEY_THINKING_BUDGET, budget).apply()
        }
    }

    private fun sanitizeBudgetForCliId(cliId: String?, budget: String): String {
        if (cliId != null &&
            AgyModelsService.effortSuffixOf(cliId) == null &&
            !AgyModelsService.supportsEffortFlag(cliId)
        ) {
            return ""
        }
        return budget
    }

    fun setVerboseThinking(context: Context, verbose: Boolean) {
        mutableVerboseThinking.value = verbose
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_VERBOSE_THINKING, verbose).apply()
        val updated = mutablePermissionState.value.copy(verboseThinking = verbose)
        mutablePermissionState.value = updated
        PermissionConfigService.syncSettingsJsonFiles(context, updated)
    }

    fun setConversationWidth(context: Context, width: String) {
        mutableConversationWidth.value = width
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_CONVERSATION_WIDTH, width).apply()
    }

    fun setThemeMode(context: Context, mode: ThemeMode, onLog: (String, String) -> Unit) {
        val newPreset = when (mode) {
            ThemeMode.LIGHT -> ThemePreset.DEFAULT_LIGHT.displayName
            ThemeMode.DARK -> {
                if (mutableThemePreset.value == ThemePreset.DEFAULT_LIGHT.displayName) {
                    ThemePreset.DEFAULT_DARK.displayName
                } else {
                    mutableThemePreset.value
                }
            }
            ThemeMode.SYSTEM -> mutableThemePreset.value
        }
        mutableAppearanceConfig.update { it.copy(themeMode = mode) }
        mutableThemePreset.value = newPreset
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(AntigravityViewModel.KEY_THEME_MODE, mode.name)
            .putString(AntigravityViewModel.KEY_THEME_PRESET, newPreset)
            .apply()
        onLog("Appearance", "Theme set to: ${mode.name}")
    }

    fun setAccentColor(context: Context, accent: AccentColor, onLog: (String, String) -> Unit) {
        mutableAppearanceConfig.update { it.copy(accentColor = accent) }
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_ACCENT_COLOR, accent.name).apply()
        onLog("Appearance", "Accent color set to: ${accent.displayName}")
    }

    fun setThemePreset(context: Context, preset: String, onLog: (String, String) -> Unit) {
        mutableThemePreset.value = preset
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        if (preset == ThemePreset.DEFAULT_LIGHT.displayName) {
            mutableAppearanceConfig.update { it.copy(themeMode = ThemeMode.LIGHT) }
            prefs.edit().putString(AntigravityViewModel.KEY_THEME_MODE, ThemeMode.LIGHT.name).apply()
        } else if (mutableAppearanceConfig.value.themeMode == ThemeMode.LIGHT) {
            mutableAppearanceConfig.update { it.copy(themeMode = ThemeMode.DARK) }
            prefs.edit().putString(AntigravityViewModel.KEY_THEME_MODE, ThemeMode.DARK.name).apply()
        }
        prefs.edit().putString(AntigravityViewModel.KEY_THEME_PRESET, preset).apply()
        onLog("Appearance", "Theme preset set to: $preset")
    }

    fun updateCustomThemeColor(
        context: Context,
        target: String,
        newHex: String,
        currentPreset: ThemePreset,
        onLog: (String, String) -> Unit
    ) {
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        val editor = prefs.edit()

        if (mutableThemePreset.value != ThemePreset.CUSTOM.displayName && currentPreset != ThemePreset.CUSTOM) {
            mutableCustomThemeBg.value = currentPreset.bgHex
            mutableCustomThemeFg.value = currentPreset.fgHex
            mutableCustomThemeAccent.value = currentPreset.accentHex
            editor.putString(AntigravityViewModel.KEY_CUSTOM_THEME_BG, currentPreset.bgHex)
            editor.putString(AntigravityViewModel.KEY_CUSTOM_THEME_FG, currentPreset.fgHex)
            editor.putString(AntigravityViewModel.KEY_CUSTOM_THEME_ACCENT, currentPreset.accentHex)
        }

        when (target) {
            "bg" -> {
                mutableCustomThemeBg.value = newHex
                editor.putString(AntigravityViewModel.KEY_CUSTOM_THEME_BG, newHex)
            }
            "fg" -> {
                mutableCustomThemeFg.value = newHex
                editor.putString(AntigravityViewModel.KEY_CUSTOM_THEME_FG, newHex)
            }
            "accent" -> {
                mutableCustomThemeAccent.value = newHex
                editor.putString(AntigravityViewModel.KEY_CUSTOM_THEME_ACCENT, newHex)
            }
        }
        mutableThemePreset.value = ThemePreset.CUSTOM.displayName
        editor.putString(AntigravityViewModel.KEY_THEME_PRESET, ThemePreset.CUSTOM.displayName)
        editor.apply()
        onLog("Appearance", "Custom theme color $target updated to: $newHex")
    }

    fun setEditorWordWrap(context: Context, wrap: Boolean) {
        mutableEditorWordWrap.value = wrap
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_EDITOR_WORD_WRAP, wrap).apply()
    }

    fun setEditorLineNumbers(context: Context, show: Boolean) {
        mutableEditorLineNumbers.value = show
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_EDITOR_LINE_NUMBERS, show).apply()
    }

    fun setEditorFontSize(context: Context, size: Int) {
        mutableEditorFontSize.value = size
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(AntigravityViewModel.KEY_EDITOR_FONT_SIZE, size).apply()
    }

    fun setSkipPermissions(context: Context, skip: Boolean) {
        mutableSkipPermissions.value = skip
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_SKIP_PERMISSIONS, skip).apply()
    }

    fun setQueuedMessagesMode(context: Context, mode: String, onLog: (String, String) -> Unit) {
        mutableQueuedMessagesMode.value = mode
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_QUEUED_MESSAGES_MODE, mode).apply()
        val updated = mutablePermissionState.value.copy(queuedMessagesMode = mode)
        mutablePermissionState.value = updated
        PermissionConfigService.syncSettingsJsonFiles(context, updated)
        onLog("General", "Queued messages delivery set to: $mode")
    }

    fun setSecurityPreset(
        context: Context?,
        preset: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        persistAsDefault: Boolean = true
    ) {
        val normalizedPreset = when (preset.lowercase()) {
            "turbo", "turbo mode" -> "Turbo"
            "auto", "permissive" -> "Auto"
            "default", "standard" -> "Default"
            "request review", "request_review", "plan", "plan mode" -> "Request Review"
            else -> preset
        }
        mutableSecurityPreset.value = normalizedPreset
        if (persistAsDefault && context != null) {
            val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putString(AntigravityViewModel.KEY_SECURITY_PRESET, normalizedPreset).apply()
        }
        onLog("General", "Security preset set to: $normalizedPreset")

        val autoExec = when (normalizedPreset) {
            "Turbo" -> "CASCADE_COMMANDS_AUTO_EXECUTION_EAGER"
            "Auto" -> "CASCADE_COMMANDS_AUTO_EXECUTION_ALLOW"
            "Default" -> "CASCADE_COMMANDS_AUTO_EXECUTION_ASK"
            "Request Review" -> "CASCADE_COMMANDS_AUTO_EXECUTION_NEVER"
            else -> "CASCADE_COMMANDS_AUTO_EXECUTION_EAGER"
        }
        val planReview = when (normalizedPreset) {
            "Turbo", "Auto" -> "Always Proceed"
            "Default" -> "Ask for Sensitive"
            "Request Review" -> "Always Ask"
            else -> "Always Proceed"
        }
        val enableSandbox = normalizedPreset == "Default" || normalizedPreset == "Request Review"
        val skipPerms = normalizedPreset == "Turbo" || normalizedPreset == "Auto"

        mutableSkipPermissions.value = skipPerms
        if (persistAsDefault && context != null) {
            val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit().putBoolean(AntigravityViewModel.KEY_SKIP_PERMISSIONS, skipPerms).apply()
        }
        mutablePlanReviewPolicy.value = planReview

        if (context != null) {
            scope.launch {
                val current = mutablePermissionState.value
                val updated = current.copy(
                    securityPreset = normalizedPreset,
                    autoExecutionPolicy = autoExec,
                    planReviewPolicy = planReview,
                    enableTerminalSandbox = enableSandbox
                )
                mutablePermissionState.value = updated
                PermissionConfigService.savePermissions(context, updated)
            }
        }
    }

    fun applyConversationMode(
        context: Context?,
        executionMode: String?,
        scope: CoroutineScope
    ) {
        if (!executionMode.isNullOrBlank()) {
            setSecurityPreset(context, executionMode, scope, { _, _ -> }, persistAsDefault = false)
        } else if (context != null) {
            restoreDefaultMode(context, scope)
        }
    }

    fun restoreDefaultMode(context: Context, scope: CoroutineScope) {
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        val savedPreset = prefs.getString(AntigravityViewModel.KEY_SECURITY_PRESET, "Turbo Mode") ?: "Turbo Mode"
        setSecurityPreset(context, savedPreset, scope, { _, _ -> }, persistAsDefault = false)
    }

    fun setPlanReviewPolicy(
        context: Context,
        policy: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit
    ) {
        mutablePlanReviewPolicy.value = policy
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_PLAN_REVIEW_POLICY, policy).apply()
        onLog("General", "Plan review policy set to: $policy")

        scope.launch {
            val current = mutablePermissionState.value
            val updated = current.copy(planReviewPolicy = policy)
            mutablePermissionState.value = updated
            PermissionConfigService.savePermissions(context, updated)
        }
    }

    fun setBrowserJsPolicy(context: Context, policy: String, onLog: (String, String) -> Unit) {
        mutableBrowserJsPolicy.value = policy
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_BROWSER_JS_POLICY, policy).apply()
        onLog("General", "Browser JS policy set to: $policy")
    }

    fun setEnableCreditOverages(context: Context, enabled: Boolean, onLog: (String, String) -> Unit) {
        mutableEnableCreditOverages.value = enabled
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_ENABLE_CREDIT_OVERAGES, enabled).apply()
        val updated = mutablePermissionState.value.copy(enableCreditOverages = enabled)
        mutablePermissionState.value = updated
        PermissionConfigService.syncSettingsJsonFiles(context, updated)
        onLog("Models", "AI credit overages set to: $enabled")
    }

    fun setCompletionNotificationEnabled(context: Context, enabled: Boolean, onLog: (String, String) -> Unit) {
        mutableCompletionNotificationEnabled.value = enabled
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_COMPLETION_NOTIFICATION_ENABLED, enabled).apply()
        onLog("Alerts", "Completion notification set to: $enabled")
    }

    fun setCompletionBuzzType(context: Context, buzzType: String, onLog: (String, String) -> Unit) {
        mutableCompletionBuzzType.value = buzzType
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_COMPLETION_BUZZ_TYPE, buzzType).apply()
        onLog("Alerts", "Completion buzz set to: $buzzType")
    }

    fun setCompletionSoundType(context: Context, soundType: String, onLog: (String, String) -> Unit) {
        mutableCompletionSoundType.value = soundType
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_COMPLETION_SOUND_TYPE, soundType).apply()
        onLog("Alerts", "Completion sound set to: $soundType")
    }

    fun setCompletionCustomSound(context: Context, uri: String?, title: String, onLog: (String, String) -> Unit) {
        mutableCompletionCustomSoundUri.value = uri
        mutableCompletionCustomSoundTitle.value = title
        mutableCompletionSoundType.value = id.vern.antigravity.service.PromptCompletionNotifier.SOUND_CUSTOM
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(AntigravityViewModel.KEY_COMPLETION_SOUND_TYPE, id.vern.antigravity.service.PromptCompletionNotifier.SOUND_CUSTOM)
            .putString(AntigravityViewModel.KEY_COMPLETION_CUSTOM_SOUND_URI, uri)
            .putString(AntigravityViewModel.KEY_COMPLETION_CUSTOM_SOUND_TITLE, title)
            .apply()
        onLog("Alerts", "Completion custom sound set to: $title")
    }

    fun setVoiceLanguage(context: Context, language: id.vern.antigravity.voice.VoiceLanguage, onLog: (String, String) -> Unit) {
        mutableVoiceLanguage.value = language
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_VOICE_LANGUAGE, language.key).apply()
        onLog("Voice", "Voice language set to: ${language.displayName}")
    }

    fun setVoiceReplyInLanguage(context: Context, enabled: Boolean, onLog: (String, String) -> Unit) {
        mutableVoiceReplyInLanguage.value = enabled
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_VOICE_REPLY_IN_LANGUAGE, enabled).apply()
        onLog("Voice", "Voice language reply instruction set to: $enabled")
    }

    fun setVoiceSpeechRate(context: Context, rate: Float, onLog: (String, String) -> Unit) {
        val clamped = rate.coerceIn(0.6f, 1.6f)
        mutableVoiceSpeechRate.value = clamped
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putFloat(AntigravityViewModel.KEY_VOICE_SPEECH_RATE, clamped).apply()
        onLog("Voice", "Voice speech rate set to: ${clamped}x")
    }

    fun setVoiceOnlyMode(context: Context, enabled: Boolean, onLog: (String, String) -> Unit) {
        mutableVoiceOnlyMode.value = enabled
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_VOICE_ONLY_MODE, enabled).apply()
        onLog("Voice", "Voice-only mode set to: $enabled")
    }

    fun setLiveUseCliFallback(context: Context, enabled: Boolean, onLog: (String, String) -> Unit) {
        mutableLiveUseCliFallback.value = enabled
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_LIVE_USE_CLI_FALLBACK, enabled).apply()
        onLog("Voice", "Live CLI fallback mode set to: $enabled")
    }

    fun setGeminiLiveApiKey(context: Context, apiKey: String, onLog: (String, String) -> Unit) {
        val trimmed = apiKey.trim()
        mutableGeminiLiveApiKey.value = trimmed
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_GEMINI_LIVE_API_KEY, trimmed).apply()
        onLog("Voice", if (trimmed.isEmpty()) "Cleared Gemini Live API key" else "Updated Gemini Live API key")
    }

    fun setGeminiLiveVertexProject(context: Context, projectId: String, onLog: (String, String) -> Unit) {
        val trimmed = projectId.trim()
        mutableGeminiLiveVertexProject.value = trimmed
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(AntigravityViewModel.KEY_GEMINI_LIVE_VERTEX_PROJECT, trimmed).apply()
        onLog("Voice", "Updated Gemini Live Vertex project: ${trimmed.ifEmpty { "(none)" }}")
    }

    fun setShowGeminiLiveButton(context: Context, show: Boolean, onLog: (String, String) -> Unit) {
        mutableShowGeminiLiveButton.value = show
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_SHOW_GEMINI_LIVE_BTN, show).apply()
        onLog("Voice", "Show Gemini Live button: $show")
    }

    fun setShowSpeechToTextButton(context: Context, show: Boolean, onLog: (String, String) -> Unit) {
        mutableShowSpeechToTextButton.value = show
        val prefs = context.getSharedPreferences(AntigravityViewModel.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(AntigravityViewModel.KEY_SHOW_SPEECH_TO_TEXT_BTN, show).apply()
        onLog("Voice", "Show Speech-to-Text mic button: $show")
    }

    fun refreshPermissions(context: Context, scope: CoroutineScope) {
        scope.launch {
            val state = PermissionConfigService.loadPermissions(context)
            mutablePermissionState.value = state
        }
    }

    fun addPermissionRule(
        context: Context,
        action: String,
        pattern: String,
        mode: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit
    ) {
        scope.launch {
            val current = mutablePermissionState.value
            val cleanPattern = pattern.trim()
            if (cleanPattern.isBlank()) return@launch
            val filtered = current.rules.filterNot { it.action == action && it.pattern == cleanPattern }
            val updated = filtered + PermissionRule(action, cleanPattern, mode)
            val newState = current.copy(rules = updated)
            mutablePermissionState.value = newState
            PermissionConfigService.savePermissions(context, newState)
            onLog("Permissions", "Added $mode rule for $action: $cleanPattern")
        }
    }

    fun updatePermissionRule(
        context: Context,
        action: String,
        oldPattern: String,
        newPattern: String,
        newMode: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit
    ) {
        scope.launch {
            val current = mutablePermissionState.value
            val cleanOld = oldPattern.trim()
            val cleanNew = newPattern.trim()
            if (cleanNew.isBlank()) return@launch
            val updated = current.rules.map {
                if (it.action == action && it.pattern == cleanOld) PermissionRule(action, cleanNew, newMode) else it
            }
            val newState = current.copy(rules = updated)
            mutablePermissionState.value = newState
            PermissionConfigService.savePermissions(context, newState)
            onLog("Permissions", "Updated rule for $action: $cleanNew ($newMode)")
        }
    }

    fun removePermissionRule(
        context: Context,
        action: String,
        pattern: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit
    ) {
        scope.launch {
            val current = mutablePermissionState.value
            val cleanPattern = pattern.trim()
            val updated = current.rules.filterNot { it.action == action && it.pattern == cleanPattern }
            val newState = current.copy(rules = updated)
            mutablePermissionState.value = newState
            PermissionConfigService.savePermissions(context, newState)
            onLog("Permissions", "Removed rule for $action: $cleanPattern")
        }
    }

    fun refreshRules(context: Context, workspacePath: String, scope: CoroutineScope) {
        scope.launch {
            val rules = RuleConfigService.loadAllRules(context, workspacePath)
            mutableInstalledRulesList.value = rules
        }
    }

    fun saveRuleContent(
        context: Context,
        filePath: String,
        content: String,
        workspacePath: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = RuleConfigService.saveRule(filePath, content)
            if (ok) {
                refreshRules(context, workspacePath, scope)
                onLog("Rules", "Rule saved: ${File(filePath).name}")
            }
            onComplete?.invoke(ok)
        }
    }

    fun createRule(
        context: Context,
        ruleName: String,
        content: String,
        workspacePath: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = RuleConfigService.createNewRule(context, ruleName, content)
            if (ok) {
                refreshRules(context, workspacePath, scope)
                onLog("Rules", "Created new rule: $ruleName")
            }
            onComplete?.invoke(ok)
        }
    }

    fun deleteRule(
        context: Context,
        filePath: String,
        workspacePath: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = RuleConfigService.deleteRule(filePath)
            if (ok) {
                refreshRules(context, workspacePath, scope)
                onLog("Rules", "Deleted rule: ${File(filePath).name}")
            }
            onComplete?.invoke(ok)
        }
    }

    fun refreshMcpServers(context: Context, scope: CoroutineScope) {
        scope.launch {
            val list = McpConfigService.loadMcpServers(context)
            mutableMcpServers.value = list
        }
    }

    fun saveMcpServer(
        context: Context,
        server: McpServerItem,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = McpConfigService.saveMcpServer(context, server)
            if (ok) {
                refreshMcpServers(context, scope)
                onLog("MCP", "Configured MCP server: ${server.name}")
            }
            onComplete?.invoke(ok)
        }
    }

    fun deleteMcpServer(
        context: Context,
        serverName: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = McpConfigService.deleteMcpServer(context, serverName)
            if (ok) {
                refreshMcpServers(context, scope)
                onLog("MCP", "Removed MCP server: $serverName")
            }
            onComplete?.invoke(ok)
        }
    }

    suspend fun loadRawMcpConfig(context: Context): String {
        return McpConfigService.loadRawConfig(context)
    }

    fun saveRawMcpConfig(
        context: Context,
        rawJson: String,
        scope: CoroutineScope,
        onLog: (String, String) -> Unit,
        onComplete: ((Boolean) -> Unit)? = null
    ) {
        scope.launch {
            val ok = McpConfigService.saveRawConfig(context, rawJson)
            if (ok) {
                refreshMcpServers(context, scope)
                onLog("MCP", "Updated raw mcp_config.json")
            }
            onComplete?.invoke(ok)
        }
    }

    fun setSelectedModelDirect(model: String) {
        mutableSelectedModel.value = model
    }

    fun setSelectedModelCliIdDirect(cliId: String?) {
        mutableSelectedModelCliId.value = cliId
    }

    fun setThinkingBudgetDirect(budget: String) {
        mutableThinkingBudget.value = budget
    }
}
