package com.kitalonlabs.neogold.feature.screening.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kitalonlabs.neogold.core.designsystem.R
import com.kitalonlabs.neogold.core.designsystem.components.atoms.NgPrimaryButton
import com.kitalonlabs.neogold.core.designsystem.components.atoms.NgSecondaryButton
import com.kitalonlabs.neogold.core.designsystem.components.molecules.NgBottomActionBar
import com.kitalonlabs.neogold.core.designsystem.theme.CardCornerRadius
import com.kitalonlabs.neogold.core.designsystem.theme.PrimaryButtonHeight

/**
 * S15 Capture Guide screen (doc 6 Section 7.3, Section 9).
 *
 * Shows card placement on the chest, the 20 cm distance and turning away from windows, over a small picture of the card on
 * a chest so the worker knows what the camera must see. The camera is the one main action; a photo already on the phone may
 * be used instead, and it goes through the same quality gate as a camera photo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun S15CaptureGuideScreen(
    onOpenCamera: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onChoosePhoto: (() -> Unit)? = null
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.capture_guide_title),
                        fontWeight = FontWeight.SemiBold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.btn_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        // "Open camera" is the one action on this screen: lower third, 56 dp, under the thumb. The photo already on the
        // phone is the quieter alternative underneath it.
        bottomBar = {
            NgBottomActionBar {
                NgPrimaryButton(
                    text = stringResource(R.string.btn_open_camera),
                    height = PrimaryButtonHeight,
                    onClick = onOpenCamera,
                    modifier = Modifier.testTag("btn_open_camera")
                )
                if (onChoosePhoto != null) {
                    NgSecondaryButton(
                        text = stringResource(R.string.btn_open_gallery),
                        height = PrimaryButtonHeight,
                        onClick = onChoosePhoto,
                        modifier = Modifier.testTag("btn_open_gallery")
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 12.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            CardOnChestIllustration()

            if (onChoosePhoto != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.capture_guide_gallery_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            GuideStepItem(
                stepNumber = "1",
                text = stringResource(R.string.capture_guide_step1)
            )

            Spacer(modifier = Modifier.height(12.dp))

            GuideStepItem(
                stepNumber = "2",
                text = stringResource(R.string.capture_guide_step2)
            )

            Spacer(modifier = Modifier.height(12.dp))

            GuideStepItem(
                stepNumber = "3",
                text = stringResource(R.string.capture_guide_step3)
            )
        }
    }
}

/**
 * A small picture of what the camera has to see: the NeoGold card, with its gray ramp and its skin window, lying flat on
 * a baby's chest. The chest is a photo asset; the card is drawn in Compose so it stays crisp at every size and shows the
 * real patch layout.
 */
@Composable
private fun CardOnChestIllustration(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(144.dp)
            .clip(RoundedCornerShape(20.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.chest_guide),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .background(ChestTone)
        )
        Card(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardHairline),
            modifier = Modifier
                .width(208.dp)
                .height(118.dp)
                .shadow(3.dp, RoundedCornerShape(10.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Every row fills the card's width, so the drawing can never spill out of its frame at any density.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GrayRamp.forEach { tone -> Patch(tone, Modifier.weight(1f)) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(2f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(SkinWindowTone)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Patch(ChromaticPatch, Modifier.weight(1f))
                            Patch(ChromaticPatchDeep, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Patch(GrayMidTone, Modifier.weight(1f))
                            Patch(GrayDarkTone, Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Patch(tone: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(3.dp))
            .background(tone)
    )
}

@Composable
private fun GuideStepItem(
    stepNumber: String,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(CardCornerRadius)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

// The illustration's colours: a warm neutral chest and the card's printed patches (no coloured elements are used on the
// camera screen itself; this is the guide).
private val ChestTone = Color(0xFFE9D9CB)
private val CardWhite = Color(0xFFFDFDFC)
private val CardHairline = Color(0x33000000)
private val SkinWindowTone = Color(0xFFE3B997)
private val ChromaticPatch = Color(0xFF9BB7C4)
private val ChromaticPatchDeep = Color(0xFF7E8F9E)
private val GrayMidTone = Color(0xFF9A9A98)
private val GrayDarkTone = Color(0xFF5C5C5A)
private val GrayRamp = listOf(
    Color(0xFFEDEDEB),
    Color(0xFFC9C9C7),
    Color(0xFFA5A5A3),
    Color(0xFF81817F),
    Color(0xFF5E5E5C),
    Color(0xFF3D3D3B),
    Color(0xFF242422)
)
