package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.engine.SceneEvaluator
import com.example.model.BoneSwitchTarget
import com.example.model.BooleanOp
import com.example.model.FillStyle
import com.example.model.GroupMaskMode
import com.example.model.InspectorTab
import com.example.model.LayerMaskRole
import com.example.model.LayerType
import com.example.model.OfflineSfx
import com.example.model.ParticlePreset
import com.example.model.ShapeKind
import com.example.model.StrokeMaskRole
import com.example.model.StudioLayer
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
import com.example.ui.theme.PhysicsOrange
import com.example.ui.theme.ProGold
import com.example.ui.theme.ProGoldBright
import com.example.ui.theme.SmartBoneViolet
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
fun InspectorPanel(
    state: StudioUiState,
    viewModel: StudioViewModel,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(StudioPanelDark)
            .border(1.dp, StudioBorderSubtle)
            .testTag("inspector_panel")
    ) {
        // Header + Tabs (Layers | Bones | Styles | Actions)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioPanelSurface)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = state.activeInspectorTab.label.uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                color = ProGold
            )
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Panel", tint = TextSecondary)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            InspectorTab.entries.forEach { tab ->
                val selected = tab == state.activeInspectorTab
                Surface(
                    color = if (selected) ProGold else StudioPanelElevated,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { viewModel.setInspectorTab(tab) }
                        .testTag("tab_${tab.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                            color = if (selected) StudioObsidian else TextPrimary
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = StudioBorderSubtle)

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(10.dp)
        ) {
            when (state.activeInspectorTab) {
                InspectorTab.LAYERS -> LayersTabContent(state, viewModel)
                InspectorTab.BONES -> BonesTabContent(state, viewModel)
                InspectorTab.STYLES -> StylesAndProTabContent(state, viewModel)
                InspectorTab.ACTIONS -> ActionsAndAudioTabContent(state, viewModel)
            }
        }
    }
}

@Composable
private fun LayersTabContent(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            viewModel.addLayer(LayerType.IMAGE, imageUri = uri)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.layerSearchQuery,
            onValueChange = { viewModel.setLayerSearchQuery(it) },
            placeholder = { Text("Find layer...", fontSize = 14.sp, color = TextSecondary) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ProGold,
                unfocusedBorderColor = StudioBorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("layer_search_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Button(
                onClick = { viewModel.groupSelectedLayer() },
                colors = ButtonDefaults.buttonColors(containerColor = StudioPanelElevated, contentColor = TextPrimary),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("group_layer_button")
            ) {
                Icon(Icons.Default.Folder, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Group", fontSize = 13.sp, maxLines = 1)
            }
            Button(
                onClick = { viewModel.createMaskGroupFromSelectedLayer() },
                colors = ButtonDefaults.buttonColors(containerColor = SmartBoneViolet.copy(alpha = 0.25f), contentColor = TextPrimary),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("create_mask_group_button")
            ) {
                Text("+ Mask Group", fontSize = 12.sp, color = SmartBoneViolet, fontWeight = FontWeight.Bold, maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.addMaskShapeToActiveLayer(subtract = false) },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("add_mask_shape_button")
            ) {
                Text("+ Mask Shape", fontSize = 12.sp, color = VectorCyan, maxLines = 1)
            }
        }

        // Layer list (grouped tree when not searching)
        val q = state.layerSearchQuery.trim()
        val allGroups = state.scene.layers.filter { it.type == LayerType.GROUP }
        val groupIds = allGroups.map { it.id }.toSet()
        val visibleLayers = if (q.isNotEmpty()) {
            state.scene.layers.filter { it.name.contains(q, ignoreCase = true) }
        } else {
            buildList {
                state.scene.layers.forEach { layer ->
                    if (layer.type == LayerType.GROUP) {
                        add(layer)
                        if (layer.expanded) {
                            addAll(state.scene.layers.filter { it.parentGroupId == layer.id && it.type != LayerType.GROUP })
                        }
                    } else if (layer.parentGroupId == null || layer.parentGroupId !in groupIds) {
                        add(layer)
                    }
                }
            }
        }

        visibleLayers.forEach { layer ->
            LayerRowCard(
                layer = layer,
                selected = layer.id == state.selectedLayerId,
                isChild = layer.parentGroupId != null && layer.parentGroupId in groupIds,
                allGroups = allGroups,
                viewModel = viewModel
            )
        }

        HorizontalDivider(color = StudioBorderSubtle)
        Text("Add New Layer", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = ProGold)

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AddLayerBtn("+ Vector", Modifier.weight(1f)) { viewModel.addLayer(LayerType.VECTOR) }
                AddLayerBtn("+ Image", Modifier.weight(1f)) {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AddLayerBtn("+ Bone", Modifier.weight(1f)) { viewModel.addLayer(LayerType.BONE) }
                AddLayerBtn("+ Group", Modifier.weight(1f)) { viewModel.addLayer(LayerType.GROUP) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AddLayerBtn("+ Switch", Modifier.weight(1f)) { viewModel.addLayer(LayerType.SWITCH) }
                AddLayerBtn("+ Particle", Modifier.weight(1f)) { viewModel.addLayer(LayerType.PARTICLE) }
            }
        }
    }
}

@Composable
private fun AddLayerBtn(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, fontSize = 14.sp, color = TextPrimary, maxLines = 1)
    }
}

@Composable
private fun LayerRowCard(
    layer: StudioLayer,
    selected: Boolean,
    isChild: Boolean,
    allGroups: List<StudioLayer>,
    viewModel: StudioViewModel
) {
    val typeColor = when (layer.type) {
        LayerType.VECTOR -> VectorCyan
        LayerType.IMAGE -> CameraEmerald
        LayerType.BONE -> BoneRuby
        LayerType.GROUP -> ProGold
        LayerType.SWITCH -> SmartBoneViolet
        LayerType.PARTICLE -> PhysicsOrange
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = if (isChild) 14.dp else 0.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) StudioPanelElevated else StudioPanelSurface)
            .border(1.dp, if (selected) ProGold else StudioBorderSubtle, RoundedCornerShape(8.dp))
            .clickable { viewModel.selectLayer(layer.id) }
            .padding(8.dp)
            .testTag("layer_row_${layer.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                Icons.Default.DragIndicator,
                contentDescription = "Reorder handle",
                tint = TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            if (layer.type == LayerType.GROUP) {
                IconButton(
                    onClick = { viewModel.toggleGroupExpanded(layer.id) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        if (layer.expanded) Icons.Default.ExpandMore else Icons.Default.ChevronRight,
                        contentDescription = "Expand Group",
                        tint = ProGold
                    )
                }
            }
            // Thumbnail badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(typeColor.copy(alpha = 0.22f))
                    .border(1.dp, typeColor, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (layer.type == LayerType.GROUP) {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = ProGold, modifier = Modifier.size(16.dp))
                } else {
                    Text(layer.type.badge, fontSize = 10.sp, color = typeColor, fontWeight = FontWeight.Bold)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = layer.name,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val maskHint = when {
                    layer.type == LayerType.GROUP && layer.groupMaskMode != GroupMaskMode.NONE -> " • ${layer.groupMaskMode.label}"
                    layer.type != LayerType.GROUP && layer.maskRole != LayerMaskRole.NORMAL -> " • ${layer.maskRole.label}"
                    layer.type == LayerType.VECTOR && layer.strokes.any { it.maskRole != StrokeMaskRole.NORMAL } -> " • Shape Mask"
                    else -> ""
                }
                Text(
                    text = "Op ${(layer.opacity * 100).toInt()}% • Z ${String.format("%.1f", layer.zDepth)}$maskHint",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (maskHint.isNotEmpty()) SmartBoneViolet else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = { viewModel.toggleLayerVisibility(layer.id) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    if (layer.visible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = "Toggle Visibility",
                    tint = if (layer.visible) VectorCyan else TextSecondary
                )
            }
            IconButton(
                onClick = { viewModel.toggleLayerLock(layer.id) },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    if (layer.locked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = "Toggle Lock",
                    tint = if (layer.locked) ProGold else TextSecondary
                )
            }
        }

        if (selected) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Opacity ${(layer.opacity * 100).toInt()}%", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.width(86.dp))
                Slider(
                    value = layer.opacity,
                    onValueChange = { viewModel.setLayerOpacity(layer.id, it) },
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = VectorCyan, activeTrackColor = VectorCyan)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Z-Depth ${String.format("%.1f", layer.zDepth)}", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.width(86.dp))
                Slider(
                    value = layer.zDepth,
                    onValueChange = { viewModel.setLayerZDepth(layer.id, it) },
                    valueRange = -5f..5f,
                    modifier = Modifier.weight(1f),
                    colors = SliderDefaults.colors(thumbColor = CameraEmerald, activeTrackColor = CameraEmerald)
                )
            }
            if (layer.type == LayerType.IMAGE) {
                val changeImageLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) viewModel.setLayerImageUri(layer.id, uri)
                }
                val tintOptions = listOf(
                    0xFFFFFFFFL to "Normal",
                    0xFFFFD54FL to "Gold",
                    0xFF38BDF8L to "Cyan",
                    0xFFFB7185L to "Rose",
                    0xFF34D399L to "Mint",
                    0xFF94A3B8L to "Cool Grey"
                )
                HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Image Adjustments",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = CameraEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            changeImageLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("image_layer_change_btn"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Change Image", fontSize = 13.sp, color = VectorCyan, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.resetImageLayerTransform(layer.id) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("image_layer_reset_btn"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Reset Image", fontSize = 13.sp, color = ProGold, maxLines = 1)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Width ${(layer.imageScaleX * 100).toInt()}%",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.width(86.dp)
                    )
                    Slider(
                        value = layer.imageScaleX,
                        onValueChange = { viewModel.setImageLayerScaleLive(layer.id, it, layer.imageScaleY) },
                        valueRange = 0.15f..4.0f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_scale_x_slider"),
                        colors = SliderDefaults.colors(thumbColor = CameraEmerald, activeTrackColor = CameraEmerald)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Height ${(layer.imageScaleY * 100).toInt()}%",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.width(86.dp)
                    )
                    Slider(
                        value = layer.imageScaleY,
                        onValueChange = { viewModel.setImageLayerScaleLive(layer.id, layer.imageScaleX, it) },
                        valueRange = 0.15f..4.0f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_scale_y_slider"),
                        colors = SliderDefaults.colors(thumbColor = CameraEmerald, activeTrackColor = CameraEmerald)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Rotate ${layer.imageRotationDeg.toInt()}°",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.width(86.dp)
                    )
                    Slider(
                        value = layer.imageRotationDeg,
                        onValueChange = { viewModel.setImageLayerRotationLive(layer.id, it) },
                        valueRange = -180f..180f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_rotation_slider"),
                        colors = SliderDefaults.colors(thumbColor = ProGold, activeTrackColor = ProGold)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Corners ${layer.imageCornerRadius.toInt()}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier = Modifier.width(86.dp)
                    )
                    Slider(
                        value = layer.imageCornerRadius,
                        onValueChange = { viewModel.updateImageLayerProps(layer.id, cornerRadius = it) },
                        valueRange = 0f..180f,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("image_corner_slider"),
                        colors = SliderDefaults.colors(thumbColor = VectorCyan, activeTrackColor = VectorCyan)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = layer.imageFlipX,
                        onClick = { viewModel.updateImageLayerProps(layer.id, flipX = !layer.imageFlipX) },
                        label = { Text("Flip H", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("image_flip_x_btn"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CameraEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = CameraEmerald
                        )
                    )
                    FilterChip(
                        selected = layer.imageFlipY,
                        onClick = { viewModel.updateImageLayerProps(layer.id, flipY = !layer.imageFlipY) },
                        label = { Text("Flip V", fontSize = 13.sp) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("image_flip_y_btn"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CameraEmerald.copy(alpha = 0.22f),
                            selectedLabelColor = CameraEmerald
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Tint", fontSize = 12.sp, color = TextSecondary, modifier = Modifier.padding(end = 4.dp))
                    tintOptions.forEachIndexed { idx, (hex, label) ->
                        val isTintSelected = layer.imageTintHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { viewModel.updateImageLayerProps(layer.id, tintHex = hex) }
                                .testTag("image_tint_${idx}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (isTintSelected) 2.5.dp else 1.dp,
                                        color = if (isTintSelected) ProGold else StudioBorderSubtle,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }
                }
            }

            // Masking Settings (Group / Layer / Shape)
            if (layer.type == LayerType.GROUP) {
                HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Group Masking Mode",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = SmartBoneViolet
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GroupMaskMode.entries.forEach { mode ->
                        FilterChip(
                            selected = layer.groupMaskMode == mode,
                            onClick = { viewModel.setLayerGroupMaskMode(layer.id, mode) },
                            label = { Text(mode.label, fontSize = 12.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("group_mask_mode_${mode.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SmartBoneViolet.copy(alpha = 0.28f),
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.addMaskLayerToGroup(layer.id, subtract = false) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("group_add_mask_layer_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text("+ Mask Layer", fontSize = 12.sp, color = SmartBoneViolet, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { viewModel.addMaskLayerToGroup(layer.id, subtract = true) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("group_add_cutout_layer_btn"),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Text("+ Cutout Layer", fontSize = 12.sp, color = PhysicsOrange, maxLines = 1)
                    }
                }
            } else if (layer.type != LayerType.BONE) {
                HorizontalDivider(color = StudioBorderSubtle, modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "Layer Masking & Group",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = SmartBoneViolet
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LayerMaskRole.entries.forEach { role ->
                        FilterChip(
                            selected = layer.maskRole == role,
                            onClick = { viewModel.setLayerMaskRole(layer.id, role) },
                            label = { Text(role.label, fontSize = 12.sp) },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("layer_mask_role_${role.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = when (role) {
                                    LayerMaskRole.ADD_TO_MASK -> SmartBoneViolet.copy(alpha = 0.28f)
                                    LayerMaskRole.SUBTRACT_FROM_MASK -> PhysicsOrange.copy(alpha = 0.28f)
                                    LayerMaskRole.IGNORE_MASK -> CameraEmerald.copy(alpha = 0.24f)
                                    LayerMaskRole.NORMAL -> VectorCyan.copy(alpha = 0.22f)
                                },
                                selectedLabelColor = TextPrimary
                            )
                        )
                    }
                }
                if (allGroups.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Group:", fontSize = 12.sp, color = TextSecondary)
                        FilterChip(
                            selected = layer.parentGroupId == null,
                            onClick = { viewModel.assignLayerToGroup(layer.id, null) },
                            label = { Text("None", fontSize = 12.sp) },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        allGroups.forEach { grp ->
                            FilterChip(
                                selected = layer.parentGroupId == grp.id,
                                onClick = { viewModel.assignLayerToGroup(layer.id, grp.id) },
                                label = { Text(grp.name, fontSize = 12.sp) },
                                modifier = Modifier.heightIn(min = 48.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ProGold.copy(alpha = 0.24f),
                                    selectedLabelColor = ProGoldBright
                                )
                            )
                        }
                    }
                }
                if (layer.type == LayerType.VECTOR) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.addMaskShapeToActiveLayer(subtract = false) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("layer_add_mask_shape_btn"),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text("+ Mask Shape", fontSize = 12.sp, color = SmartBoneViolet, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.addMaskShapeToActiveLayer(subtract = true) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("layer_add_cutout_shape_btn"),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text("+ Cutout Shape", fontSize = 12.sp, color = PhysicsOrange, maxLines = 1)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { viewModel.moveLayerUp(layer.id) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = TextPrimary)
                }
                IconButton(onClick = { viewModel.moveLayerDown(layer.id) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = TextPrimary)
                }
                IconButton(onClick = { viewModel.duplicateLayer(layer.id) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate", tint = VectorCyan)
                }
                IconButton(onClick = { viewModel.deleteLayer(layer.id) }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = BoneRuby)
                }
                IconButton(onClick = { viewModel.toggleSmartWarp(layer.id) }, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Default.GridOn,
                        contentDescription = "Smart Warp 8x8",
                        tint = if (layer.smartWarpEnabled) SmartBoneViolet else TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun BonesTabContent(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val selectedBone = state.scene.bones.firstOrNull { it.id == state.selectedBoneId }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Skeleton Bones", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = BoneRuby)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { viewModel.openDialog(StudioDialog.CREATE_SMART_BONE) },
                colors = ButtonDefaults.buttonColors(containerColor = SmartBoneViolet, contentColor = Color.White),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("create_smart_bone_btn")
            ) {
                Text("Create Smart Bone", fontSize = 13.sp, maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.createPinBone() },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text("Create Pin Bone", fontSize = 13.sp, color = ProGold, maxLines = 1)
            }
        }

        val hasActionSw = state.scene.smartBones.any { it.switchTarget == BoneSwitchTarget.ACTION }
        val hasHeadTurnSw = state.scene.smartBones.any { it.switchTarget == BoneSwitchTarget.HEAD_TURN }
        val hasMouthSw = state.scene.smartBones.any { it.switchTarget == BoneSwitchTarget.MOUTH_SYNC }
        val hasEyeSw = state.scene.smartBones.any { it.switchTarget == BoneSwitchTarget.EYE }
        if (!hasActionSw || !hasHeadTurnSw || !hasMouthSw || !hasEyeSw) {
            OutlinedButton(
                onClick = { viewModel.setupCharacterBoneSwitches() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("setup_bone_switches_btn")
            ) {
                Text("Setup Action / Head / Mouth / Eye Switches", fontSize = 13.sp, color = ProGoldBright)
            }
        }
        OutlinedButton(
            onClick = { viewModel.remakeHeroRig() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("remake_hero_rig_btn")
        ) {
            Text("Remake Hero Rig (With Head Turn)", fontSize = 13.sp, color = VectorCyan)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { viewModel.bindSelectedLayerToBone() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("bones_bind_layer_btn")
            ) {
                Text("Bind Layer", fontSize = 14.sp, color = VectorCyan)
            }
            OutlinedButton(
                onClick = { selectedBone?.let { viewModel.unbindBone(it.id) } },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("bones_unbind_btn")
            ) {
                Text("Unbind", fontSize = 14.sp, color = TextPrimary)
            }
        }

        val selPtCount = if (state.selectedPoints.isNotEmpty()) state.selectedPoints.size else if (state.selectedPointIndex != null) 1 else 0
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { viewModel.bindSelectedPointsToBone() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("bones_bind_selected_points_btn"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (selPtCount > 0) "Bind Sel ($selPtCount)" else "Bind Sel Pt",
                    fontSize = 12.sp,
                    color = ProGold,
                    maxLines = 1
                )
            }
            OutlinedButton(
                onClick = { viewModel.bindAllPointsToBone() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("bones_bind_all_points_btn"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text("Bind All Pts", fontSize = 12.sp, color = CameraEmerald, maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.unbindPointsFromSelectedBone() },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("bones_unbind_points_btn"),
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text("Unbind Pts", fontSize = 12.sp, color = TextPrimary, maxLines = 1)
            }
        }

        val boundPointCounts = remember(state.scene.layers) {
            val counts = mutableMapOf<String, Int>()
            state.scene.layers.forEach { l ->
                l.strokes.forEach { s ->
                    s.points.forEach { pt ->
                        pt.boundBoneId?.let { bid ->
                            counts[bid] = (counts[bid] ?: 0) + 1
                        }
                    }
                }
            }
            counts
        }

        // Bone list
        state.scene.bones.forEach { bone ->
            val selected = bone.id == state.selectedBoneId
            val ptCount = boundPointCounts[bone.id] ?: 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (selected) BoneRuby.copy(alpha = 0.2f) else StudioPanelSurface)
                    .border(1.dp, if (selected) BoneRuby else StudioBorderSubtle, RoundedCornerShape(6.dp))
                    .clickable { viewModel.selectBone(bone.id, preservePointSelection = true) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = bone.name + if (bone.isPin) " (Pin)" else "",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Angle ${bone.angleDeg.toInt()}° • Str ${String.format("%.1f", bone.strength)}" +
                            (bone.boundLayerId?.let { " • Bound" } ?: "") +
                            (if (ptCount > 0) " • $ptCount pts" else ""),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
                if (bone.constraintEnabled) {
                    Text(
                        text = "${bone.minAngleDeg.toInt()}°..${bone.maxAngleDeg.toInt()}°",
                        fontSize = 12.sp,
                        color = CameraEmerald
                    )
                }
            }
        }

        // Bone Constraints Panel
        if (selectedBone != null) {
            HorizontalDivider(color = StudioBorderSubtle)
            Text("Bone Constraints (${selectedBone.name})", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = CameraEmerald)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Angle Constraints", fontSize = 14.sp, color = TextPrimary)
                Switch(
                    checked = selectedBone.constraintEnabled,
                    onCheckedChange = {
                        viewModel.updateBoneConstraint(selectedBone.id, it, selectedBone.minAngleDeg, selectedBone.maxAngleDeg)
                    }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { viewModel.updateBoneConstraint(selectedBone.id, true, 0f, 150f) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Elbow 0-150°", fontSize = 13.sp, color = CameraEmerald)
                }
                OutlinedButton(
                    onClick = { viewModel.updateBoneConstraint(selectedBone.id, true, 0f, 140f) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text("Knee 0-140°", fontSize = 13.sp, color = CameraEmerald)
                }
            }
            val safeMin = minOf(selectedBone.minAngleDeg, selectedBone.maxAngleDeg)
            val safeMax = maxOf(selectedBone.minAngleDeg, selectedBone.maxAngleDeg).coerceAtLeast(safeMin + 1f)
            val sliderVal = if (selectedBone.constraintEnabled) selectedBone.angleDeg.coerceIn(safeMin, safeMax) else selectedBone.angleDeg.coerceIn(-180f, 180f)
            Text("Angle Control: ${selectedBone.angleDeg.toInt()}°", fontSize = 14.sp, color = TextPrimary)
            Slider(
                value = sliderVal,
                onValueChange = { viewModel.rotateBone(selectedBone.id, it) },
                valueRange = if (selectedBone.constraintEnabled) safeMin..safeMax else -180f..180f,
                colors = SliderDefaults.colors(thumbColor = BoneRuby, activeTrackColor = BoneRuby)
            )
            Text("Min Angle: ${selectedBone.minAngleDeg.toInt()}°", fontSize = 13.sp, color = TextSecondary)
            Slider(
                value = selectedBone.minAngleDeg,
                onValueChange = { viewModel.updateBoneConstraint(selectedBone.id, true, it, selectedBone.maxAngleDeg) },
                valueRange = -180f..180f
            )
            Text("Max Angle: ${selectedBone.maxAngleDeg.toInt()}°", fontSize = 13.sp, color = TextSecondary)
            Slider(
                value = selectedBone.maxAngleDeg,
                onValueChange = { viewModel.updateBoneConstraint(selectedBone.id, true, selectedBone.minAngleDeg, it) },
                valueRange = -180f..180f
            )
        }

        // Smart Bones & Bone Switches List
        HorizontalDivider(color = StudioBorderSubtle)
        Text("Bone Switches & Smart Dials", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = SmartBoneViolet)
        state.scene.smartBones.forEach { sb ->
            val linkedBone = state.scene.bones.firstOrNull { it.id == sb.boneId }
            val currentAngle = linkedBone?.angleDeg ?: (sb.minAngleDeg + (sb.maxAngleDeg - sb.minAngleDeg) * sb.currentValue)
            val isSwitch = sb.switchTarget != BoneSwitchTarget.NONE
            val states = if (isSwitch) SceneEvaluator.resolveSwitchStates(sb, state.scene) else emptyList()
            val activeState = if (isSwitch) SceneEvaluator.resolveSwitchStateValue(sb, currentAngle, state.scene) else ""
            val accent = when (sb.switchTarget) {
                BoneSwitchTarget.ACTION -> ProGold
                BoneSwitchTarget.HEAD_TURN -> VectorCyan
                BoneSwitchTarget.MOUTH_SYNC -> Color(0xFFF472B6)
                BoneSwitchTarget.EYE -> CameraEmerald
                BoneSwitchTarget.SWITCH_LAYER -> SmartBoneViolet
                BoneSwitchTarget.NONE -> SmartBoneViolet
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioPanelSurface)
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(sb.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        if (isSwitch) {
                            Surface(
                                color = accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = sb.switchTarget.label,
                                    fontSize = 11.sp,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isSwitch) activeState else "${(sb.currentValue * 100).toInt()}%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
                Text(sb.targetDescription, fontSize = 12.sp, color = TextSecondary)
                Slider(
                    value = sb.currentValue,
                    onValueChange = { viewModel.dialSmartBone(sb.id, it) },
                    modifier = Modifier.testTag("smart_bone_slider_${sb.id}"),
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                )
                if (states.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        states.forEachIndexed { idx, stName ->
                            FilterChip(
                                selected = activeState == stName,
                                onClick = { viewModel.selectSmartBoneSwitchState(sb.id, idx) },
                                label = { Text(stName, fontSize = 12.sp) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("bone_switch_chip_${sb.id}_$stName"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.28f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StylesAndProTabContent(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val selectedLayer = state.scene.layers.firstOrNull { it.id == state.selectedLayerId }
    val particleLayer = state.scene.layers.firstOrNull { it.id == state.selectedLayerId && it.type == LayerType.PARTICLE }
        ?: state.scene.layers.firstOrNull { it.type == LayerType.PARTICLE }
    var customSwitchOpt by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Vector Drawing Pro
        Text("Vector Drawing Pro", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = VectorCyan)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { viewModel.openColorPicker(ColorPickerTarget.FILL) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("styles_fill_color_chip"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(state.fillColorHex))
                        .border(1.5.dp, ProGoldBright, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text("Fill", fontSize = 12.sp, color = TextPrimary, maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.openColorPicker(ColorPickerTarget.STROKE) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("styles_stroke_color_chip"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(state.strokeColorHex))
                        .border(1.5.dp, VectorCyan, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text("Stroke", fontSize = 12.sp, color = TextPrimary, maxLines = 1)
            }
            OutlinedButton(
                onClick = { viewModel.openColorPicker(ColorPickerTarget.FILL_SECONDARY) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("styles_grad2_color_chip"),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(state.fillSecondaryColorHex))
                        .border(1.5.dp, SmartBoneViolet, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
                Text("Grad 2", fontSize = 12.sp, color = TextPrimary, maxLines = 1)
            }
        }
        Button(
            onClick = { viewModel.openColorPicker(ColorPickerTarget.FILL) },
            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("styles_open_color_picker_btn")
        ) {
            Text("Full Color Picker (HSV / RGB / Hex)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        val swatches = (state.recentColors + listOf(
            0xFF0F172A, 0xFF334155, 0xFF64748B, 0xFFCBD5E1, 0xFFFFFFFF,
            0xFF7F1D1D, 0xFFEF4444, 0xFFFB7185, 0xFFF472B6, 0xFFC026D3,
            0xFF7C2D12, 0xFFF97316, 0xFFF59E0B, 0xFFE5B84B, 0xFFFDE047,
            0xFF14532D, 0xFF10B981, 0xFF34D399, 0xFF14B8A6, 0xFF06B6D4,
            0xFF0C4A6E, 0xFF38BDF8, 0xFF3B82F6, 0xFF6366F1, 0xFFA855F7,
            0xFFFDBA74, 0xFFF9C5A2, 0xFFD97706, 0xFF92400E, 0xFF451A03
        )).distinct()
        Text("Quick & Recent Swatches", fontSize = 13.sp, color = TextSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            swatches.forEach { hex ->
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(hex))
                        .border(2.dp, if (state.fillColorHex == hex) ProGoldBright else StudioBorderSubtle, CircleShape)
                        .clickable { viewModel.setFillColor(hex) }
                )
            }
        }
        Text("Stroke Width: ${state.strokeWidth.toInt()}px", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.strokeWidth, onValueChange = { viewModel.setStrokeWidth(it) }, valueRange = 1f..50f)
        Text("Smoothness: ${state.smoothness.toInt()}", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.smoothness, onValueChange = { viewModel.setSmoothness(it) }, valueRange = 0f..10f)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            FillStyle.entries.forEach { fs ->
                FilterChip(
                    selected = state.activeFillStyle == fs,
                    onClick = { viewModel.setFillStyle(fs) },
                    label = { Text(fs.label, fontSize = 13.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
            BooleanOp.entries.forEach { op ->
                FilterChip(
                    selected = state.activeBooleanOp == op,
                    onClick = { viewModel.setBooleanOp(op) },
                    label = { Text("Bool: ${op.label}", fontSize = 13.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }

        // Switch Layer
        val switchLayer = selectedLayer?.takeIf { it.type == LayerType.SWITCH }
            ?: state.scene.layers.firstOrNull { it.type == LayerType.SWITCH }
        if (switchLayer != null) {
            HorizontalDivider(color = StudioBorderSubtle)
            Text("Switch Layer (${switchLayer.name})", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = ProGold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                switchLayer.switchOptions.forEach { opt ->
                    FilterChip(
                        selected = switchLayer.activeSwitchOption == opt,
                        onClick = { viewModel.setSwitchOption(switchLayer.id, opt) },
                        label = { Text(opt, fontSize = 13.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = customSwitchOpt,
                    onValueChange = { customSwitchOpt = it },
                    placeholder = { Text("New switch name", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        viewModel.addSwitchSubOption(switchLayer.id, customSwitchOpt)
                        customSwitchOpt = ""
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("+ Add", fontSize = 14.sp)
                }
            }
        }

        // Physics Panel
        HorizontalDivider(color = StudioBorderSubtle)
        Text("2D Physics Engine", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = PhysicsOrange)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Enable Physics", fontSize = 14.sp, color = TextPrimary)
            Switch(checked = state.scene.physics.enabled, onCheckedChange = { viewModel.updatePhysics(enabled = it) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = { selectedLayer?.let { viewModel.toggleLayerDynamicPhysics(it.id) } },
                colors = ButtonDefaults.buttonColors(containerColor = PhysicsOrange, contentColor = StudioObsidian),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(if (selectedLayer?.dynamicPhysics == true) "Dynamic: ON" else "Make Dynamic", fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = { viewModel.updatePhysics(hasPin = !state.scene.physics.hasPin) },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
            ) {
                Text(if (state.scene.physics.hasPin) "Pin: ON" else "Pin Point", fontSize = 13.sp, color = ProGold)
            }
        }
        Text("Gravity: ${String.format("%.1f", state.scene.physics.gravity)} m/s²", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.scene.physics.gravity, onValueChange = { viewModel.updatePhysics(gravity = it) }, valueRange = 0f..20f)
        Text("Wind: ${String.format("%.1f", state.scene.physics.wind)}", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.scene.physics.wind, onValueChange = { viewModel.updatePhysics(wind = it) }, valueRange = -10f..10f)
        Text("Bounce: ${String.format("%.2f", state.scene.physics.bounce)}", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.scene.physics.bounce, onValueChange = { viewModel.updatePhysics(bounce = it) }, valueRange = 0f..1f)

        // Particles Panel
        HorizontalDivider(color = StudioBorderSubtle)
        Text("Particle Emitter", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = ProGoldBright)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            ParticlePreset.entries.forEach { preset ->
                FilterChip(
                    selected = particleLayer?.particleConfig?.preset == preset,
                    onClick = { viewModel.selectParticlePreset(preset) },
                    label = { Text(preset.label, fontSize = 13.sp) },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
            }
        }
        val pCfg = particleLayer?.particleConfig
        if (pCfg != null) {
            Text("Count: ${pCfg.count}", fontSize = 13.sp, color = TextSecondary)
            Slider(value = pCfg.count.toFloat(), onValueChange = { c -> viewModel.updateSelectedParticleConfig { it.copy(count = c.toInt()) } }, valueRange = 20f..200f)
            Text("Speed: ${String.format("%.1f", pCfg.speed)}", fontSize = 13.sp, color = TextSecondary)
            Slider(value = pCfg.speed, onValueChange = { s -> viewModel.updateSelectedParticleConfig { it.copy(speed = s) } }, valueRange = 0.2f..3f)
            Text("Size: ${pCfg.size.toInt()}px", fontSize = 13.sp, color = TextSecondary)
            Slider(value = pCfg.size, onValueChange = { sz -> viewModel.updateSelectedParticleConfig { it.copy(size = sz) } }, valueRange = 3f..24f)
        }

        // 3D Camera Controls
        HorizontalDivider(color = StudioBorderSubtle)
        Text("3D Camera & Depth", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = CameraEmerald)
        Text("Camera Zoom: ${(state.scene.camera.zoom * 100).toInt()}%", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.scene.camera.zoom, onValueChange = { z -> viewModel.updateCamera { it.copy(zoom = z) } }, valueRange = 0.5f..2.5f)
        Text("3D Orbit Yaw: ${state.scene.camera.orbitYaw.toInt()}°", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.scene.camera.orbitYaw, onValueChange = { o -> viewModel.updateCamera { it.copy(orbitYaw = o) } }, valueRange = -55f..55f)
        Text("Camera Roll: ${state.scene.camera.rollDeg.toInt()}°", fontSize = 13.sp, color = TextSecondary)
        Slider(value = state.scene.camera.rollDeg, onValueChange = { r -> viewModel.updateCamera { it.copy(rollDeg = r) } }, valueRange = -45f..45f)
        Button(
            onClick = { viewModel.addCameraKeyframe() },
            colors = ButtonDefaults.buttonColors(containerColor = CameraEmerald, contentColor = StudioObsidian),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
        ) {
            Text("+ Keyframe 3D Camera", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ActionsAndAudioTabContent(
    state: StudioUiState,
    viewModel: StudioViewModel
) {
    val context = LocalContext.current
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        // Even if denied, OfflineAudioEngine safely falls back to clean voice envelope or runs real Mic if granted
        viewModel.recordMicAndLipSync()
    }
    val audioFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            viewModel.importAudioAndLipSync(context, uri, uri.lastPathSegment ?: "Phone_Audio")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Actions Panel (Idle, Walk, Run, Jump, Talk, Blink, Custom)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Actions Library", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = ProGold)
            OutlinedButton(
                onClick = { viewModel.openDialog(StudioDialog.ADD_ACTION) },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("+ New Action", fontSize = 13.sp, color = ProGold)
            }
        }

        val actionSwitchSb = state.scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.ACTION }
        if (actionSwitchSb != null) {
            val actionBoneAngle = state.scene.bones.firstOrNull { it.id == actionSwitchSb.boneId }?.angleDeg ?: actionSwitchSb.minAngleDeg
            val activeActionSw = SceneEvaluator.resolveSwitchStateValue(actionSwitchSb, actionBoneAngle, state.scene)
            val actionStates = SceneEvaluator.resolveSwitchStates(actionSwitchSb, state.scene)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioPanelSurface)
                    .border(1.dp, ProGold.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Action Bone Switch: $activeActionSw", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = ProGoldBright)
                    OutlinedButton(
                        onClick = {
                            viewModel.selectBone(actionSwitchSb.boneId)
                            viewModel.setInspectorTab(InspectorTab.BONES)
                        },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("focus_action_switch_bone_btn")
                    ) {
                        Text("Bone", fontSize = 12.sp, color = ProGold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    actionStates.forEachIndexed { idx, stName ->
                        FilterChip(
                            selected = activeActionSw == stName,
                            onClick = { viewModel.selectSmartBoneSwitchState(actionSwitchSb.id, idx) },
                            label = { Text(stName, fontSize = 12.sp) },
                            modifier = Modifier.heightIn(min = 48.dp).testTag("actions_tab_switch_$stName")
                        )
                    }
                }
            }
        } else {
            OutlinedButton(
                onClick = { viewModel.setupCharacterBoneSwitches() },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            ) {
                Text("Enable Action / Mouth / Eye Bone Switches", fontSize = 13.sp, color = ProGoldBright)
            }
        }

        state.scene.actions.forEach { action ->
            val playingThis = state.playingActionId == action.id
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (playingThis) ProGold.copy(alpha = 0.2f) else StudioPanelSurface)
                    .border(1.dp, if (playingThis) ProGold else StudioBorderSubtle, RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(action.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Text("${action.durationFrames} frames", fontSize = 12.sp, color = TextSecondary)
                }
                if (playingThis) {
                    Button(
                        onClick = { viewModel.stopAction() },
                        colors = ButtonDefaults.buttonColors(containerColor = BoneRuby, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Stop, contentDescription = "Stop", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop", fontSize = 13.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = { viewModel.playAction(action) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "Play Action", tint = ProGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Play", fontSize = 13.sp, color = TextPrimary)
                    }
                }
            }
        }

        // Offline Lip Sync (Papagayo) & Head/Mouth/Eye Bone Switches
        HorizontalDivider(color = StudioBorderSubtle)
        Text("Head Turn, Lip Sync & Eye Switches", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = VectorCyan)
        val headTurnSwitchSb = state.scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.HEAD_TURN }
        if (headTurnSwitchSb != null) {
            val hAngle = state.scene.bones.firstOrNull { it.id == headTurnSwitchSb.boneId }?.angleDeg ?: headTurnSwitchSb.minAngleDeg
            val activeHeadTurnSw = SceneEvaluator.resolveSwitchStateValue(headTurnSwitchSb, hAngle, state.scene)
            val headTurnStates = SceneEvaluator.resolveSwitchStates(headTurnSwitchSb, state.scene)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Head Turn Bone: $activeHeadTurnSw", fontSize = 13.sp, color = VectorCyan)
                OutlinedButton(
                    onClick = {
                        viewModel.selectBone(headTurnSwitchSb.boneId)
                        viewModel.setInspectorTab(InspectorTab.BONES)
                    },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("focus_head_turn_switch_bone_btn")
                ) { Text("Bone", fontSize = 12.sp, color = VectorCyan) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                headTurnStates.forEachIndexed { idx, stName ->
                    FilterChip(
                        selected = activeHeadTurnSw == stName,
                        onClick = { viewModel.selectSmartBoneSwitchState(headTurnSwitchSb.id, idx) },
                        label = { Text(stName, fontSize = 12.sp) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("head_turn_switch_chip_$stName")
                    )
                }
            }
        }
        val mouthSwitchSb = state.scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.MOUTH_SYNC }
        if (mouthSwitchSb != null) {
            val mAngle = state.scene.bones.firstOrNull { it.id == mouthSwitchSb.boneId }?.angleDeg ?: mouthSwitchSb.minAngleDeg
            val activeMouthSw = SceneEvaluator.resolveSwitchStateValue(mouthSwitchSb, mAngle, state.scene)
            val mouthStates = SceneEvaluator.resolveSwitchStates(mouthSwitchSb, state.scene)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Mouth Bone: $activeMouthSw", fontSize = 13.sp, color = VectorCyan)
                OutlinedButton(
                    onClick = {
                        viewModel.selectBone(mouthSwitchSb.boneId)
                        viewModel.setInspectorTab(InspectorTab.BONES)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Bone", fontSize = 12.sp, color = VectorCyan) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                mouthStates.forEachIndexed { idx, ph ->
                    FilterChip(
                        selected = activeMouthSw == ph,
                        onClick = { viewModel.selectSmartBoneSwitchState(mouthSwitchSb.id, idx) },
                        label = { Text(ph, fontSize = 12.sp) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("mouth_switch_chip_$ph")
                    )
                }
            }
        }
        val eyeSwitchSb = state.scene.smartBones.firstOrNull { it.switchTarget == BoneSwitchTarget.EYE }
        if (eyeSwitchSb != null) {
            val eAngle = state.scene.bones.firstOrNull { it.id == eyeSwitchSb.boneId }?.angleDeg ?: eyeSwitchSb.minAngleDeg
            val activeEyeSw = SceneEvaluator.resolveSwitchStateValue(eyeSwitchSb, eAngle, state.scene)
            val eyeStates = SceneEvaluator.resolveSwitchStates(eyeSwitchSb, state.scene)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Eye Bone: $activeEyeSw", fontSize = 13.sp, color = CameraEmerald)
                OutlinedButton(
                    onClick = {
                        viewModel.selectBone(eyeSwitchSb.boneId)
                        viewModel.setInspectorTab(InspectorTab.BONES)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) { Text("Bone", fontSize = 12.sp, color = CameraEmerald) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                eyeStates.forEachIndexed { idx, eyeOpt ->
                    FilterChip(
                        selected = activeEyeSw == eyeOpt,
                        onClick = { viewModel.selectSmartBoneSwitchState(eyeSwitchSb.id, idx) },
                        label = { Text(eyeOpt, fontSize = 12.sp) },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("eye_switch_chip_$eyeOpt")
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) viewModel.recordMicAndLipSync()
                    else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BoneRuby, contentColor = Color.White),
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("record_mic_button")
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Record Mic", modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (state.isRecordingMic) "Recording..." else "Record", fontSize = 14.sp)
            }
            OutlinedButton(
                onClick = { audioFilePicker.launch("audio/*") },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("import_audio_button")
            ) {
                Icon(Icons.Default.AudioFile, contentDescription = "Import Audio", tint = VectorCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Import", fontSize = 14.sp, color = TextPrimary)
            }
        }
        Button(
            onClick = { viewModel.runAutoLipSync() },
            colors = ButtonDefaults.buttonColors(containerColor = ProGold, contentColor = StudioObsidian),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("auto_lip_sync_button")
        ) {
            Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Auto Lip Sync (A,E,I,O,U,M,Rest,L,F,W)", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        // Offline Synthesized Sound Effects (11 SFX - NO mp3 files needed!)
        HorizontalDivider(color = StudioBorderSubtle)
        Text("Offline Audio Synth (Zero MP3 Files)", style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = ProGoldBright)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OfflineSfx.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { sfx ->
                        OutlinedButton(
                            onClick = { viewModel.playAndAddOfflineSfx(sfx) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            contentPadding = PaddingValues(horizontal = 4.dp)
                        ) {
                            Text(sfx.label, fontSize = 13.sp, color = TextPrimary, maxLines = 1)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
