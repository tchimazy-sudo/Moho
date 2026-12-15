package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ToolType
import com.example.ui.theme.BoneRuby
import com.example.ui.theme.CameraEmerald
import com.example.ui.theme.PhysicsOrange
import com.example.ui.theme.ProGold
import com.example.ui.theme.SmartBoneViolet
import com.example.ui.theme.StudioBorderSubtle
import com.example.ui.theme.StudioPanelDark
import com.example.ui.theme.StudioPanelElevated
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VectorCyan

@Composable
fun LeftToolbox(
    activeTool: ToolType,
    twoColumns: Boolean,
    onSelectTool: (ToolType) -> Unit
) {
    val tools = ToolType.entries
    if (twoColumns) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .width(108.dp)
                .fillMaxHeight()
                .background(StudioPanelDark)
                .border(1.dp, StudioBorderSubtle)
                .padding(4.dp)
                .testTag("left_toolbox_grid"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(tools) { tool ->
                ToolTile(
                    tool = tool,
                    selected = tool == activeTool,
                    onClick = { onSelectTool(tool) }
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .width(56.dp)
                .fillMaxHeight()
                .background(StudioPanelDark)
                .border(1.dp, StudioBorderSubtle)
                .verticalScroll(rememberScrollState())
                .padding(4.dp)
                .testTag("left_toolbox_column"),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            tools.forEach { tool ->
                ToolTile(
                    tool = tool,
                    selected = tool == activeTool,
                    onClick = { onSelectTool(tool) }
                )
            }
        }
    }
}

@Composable
private fun ToolTile(
    tool: ToolType,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = when (tool.group) {
        "Rigging" -> BoneRuby
        "Vector" -> VectorCyan
        "Mesh" -> SmartBoneViolet
        "3D" -> CameraEmerald
        "Sim" -> PhysicsOrange
        "Sound" -> ProGold
        else -> ProGold
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else StudioPanelElevated.copy(alpha = 0.55f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else StudioBorderSubtle,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable { onClick() }
            .testTag("tool_${tool.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = iconForTool(tool),
                contentDescription = tool.label,
                tint = if (selected) accent else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = tool.label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = if (selected) Color.White else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

private fun iconForTool(tool: ToolType): ImageVector = when (tool) {
    ToolType.SELECT -> Icons.Default.NearMe
    ToolType.TRANSFORM_POINTS -> Icons.Default.Grain
    ToolType.BONE -> Icons.Default.AccessibilityNew
    ToolType.REPARENT_BONE -> Icons.Default.Link
    ToolType.BONE_STRENGTH -> Icons.Default.Speed
    ToolType.PIN_BONE -> Icons.Default.PushPin
    ToolType.SMART_BONE -> Icons.Default.AutoFixHigh
    ToolType.BIND_POINTS -> Icons.Default.GpsFixed
    ToolType.DRAW -> Icons.Default.Brush
    ToolType.ADD_POINT -> Icons.Default.AddCircleOutline
    ToolType.CURVATURE -> Icons.Default.Gesture
    ToolType.FILL -> Icons.Default.FormatColorFill
    ToolType.ERASER -> Icons.Default.CleaningServices
    ToolType.SHAPES -> Icons.Default.Category
    ToolType.TEXT -> Icons.Default.TextFields
    ToolType.SMART_WARP -> Icons.Default.GridOn
    ToolType.CAMERA -> Icons.Default.Videocam
    ToolType.PHYSICS -> Icons.Default.Hub
    ToolType.PARTICLES -> Icons.Default.AutoAwesome
    ToolType.AUDIO -> Icons.Default.MusicNote
    ToolType.LAYERS -> Icons.Default.Layers
    ToolType.HAND -> Icons.Default.PanTool
    ToolType.ZOOM -> Icons.Default.ZoomIn
    ToolType.EYEDROPPER -> Icons.Default.Colorize
}
