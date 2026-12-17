package com.ellellsee.ladybug.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ellellsee.ladybug.domain.model.CyclePhase
import com.ellellsee.ladybug.domain.model.detailedGuide
import com.ellellsee.ladybug.ui.cycle.visualStyle
import com.ellellsee.ladybug.ui.theme.LadybugTheme
import com.ellellsee.ladybug.ui.theme.LocalLadybugDarkTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyclePhaseGuideSheet(
    initialPhase: CyclePhase,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var viewedPhase by remember(initialPhase) { mutableStateOf(initialPhase) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        CyclePhaseGuideContent(
            viewedPhase = viewedPhase,
            onPhaseTabSelected = { viewedPhase = it },
            onClose = onDismiss
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CyclePhaseGuideContent(
    viewedPhase: CyclePhase,
    onPhaseTabSelected: (CyclePhase) -> Unit,
    onClose: () -> Unit
) {
    val darkTheme = LocalLadybugDarkTheme.current
    val guide = viewedPhase.detailedGuide()
    val style = viewedPhase.visualStyle(darkTheme)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with phase badge, timing pill, and close button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(style.accent)
                    )
                    Text(
                        text = guide.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.accent
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = style.bandBackground
                ) {
                    Text(
                        text = guide.typicalTiming,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = style.onBand,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close phase guide",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Quick switcher so user can also browse other phases while reading
        val browsablePhases = buildList {
            add(CyclePhase.MENSTRUAL)
            add(CyclePhase.FOLLICULAR)
            add(CyclePhase.OVULATORY)
            add(CyclePhase.LUTEAL)
            if (viewedPhase == CyclePhase.RECOVERY_MANUAL) {
                add(CyclePhase.RECOVERY_MANUAL)
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            browsablePhases.forEach { phaseOption ->
                val optionStyle = phaseOption.visualStyle(darkTheme)
                FilterChip(
                    selected = phaseOption == viewedPhase,
                    onClick = { onPhaseTabSelected(phaseOption) },
                    label = { Text(phaseOption.displayName) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = optionStyle.bandBackground,
                        selectedLabelColor = optionStyle.onBand
                    )
                )
            }
        }

        // Overview section
        GuideSectionCard(
            icon = Icons.Outlined.Info,
            iconTint = style.accent,
            iconContainer = style.bandBackground,
            title = "What's Happening",
            body = guide.overview
        )

        // Mood & Mindset section
        GuideSectionCard(
            icon = Icons.Outlined.Mood,
            iconTint = MaterialTheme.colorScheme.primary,
            iconContainer = MaterialTheme.colorScheme.primaryContainer,
            title = "Mood & Mindset",
            body = guide.moodAndMindset
        )

        // Energy & Fitness Drive section
        GuideSectionCard(
            icon = Icons.Outlined.FitnessCenter,
            iconTint = MaterialTheme.colorScheme.secondary,
            iconContainer = MaterialTheme.colorScheme.secondaryContainer,
            title = "Energy & Fitness Drive",
            body = guide.energyAndFitness
        )

        // Nutrition & Fueling section
        GuideSectionCard(
            icon = Icons.Outlined.Restaurant,
            iconTint = MaterialTheme.colorScheme.tertiary,
            iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
            title = "Nutritional Needs & Fueling",
            body = guide.nutritionFocus
        )

        // Practical Mindset Takeaway callout
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = style.bandBackground,
            border = BorderStroke(1.dp, style.accent.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = style.accent,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Key Takeaway",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = style.onBand
                    )
                    Text(
                        text = guide.practicalTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = style.onBand
                    )
                }
            }
        }

        Text(
            text = "Every cycle is unique—use these patterns as supportive guidance rather than rigid rules.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = onClose,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text(
                text = "Got It",
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun GuideSectionCard(
    icon: ImageVector,
    iconTint: Color,
    iconContainer: Color,
    title: String,
    body: String
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(name = "Phase Guide - Luteal (Light)")
@Composable
private fun CyclePhaseGuideLightPreview() {
    LadybugTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CyclePhaseGuideContent(
                viewedPhase = CyclePhase.LUTEAL,
                onPhaseTabSelected = {},
                onClose = {}
            )
        }
    }
}

@Preview(name = "Phase Guide - Follicular (Dark)")
@Composable
private fun CyclePhaseGuideDarkPreview() {
    LadybugTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            CyclePhaseGuideContent(
                viewedPhase = CyclePhase.FOLLICULAR,
                onPhaseTabSelected = {},
                onClose = {}
            )
        }
    }
}
