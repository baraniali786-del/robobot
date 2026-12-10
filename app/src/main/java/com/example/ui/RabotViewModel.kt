package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeminiAiRepository
import com.example.data.firestore.AiSettingsRecord
import com.example.data.firestore.AutomationRuleRecord
import com.example.data.firestore.BotFlowRecord
import com.example.data.firestore.BotLogRecord
import com.example.data.firestore.BotMemberRecord
import com.example.data.firestore.BotRecord
import com.example.data.firestore.BotScriptRecord
import com.example.data.firestore.RabotRepository
import com.example.data.rubika.RubikaApiClient
import com.example.domain.BlockType
import com.example.domain.BotAction
import com.example.domain.BotExecutionEngine
import com.example.domain.BotTemplate
import com.example.domain.FlowDiagnostic
import com.example.domain.FlowEdge
import com.example.domain.FlowNode
import com.example.domain.FlowValidator
import com.example.domain.RabotScriptEngine
import com.example.domain.ScriptDiagnostic
import com.example.domain.TemplateCatalog
import com.example.security.ThemeMode
import com.example.security.TokenVault
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class SimulatorMessage(
    val id: String,
    val fromBot: Boolean,
    val text: String,
    val buttons: List<String> = emptyList(),
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList()
)

data class AiSandboxMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class RabotViewModel(
    private val repository: RabotRepository,
    private val rubikaClient: RubikaApiClient,
    private val aiRepository: GeminiAiRepository,
    private val tokenVault: TokenVault,
    private val currentUserId: String
) : ViewModel() {

    val botsState: StateFlow<UiState<List<BotRecord>>> = repository.observeBots(currentUserId)
        .map<List<BotRecord>, UiState<List<BotRecord>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing bots", root)
            emit(UiState.Error(root.message ?: "خطا در دریافت لیست ربات‌ها"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedBotId = MutableStateFlow<String?>(null)
    val selectedBotId: StateFlow<String?> = _selectedBotId.asStateFlow()

    val flowsState: StateFlow<List<BotFlowRecord>> = _selectedBotId.flatMapLatest { botId ->
        if (botId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeFlows(currentUserId, botId).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val scriptsState: StateFlow<List<BotScriptRecord>> = _selectedBotId.flatMapLatest { botId ->
        if (botId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeScripts(currentUserId, botId).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val automationsState: StateFlow<List<AutomationRuleRecord>> = _selectedBotId.flatMapLatest { botId ->
        if (botId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeAutomations(currentUserId, botId).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val membersState: StateFlow<List<BotMemberRecord>> = _selectedBotId.flatMapLatest { botId ->
        if (botId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeMembers(currentUserId, botId).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val logsState: StateFlow<List<BotLogRecord>> = _selectedBotId.flatMapLatest { botId ->
        if (botId.isNullOrBlank()) flowOf(emptyList())
        else repository.observeLogs(currentUserId, botId).catch { emit(emptyList()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val aiSettingsState: StateFlow<AiSettingsRecord?> = _selectedBotId.flatMapLatest { botId ->
        if (botId.isNullOrBlank()) flowOf(null)
        else repository.observeAiSettings(currentUserId, botId).catch { emit(null) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val themeMode: StateFlow<ThemeMode> = tokenVault.observeThemeMode()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.DARK)

    private val _flowNodes = MutableStateFlow<List<FlowNode>>(TemplateCatalog.allTemplates.first().nodes)
    val flowNodes: StateFlow<List<FlowNode>> = _flowNodes.asStateFlow()

    private val _flowEdges = MutableStateFlow<List<FlowEdge>>(TemplateCatalog.allTemplates.first().edges)
    val flowEdges: StateFlow<List<FlowEdge>> = _flowEdges.asStateFlow()

    private val _flowDiagnostics = MutableStateFlow<List<FlowDiagnostic>>(emptyList())
    val flowDiagnostics: StateFlow<List<FlowDiagnostic>> = _flowDiagnostics.asStateFlow()

    private val _scriptCode = MutableStateFlow(TemplateCatalog.allTemplates.first().scriptCode)
    val scriptCode: StateFlow<String> = _scriptCode.asStateFlow()

    private val _scriptFileName = MutableStateFlow("main.rbs")
    val scriptFileName: StateFlow<String> = _scriptFileName.asStateFlow()

    private val _scriptDiagnostics = MutableStateFlow<List<ScriptDiagnostic>>(emptyList())
    val scriptDiagnostics: StateFlow<List<ScriptDiagnostic>> = _scriptDiagnostics.asStateFlow()

    private val _simulatorMessages = MutableStateFlow<List<SimulatorMessage>>(
        listOf(
            SimulatorMessage(
                id = "sim_init",
                fromBot = true,
                text = "شبیه‌ساز زنده روبیکا آماده است. دستور /start یا یک پیام آزمایشی ارسال کنید."
            )
        )
    )
    val simulatorMessages: StateFlow<List<SimulatorMessage>> = _simulatorMessages.asStateFlow()

    private val _aiSandboxMessages = MutableStateFlow<List<AiSandboxMessage>>(emptyList())
    val aiSandboxMessages: StateFlow<List<AiSandboxMessage>> = _aiSandboxMessages.asStateFlow()

    private val _aiStreamingText = MutableStateFlow<String?>(null)
    val aiStreamingText: StateFlow<String?> = _aiStreamingText.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pollingBotId = MutableStateFlow<String?>(null)
    val pollingBotId: StateFlow<String?> = _pollingBotId.asStateFlow()

    private var pollingJob: Job? = null
    private var lastOffsetId: String? = null

    init {
        viewModelScope.launch {
            botsState.collect { state ->
                if (state is UiState.Success) {
                    val bots = state.data
                    val current = _selectedBotId.value
                    if (bots.isNotEmpty() && (current == null || bots.none { it.id == current })) {
                        selectBot(bots.first().id)
                    }
                }
            }
        }
        viewModelScope.launch {
            flowsState.collect { flows ->
                val activeFlow = flows.firstOrNull() ?: return@collect
                val parsedNodes = activeFlow.nodes.mapNotNull { FlowNode.fromMap(it) }
                val parsedEdges = activeFlow.edges.mapNotNull { FlowEdge.fromMap(it) }
                if (parsedNodes.isNotEmpty()) {
                    _flowNodes.value = parsedNodes
                    _flowEdges.value = parsedEdges
                }
            }
        }
        viewModelScope.launch {
            scriptsState.collect { scripts ->
                val activeScript = scripts.firstOrNull() ?: return@collect
                _scriptFileName.value = activeScript.fileName
                _scriptCode.value = activeScript.code
                _scriptDiagnostics.value = RabotScriptEngine.validate(activeScript.code)
            }
        }
    }

    fun selectBot(botId: String) {
        _selectedBotId.value = botId
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            tokenVault.setThemeMode(mode)
        }
    }

    fun verifyAndCreateBot(rawToken: String, customTitle: String) {
        viewModelScope.launch {
            val trimmedToken = rawToken.trim()
            if (trimmedToken.length < 10) {
                _statusBanner.value = "فرمت توکن ربات روبیکا معتبر نیست."
                return@launch
            }
            _isBusy.value = true
            val meResult = rubikaClient.getMe(trimmedToken)
            meResult.onSuccess { botInfo ->
                val title = customTitle.trim().ifEmpty { botInfo.botTitle ?: "ربات روبیکا" }
                val createRes = repository.createBot(
                    botTitle = title,
                    username = botInfo.username.orEmpty(),
                    rubikaBotId = botInfo.botId.orEmpty(),
                    description = botInfo.description.orEmpty(),
                    tokenPreview = TokenVault.maskToken(trimmedToken),
                    connectionStatus = "CONNECTED",
                    activeMode = "VISUAL"
                )
                createRes.onSuccess { newBotId ->
                    tokenVault.saveToken(newBotId, trimmedToken)
                    seedInitialBotResources(newBotId, title)
                    _selectedBotId.value = newBotId
                    _statusBanner.value = "ربات «$title» با موفقیت متصل و ذخیره شد."
                }.onFailure { err ->
                    _statusBanner.value = err.message ?: "خطا در ذخیره ربات"
                }
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "اعتبارسنجی توکن در روبیکا ناموفق بود."
            }
            _isBusy.value = false
        }
    }

    fun createDraftBot(title: String, username: String, description: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createBot(
                botTitle = title.ifBlank { "پروژه جدید روبیکا" },
                username = username.removePrefix("@"),
                rubikaBotId = "",
                description = description,
                tokenPreview = "متصل‌نشده",
                connectionStatus = "DISCONNECTED",
                activeMode = "VISUAL"
            )
            res.onSuccess { newBotId ->
                seedInitialBotResources(newBotId, title)
                _selectedBotId.value = newBotId
                _statusBanner.value = "پروژه ربات با موفقیت ایجاد شد. برای اتصال واقعی، توکن روبیکا را ثبت کنید."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در ایجاد پروژه"
            }
            _isBusy.value = false
        }
    }

    fun attachTokenToExistingBot(botId: String, rawToken: String) {
        viewModelScope.launch {
            val clean = rawToken.trim()
            if (clean.length < 10) {
                _statusBanner.value = "لطفاً توکن معتبر روبیکا وارد کنید."
                return@launch
            }
            _isBusy.value = true
            rubikaClient.getMe(clean).onSuccess { info ->
                tokenVault.saveToken(botId, clean)
                repository.updateBot(
                    botId,
                    mapOf(
                        "botTitle" to (info.botTitle ?: "ربات روبیکا"),
                        "username" to info.username.orEmpty(),
                        "rubikaBotId" to info.botId.orEmpty(),
                        "tokenPreview" to TokenVault.maskToken(clean),
                        "connectionStatus" to "CONNECTED"
                    )
                )
                repository.addLog(botId, "SUCCESS", "getMe", "اتصال ربات به API روبیکا تایید شد")
                _statusBanner.value = "توکن با موفقیت متصل و تایید شد."
            }.onFailure { err ->
                repository.addLog(botId, "ERROR", "getMe", err.message ?: "خطای اتصال توکن")
                _statusBanner.value = err.message ?: "خطا در بررسی توکن"
            }
            _isBusy.value = false
        }
    }

    private suspend fun seedInitialBotResources(botId: String, botTitle: String) {
        val defaultTemplate = TemplateCatalog.allTemplates.first()
        repository.saveFlow(
            botId = botId,
            flowId = "flow_main",
            title = "جریان اصلی $botTitle",
            nodes = defaultTemplate.nodes.map { it.toFirestoreMap() },
            edges = defaultTemplate.edges.map { it.toFirestoreMap() },
            published = true,
            version = 1L
        )
        repository.saveScript(
            botId = botId,
            scriptId = "script_main",
            fileName = "main.rbs",
            code = defaultTemplate.scriptCode,
            version = 1L,
            active = true
        )
        repository.saveAiSettings(
            AiSettingsRecord(
                botId = botId,
                enabled = false,
                personaName = "دستیار $botTitle"
            )
        )
        repository.addLog(botId, "INFO", "init", "فضای کاری ربات راه‌اندازی شد")
    }

    fun deleteBot(botId: String) {
        viewModelScope.launch {
            if (_pollingBotId.value == botId) {
                stopPolling()
            }
            tokenVault.deleteToken(botId)
            repository.deleteBot(botId).onSuccess {
                _statusBanner.value = "ربات حذف شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در حذف ربات"
            }
        }
    }

    fun setBotMode(botId: String, mode: String) {
        viewModelScope.launch {
            repository.updateBot(botId, mapOf("activeMode" to mode))
            repository.addLog(botId, "INFO", "mode", "حالت اجرای ربات به $mode تغییر یافت")
        }
    }

    fun toggleLivePolling(bot: BotRecord) {
        if (_pollingBotId.value == bot.id) {
            stopPolling()
            return
        }
        viewModelScope.launch {
            val token = tokenVault.getToken(bot.id)
            if (token.isNullOrBlank()) {
                _statusBanner.value = "ابتدا توکن معتبر روبیکا را برای این ربات متصل کنید."
                return@launch
            }
            stopPolling()
            _pollingBotId.value = bot.id
            repository.updateBot(bot.id, mapOf("active" to true, "connectionStatus" to "CONNECTED"))
            repository.addLog(bot.id, "SUCCESS", "getUpdates", "دریافت زنده رویدادهای روبیکا آغاز شد")

            pollingJob = viewModelScope.launch {
                while (isActive) {
                    val result = rubikaClient.getUpdates(token, lastOffsetId, limit = 50)
                    result.onSuccess { updatesRes ->
                        if (!updatesRes.nextOffsetId.isNullOrBlank()) {
                            lastOffsetId = updatesRes.nextOffsetId
                        }
                        for (update in updatesRes.updates) {
                            val chatId = update.chatId ?: continue
                            val msg = update.newMessage ?: continue
                            if (msg.senderType == "Bot") continue
                            val text = msg.text.orEmpty()
                            val senderId = msg.senderId ?: chatId
                            val btnId = msg.auxData?.buttonId

                            repository.upsertMember(
                                botId = bot.id,
                                memberId = senderId,
                                chatId = chatId,
                                senderId = senderId,
                                displayName = "کاربر ${senderId.takeLast(4)}",
                                incrementInteraction = true
                            )
                            repository.addLog(bot.id, "INFO", "receiveUpdate", "پیام از $senderId: ${text.take(40)}", chatId)

                            val currentBots = (botsState.value as? UiState.Success)?.data.orEmpty()
                            val freshBot = currentBots.firstOrNull { it.id == bot.id } ?: bot
                            val aiConfig = aiSettingsState.value ?: AiSettingsRecord(botId = bot.id)

                            val actions = mutableListOf<BotAction>()
                            when (freshBot.activeMode) {
                                "CODE" -> actions.addAll(RabotScriptEngine.evaluate(_scriptCode.value, text, btnId))
                                "AI" -> actions.add(BotAction.AskAi(text))
                                else -> actions.addAll(BotExecutionEngine.evaluateFlow(_flowNodes.value, _flowEdges.value, text, btnId))
                            }
                            actions.addAll(BotExecutionEngine.evaluateAutomations(automationsState.value, text))

                            if (actions.isEmpty() && aiConfig.enabled) {
                                actions.add(BotAction.AskAi(text))
                            }

                            BotExecutionEngine.dispatchActionsToRubika(
                                rubikaClient = rubikaClient,
                                aiRepository = aiRepository,
                                token = token,
                                chatId = chatId,
                                replyToMessageId = msg.messageId,
                                actions = actions,
                                aiSettings = aiConfig,
                                onLog = { lvl, method, summary ->
                                    repository.addLog(bot.id, lvl, method, summary, chatId)
                                }
                            )
                        }
                    }.onFailure { err ->
                        repository.addLog(bot.id, "WARN", "getUpdates", err.message ?: "خطای موقت در دریافت آپدیت")
                    }
                    delay(4000L)
                }
            }
        }
    }

    fun stopPolling() {
        val currentId = _pollingBotId.value
        pollingJob?.cancel()
        pollingJob = null
        _pollingBotId.value = null
        if (!currentId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.updateBot(currentId, mapOf("active" to false))
                repository.addLog(currentId, "INFO", "stop", "دریافت زنده متوقف شد")
            }
        }
    }

    fun syncCommandsToRubika(botId: String) {
        viewModelScope.launch {
            val token = tokenVault.getToken(botId)
            if (token.isNullOrBlank()) {
                _statusBanner.value = "برای ارسال دستورات به روبیکا ابتدا توکن متصل کنید."
                return@launch
            }
            val commands = RabotScriptEngine.extractCommands(_scriptCode.value).ifEmpty {
                _flowNodes.value
                    .filter { it.type == BlockType.COMMAND || it.type == BlockType.START }
                    .map {
                        val cmd = it.payload.removePrefix("/").ifBlank { "start" }
                        com.example.data.rubika.RubikaBotCommand(cmd, it.title)
                    }
            }
            _isBusy.value = true
            rubikaClient.setCommands(token, commands).onSuccess {
                repository.addLog(botId, "SUCCESS", "setCommands", "${commands.size} دستور در روبیکا ثبت شد")
                _statusBanner.value = "دستورات ربات در روبیکا همگام‌سازی شدند."
            }.onFailure { err ->
                repository.addLog(botId, "ERROR", "setCommands", err.message ?: "خطا")
                _statusBanner.value = err.message ?: "خطا در ثبت دستورات"
            }
            _isBusy.value = false
        }
    }

    fun registerWebhookEndpoint(botId: String, url: String, type: String) {
        viewModelScope.launch {
            val token = tokenVault.getToken(botId)
            if (token.isNullOrBlank()) {
                _statusBanner.value = "ابتدا توکن ربات را متصل کنید."
                return@launch
            }
            if (!url.startsWith("https://")) {
                _statusBanner.value = "آدرس وب‌هوک روبیکا باید با https:// آغاز شود."
                return@launch
            }
            _isBusy.value = true
            rubikaClient.updateBotEndpoints(token, url.trim(), type).onSuccess {
                repository.addLog(botId, "SUCCESS", "updateBotEndpoints", "وب‌هوک $type ثبت شد")
                _statusBanner.value = "Endpoint روبیکا با موفقیت تنظیم شد."
            }.onFailure { err ->
                repository.addLog(botId, "ERROR", "updateBotEndpoints", err.message ?: "خطا")
                _statusBanner.value = err.message ?: "خطا در ثبت وب‌هوک"
            }
            _isBusy.value = false
        }
    }

    fun sendManualRubikaMessage(botId: String, chatId: String, text: String) {
        viewModelScope.launch {
            val token = tokenVault.getToken(botId)
            if (token.isNullOrBlank()) {
                _statusBanner.value = "ابتدا توکن ربات را متصل کنید."
                return@launch
            }
            _isBusy.value = true
            rubikaClient.sendMessage(token, chatId.trim(), text.trim()).onSuccess {
                repository.addLog(botId, "SUCCESS", "sendMessage", "پیام دستی به $chatId ارسال شد", chatId)
                _statusBanner.value = "پیام با موفقیت از طریق API روبیکا ارسال شد."
            }.onFailure { err ->
                repository.addLog(botId, "ERROR", "sendMessage", err.message ?: "خطای ارسال", chatId)
                _statusBanner.value = err.message ?: "خطا در ارسال پیام"
            }
            _isBusy.value = false
        }
    }

    fun addFlowNode(type: BlockType) {
        val current = _flowNodes.value
        val newId = "n_${System.currentTimeMillis().toString().takeLast(5)}"
        val last = current.lastOrNull()
        val newX = if (last != null) ((last.x + 210f) % 480f).coerceAtLeast(30f) else 60f
        val newY = if (last != null) (last.y + 150f).coerceAtMost(980f) else 40f
        val newNode = FlowNode(
            id = newId,
            type = type,
            title = type.titleFa,
            payload = type.defaultPayload,
            x = newX,
            y = newY
        )
        _flowNodes.value = current + newNode
        if (last != null) {
            _flowEdges.value = _flowEdges.value + FlowEdge("e_${System.currentTimeMillis()}", last.id, newId)
        }
        validateCurrentFlow()
    }

    fun moveFlowNode(nodeId: String, dx: Float, dy: Float) {
        _flowNodes.value = _flowNodes.value.map { node ->
            if (node.id == nodeId) {
                node.copy(
                    x = (node.x + dx).coerceIn(10f, 1200f),
                    y = (node.y + dy).coerceIn(10f, 1400f)
                )
            } else node
        }
    }

    fun updateFlowNode(nodeId: String, title: String, payload: String) {
        _flowNodes.value = _flowNodes.value.map { node ->
            if (node.id == nodeId) node.copy(title = title, payload = payload) else node
        }
        validateCurrentFlow()
    }

    fun duplicateFlowNode(nodeId: String) {
        val target = _flowNodes.value.firstOrNull { it.id == nodeId } ?: return
        val copyId = "n_${System.currentTimeMillis().toString().takeLast(5)}"
        _flowNodes.value = _flowNodes.value + target.copy(
            id = copyId,
            title = "${target.title} (کپی)",
            x = target.x + 40f,
            y = target.y + 130f
        )
        validateCurrentFlow()
    }

    fun deleteFlowNode(nodeId: String) {
        _flowNodes.value = _flowNodes.value.filterNot { it.id == nodeId }
        _flowEdges.value = _flowEdges.value.filterNot { it.fromId == nodeId || it.toId == nodeId }
        validateCurrentFlow()
    }

    fun connectFlowNodes(fromId: String, toId: String) {
        if (fromId == toId) return
        if (_flowEdges.value.any { it.fromId == fromId && it.toId == toId }) return
        _flowEdges.value = _flowEdges.value + FlowEdge("e_${System.currentTimeMillis()}", fromId, toId)
        validateCurrentFlow()
    }

    fun removeEdge(edgeId: String) {
        _flowEdges.value = _flowEdges.value.filterNot { it.id == edgeId }
        validateCurrentFlow()
    }

    fun validateCurrentFlow() {
        _flowDiagnostics.value = FlowValidator.validate(_flowNodes.value, _flowEdges.value)
    }

    fun saveCurrentFlow() {
        val botId = _selectedBotId.value ?: return
        viewModelScope.launch {
            val currentVersion = flowsState.value.firstOrNull()?.version ?: 0L
            repository.saveFlow(
                botId = botId,
                flowId = "flow_main",
                title = "جریان اصلی",
                nodes = _flowNodes.value.map { it.toFirestoreMap() },
                edges = _flowEdges.value.map { it.toFirestoreMap() },
                published = true,
                version = currentVersion + 1L
            ).onSuccess {
                repository.addLog(botId, "SUCCESS", "saveFlow", "جریان بصری ذخیره شد (نسخه ${currentVersion + 1})")
                _statusBanner.value = "جریان بصری در فضای ابری ذخیره شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در ذخیره جریان"
            }
        }
    }

    fun generateAiFlow(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            aiRepository.generateFlowFromPrompt(prompt).onSuccess { draft ->
                val nodes = draft.nodes.mapNotNull { FlowNode.fromMap(it) }
                val edges = draft.edges.mapNotNull { FlowEdge.fromMap(it) }
                if (nodes.isNotEmpty()) {
                    _flowNodes.value = nodes
                    _flowEdges.value = edges
                    validateCurrentFlow()
                    _statusBanner.value = "جریان «${draft.title}» با جمنای ساخته شد."
                }
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در تولید جریان با جمنای"
            }
            _isBusy.value = false
        }
    }

    fun updateScriptCode(newCode: String) {
        _scriptCode.value = newCode
        _scriptDiagnostics.value = RabotScriptEngine.validate(newCode)
    }

    fun updateScriptFileName(name: String) {
        _scriptFileName.value = name
    }

    fun insertScriptSnippet(snippet: String) {
        val current = _scriptCode.value
        val updated = if (current.isBlank()) snippet else "$current\n\n$snippet"
        updateScriptCode(updated)
    }

    fun saveCurrentScript() {
        val botId = _selectedBotId.value ?: return
        viewModelScope.launch {
            val currentVersion = scriptsState.value.firstOrNull()?.version ?: 0L
            repository.saveScript(
                botId = botId,
                scriptId = "script_main",
                fileName = _scriptFileName.value,
                code = _scriptCode.value,
                version = currentVersion + 1L,
                active = true
            ).onSuccess {
                repository.addLog(botId, "SUCCESS", "saveScript", "کد ${_scriptFileName.value} ذخیره شد (نسخه ${currentVersion + 1})")
                _statusBanner.value = "اسکریپت با موفقیت ذخیره و نسخه‌بندی شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در ذخیره اسکریپت"
            }
        }
    }

    fun generateAiScript(prompt: String) {
        if (prompt.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            aiRepository.generateScriptFromPrompt(prompt).onSuccess { code ->
                updateScriptCode(code)
                _statusBanner.value = "اسکریپت RabotScript با جمنای تولید شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در تولید کد با جمنای"
            }
            _isBusy.value = false
        }
    }

    fun sendSimulatorMessage(input: String, useCodeMode: Boolean) {
        val clean = input.trim()
        if (clean.isEmpty()) return
        val userMsg = SimulatorMessage(id = "u_${System.currentTimeMillis()}", fromBot = false, text = clean)
        _simulatorMessages.value = _simulatorMessages.value + userMsg

        viewModelScope.launch {
            val actions = if (useCodeMode) {
                RabotScriptEngine.evaluate(_scriptCode.value, clean)
            } else {
                BotExecutionEngine.evaluateFlow(_flowNodes.value, _flowEdges.value, clean)
            }
            if (actions.isEmpty()) {
                _simulatorMessages.value = _simulatorMessages.value + SimulatorMessage(
                    id = "b_${System.currentTimeMillis()}",
                    fromBot = true,
                    text = "هیچ محرک یا شرطی با پیام «$clean» مطابقت نداشت."
                )
                return@launch
            }
            for (action in actions) {
                when (action) {
                    is BotAction.SendText -> {
                        _simulatorMessages.value = _simulatorMessages.value + SimulatorMessage(
                            id = "b_${System.currentTimeMillis()}_${action.hashCode()}",
                            fromBot = true,
                            text = action.text,
                            buttons = action.buttons
                        )
                    }
                    is BotAction.SendPoll -> {
                        _simulatorMessages.value = _simulatorMessages.value + SimulatorMessage(
                            id = "b_${System.currentTimeMillis()}_${action.hashCode()}",
                            fromBot = true,
                            text = "نظرسنجی جدید:",
                            pollQuestion = action.question,
                            pollOptions = action.options
                        )
                    }
                    is BotAction.AskAi -> {
                        val settings = aiSettingsState.value ?: AiSettingsRecord(botId = _selectedBotId.value.orEmpty(), enabled = true)
                        val reply = aiRepository.generateSingleReply(settings, action.prompt)
                        val text = reply.getOrElse { "خطای جمنای: ${it.message}" }
                        _simulatorMessages.value = _simulatorMessages.value + SimulatorMessage(
                            id = "b_${System.currentTimeMillis()}_ai",
                            fromBot = true,
                            text = text
                        )
                    }
                    is BotAction.SaveUserData -> {
                        _simulatorMessages.value = _simulatorMessages.value + SimulatorMessage(
                            id = "b_${System.currentTimeMillis()}_db",
                            fromBot = true,
                            text = "داده ثبت شد: ${action.key} = ${action.value}"
                        )
                    }
                    is BotAction.SetCommands -> Unit
                }
            }
        }
    }

    fun resetSimulator() {
        _simulatorMessages.value = listOf(
            SimulatorMessage(
                id = "sim_reset",
                fromBot = true,
                text = "شبیه‌ساز بازنشانی شد. پیام جدید ارسال کنید."
            )
        )
    }

    fun saveAiSettings(settings: AiSettingsRecord) {
        viewModelScope.launch {
            repository.saveAiSettings(settings).onSuccess {
                _statusBanner.value = "تنظیمات هوش مصنوعی جمنای ذخیره شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در ذخیره تنظیمات هوش مصنوعی"
            }
        }
    }

    fun sendAiSandboxMessage(prompt: String) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return
        val settings = aiSettingsState.value ?: AiSettingsRecord(
            botId = _selectedBotId.value ?: "preview",
            enabled = true
        )
        val history = _aiSandboxMessages.value.map { msg ->
            (if (msg.fromUser) "user" else "model") to msg.text
        }
        _aiSandboxMessages.value = _aiSandboxMessages.value + AiSandboxMessage(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = clean
        )
        _aiError.value = null
        _aiStreamingText.value = ""

        viewModelScope.launch {
            var latest = ""
            aiRepository.streamBotReply(settings, history, clean)
                .catch { e ->
                    if (e is CancellationException) throw e
                    _aiStreamingText.value = null
                    _aiError.value = e.localizedMessage ?: "خطا در ارتباط با سرویس جمنای"
                }
                .collect { partial ->
                    latest = partial
                    _aiStreamingText.value = partial
                }
            if (latest.isNotBlank()) {
                _aiStreamingText.value = null
                _aiSandboxMessages.value = _aiSandboxMessages.value + AiSandboxMessage(
                    id = "m_${System.currentTimeMillis()}",
                    fromUser = false,
                    text = latest
                )
                val botId = _selectedBotId.value
                if (!botId.isNullOrBlank()) {
                    repository.saveAiSettings(settings.copy(requestsUsed = settings.requestsUsed + 1L))
                }
            } else if (_aiError.value == null) {
                _aiStreamingText.value = null
            }
        }
    }

    fun saveAutomationRule(
        ruleId: String?,
        title: String,
        triggerType: String,
        triggerValue: String,
        actionType: String,
        actionPayload: String,
        rateLimit: Long,
        enabled: Boolean
    ) {
        val botId = _selectedBotId.value ?: return
        viewModelScope.launch {
            val res = if (ruleId.isNullOrBlank()) {
                repository.saveAutomation(
                    botId = botId,
                    title = title,
                    triggerType = triggerType,
                    triggerValue = triggerValue,
                    actionType = actionType,
                    actionPayload = actionPayload,
                    rateLimitPerMin = rateLimit,
                    enabled = enabled
                )
            } else {
                repository.saveAutomation(
                    botId = botId,
                    ruleId = ruleId,
                    title = title,
                    triggerType = triggerType,
                    triggerValue = triggerValue,
                    actionType = actionType,
                    actionPayload = actionPayload,
                    rateLimitPerMin = rateLimit,
                    enabled = enabled
                )
            }
            res.onSuccess {
                _statusBanner.value = "قانون اتوماسیون ذخیره شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در ذخیره قانون"
            }
        }
    }

    fun deleteAutomation(ruleId: String) {
        val botId = _selectedBotId.value ?: return
        viewModelScope.launch {
            repository.deleteAutomation(botId, ruleId)
        }
    }

    fun toggleBanMember(member: BotMemberRecord) {
        val botId = _selectedBotId.value ?: return
        viewModelScope.launch {
            val nextBanned = !member.banned
            val token = tokenVault.getToken(botId)
            if (!token.isNullOrBlank()) {
                if (nextBanned) {
                    rubikaClient.banChatMember(token, member.chatId, member.senderId)
                } else {
                    rubikaClient.unbanChatMember(token, member.chatId, member.senderId)
                }
            }
            repository.upsertMember(
                botId = botId,
                memberId = member.id,
                chatId = member.chatId,
                senderId = member.senderId,
                displayName = member.displayName,
                username = member.username,
                roleLabel = if (nextBanned) "BLOCKED" else "USER",
                tags = member.tags,
                note = member.note,
                banned = nextBanned
            )
            repository.addLog(
                botId,
                "INFO",
                if (nextBanned) "banChatMember" else "unbanChatMember",
                "وضعیت کاربر ${member.displayName} به‌روزرسانی شد",
                member.chatId
            )
        }
    }

    fun addManualMember(chatId: String, displayName: String, tag: String, note: String) {
        val botId = _selectedBotId.value ?: return
        if (chatId.isBlank() || displayName.isBlank()) return
        viewModelScope.launch {
            repository.upsertMember(
                botId = botId,
                memberId = chatId.trim(),
                chatId = chatId.trim(),
                senderId = chatId.trim(),
                displayName = displayName.trim(),
                tags = if (tag.isBlank()) emptyList() else listOf(tag.trim()),
                note = note.trim()
            ).onSuccess {
                _statusBanner.value = "کاربر در فهرست مخاطبان ربات ثبت شد."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "خطا در ثبت کاربر"
            }
        }
    }

    fun applyTemplate(template: BotTemplate) {
        _flowNodes.value = template.nodes
        _flowEdges.value = template.edges
        updateScriptCode(template.scriptCode)
        validateCurrentFlow()

        val botId = _selectedBotId.value
        if (botId != null) {
            viewModelScope.launch {
                repository.saveFlow(
                    botId = botId,
                    flowId = "flow_main",
                    title = template.title,
                    nodes = template.nodes.map { it.toFirestoreMap() },
                    edges = template.edges.map { it.toFirestoreMap() },
                    published = true,
                    version = (flowsState.value.firstOrNull()?.version ?: 0L) + 1L
                )
                repository.saveScript(
                    botId = botId,
                    scriptId = "script_main",
                    fileName = "${template.id}.rbs",
                    code = template.scriptCode,
                    version = (scriptsState.value.firstOrNull()?.version ?: 0L) + 1L,
                    active = true
                )
                repository.addLog(botId, "SUCCESS", "template", "قالب «${template.title}» روی ربات اعمال شد")
                _statusBanner.value = "قالب «${template.title}» روی ربات فعلی نصب شد."
            }
        } else {
            _statusBanner.value = "قالب «${template.title}» در ویرایشگر بارگذاری شد."
        }
    }

    override fun onCleared() {
        super.onCleared()
        pollingJob?.cancel()
    }

    private companion object {
        const val TAG = "RabotViewModel"
    }
}
