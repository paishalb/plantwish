package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.model.DiseaseSeverity
import com.example.domain.model.HealthStatus
import com.example.ui.theme.DiseaseCrimson
import com.example.ui.theme.DiseaseCrimsonContainer
import com.example.ui.theme.DiseaseCrimsonContainerDark
import com.example.ui.theme.DiseaseCrimsonDark
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.HealthyGreenContainer
import com.example.ui.theme.HealthyGreenContainerDark
import com.example.ui.theme.HealthyGreenDark
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.theme.WarningAmberContainerDark
import com.example.ui.theme.WarningAmberDark
import java.io.File

@Composable
fun StatusColors(status: HealthStatus): Pair<Color, Color> {
    val dark = isSystemInDarkTheme()
    return when (status) {
        HealthStatus.HEALTHY -> if (dark) HealthyGreenContainerDark to HealthyGreenDark else HealthyGreenContainer to HealthyGreen
        HealthStatus.DISEASED -> if (dark) DiseaseCrimsonContainerDark to DiseaseCrimsonDark else DiseaseCrimsonContainer to DiseaseCrimson
        HealthStatus.UNCERTAIN -> if (dark) WarningAmberContainerDark to WarningAmberDark else WarningAmberContainer to WarningAmber
    }
}

@Composable
fun StatusIcon(status: HealthStatus): ImageVector = when (status) {
    HealthStatus.HEALTHY -> Icons.Filled.CheckCircle
    HealthStatus.DISEASED -> Icons.Filled.Warning
    HealthStatus.UNCERTAIN -> Icons.Filled.HelpOutline
}

@Composable
fun DiagnosisReportContent(
    plantName: String,
    diseaseName: String,
    scientificName: String?,
    healthStatus: HealthStatus,
    severity: DiseaseSeverity,
    confidencePercent: Int,
    summary: String,
    symptoms: List<String>,
    treatments: List<String>,
    preventions: List<String>,
    previewBitmap: Bitmap? = null,
    localPhotoFile: File? = null,
    initialNotes: String = "",
    diagnosisId: String? = null,
    onSaveNotes: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val (badgeContainer, badgeContent) = StatusColors(healthStatus)
    var notesText by remember(diagnosisId, initialNotes) { mutableStateOf(initialNotes) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Leaf Image Header Card
        if (previewBitmap != null || localPhotoFile != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Foto daun $plantName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (localPhotoFile != null) {
                    AsyncImage(
                        model = localPhotoFile,
                        contentDescription = "Foto daun $plantName",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Floating Status Pill
                Surface(
                    color = badgeContainer.copy(alpha = 0.95f),
                    contentColor = badgeContent,
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = StatusIcon(healthStatus),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = healthStatus.labelId,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Floating Confidence Pill
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Text(
                        text = "$confidencePercent% Akurasi",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Primary Diagnosis Card
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Eco,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = plantName,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    if (severity != DiseaseSeverity.NONE) {
                        Surface(
                            color = badgeContainer,
                            contentColor = badgeContent,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Keparahan: ${severity.labelId}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = diseaseName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!scientificName.isNullOrBlank()) {
                    Text(
                        text = scientificName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Confidence progress bar
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Keyakinan Model ML",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$confidencePercent%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (confidencePercent / 100f).coerceIn(0f, 1f) },
                        color = badgeContent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape)
                    )
                }

                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Symptoms Section
        if (symptoms.isNotEmpty()) {
            SectionListCard(
                title = "Gejala Visual Teramati",
                icon = Icons.Filled.BugReport,
                accentColor = badgeContent,
                items = symptoms,
                numbered = false
            )
        }

        // Treatment Section
        if (treatments.isNotEmpty()) {
            SectionListCard(
                title = if (healthStatus == HealthStatus.HEALTHY) "Perawatan Lanjutan" else "Langkah Penanganan",
                icon = Icons.Filled.MedicalServices,
                accentColor = MaterialTheme.colorScheme.primary,
                items = treatments,
                numbered = true
            )
        }

        // Prevention Section
        if (preventions.isNotEmpty()) {
            SectionListCard(
                title = "Pencegahan",
                icon = Icons.Filled.Shield,
                accentColor = MaterialTheme.colorScheme.tertiary,
                items = preventions,
                numbered = false
            )
        }

        // Field Notes Editor (only when saved to Firestore)
        if (!diagnosisId.isNullOrBlank() && onSaveNotes != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Catatan Lapangan",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { if (it.length <= 500) notesText = it },
                        placeholder = {
                            Text(stringResource(R.string.notes_placeholder))
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("field_notes_input")
                    )
                    Button(
                        onClick = { onSaveNotes(notesText) },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("save_notes_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.save_notes))
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionListCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    items: List<String>,
    numbered: Boolean
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            items.forEachIndexed { index, text ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        color = accentColor.copy(alpha = 0.14f),
                        contentColor = accentColor,
                        shape = CircleShape,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (numbered) "${index + 1}" else "•",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
