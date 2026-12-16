package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.SceneEvaluator
import com.example.model.BoneSwitchTarget
import com.example.model.BooleanOp
import com.example.model.FillStyle
import com.example.model.LayerType
import com.example.model.ParticlePreset
import com.example.model.ShapeKind
import com.example.model.StrokeMaskRole
import com.example.model.StudioLayer
import com.example.model.ToolType
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
import com.example.ui.theme.PhysicsOrange
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldBright
import com.example.ui.theme.ProGoldDim
import com.example.ui.theme.SmartBoneViolet
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioMenuBar
import com.example.ui.theme.StudioObsidian
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VectorCyan
import com.example.viewmodel.BindPointsMode
import com.example.viewmodel.ColorPickerTarget
import com.example.viewmodel.SelectTargetMode
import com.example.viewmodel.StudioDialog
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun TopMenuAndOptionsBar(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioMenuBar)
    ) {
        // Row 1: Moho Menu Bar + Pro Gold Logo + Save/Undo/Redo/Projects/Leaderboard/Export + Creator Avatar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Brand Badge
            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(StudioObsidian)
                    .border(1.dp, ProGoldDim, RoundedCornerShape(6.dp))
                    .clickable { viewModel.openDialog(StudioDialog.ABOUT) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("brand_logo_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MovieCreation,
                    contentDescription = "Toonzity PRO",
                    tint = ProGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Toonzity",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = TextPrimary
                )
                Surface(
                    color = ProGold,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = "PRO",
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StudioObsidian
                    )
                }
            }

            // Moho Top Menus: File | Edit | View | Insert | Animation | Script | Help
            MohoMenuDropdown("File") { close ->
                DropdownMenuItem(
                    text = { Text("New Project...", fontSize = 14.sp) },
                    onClick = { close(); viewModel.openDialog(StudioDialog.PROJECTS) }
                )
                DropdownMenuItem(
                    text = { Text("Save Local (Room)", fontSize = 14.sp) },
                    onClick = { close(); viewModel.saveProjectNow() }
                )
                DropdownMenuItem(
                    text = { Text("Export Offline...", fontSize = 14.sp) },
                    onClick = { close(); viewModel.openDialog(StudioDialog.EXPORT) }
                )
            }
            MohoMenuDropdown("Edit") { close ->
                DropdownMenuItem(
                    text = { Text("Undo", fontSize = 14.sp) },
                    enabled = state.canUndo,
                    onClick = { close(); viewModel.undo() }
                )
                DropdownMenuItem(
                    text = { Text("Redo", fontSize = 14.sp) },
                    enabled = state.canRedo,
                    onClick = { close(); viewModel.redo() }
                )
                DropdownMenuItem(
                    text = { Text("Auto-Keyframe: ${if (state.autoKeyframeEnabled) "ON" else "OFF"}", fontSize = 14.sp) },
                    onClick = { close(); viewModel.toggleAutoKeyframe() }
                )
            }
            MohoMenuDropdown("View") { close ->
                DropdownMenuItem(
                    text = { Text("Reset Zoom 100%", fontSize = 14.sp) },
                    onClick = { close(); viewModel.resetStageView() }
                )
                DropdownMenuItem(
                    text = { Text("Grid: ${if (state.gridEnabled) "ON" else "OFF"}", fontSize = 14.sp) },
                    onClick = { close(); viewModel.toggleGrid() }
                )
                DropdownMenuItem(
                    text = { Text("Onion Skin: ${if (state.onionSkinEnabled) "ON" else "OFF"}", fontSize = 14.sp) },
                    onClick = { close(); viewModel.toggleOnionSkin() }
                )
                DropdownMenuItem(
                    text = { Text("Safe Area: ${if (state.safeAreaEnabled) "ON" else "OFF"}", fontSize = 14.sp) },
                    onClick = { close(); viewModel.toggleSafeArea() }
                )
            }
            MohoMenuDropdown("Insert") { close ->
                DropdownMenuItem(
                    text = { Text("+ Vector Layer", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addLayer(LayerType.VECTOR) }
                )
                DropdownMenuItem(
                    text = { Text("+ Bone Layer", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addLayer(LayerType.BONE) }
                )
                DropdownMenuItem(
                    text = { Text("+ Group Folder", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addLayer(LayerType.GROUP) }
                )
                DropdownMenuItem(
                    text = { Text("+ Mask Group (Hide All)", fontSize = 14.sp) },
                    onClick = { close(); viewModel.createMaskGroupFromSelectedLayer() }
                )
                DropdownMenuItem(
                    text = { Text("+ Mask Shape (Reveal)", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addMaskShapeToActiveLayer(subtract = false) }
                )
                DropdownMenuItem(
                    text = { Text("+ Mask Cutout Shape", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addMaskShapeToActiveLayer(subtract = true) }
                )
                DropdownMenuItem(
                    text = { Text("+ Switch Layer", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addLayer(LayerType.SWITCH) }
                )
                DropdownMenuItem(
                    text = { Text("+ Particle Layer", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addLayer(LayerType.PARTICLE) }
                )
            }
            MohoMenuDropdown("Animation") { close ->
                DropdownMenuItem(
                    text = { Text("Timeline Start / End...", fontSize = 14.sp) },
                    onClick = { close(); viewModel.openDialog(StudioDialog.TIMELINE_RANGE) }
                )
                DropdownMenuItem(
                    text = { Text("Add Keyframe at F${state.currentFrame}", fontSize = 14.sp) },
                    onClick = { close(); viewModel.addManualKeyframeAtCurrentFrame() }
                )
                DropdownMenuItem(
                    text = { Text("Create Smart Bone...", fontSize = 14.sp) },
                    onClick = { close(); viewModel.openDialog(StudioDialog.CREATE_SMART_BONE) }
                )
                DropdownMenuItem(
                    text = { Text("Auto Lip Sync (Papagayo)", fontSize = 14.sp) },
                    onClick = { close(); viewModel.runAutoLipSync() }
                )
            }
            MohoMenuDropdown("Script") { close ->
                DropdownMenuItem(
                    text = { Text("Create Pin Bone", fontSize = 14.sp) },
                    onClick = { close(); viewModel.createPinBone() }
                )
                DropdownMenuItem(
                    text = { Text("Toggle 8x8 Smart Warp", fontSize = 14.sp) },
                    onClick = {
                        close()
                        state.selectedLayerId?.let { viewModel.toggleSmartWarp(it) }
                    }
                )
            }
            MohoMenuDropdown("Help") { close ->
                DropdownMenuItem(
                    text = { Text("About Toonzity PRO", fontSize = 14.sp) },
                    onClick = { close(); viewModel.openDialog(StudioDialog.ABOUT) }
                )
                DropdownMenuItem(
                    text = { Text("PRO Unlocked Status", fontSize = 14.sp) },
                    onClick = { close(); viewModel.openDialog(StudioDialog.ABOUT) }
                )
            }

            // Quick Phone-Touch Action Buttons (min 48.dp)
            IconButton(
                onClick = { viewModel.saveProjectNow() },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("save_local_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = "Save Locally", tint = VectorCyan)
            }

            IconButton(
                onClick = { viewModel.undo() },
                enabled = state.canUndo,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("undo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "Undo",
                    tint = if (state.canUndo) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                )
            }

            IconButton(
                onClick = { viewModel.redo() },
                enabled = state.canRedo,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("redo_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "Redo",
                    tint = if (state.canRedo) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                )
            }

            IconButton(
                onClick = { viewModel.openDialog(StudioDialog.PROJECTS) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("projects_button")
            ) {
                Icon(Icons.Default.FolderOpen, contentDescription = "Local Projects", tint = TextPrimary)
            }

            IconButton(
                onClick = { viewModel.openDialog(StudioDialog.LEADERBOARD) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("leaderboard_button")
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = "Local Leaderboard", tint = ProGold)
            }

            Button(
                onClick = { viewModel.openDialog(StudioDialog.EXPORT) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ProGold,
                    contentColor = StudioObsidian
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("export_pro_button")
            ) {
                Text(
                    text = "Export",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold)
                )
            }

            // Creator Avatar
            Image(
                painter = painterResource(id = R.drawable.img_creator_avatar),
                contentDescription = "Tinotenda Arthur Chimhawi",
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, ProGold, CircleShape)
                    .clickable { viewModel.openDialog(StudioDialog.ABOUT) }
                    .testTag("creator_avatar_button"),
                contentScale = ContentScale.Crop
            )
        }

        HorizontalDivider(color = StudioBorderSubtle, thickness = 1.dp)

        // Row 2: Contextual Tool Options Bar
        ToolOptionsBar(state = state, viewModel = viewModel)
        HorizontalDivider(color = StudioBorderSubtle, thickness = 1.dp)
    }
}

@Composable
private fun MohoMenuDropdown(
    title: String,
    items: @Composable (close: () -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Box(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(4.dp))
                .clickable { expanded = true }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                color = TextPrimary
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = StudioPanelElevated
        ) {
            items { expanded = false }
        }
    }
}

@Composable
private fun ToolOptionsBar(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val selectedBone = state.scene.bones.firstOrNull { it.id == state.selectedBoneId }
    val selectedLayer = state.scene.layers.firstOrNull { it.id == state.selectedLayerId }
    val pickRefLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.setReferenceImage(uri)
    }
    val pickLayerImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && selectedLayer != null) {
            viewModel.setLayerImageUri(selectedLayer.id, uri)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioPanelDark)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            color = StudioPanelElevated,
            shape = RoundedCornerShape(4.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorderSubtle)
        ) {
            Text(
                text = "Tool: ${state.activeTool.label}",
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
                color = ProGoldBright
            )
        }

        when (state.activeTool) {
            ToolType.SELECT -> {
                val isMultiPtActive = state.selectMode == SelectTargetMode.MULTI_POINT || state.multiPointSelect
                SelectTargetMode.entries.forEach { mode ->
                    val isSelected = when (mode) {
                        SelectTargetMode.ALL -> state.selectAllActive
                        SelectTargetMode.REF_PIC -> state.referenceSelected
                        SelectTargetMode.MULTI_POINT -> !state.selectAllActive && isMultiPtActive
                        else -> !state.selectAllActive && !isMultiPtActive && state.selectMode == mode
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (mode == SelectTargetMode.REF_PIC && state.referenceImageUri == null) {
                                pickRefLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            } else {
                                viewModel.setSelectMode(mode)
                            }
                        },
                        label = { Text(mode.label, fontSize = 14.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("select_mode_${mode.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (mode == SelectTargetMode.MULTI_POINT) VectorCyan.copy(alpha = 0.24f) else ProGold.copy(alpha = 0.22f),
                            selectedLabelColor = if (mode == SelectTargetMode.MULTI_POINT) VectorCyan else ProGoldBright
                        )
                    )
                }
                val ptBadgeCount = if (state.selectedPoints.isNotEmpty()) state.selectedPoints.size else if (state.selectedPointIndex != null) 1 else 0
                if (isMultiPtActive) {
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.selectAllPointsForBinding() },
                        label = { Text("Sel All Pts", fontSize = 14.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("select_all_points_button")
                    )
                }
                if (state.selectAllActive || state.selectedStrokeIds.isNotEmpty() || state.selectedPoints.isNotEmpty() || state.selectedBoneId != null || state.referenceSelected) {
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.clearSelection() },
                        label = {
                            Text(
                                text = if (ptBadgeCount > 0) "Clear ($ptBadgeCount pts)" else "Clear",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("select_clear_button")
                    )
                }
                val hasVectorSel = state.selectAllActive ||
                    state.selectedPoints.isNotEmpty() ||
                    state.selectedPointIndex != null ||
                    state.selectedStrokeIds.isNotEmpty()
                if (hasVectorSel && state.scene.bones.isNotEmpty()) {
                    val activeBoneId = state.selectedBoneId ?: state.scene.bones.first().id
                    val targetBoneName = selectedBone?.name ?: state.scene.bones.first().name
                    state.scene.bones.take(6).forEach { bone ->
                        FilterChip(
                            selected = bone.id == activeBoneId,
                            onClick = { viewModel.selectBone(bone.id, preservePointSelection = true) },
                            label = { Text(bone.name, fontSize = 13.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("topbar_select_pick_bone_${bone.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoneRuby.copy(alpha = 0.24f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.bindSelectedPointsToBone() },
                        label = {
                            Text(
                                text = when {
                                    state.selectAllActive -> "Bind All -> $targetBoneName"
                                    ptBadgeCount > 0 -> "Bind $ptBadgeCount Pt -> $targetBoneName"
                                    else -> "Bind Shape -> $targetBoneName"
                                },
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_select_bind_points_btn"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = BoneRuby.copy(alpha = 0.22f),
                            labelColor = TextPrimary
                        )
                    )
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.unbindPointsFromSelectedBone() },
                        label = { Text("Unbind Pt", fontSize = 14.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_select_unbind_points_btn")
                    )
                }
                val selectedStrokeObjs = state.scene.layers
                    .flatMap { it.strokes }
                    .filter { it.id == state.selectedStrokeId || it.id in state.selectedStrokeIds }
                if (selectedStrokeObjs.isNotEmpty()) {
                    val currentStrokeRole = selectedStrokeObjs.first().maskRole
                    StrokeMaskRole.entries.forEach { role ->
                        FilterChip(
                            selected = currentStrokeRole == role,
                            onClick = { viewModel.setSelectedStrokesMaskRole(role) },
                            label = { Text(role.label, fontSize = 13.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("topbar_select_stroke_mask_${role.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (role) {
                                    StrokeMaskRole.MASK_ADD -> SmartBoneViolet.copy(alpha = 0.28f)
                                    StrokeMaskRole.MASK_SUBTRACT -> PhysicsOrange.copy(alpha = 0.28f)
                                    StrokeMaskRole.NORMAL -> VectorCyan.copy(alpha = 0.22f)
                                },
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.openColorPicker(ColorPickerTarget.FILL) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedStrokeObjs.first().fillColorHex))
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        },
                        label = { Text("Fill Color", fontSize = 13.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_select_fill_color_btn")
                    )
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.openColorPicker(ColorPickerTarget.STROKE) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedStrokeObjs.first().strokeColorHex))
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        },
                        label = { Text("Stroke Color", fontSize = 13.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_select_stroke_color_btn")
                    )
                }
                if (selectedLayer?.type == LayerType.IMAGE) {
                    ImageLayerQuickOptions(
                        layer = selectedLayer,
                        viewModel = viewModel,
                        onPickImage = {
                            pickLayerImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                val selSwitchSb = selectedBone?.let { sbBone ->
                    state.scene.smartBones.firstOrNull { it.boneId == sbBone.id && it.switchTarget != BoneSwitchTarget.NONE }
                }
                if (selSwitchSb != null && selectedBone != null) {
                    val activeSw = SceneEvaluator.resolveSwitchStateValue(selSwitchSb, selectedBone.angleDeg, state.scene)
                    val states = SceneEvaluator.resolveSwitchStates(selSwitchSb, state.scene)
                    Text("${selSwitchSb.name}:", fontSize = 13.sp, color = ProGoldBright)
                    states.forEachIndexed { idx, stName ->
                        FilterChip(
                            selected = activeSw == stName,
                            onClick = { viewModel.selectSmartBoneSwitchState(selSwitchSb.id, idx) },
                            label = { Text(stName, fontSize = 13.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("topbar_select_sw_${selSwitchSb.id}_$stName"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ProGold.copy(alpha = 0.28f),
                                selectedLabelColor = ProGoldBright
                            )
                        )
                    }
                }
            }

            ToolType.BONE, ToolType.BONE_STRENGTH, ToolType.PIN_BONE, ToolType.REPARENT_BONE, ToolType.SMART_BONE, ToolType.BIND_POINTS -> {
                if (state.activeTool == ToolType.BIND_POINTS) {
                    BindPointsMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.bindPointsMode == mode,
                            onClick = { viewModel.setBindPointsMode(mode) },
                            label = { Text(mode.label, fontSize = 14.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bind_mode_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoneRuby.copy(alpha = 0.28f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                    FilterChip(
                        selected = state.selectAllActive,
                        onClick = { viewModel.selectAllPointsForBinding() },
                        label = { Text("Sel All Pts", fontSize = 13.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_bind_sel_all_pts_btn"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ProGold.copy(alpha = 0.22f),
                            selectedLabelColor = ProGoldBright
                        )
                    )
                    if (state.selectedPoints.isNotEmpty() || state.selectedPointIndex != null) {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.clearPointSelection() },
                            label = { Text("Clear Pts", fontSize = 13.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("topbar_bind_clear_pts_btn")
                        )
                    }
                    state.scene.bones.forEach { bone ->
                        FilterChip(
                            selected = bone.id == state.selectedBoneId,
                            onClick = { viewModel.selectBone(bone.id, preservePointSelection = true) },
                            label = { Text(bone.name, fontSize = 13.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("topbar_bind_pick_bone_${bone.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BoneRuby.copy(alpha = 0.30f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                } else {
                    Text("Auto-Parent", fontSize = 14.sp, color = TextSecondary)
                    Switch(
                        checked = state.autoParentBone,
                        onCheckedChange = { viewModel.toggleAutoParentBone() }
                    )
                }
                if (selectedBone != null) {
                    if (state.activeTool != ToolType.BIND_POINTS) {
                        Text(
                            text = "${selectedBone.name} (${selectedBone.angleDeg.toInt()}°) • Str ${String.format("%.1f", selectedBone.strength)}",
                            fontSize = 14.sp,
                            color = TextPrimary
                        )
                        Slider(
                            value = selectedBone.strength,
                            onValueChange = { viewModel.setBoneStrength(selectedBone.id, it) },
                            valueRange = 0.2f..3.0f,
                            modifier = Modifier.width(120.dp),
                            colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ProGold)
                        )
                    }
                    val selPtCount = if (state.selectedPoints.isNotEmpty()) state.selectedPoints.size else if (state.selectedPointIndex != null) 1 else 0
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.bindSelectedPointsToBone() },
                        label = {
                            Text(
                                text = if (selPtCount > 0) "Bind Sel Pt ($selPtCount)" else "Bind Sel Pt",
                                fontSize = 14.sp
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_bone_bind_sel_pt_btn"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = BoneRuby.copy(alpha = 0.22f),
                            labelColor = TextPrimary
                        )
                    )
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.bindAllPointsToBone() },
                        label = { Text("Bind All Pts", fontSize = 14.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_bone_bind_all_pts_btn"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = ProGold.copy(alpha = 0.22f),
                            labelColor = ProGoldBright
                        )
                    )
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.unbindPointsFromSelectedBone() },
                        label = { Text("Unbind Pts", fontSize = 14.sp) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("topbar_bone_unbind_pts_btn")
                    )
                    val activeBoneSwitch = state.scene.smartBones.firstOrNull {
                        it.boneId == selectedBone.id && it.switchTarget != BoneSwitchTarget.NONE
                    }
                    if (activeBoneSwitch != null) {
                        val activeSw = SceneEvaluator.resolveSwitchStateValue(activeBoneSwitch, selectedBone.angleDeg, state.scene)
                        val states = SceneEvaluator.resolveSwitchStates(activeBoneSwitch, state.scene)
                        Text("${activeBoneSwitch.switchTarget.label}:", fontSize = 13.sp, color = ProGoldBright)
                        states.forEachIndexed { idx, stName ->
                            FilterChip(
                                selected = activeSw == stName,
                                onClick = { viewModel.selectSmartBoneSwitchState(activeBoneSwitch.id, idx) },
                                label = { Text(stName, fontSize = 13.sp) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("topbar_bone_sw_${activeBoneSwitch.id}_$stName"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ProGold.copy(alpha = 0.28f),
                                    selectedLabelColor = ProGoldBright
                                )
                            )
                        }
                    }
                    if (state.activeTool != ToolType.BIND_POINTS) {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.openDialog(StudioDialog.CREATE_SMART_BONE) },
                            label = { Text("+ Smart Bone / Switch", fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            ToolType.DRAW, ToolType.SHAPES, ToolType.FILL, ToolType.ADD_POINT, ToolType.CURVATURE, ToolType.TEXT -> {
                FilterChip(
                    selected = false,
                    onClick = { viewModel.openColorPicker(ColorPickerTarget.FILL) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(state.fillColorHex))
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                    },
                    label = { Text("Fill", fontSize = 13.sp) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("topbar_fill_color_btn")
                )
                FilterChip(
                    selected = false,
                    onClick = { viewModel.openColorPicker(ColorPickerTarget.STROKE) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(state.strokeColorHex))
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                    },
                    label = { Text("Stroke", fontSize = 13.sp) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("topbar_stroke_color_btn")
                )
                FilterChip(
                    selected = false,
                    onClick = { viewModel.openColorPicker(ColorPickerTarget.FILL_SECONDARY) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(state.fillSecondaryColorHex))
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                    },
                    label = { Text("Grad 2", fontSize = 13.sp) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("topbar_grad2_color_btn")
                )
                Text("W:${state.strokeWidth.toInt()}", fontSize = 14.sp, color = TextPrimary)
                Slider(
                    value = state.strokeWidth,
                    onValueChange = { viewModel.setStrokeWidth(it) },
                    valueRange = 1f..50f,
                    modifier = Modifier.width(105.dp),
                    colors = SliderDefaults.colors(thumbColor = VectorCyan, activeTrackColor = VectorCyan)
                )
                if (state.activeTool != ToolType.TEXT) {
                    ShapeKind.entries.filter { it != ShapeKind.TEXT }.forEach { kind ->
                        FilterChip(
                            selected = state.selectedShapeKind == kind,
                            onClick = { viewModel.setShapeKind(kind) },
                            label = { Text(kind.label, fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VectorCyan.copy(alpha = 0.22f),
                                selectedLabelColor = VectorCyan
                            )
                        )
                    }
                    StrokeMaskRole.entries.forEach { role ->
                        FilterChip(
                            selected = state.activeStrokeMaskRole == role,
                            onClick = { viewModel.setActiveStrokeMaskRole(role) },
                            label = { Text(role.label, fontSize = 13.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("draw_mask_role_${role.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (role) {
                                    StrokeMaskRole.MASK_ADD -> SmartBoneViolet.copy(alpha = 0.28f)
                                    StrokeMaskRole.MASK_SUBTRACT -> PhysicsOrange.copy(alpha = 0.28f)
                                    StrokeMaskRole.NORMAL -> VectorCyan.copy(alpha = 0.22f)
                                },
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                    FillStyle.entries.forEach { fs ->
                        FilterChip(
                            selected = state.activeFillStyle == fs,
                            onClick = { viewModel.setFillStyle(fs) },
                            label = { Text(fs.label, fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                    BooleanOp.entries.forEach { op ->
                        FilterChip(
                            selected = state.activeBooleanOp == op,
                            onClick = { viewModel.setBooleanOp(op) },
                            label = { Text(op.label, fontSize = 14.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            ToolType.SMART_WARP -> {
                val activeWarp = selectedLayer?.smartWarpEnabled == true
                FilterChip(
                    selected = activeWarp,
                    onClick = { selectedLayer?.let { viewModel.toggleSmartWarp(it.id) } },
                    label = { Text(if (activeWarp) "8x8 Mesh: ON" else "Enable 8x8 Smart Warp", fontSize = 14.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = false,
                    onClick = { selectedLayer?.let { viewModel.resetSmartWarp(it.id) } },
                    label = { Text("Reset Mesh", fontSize = 14.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            ToolType.PHYSICS -> {
                Text("Physics", fontSize = 14.sp, color = TextPrimary)
                Switch(
                    checked = state.scene.physics.enabled,
                    onCheckedChange = { viewModel.updatePhysics(enabled = it) }
                )
                Text("G:${String.format("%.1f", state.scene.physics.gravity)}", fontSize = 14.sp, color = TextSecondary)
                FilterChip(
                    selected = selectedLayer?.dynamicPhysics == true,
                    onClick = { selectedLayer?.let { viewModel.toggleLayerDynamicPhysics(it.id) } },
                    label = { Text("Make Dynamic", fontSize = 14.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = state.scene.physics.hasPin,
                    onClick = { viewModel.updatePhysics(hasPin = !state.scene.physics.hasPin) },
                    label = { Text("Pin Point", fontSize = 14.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            ToolType.PARTICLES -> {
                ParticlePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedLayer?.particleConfig?.preset == preset,
                        onClick = { viewModel.selectParticlePreset(preset) },
                        label = { Text(preset.label, fontSize = 14.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            ToolType.CAMERA -> {
                Text(
                    text = "Zoom ${(state.scene.camera.zoom * 100).toInt()}% • Orbit ${state.scene.camera.orbitYaw.toInt()}° • Roll ${state.scene.camera.rollDeg.toInt()}°",
                    fontSize = 14.sp,
                    color = CameraEmerald
                )
                FilterChip(
                    selected = false,
                    onClick = { viewModel.addCameraKeyframe() },
                    label = { Text("+ Keyframe Camera", fontSize = 14.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = false,
                    onClick = { viewModel.updateCamera { com.example.model.CameraState() } },
                    label = { Text("Reset Cam", fontSize = 14.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }

            else -> {
                if (selectedLayer?.type == LayerType.IMAGE) {
                    ImageLayerQuickOptions(
                        layer = selectedLayer,
                        viewModel = viewModel,
                        onPickImage = {
                            pickLayerImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                } else {
                    Text(
                        text = "${state.scene.title} • ${state.scene.fps}fps • 1920x1080 • ${state.lastAutoSaveLabel}",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun ImageLayerQuickOptions(
    layer: StudioLayer,
    viewModel: StudioViewModel,
    onPickImage: () -> Unit
) {
    Text(
        text = "${layer.name} (${(layer.imageScaleX * 100).toInt()}% • ${layer.imageRotationDeg.toInt()}°)",
        fontSize = 14.sp,
        color = CameraEmerald
    )
    FilterChip(
        selected = false,
        onClick = onPickImage,
        label = { Text("Change Img", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_change_btn")
    )
    FilterChip(
        selected = false,
        onClick = {
            viewModel.updateImageLayerProps(
                layer.id,
                scaleX = (layer.imageScaleX - 0.15f).coerceIn(0.15f, 4.0f),
                scaleY = (layer.imageScaleY - 0.15f).coerceIn(0.15f, 4.0f)
            )
        },
        label = { Text("Size -", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_size_down_btn")
    )
    FilterChip(
        selected = false,
        onClick = {
            viewModel.updateImageLayerProps(
                layer.id,
                scaleX = (layer.imageScaleX + 0.15f).coerceIn(0.15f, 4.0f),
                scaleY = (layer.imageScaleY + 0.15f).coerceIn(0.15f, 4.0f)
            )
        },
        label = { Text("Size +", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_size_up_btn")
    )
    FilterChip(
        selected = false,
        onClick = { viewModel.updateImageLayerProps(layer.id, rotationDeg = layer.imageRotationDeg - 15f) },
        label = { Text("Rot -15°", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_rot_ccw_btn")
    )
    FilterChip(
        selected = false,
        onClick = { viewModel.updateImageLayerProps(layer.id, rotationDeg = layer.imageRotationDeg + 15f) },
        label = { Text("Rot +15°", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_rot_cw_btn")
    )
    FilterChip(
        selected = layer.imageFlipX,
        onClick = { viewModel.updateImageLayerProps(layer.id, flipX = !layer.imageFlipX) },
        label = { Text("Flip H", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_flip_h_btn"),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CameraEmerald.copy(alpha = 0.22f),
            selectedLabelColor = CameraEmerald
        )
    )
    FilterChip(
        selected = layer.imageFlipY,
        onClick = { viewModel.updateImageLayerProps(layer.id, flipY = !layer.imageFlipY) },
        label = { Text("Flip V", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_flip_v_btn"),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = CameraEmerald.copy(alpha = 0.22f),
            selectedLabelColor = CameraEmerald
        )
    )
    FilterChip(
        selected = false,
        onClick = { viewModel.resetImageLayerTransform(layer.id) },
        label = { Text("Reset Img", fontSize = 14.sp) },
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("topbar_image_reset_btn")
    )
}
