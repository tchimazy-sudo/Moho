package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.OfflinePin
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.LeaderboardEntity
import com.example.data.ProjectEntity
import com.example.export.ExportConfig
import com.example.export.ExportFormat
import com.example.export.ExportResolution
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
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
    var name by remember { mutableStateOf("Arm Bend") }
    var minDeg by remember { mutableStateOf("-45") }
    var maxDeg by remember { mutableStateOf("120") }
    val activeBoneName = state.scene.bones.firstOrNull { it.id == state.selectedBoneId }?.name ?: "Selected Bone"

    AlertDialog(
        onDismissRequest = { viewModel.closeDialog() },
        containerColor = StudioPanelDark,
        title = { Text("Create Smart Bone Action", color = ProGoldBright, fontSize = 18.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Target Bone: $activeBoneName", fontSize = 14.sp, color = VectorCyan)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Smart Bone Name (e.g. Arm Bend)") },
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
                        minDeg = minDeg.toFloatOrNull() ?: -45f,
                        maxDeg = maxDeg.toFloatOrNull() ?: 120f
                    )
                },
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
