package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ScenePreset
import com.example.ui.theme.SkyCyanPrimary
import com.example.ui.theme.SkyDeepNavy
import com.example.ui.theme.SkyIndigoActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SceneGallerySheet(
    activePreset: ScenePreset,
    onSelectPreset: (ScenePreset) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SkyDeepNavy,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "3D Weather Scenes",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Preview reactive weather physics over your live map",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_scene_gallery_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close scene gallery")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(380.dp)
            ) {
                items(ScenePreset.entries) { preset ->
                    val selected = activePreset == preset
                    ScenePreviewTile(
                        preset = preset,
                        selected = selected,
                        onClick = {
                            onSelectPreset(preset)
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScenePreviewTile(
    preset: ScenePreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val (skyTop, skyBottom, wmoCode, isDay) = when (preset) {
        ScenePreset.LIVE -> Quad(Color(0xFF142D4C), Color(0xFF0A1424), 2, true)
        ScenePreset.CLEAR_DAY -> Quad(Color(0xFF1F6CC7), Color(0xFF5FA8F5), 0, true)
        ScenePreset.CLOUDY -> Quad(Color(0xFF28374D), Color(0xFF131B29), 3, true)
        ScenePreset.WINDY -> Quad(Color(0xFF1E5278), Color(0xFF132C42), 2, true)
        ScenePreset.LIGHT_RAIN -> Quad(Color(0xFF213C57), Color(0xFF122133), 61, true)
        ScenePreset.HEAVY_RAIN -> Quad(Color(0xFF0E1D31), Color(0xFF070C17), 65, false)
        ScenePreset.THUNDERSTORM -> Quad(Color(0xFF171836), Color(0xFF070914), 95, false)
        ScenePreset.SNOW -> Quad(Color(0xFF2E4968), Color(0xFF17273B), 73, true)
        ScenePreset.CLEAR_NIGHT -> Quad(Color(0xFF091124), Color(0xFF040710), 0, false)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) SkyIndigoActive else Color(0x33FFFFFF)
        ),
        modifier = Modifier
            .height(92.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("gallery_preset_${preset.name.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(skyTop, skyBottom)))
                .padding(12.dp)
        ) {
            WeatherIllustration3D(
                weatherCode = wmoCode,
                isDay = isDay,
                isWindy = preset == ScenePreset.WINDY || preset == ScenePreset.HEAVY_RAIN || preset == ScenePreset.THUNDERSTORM,
                modifier = Modifier
                    .size(46.dp)
                    .align(Alignment.TopEnd)
            )

            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected scene",
                    tint = SkyCyanPrimary,
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.TopStart)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color(0x990A0D16), RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
