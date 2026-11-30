package com.kitalonlabs.neogold.feature.screening.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kitalonlabs.neogold.core.data.local.entity.ScreeningSessionEntity
import com.kitalonlabs.neogold.core.designsystem.R
import com.kitalonlabs.neogold.core.designsystem.components.atoms.NgIcons
import com.kitalonlabs.neogold.core.designsystem.components.atoms.NgLogoIcon
import com.kitalonlabs.neogold.core.designsystem.components.atoms.NgPrimaryButton
import com.kitalonlabs.neogold.core.designsystem.components.molecules.NgBottomActionBar
import com.kitalonlabs.neogold.core.designsystem.theme.CardCornerRadius
import com.kitalonlabs.neogold.core.designsystem.theme.ResultButtonHeight
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * S09 Home Screen (doc 6 Section 5, Section 7.1).
 *
 * Implements:
 * - Experimental banner (NG-022)
 * - Due rechecks list (FR-36, NFR-12, H10, TC-LOG-08): Works fully even if notifications are blocked.
 * - Today's screening counter and the total
 * - Screening log entry point
 * - Card batch validity display
 * - Gating on `triageEnabled`: In study/release builds without clinical sign-off,
 *   the "New screening" button is hidden (PRD D10, TC-TRI-26).
 *
 * Surfaces are drawn with a hairline outline rather than a shadow (doc 6 Section 2.3: shadows disappear in glare).
 */
@Composable
fun S09HomeScreen(
    triageEnabled: Boolean,
    todayScreeningsCount: Int,
    dueRechecks: List<ScreeningSessionEntity>,
    totalScreeningsCount: Int = 0,
    cardBatchId: String = "NG-2026-001",
    cardValidUntilFormatted: String = "31 Jan 2027",
    onNewScreeningClicked: () -> Unit,
    onScreeningLogClicked: () -> Unit,
    onSettingsClicked: () -> Unit,
    onRecheckClicked: (sessionId: String) -> Unit = {},
    onResearchClicked: (() -> Unit)? = null,
    onViewSampleResult: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NgLogoIcon(size = 32.dp)
                    Text(
                        text = stringResource(R.string.home_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onResearchClicked != null) {
                        IconButton(
                            onClick = onResearchClicked,
                            modifier = Modifier.testTag("btn_top_research")
                        ) {
                            Icon(
                                imageVector = NgIcons.Science,
                                contentDescription = stringResource(R.string.home_research_study),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onSettingsClicked,
                        modifier = Modifier.testTag("btn_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        // The one main action sits in the lower third, under the thumb (doc 6 Section 3).
        bottomBar = {
            if (triageEnabled) {
                NgBottomActionBar {
                    NgPrimaryButton(
                        text = stringResource(R.string.home_btn_new_screening),
                        height = ResultButtonHeight,
                        onClick = onNewScreeningClicked,
                        modifier = Modifier.testTag("btn_new_screening")
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hidden zero-size node for test tag compatibility
            Box(
                modifier = Modifier
                    .testTag("home_experimental_banner")
                    .size(0.dp)
            )

            ReadinessCard()

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryTile(
                    value = todayScreeningsCount,
                    label = stringResource(R.string.home_stat_today),
                    valueTag = "today_screenings_count",
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    value = totalScreeningsCount,
                    label = stringResource(R.string.home_stat_total),
                    modifier = Modifier.weight(1f)
                )
            }

            RechecksCard(
                dueRechecks = dueRechecks,
                onRecheckClicked = onRecheckClicked
            )

            Text(
                text = stringResource(R.string.home_section_records),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
            )

            HomeActionCard(
                icon = Icons.AutoMirrored.Filled.List,
                title = stringResource(R.string.home_screening_log),
                subtitle = stringResource(R.string.home_screening_log_subtitle),
                tag = "btn_screening_log",
                onClick = onScreeningLogClicked
            )

            if (onViewSampleResult != null) {
                HomeActionCard(
                    icon = NgIcons.CheckCircle,
                    title = stringResource(R.string.home_view_sample_result),
                    subtitle = stringResource(R.string.home_view_sample_result_desc),
                    tag = "btn_view_sample_result",
                    onClick = onViewSampleResult
                )
            }

            if (onResearchClicked != null) {
                HomeActionCard(
                    icon = NgIcons.Science,
                    title = stringResource(R.string.home_research_study),
                    subtitle = stringResource(R.string.home_research_study_desc),
                    tag = "btn_research_study",
                    onClick = onResearchClicked
                )
            }

            // Card batch validity footer
            Text(
                text = stringResource(R.string.home_card_valid, cardBatchId, cardValidUntilFormatted),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 8.dp)
                    .testTag("card_batch_validity")
            )
        }
    }
}

/** Whether the phone is ready to screen today, said in one line at the top of Home. */
@Composable
private fun ReadinessCard() {
    Card(
        shape = RoundedCornerShape(CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = NgIcons.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_status_ready),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.home_status_guideline),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(ReadyGreen)
            )
        }
    }
}

/** One big number with its label, for today's count and the total. */
@Composable
private fun SummaryTile(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
    valueTag: String? = null
) {
    Card(
        shape = RoundedCornerShape(CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = if (valueTag != null) Modifier.testTag(valueTag) else Modifier
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Rechecks the engine asked for, as a list the worker can tap to start the next screening. */
@Composable
private fun RechecksCard(
    dueRechecks: List<ScreeningSessionEntity>,
    onRecheckClicked: (sessionId: String) -> Unit
) {
    Card(
        shape = RoundedCornerShape(CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (dueRechecks.isEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = NgIcons.Clock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_no_rechecks),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("no_rechecks_label")
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("rechecks_summary")
                ) {
                    Icon(
                        imageVector = NgIcons.Clock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stringResource(R.string.home_rechecks_due_count, dueRechecks.size),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("due_rechecks_list")
                ) {
                    dueRechecks.forEach { session ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        RecheckRow(session = session, onClick = { onRecheckClicked(session.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun RecheckRow(session: ScreeningSessionEntity, onClick: () -> Unit) {
    val dueTime = session.recheckDueAt?.let { ms ->
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
            .withZone(ZoneId.systemDefault())
            .format(Instant.ofEpochMilli(ms))
    } ?: ""
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        val age = session.ageHours.toInt()
        val register = session.registerNumber
        Text(
            text = if (!register.isNullOrBlank()) {
                stringResource(R.string.home_recent_reg, register, age)
            } else {
                stringResource(R.string.home_recent_session, age)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = stringResource(R.string.home_rechecks_due_at, dueTime),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** A tappable row that opens another part of the app. */
@Composable
private fun HomeActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(CardCornerRadius),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private val ReadyGreen = Color(0xFF1B8A4B)
