package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.LeaderboardEntity
import com.example.data.ProjectEntity
import com.example.export.ExportConfig
import com.example.export.ExportFormat
import com.example.export.ExportResolution
import com.example.model.BoneSwitchTarget
import com.example.model.LayerType
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldBright
import com.example.ui.theme.ProGoldDim
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelElevated
import com.example.ui.theme.StudioPanelSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VectorCyan
import com.example.viewmodel.ColorPickerTarget
import com.example.viewmodel.StudioDialog
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun StudioDialogsHost(
    state: StudioUiState,
    projects: List<ProjectEntity>,
    leaderboard: List<LeaderboardEntity>,
    viewModel: StudioViewModel
) {
    when (state.activeDialog) {
        StudioDialog.PROJECTS -> ProjectsDialog(state, projects, viewModel)
        StudioDialog.LEADERBOARD -> LeaderboardDialog(leaderboard, viewModel)
        StudioDialog.EXPORT -> ExportDialog(state, viewModel)
        StudioDialog.ABOUT -> AboutDialog(viewModel)
        StudioDialog.CREATE_SMART_BONE -> CreateSmartBoneDialog(state, viewModel)
        StudioDialog.ADD_ACTION -> AddActionDialog(viewModel)
        StudioDialog.TEXT_TOOL -> TextToolDialog(viewModel)
        StudioDialog.TIMELINE_RANGE -> TimelineRangeDialog(state, viewModel)
        StudioDialog.COLOR_PICKER -> ProColorPickerDialog(state, viewModel)
        StudioDialog.NONE -> Unit
    }
}

@Composable
private fun ProjectsDialog(
    state: StudioUiState,
    projects: List<ProjectEntity>,
    viewModel: StudioViewModel
) {
    var newTitle by remember { mutableStateOf("") }
    var selectedTemplate by remember { mutableStateOf("hero_rig") }
    var renameText by remember(state.scene.title) { mutableStateOf(state.scene.title) }

    Dialog(onDismissRequest = { viewModel.closeDialog() }) {
        Surface(
            color = StudioPanelDark,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ProGoldDim),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("projects_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = ProGold)
                        Text("Local Phone Projects", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ProGoldBright)
                    }
                    IconButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Text("100% Offline SQLite Auto-Save • No Internet Needed", fontSize = 13.sp, color = CameraEmerald)

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Active Project Name", fontSize = 12.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.renameCurrentProject(renameText) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Rename", fontSize = 14.sp)
                    }
                }

                HorizontalDivider(color = StudioBorderSubtle)
                Text("Create New Offline Scene", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)

                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    placeholder = { Text("Enter scene title...", fontSize = 14.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val templates = listOf(
                    "hero_rig" to "Hero Rig",
                    "lip_sync_stage" to "Lip Sync",
                    "physics_lab" to "Physics",
                    "particle_stage" to "Particles",
                    "blank" to "Blank 1080p"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    templates.forEach { (id, label) ->
                        FilterChip(
                            selected = selectedTemplate == id,
                            onClick = { selectedTemplate = id },
                            label = { Text(label, fontSize = 13.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        viewModel.createNewProject(
                            selectedTemplate,
                            newTitle.ifBlank { templates.first { it.first == selectedTemplate }.second + " Scene" }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("+ Create & Open Scene", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                HorizontalDivider(color = StudioBorderSubtle)
                Text("Saved on Device (${projects.size})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = VectorCyan)

                projects.forEach { proj ->
                    val isCurrent = proj.id == state.scene.projectId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isCurrent) StudioPanelElevated else StudioPanelSurface)
                            .border(1.dp, if (isCurrent) ProGold else StudioBorderSubtle, RoundedCornerShape(8.dp))
                            .clickable { viewModel.loadProject(proj.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = proj.title + if (isCurrent) " (Active)" else "",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isCurrent) ProGoldBright else TextPrimary
                            )
                            Text(
                                text = "${proj.fps}fps • ${proj.layerCount} layers • ${proj.boneCount} bones • ${proj.keyframeCount} keys",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        if (!isCurrent) {
                            IconButton(
                                onClick = { viewModel.deleteProject(proj.id) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Project", tint = BoneRuby)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardDialog(
    leaderboard: List<LeaderboardEntity>,
    viewModel: StudioViewModel
) {
    Dialog(onDismissRequest = { viewModel.closeDialog() }) {
        Surface(
            color = StudioPanelDark,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ProGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("leaderboard_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ProGold)
                        Text("Local Phone Leaderboard", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ProGoldBright)
                    }
                    IconButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Text(
                    text = "Local offline animator milestones saved on your phone only.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                leaderboard.forEachIndexed { idx, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (entry.isCurrentUser) ProGold.copy(alpha = 0.14f) else StudioPanelSurface)
                            .border(1.dp, if (entry.isCurrentUser) ProGold else StudioBorderSubtle, RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = if (idx == 0) ProGold else StudioPanelElevated,
                                shape = CircleShape,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "#${idx + 1}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (idx == 0) StudioObsidian else TextPrimary
                                    )
                                }
                            }
                            Column {
                                Text(entry.animatorName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                                Text("${entry.studioTitle} • ${entry.projectTitle}", fontSize = 12.sp, color = TextSecondary)
                                Text(
                                    text = "${entry.keyframesCount} keys • ${entry.bonesCount} bones • ${entry.exportsCount} exports",
                                    fontSize = 11.sp,
                                    color = VectorCyan
                                )
                            }
                        }
                        Text(
                            text = "${entry.score} pts",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProGoldBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportDialog(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    var config by remember { mutableStateOf(ExportConfig(fps = state.scene.fps)) }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(config.format.mimeType)
    ) { uri ->
        if (uri != null) {
            viewModel.exportProjectOffline(context, config, uri)
        }
    }

    Dialog(onDismissRequest = { if (state.exportProgress == null) viewModel.closeDialog() }) {
        Surface(
            color = StudioPanelDark,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ProGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("export_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Export PRO (100% Offline)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ProGoldBright)
                    IconButton(
                        onClick = { viewModel.closeDialog() },
                        enabled = state.exportProgress == null,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Format selector
                Text("Export Format", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ExportFormat.entries.forEach { fmt ->
                        FilterChip(
                            selected = config.format == fmt,
                            onClick = { config = config.copy(format = fmt) },
                            label = { Text(fmt.label, fontSize = 13.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Resolution
                Text("Resolution", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    ExportResolution.entries.forEach { res ->
                        FilterChip(
                            selected = config.resolution == res,
                            onClick = { config = config.copy(resolution = res) },
                            label = { Text(res.label, fontSize = 13.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // FPS
                Text("Frame Rate (FPS)", fontSize = 14.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { fps ->
                        FilterChip(
                            selected = config.fps == fps,
                            onClick = { config = config.copy(fps = fps) },
                            label = { Text("$fps fps", fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                Text("Quality: ${config.qualityPercent}%", fontSize = 14.sp, color = TextSecondary)
                Slider(
                    value = config.qualityPercent.toFloat(),
                    onValueChange = { config = config.copy(qualityPercent = it.toInt()) },
                    valueRange = 50f..100f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Transparent Background (PNG/Sprite)", fontSize = 14.sp, color = TextPrimary)
                    Switch(
                        checked = config.transparentBackground,
                        onCheckedChange = { config = config.copy(transparentBackground = it) }
                    )
                }

                // Pro No-Watermark badge
                Surface(
                    color = CameraEmerald.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, CameraEmerald)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CameraEmerald)
                        Text(
                            text = "Watermark: OFF (PRO UNLOCKED • Offline On-Device Render)",
                            fontSize = 13.sp,
                            color = TextPrimary
                        )
                    }
                }

                if (state.exportProgress != null) {
                    LinearProgressIndicator(
                        progress = { state.exportProgress },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = ProGold
                    )
                    Text(
                        text = "Rendering offline on phone... ${(state.exportProgress * 100).toInt()}%",
                        fontSize = 13.sp,
                        color = ProGoldBright
                    )
                }

                Button(
                    onClick = {
                        val safeName = state.scene.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "toonzity_export" }
                        createDocumentLauncher.launch("${safeName}.${config.format.extension}")
                    },
                    enabled = state.exportProgress == null,
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("export_confirm_button")
                ) {
                    Text(
                        text = "Export ${config.format.label} (Offline)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutDialog(viewModel: StudioViewModel) {
    Dialog(onDismissRequest = { viewModel.closeDialog() }) {
        Surface(
            color = StudioPanelDark,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.5.dp, ProGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_creator_avatar),
                    contentDescription = "Tinotenda Arthur Chimhawi",
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .border(2.dp, ProGold, CircleShape),
                    contentScale = ContentScale.Crop
                )
                Text("TOONZITY PRO", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = ProGoldBright)
                Text(
                    text = "Toonzity PRO - Created by Tinotenda Arthur Chimhawi - v2.0.0 - Offline Animation Studio",
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Surface(
                    color = ProGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, ProGold)
                ) {
                    Text(
                        text = "PRO UNLOCKED - Tinotenda Arthur Chimhawi Edition",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ProGoldBright
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.OfflinePin, contentDescription = null, tint = CameraEmerald, modifier = Modifier.size(18.dp))
                    Text("100% Offline • Zero Internet Required", fontSize = 13.sp, color = CameraEmerald)
                }
                Button(
                    onClick = { viewModel.closeDialog() },
                    colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Text("Close", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CreateSmartBoneDialog(state: StudioUiState, viewModel: StudioViewModel) {
    var switchTarget by remember { mutableStateOf(BoneSwitchTarget.NONE) }
    var name by remember { mutableStateOf("Arm Bend") }
    var minDeg by remember { mutableStateOf("0") }
    var maxDeg by remember { mutableStateOf("180") }
    val switchLayers = state.scene.layers.filter { it.type == LayerType.SWITCH }
    var targetLayerId by remember { mutableStateOf(switchLayers.firstOrNull()?.id) }
    val activeBoneName = state.scene.bones.firstOrNull { it.id == state.selectedBoneId }?.name ?: "Selected Bone"

    AlertDialog(
        onDismissRequest = { viewModel.closeDialog() },
        containerColor = StudioPanelDark,
        title = { Text("Create Smart Bone / Bone Switch", color = ProGoldBright, fontSize = 18.sp) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text("Target Bone: $activeBoneName", fontSize = 14.sp, color = VectorCyan)
                Text("Control Mode:", fontSize = 13.sp, color = TextSecondary)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    BoneSwitchTarget.entries.forEach { target ->
                        FilterChip(
                            selected = switchTarget == target,
                            onClick = {
                                switchTarget = target
                                name = when (target) {
                                    BoneSwitchTarget.NONE -> "Arm Bend"
                                    BoneSwitchTarget.ACTION -> "Action Switch"
                                    BoneSwitchTarget.HEAD_TURN -> "Head Turn Switch"
                                    BoneSwitchTarget.MOUTH_SYNC -> "Mouth Sync Switch"
                                    BoneSwitchTarget.EYE -> "Eye Switch"
                                    BoneSwitchTarget.SWITCH_LAYER -> "Layer Switch"
                                }
                                if (target == BoneSwitchTarget.MOUTH_SYNC) {
                                    targetLayerId = switchLayers.firstOrNull { it.name.contains("mouth", true) }?.id ?: targetLayerId
                                } else if (target == BoneSwitchTarget.EYE) {
                                    targetLayerId = switchLayers.firstOrNull { it.name.contains("eye", true) }?.id ?: targetLayerId
                                }
                            },
                            label = { Text(target.label, fontSize = 12.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("create_sb_target_${target.name.lowercase()}")
                        )
                    }
                }
                if ((switchTarget == BoneSwitchTarget.SWITCH_LAYER || switchTarget == BoneSwitchTarget.MOUTH_SYNC || switchTarget == BoneSwitchTarget.EYE) && switchLayers.isNotEmpty()) {
                    Text("Target Switch Layer:", fontSize = 13.sp, color = TextSecondary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        switchLayers.forEach { swLayer ->
                            FilterChip(
                                selected = targetLayerId == swLayer.id,
                                onClick = { targetLayerId = swLayer.id },
                                label = { Text(swLayer.name, fontSize = 12.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Smart Bone / Switch Name") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minDeg,
                        onValueChange = { minDeg = it },
                        label = { Text("Min Angle") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxDeg,
                        onValueChange = { maxDeg = it },
                        label = { Text("Max Angle") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    viewModel.createSmartBoneAction(
                        name = name,
                        minDeg = minDeg.toFloatOrNull() ?: 0f,
                        maxDeg = maxDeg.toFloatOrNull() ?: 180f,
                        switchTarget = switchTarget,
                        targetLayerId = targetLayerId
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                modifier = Modifier.heightIn(min = 48.dp).testTag("confirm_create_smart_bone_btn")
            ) { Text("Create", fontSize = 14.sp) }
        },
        dismissButton = {
            OutlinedButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", fontSize = 14.sp)
            }
        }
    )
}

@Composable
private fun AddActionDialog(viewModel: StudioViewModel) {
    var name by remember { mutableStateOf("Power Pose") }
    AlertDialog(
        onDismissRequest = { viewModel.closeDialog() },
        containerColor = StudioPanelDark,
        title = { Text("New Studio Action", color = ProGoldBright, fontSize = 18.sp) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Action Name") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = { viewModel.addCustomAction(name) },
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Create", fontSize = 14.sp) }
        },
        dismissButton = {
            OutlinedButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", fontSize = 14.sp)
            }
        }
    )
}

@Composable
private fun TextToolDialog(viewModel: StudioViewModel) {
    var text by remember { mutableStateOf("TOONZITY") }
    AlertDialog(
        onDismissRequest = { viewModel.closeDialog() },
        containerColor = StudioPanelDark,
        title = { Text("Insert Vector Text", color = VectorCyan, fontSize = 18.sp) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Stage Text") },
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = { viewModel.commitTextStroke(text) },
                colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Place Text", fontSize = 14.sp) }
        },
        dismissButton = {
            OutlinedButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Cancel", fontSize = 14.sp)
            }
        }
    )
}

@Composable
private fun TimelineRangeDialog(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val scene = state.scene
    var useSeconds by remember { mutableStateOf(true) }
    var fps by remember { mutableStateOf(scene.fps.coerceIn(1, 120)) }
    var infiniteExtend by remember { mutableStateOf(scene.infiniteExtend) }
    var startText by remember {
        mutableStateOf(
            if (useSeconds) formatSecondsInput(scene.startFrame, fps) else scene.startFrame.toString()
        )
    }
    var endText by remember {
        mutableStateOf(
            if (useSeconds) formatSecondsInput(scene.totalFrames, fps) else scene.totalFrames.toString()
        )
    }

    val maxSupportedFrames = 10_000_000
    val parsedStartFrame: Int? = if (useSeconds) {
        startText.trim().toDoubleOrNull()?.let { (it * fps).toInt().coerceIn(0, maxSupportedFrames - 1) }
    } else {
        startText.trim().toIntOrNull()?.coerceIn(0, maxSupportedFrames - 1)
    }
    val parsedEndFrame: Int? = if (useSeconds) {
        endText.trim().toDoubleOrNull()?.let { kotlin.math.round(it * fps).toInt().coerceIn(1, maxSupportedFrames) }
    } else {
        endText.trim().toIntOrNull()?.coerceIn(1, maxSupportedFrames)
    }

    val validationError: String? = when {
        startText.isBlank() || parsedStartFrame == null -> "Enter a valid start ${if (useSeconds) "time (seconds)" else "frame"}."
        endText.isBlank() || parsedEndFrame == null -> "You must enter an ending ${if (useSeconds) "time (seconds)" else "frame"}."
        parsedEndFrame <= parsedStartFrame -> "Ending ${if (useSeconds) "time" else "frame"} must be greater than start."
        else -> null
    }

    Dialog(onDismissRequest = { viewModel.closeDialog() }) {
        Surface(
            color = StudioPanelDark,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ProGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("timeline_range_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = ProGold)
                        Text("Timeline Start & End", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ProGoldBright)
                    }
                    IconButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                Text(
                    text = "Set any Start and Ending time/frame — timeline grows to match the number you enter.",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                // Unit Mode Toggle: Seconds vs Frames
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = useSeconds,
                        onClick = {
                            if (!useSeconds) {
                                val sf = startText.trim().toIntOrNull() ?: scene.startFrame
                                val ef = endText.trim().toIntOrNull() ?: scene.totalFrames
                                startText = formatSecondsInput(sf, fps)
                                endText = formatSecondsInput(ef, fps)
                                useSeconds = true
                            }
                        },
                        label = { Text("Time (Seconds)", fontSize = 13.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tl_unit_seconds")
                    )
                    FilterChip(
                        selected = !useSeconds,
                        onClick = {
                            if (useSeconds) {
                                val sf = startText.trim().toDoubleOrNull()?.let { kotlin.math.round(it * fps).toInt() } ?: scene.startFrame
                                val ef = endText.trim().toDoubleOrNull()?.let { kotlin.math.round(it * fps).toInt() } ?: scene.totalFrames
                                startText = sf.coerceAtLeast(0).toString()
                                endText = ef.coerceAtLeast(sf + 1).toString()
                                useSeconds = false
                            }
                        },
                        label = { Text("Frames", fontSize = 13.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("tl_unit_frames")
                    )
                }

                // Start & End Input Boxes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startText,
                        onValueChange = { startText = it },
                        label = { Text(if (useSeconds) "Start Time (s)" else "Start Frame", fontSize = 12.sp) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (useSeconds) KeyboardType.Decimal else KeyboardType.Number
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tl_start_input")
                    )
                    OutlinedTextField(
                        value = endText,
                        onValueChange = { endText = it },
                        label = { Text(if (useSeconds) "End Time (s) *" else "End Frame *", fontSize = 12.sp) },
                        placeholder = { Text(if (useSeconds) "e.g. 60" else "e.g. 1440") },
                        singleLine = true,
                        isError = endText.isBlank() || (parsedStartFrame != null && parsedEndFrame != null && parsedEndFrame <= parsedStartFrame),
                        trailingIcon = {
                            if (endText.isNotEmpty()) {
                                IconButton(
                                    onClick = { endText = "" },
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear Ending Time", tint = TextSecondary, modifier = Modifier.size(16.dp))
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (useSeconds) KeyboardType.Decimal else KeyboardType.Number
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tl_end_input")
                    )
                }

                // Quick Ending Presets
                Text(
                    text = if (useSeconds) "Quick Ending Time Presets" else "Quick Ending Frame Presets",
                    fontSize = 13.sp,
                    color = VectorCyan,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    if (useSeconds) {
                        listOf(5 to "5s", 15 to "15s", 30 to "30s", 60 to "1m", 300 to "5m", 600 to "10m", 3600 to "1h").forEach { (sec, label) ->
                            val startSec = startText.trim().toDoubleOrNull() ?: 0.0
                            FilterChip(
                                selected = endText.trim().toDoubleOrNull() == (startSec + sec) || endText.trim().toDoubleOrNull() == sec.toDouble(),
                                onClick = { endText = (startSec.toInt() + sec).toString() },
                                label = { Text(label, fontSize = 13.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    } else {
                        listOf(120, 240, 600, 1200, 3600, 10000, 50000).forEach { frames ->
                            FilterChip(
                                selected = parsedEndFrame == frames,
                                onClick = { endText = frames.toString() },
                                label = { Text("${frames}f", fontSize = 13.sp) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }

                // FPS Selector
                Text("Frame Rate (FPS)", fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    listOf(12, 24, 30, 60).forEach { rate ->
                        FilterChip(
                            selected = fps == rate,
                            onClick = { fps = rate },
                            label = { Text("$rate fps", fontSize = 13.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }

                // Infinite Auto-Extend Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioPanelSurface)
                        .border(1.dp, if (infiniteExtend) ProGold else StudioBorderSubtle, RoundedCornerShape(8.dp))
                        .clickable { infiniteExtend = !infiniteExtend }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Infinite Auto-Extend (∞)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = ProGoldBright)
                        Text(
                            text = "Keep expanding timeline automatically past End during playback",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                    Switch(
                        checked = infiniteExtend,
                        onCheckedChange = { infiniteExtend = it }
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError,
                        fontSize = 13.sp,
                        color = BoneRuby,
                        fontWeight = FontWeight.SemiBold
                    )
                } else if (parsedStartFrame != null && parsedEndFrame != null) {
                    val durFrames = parsedEndFrame - parsedStartFrame
                    val startSec = parsedStartFrame / fps.toFloat()
                    val endSec = parsedEndFrame / fps.toFloat()
                    val durSec = durFrames / fps.toFloat()
                    Surface(
                        color = StudioPanelElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, CameraEmerald.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = String.format(
                                    java.util.Locale.US,
                                    "Range: F%d (%.2fs) -> F%d (%.2fs)",
                                    parsedStartFrame,
                                    startSec,
                                    parsedEndFrame,
                                    endSec
                                ),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CameraEmerald
                            )
                            Text(
                                text = String.format(
                                    java.util.Locale.US,
                                    "Length: %d frames (%.2fs @ %dfps)%s",
                                    durFrames,
                                    durSec,
                                    fps,
                                    if (infiniteExtend) " • ∞ Auto-Extend ON" else ""
                                ),
                                fontSize = 12.sp,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.closeDialog() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Text("Cancel", fontSize = 14.sp)
                    }
                    Button(
                        onClick = {
                            if (parsedStartFrame != null && parsedEndFrame != null && parsedEndFrame > parsedStartFrame) {
                                viewModel.setTimelineRange(
                                    startFrame = parsedStartFrame,
                                    endFrame = parsedEndFrame,
                                    fps = fps,
                                    infiniteExtend = infiniteExtend
                                )
                            }
                        },
                        enabled = validationError == null,
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 48.dp)
                            .testTag("timeline_range_apply_button")
                    ) {
                        Text("Apply Range", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun formatSecondsInput(frames: Int, fps: Int): String {
    val sec = frames / fps.coerceAtLeast(1).toDouble()
    return if (kotlin.math.abs(sec - kotlin.math.round(sec)) < 0.005) {
        kotlin.math.round(sec).toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", sec)
    }
}

@Composable
private fun ProColorPickerDialog(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    var activeTarget by remember { mutableStateOf(state.colorPickerTarget) }
    val initialLong = when (activeTarget) {
        ColorPickerTarget.FILL -> state.fillColorHex
        ColorPickerTarget.STROKE -> state.strokeColorHex
        ColorPickerTarget.FILL_SECONDARY -> state.fillSecondaryColorHex
    }

    fun argbLongToHsv(hex: Long): FloatArray {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(hex.toInt(), hsv)
        return hsv
    }

    val initHsv = remember(activeTarget, initialLong) { argbLongToHsv(initialLong) }
    var hue by remember(activeTarget) { mutableFloatStateOf(initHsv[0].coerceIn(0f, 360f)) }
    var sat by remember(activeTarget) { mutableFloatStateOf(initHsv[1].coerceIn(0f, 1f)) }
    var value by remember(activeTarget) { mutableFloatStateOf(initHsv[2].coerceIn(0f, 1f)) }
    var alphaVal by remember(activeTarget) { mutableFloatStateOf(((initialLong ushr 24) and 0xFFL).toFloat() / 255f) }

    val currentColorInt = android.graphics.Color.HSVToColor(
        (alphaVal.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255),
        floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
    )
    val currentColorLong = currentColorInt.toLong() and 0xFFFFFFFFL
    val currentComposeColor = Color(currentColorLong)

    var hexInput by remember(currentColorLong) {
        mutableStateOf(String.format(java.util.Locale.US, "#%08X", currentColorLong))
    }

    fun loadColorLong(cLong: Long) {
        val hsv = argbLongToHsv(cLong)
        hue = hsv[0].coerceIn(0f, 360f)
        sat = hsv[1].coerceIn(0f, 1f)
        value = hsv[2].coerceIn(0f, 1f)
        alphaVal = (((cLong ushr 24) and 0xFFL).toFloat() / 255f).coerceIn(0f, 1f)
    }

    val studioSwatches = remember {
        listOf(
            // Neutrals & Skin
            0xFF000000, 0xFF0F172A, 0xFF334155, 0xFF64748B, 0xFF94A3B8, 0xFFCBD5E1, 0xFFF1F5F9, 0xFFFFFFFF,
            // Warm Reds / Oranges / Skin Tones
            0xFF7F1D1D, 0xFFDC2626, 0xFFEF4444, 0xFFFB7185, 0xFFFCA5A5, 0xFFF97316, 0xFFF59E0B, 0xFFFDE68A,
            // Yellows / Greens / Teals
            0xFFFACC15, 0xFFE5B84B, 0xFF84CC16, 0xFF22C55E, 0xFF10B981, 0xFF14B8A6, 0xFF06B6D4, 0xFF0EA5E9,
            // Blues / Purples / Pinks / Browns
            0xFF38BDF8, 0xFF2563EB, 0xFF1D4ED8, 0xFF4F46E5, 0xFF7C3AED, 0xFFA855F7, 0xFFEC4899, 0xFF92400E
        )
    }

    val hasSelectedShapes = state.selectedStrokeId != null || state.selectedStrokeIds.isNotEmpty()

    Dialog(onDismissRequest = { viewModel.closeDialog() }) {
        Surface(
            color = StudioPanelDark,
            shape = RoundedCornerShape(12.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, ProGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pro_color_picker_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(currentComposeColor)
                                .border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                        )
                        Column {
                            Text("Full Color Picker", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = ProGoldBright)
                            Text(String.format(java.util.Locale.US, "#%08X", currentColorLong), fontSize = 11.sp, color = TextSecondary, fontFamily = MonoFontFamily)
                        }
                    }
                    IconButton(onClick = { viewModel.closeDialog() }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                    }
                }

                // Target Selector: Fill / Stroke / Gradient 2nd
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    ColorPickerTarget.entries.forEach { target ->
                        FilterChip(
                            selected = activeTarget == target,
                            onClick = { activeTarget = target },
                            label = { Text(target.label, fontSize = 12.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("color_target_${target.name.lowercase()}")
                        )
                    }
                }

                // 2D Saturation & Value Spectrum Box
                val huePureColor = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, 1f, 1f)))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, StudioBorderSubtle, RoundedCornerShape(8.dp))
                        .testTag("color_sv_box")
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                sat = (pos.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                value = (1f - (pos.y / size.height.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                                value = (1f - (change.position.y / size.height.toFloat().coerceAtLeast(1f))).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.horizontalGradient(listOf(Color.White, huePureColor)))
                        drawRect(brush = Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val cx = sat.coerceIn(0f, 1f) * size.width
                        val cy = (1f - value.coerceIn(0f, 1f)) * size.height
                        drawCircle(Color.Black, radius = 12f, center = Offset(cx, cy), style = Stroke(width = 4f))
                        drawCircle(Color.White, radius = 10f, center = Offset(cx, cy), style = Stroke(width = 2.5f))
                    }
                }

                // Interactive Rainbow Hue Bar
                val hueStops = remember {
                    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, StudioBorderSubtle, RoundedCornerShape(8.dp))
                        .testTag("color_hue_bar")
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                hue = ((pos.x / size.width.toFloat().coerceAtLeast(1f)) * 360f).coerceIn(0f, 360f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                hue = ((change.position.x / size.width.toFloat().coerceAtLeast(1f)) * 360f).coerceIn(0f, 360f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.horizontalGradient(hueStops))
                        val hx = (hue / 360f).coerceIn(0f, 1f) * size.width
                        drawLine(Color.Black, Offset(hx, 0f), Offset(hx, size.height), strokeWidth = 7f)
                        drawLine(Color.White, Offset(hx, 0f), Offset(hx, size.height), strokeWidth = 3f)
                    }
                }

                // Alpha & RGB Precision Sliders
                val r = android.graphics.Color.red(currentColorInt)
                val g = android.graphics.Color.green(currentColorInt)
                val b = android.graphics.Color.blue(currentColorInt)
                val a = android.graphics.Color.alpha(currentColorInt)

                Text("Opacity: ${(alphaVal * 100).toInt()}%  •  RGBA($r, $g, $b, $a)", fontSize = 12.sp, color = TextSecondary)
                Slider(
                    value = alphaVal,
                    onValueChange = { alphaVal = it.coerceIn(0f, 1f) },
                    valueRange = 0f..1f
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("R", fontSize = 12.sp, color = BoneRuby, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
                    Slider(
                        value = r / 255f,
                        onValueChange = {
                            val nextInt = android.graphics.Color.argb(a, (it * 255f).toInt().coerceIn(0, 255), g, b)
                            loadColorLong(nextInt.toLong() and 0xFFFFFFFFL)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text("G", fontSize = 12.sp, color = CameraEmerald, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
                    Slider(
                        value = g / 255f,
                        onValueChange = {
                            val nextInt = android.graphics.Color.argb(a, r, (it * 255f).toInt().coerceIn(0, 255), b)
                            loadColorLong(nextInt.toLong() and 0xFFFFFFFFL)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Text("B", fontSize = 12.sp, color = VectorCyan, fontWeight = FontWeight.Bold, modifier = Modifier.width(16.dp))
                    Slider(
                        value = b / 255f,
                        onValueChange = {
                            val nextInt = android.graphics.Color.argb(a, r, g, (it * 255f).toInt().coerceIn(0, 255))
                            loadColorLong(nextInt.toLong() and 0xFFFFFFFFL)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Direct Hex Input (#RRGGBB or #AARRGGBB)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { txt ->
                            hexInput = txt
                            val clean = txt.trim().removePrefix("#")
                            val parsed = when (clean.length) {
                                6 -> clean.toLongOrNull(16)?.let { 0xFF000000L or it }
                                8 -> clean.toLongOrNull(16)
                                else -> null
                            }
                            if (parsed != null) loadColorLong(parsed)
                        },
                        label = { Text("Hex (#AARRGGBB or #RRGGBB)", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("color_hex_input")
                    )
                }

                // 32 Curated Studio Swatches
                Text("Studio Swatches", fontSize = 12.sp, color = VectorCyan, fontWeight = FontWeight.SemiBold)
                studioSwatches.chunked(8).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        row.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (hex == currentColorLong) 2.5.dp else 1.dp,
                                        color = if (hex == currentColorLong) ProGoldBright else StudioBorderSubtle,
                                        shape = CircleShape
                                    )
                                    .clickable { loadColorLong(hex) }
                            )
                        }
                    }
                }

                // Recent Colors
                if (state.recentColors.isNotEmpty()) {
                    Text("Recent Colors", fontSize = 12.sp, color = TextSecondary)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        state.recentColors.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(1.dp, StudioBorderSubtle, CircleShape)
                                    .clickable { loadColorLong(hex) }
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasSelectedShapes) {
                        OutlinedButton(
                            onClick = {
                                viewModel.applyPickedColor(activeTarget, currentColorLong, applyToSelectedShapes = true)
                                viewModel.closeDialog()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("color_apply_selected_btn")
                        ) {
                            Text("Apply Selected", fontSize = 13.sp, color = VectorCyan)
                        }
                    }
                    Button(
                        onClick = {
                            viewModel.applyPickedColor(activeTarget, currentColorLong, applyToSelectedShapes = false)
                            viewModel.closeDialog()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("color_apply_btn")
                    ) {
                        Text("Use Color", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
