package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppDatabase
import com.example.data.OfflineStudioRepository
import com.example.ui.InspectorPanel
import com.example.ui.LeftToolbox
import com.example.ui.SplashScreen
import com.example.ui.StageCanvas
import com.example.ui.StudioDialogsHost
import com.example.ui.TimelinePanel
import com.example.ui.TopMenuAndOptionsBar
import com.example.ui.theme.ProGold
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioMenuBar
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanelElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.ToonzityTheme
import com.example.viewmodel.StudioDialog
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ToonzityTheme {
                ToonzityApp()
            }
        }
    }
}

@Composable
fun ToonzityApp() {
    val viewModel: StudioViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = AppDatabase.getInstance(app)
                StudioViewModel(OfflineStudioRepository(db.studioDao()))
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (state.inspectorOpen) {
        BackHandler { viewModel.toggleInspector(false) }
    }
    if (state.activeDialog != StudioDialog.NONE) {
        BackHandler { viewModel.closeDialog() }
    }

    Box(modifier = Modifier.fillMaxSize().background(StudioObsidian)) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = StudioObsidian,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // 1. Top Menu Bar + Tool Options Bar
                TopMenuAndOptionsBar(state = state, viewModel = viewModel)

                // 2. Main Studio Workspace (Adaptive Portrait + Landscape)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val isWide = maxWidth >= 680.dp

                    Row(modifier = Modifier.fillMaxSize()) {
                        // Left Moho Toolbox
                        LeftToolbox(
                            activeTool = state.activeTool,
                            twoColumns = isWide,
                            onSelectTool = { viewModel.selectTool(it) }
                        )

                        // Center Stage Canvas + Overlay Inspector on Portrait
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            StageCanvas(
                                state = state,
                                viewModel = viewModel,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Portrait Inspector Toggle Pill
                            if (!isWide) {
                                Surface(
                                    color = StudioPanelElevated.copy(alpha = 0.94f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, ProGold),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 32.dp, end = 8.dp)
                                        .heightIn(min = 48.dp)
                                        .clickable { viewModel.toggleInspector() }
                                        .testTag("portrait_inspector_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Layers, contentDescription = null, tint = ProGold)
                                        Text(
                                            text = if (state.inspectorOpen) "Hide Panel" else "Studio Panels",
                                            fontSize = 13.sp,
                                            color = TextPrimary
                                        )
                                    }
                                }
                            }

                            // Portrait Overlay Inspector Sheet
                            if (!isWide && state.inspectorOpen) {
                                InspectorPanel(
                                    state = state,
                                    viewModel = viewModel,
                                    onClose = { viewModel.toggleInspector(false) },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxWidth(0.86f)
                                        .fillMaxHeight()
                                )
                            }
                        }

                        // Landscape Docked Right Inspector Panel
                        if (isWide) {
                            InspectorPanel(
                                state = state,
                                viewModel = viewModel,
                                onClose = null,
                                modifier = Modifier
                                    .width(310.dp)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                // 3. Bottom Moho 14 Timeline (Full Width)
                TimelinePanel(state = state, viewModel = viewModel)

                // 4. Bottom Version & Branding Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StudioMenuBar)
                        .border(0.5.dp, StudioBorderSubtle)
                        .clickable { viewModel.openDialog(StudioDialog.ABOUT) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("version_bar"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Toonzity PRO v2.0.0 by Tinotenda Arthur Chimhawi | Offline | PRO UNLOCKED",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = ProGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Studio Modals (Projects, Local Leaderboard, Export PRO, About, Smart Bone, Actions, Text)
        StudioDialogsHost(
            state = state,
            projects = projects,
            leaderboard = leaderboard,
            viewModel = viewModel
        )

        // Splash Screen on Load
        AnimatedVisibility(
            visible = state.showSplash,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            SplashScreen(onDismiss = { viewModel.dismissSplash() })
        }
    }
}
