package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.GeminiAiRepository
import com.example.data.firestore.RabotRepository
import com.example.data.rubika.RubikaApiClient
import com.example.security.ThemeMode
import com.example.security.TokenVault
import com.example.security.configureAppCheck
import com.example.ui.RabotViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthWelcomeScreen
import com.example.ui.screens.AiAutomationScreen
import com.example.ui.screens.BotsManagerScreen
import com.example.ui.screens.BuilderHubScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ToolsAndTemplatesScreen
import com.example.ui.theme.RabotBuilderTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                RabotAppRoot()
            }
        }
    }
}

private enum class MainTab(val title: String, val icon: ImageVector, val tag: String) {
    DASHBOARD("داشبورد", Icons.Rounded.Dashboard, "nav_dashboard"),
    BOTS("ربات‌ها", Icons.Rounded.SmartToy, "nav_bots"),
    BUILDER("طراحی ربات", Icons.Rounded.Hub, "nav_builder"),
    AI_AUTO("هوش و اتوماسیون", Icons.Rounded.AutoAwesome, "nav_ai_auto"),
    TOOLS("قالب و تنظیمات", Icons.Rounded.Storefront, "nav_tools")
}

@Composable
private fun RabotAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        RabotBuilderTheme(darkTheme = true) {
            Surface(modifier = Modifier.fillMaxSize()) {
                AuthWelcomeScreen(onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                })
            }
        }
    } else {
        key(user.uid) {
            val viewModel: RabotViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        RabotViewModel(
                            repository = RabotRepository(db),
                            rubikaClient = RubikaApiClient(),
                            aiRepository = GeminiAiRepository(),
                            tokenVault = TokenVault(app),
                            currentUserId = user.uid
                        )
                    }
                }
            )
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            RabotBuilderTheme(darkTheme = darkTheme) {
                RabotMainShell(viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RabotMainShell(viewModel: RabotViewModel) {
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var builderInitialSubTab by rememberSaveable { mutableIntStateOf(0) }
    var openAddBotDialog by rememberSaveable { mutableStateOf(false) }

    val botsState by viewModel.botsState.collectAsStateWithLifecycle()
    val selectedBotId by viewModel.selectedBotId.collectAsStateWithLifecycle()
    val pollingBotId by viewModel.pollingBotId.collectAsStateWithLifecycle()
    val members by viewModel.membersState.collectAsStateWithLifecycle()
    val logs by viewModel.logsState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (selectedTabIndex != 0) {
        BackHandler {
            selectedTabIndex = 0
        }
    }

    val bots = (botsState as? UiState.Success)?.data.orEmpty()
    val activeBot = bots.firstOrNull { it.id == selectedBotId } ?: bots.firstOrNull()
    val currentTab = MainTab.entries[selectedTabIndex]

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = currentTab.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (activeBot != null) {
                                Text(
                                    text = activeBot.botTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (isCompact) {
                    NavigationBar {
                        MainTab.entries.forEachIndexed { idx, tab ->
                            NavigationBarItem(
                                selected = selectedTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isCompact) {
                    NavigationRail {
                        MainTab.entries.forEachIndexed { idx, tab ->
                            NavigationRailItem(
                                selected = selectedTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                icon = { Icon(tab.icon, contentDescription = tab.title) },
                                label = { Text(tab.title, maxLines = 1) },
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (botsState) {
                        is UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = (botsState as UiState.Error).message,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        }
                        is UiState.Success -> {
                            when (currentTab) {
                                MainTab.DASHBOARD -> DashboardScreen(
                                    bots = bots,
                                    activeBot = activeBot,
                                    pollingBotId = pollingBotId,
                                    members = members,
                                    logs = logs,
                                    onOpenVisualBuilder = {
                                        builderInitialSubTab = 0
                                        selectedTabIndex = MainTab.BUILDER.ordinal
                                    },
                                    onOpenCodeBuilder = {
                                        builderInitialSubTab = 1
                                        selectedTabIndex = MainTab.BUILDER.ordinal
                                    },
                                    onOpenAddBot = {
                                        openAddBotDialog = true
                                        selectedTabIndex = MainTab.BOTS.ordinal
                                    }
                                )
                                MainTab.BOTS -> BotsManagerScreen(
                                    viewModel = viewModel,
                                    bots = bots,
                                    selectedBotId = activeBot?.id,
                                    pollingBotId = pollingBotId,
                                    isBusy = isBusy,
                                    showAddDialogInitially = openAddBotDialog,
                                    onAddDialogDismissed = { openAddBotDialog = false }
                                )
                                MainTab.BUILDER -> BuilderHubScreen(
                                    viewModel = viewModel,
                                    activeBot = activeBot,
                                    initialTab = builderInitialSubTab
                                )
                                MainTab.AI_AUTO -> AiAutomationScreen(
                                    viewModel = viewModel,
                                    activeBot = activeBot
                                )
                                MainTab.TOOLS -> ToolsAndTemplatesScreen(
                                    viewModel = viewModel,
                                    activeBot = activeBot,
                                    onTemplateInstalled = {
                                        builderInitialSubTab = 0
                                        selectedTabIndex = MainTab.BUILDER.ordinal
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
