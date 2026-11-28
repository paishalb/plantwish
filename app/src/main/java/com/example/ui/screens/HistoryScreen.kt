package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.ImageUtils
import com.example.domain.model.HealthStatus
import com.example.domain.model.PlantDiagnosis
import com.example.domain.model.UiState
import com.example.ui.components.DiagnosisReportContent
import com.example.ui.components.StatusColors
import com.example.ui.components.StatusIcon
import com.google.firebase.Timestamp
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

private enum class HistoryFilter(val label: String) {
    ALL("Semua"),
    DISEASED("Terinfeksi"),
    HEALTHY("Sehat")
}

@Composable
fun HistoryScreen(
    diagnosesState: UiState<List<PlantDiagnosis>>,
    onGoToScan: () -> Unit,
    onSaveNotes: (String, String) -> Unit,
    onDeleteDiagnosis: (String, String?, File) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedDiagnosisId by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var pendingDeleteItem by remember { mutableStateOf<PlantDiagnosis?>(null) }

    val selectedDiagnosis = remember(diagnosesState, selectedDiagnosisId) {
        val list = (diagnosesState as? UiState.Success)?.data.orEmpty()
        list.firstOrNull { it.id == selectedDiagnosisId }
    }

    if (selectedDiagnosis != null) {
        BackHandler {
            selectedDiagnosisId = null
        }
    }

    pendingDeleteItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            title = { Text(stringResource(R.string.delete_record)) },
            text = {
                Text("Hapus hasil diagnosis \"${item.diseaseName}\" pada ${item.plantName}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDiagnosis(item.id, item.localPhotoName, context.filesDir)
                        pendingDeleteItem = null
                        if (selectedDiagnosisId == item.id) {
                            selectedDiagnosisId = null
                        }
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text("Batal")
                }
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (selectedDiagnosis != null) {
            // Detail Sub-view
            val photoFile = remember(selectedDiagnosis.localPhotoName) {
                ImageUtils.resolveLocalPhotoFile(context.filesDir, selectedDiagnosis.localPhotoName)
            }
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = { selectedDiagnosisId = null },
                            modifier = Modifier.testTag("history_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali ke daftar riwayat"
                            )
                        }
                        Text(
                            text = "Detail Diagnosis",
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    IconButton(
                        onClick = { pendingDeleteItem = selectedDiagnosis },
                        modifier = Modifier.testTag("history_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Hapus riwayat diagnosis",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }

                DiagnosisReportContent(
                    plantName = selectedDiagnosis.plantName,
                    diseaseName = selectedDiagnosis.diseaseName,
                    scientificName = selectedDiagnosis.scientificName,
                    healthStatus = selectedDiagnosis.parsedHealthStatus,
                    severity = selectedDiagnosis.parsedSeverity,
                    confidencePercent = selectedDiagnosis.confidencePercent.toInt(),
                    summary = selectedDiagnosis.summary,
                    symptoms = selectedDiagnosis.symptoms,
                    treatments = selectedDiagnosis.treatments,
                    preventions = selectedDiagnosis.preventions,
                    localPhotoFile = photoFile,
                    initialNotes = selectedDiagnosis.userNotes.orEmpty(),
                    diagnosisId = selectedDiagnosis.id,
                    onSaveNotes = { notes -> onSaveNotes(selectedDiagnosis.id, notes) }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            // List View
            Column(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = stringResource(R.string.history_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
                )

                when (diagnosesState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is UiState.Error -> {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = diagnosesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }

                    is UiState.Success -> {
                        val allItems = diagnosesState.data
                        if (allItems.isEmpty()) {
                            EmptyHistoryView(onGoToScan = onGoToScan)
                        } else {
                            val totalCount = allItems.size
                            val healthyCount = allItems.count { it.parsedHealthStatus == HealthStatus.HEALTHY }
                            val diseasedCount = allItems.count { it.parsedHealthStatus == HealthStatus.DISEASED }

                            // Summary KPI Strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StatPillCard(
                                    label = "Total",
                                    count = totalCount,
                                    modifier = Modifier.weight(1f)
                                )
                                StatPillCard(
                                    label = "Terinfeksi",
                                    count = diseasedCount,
                                    modifier = Modifier.weight(1f)
                                )
                                StatPillCard(
                                    label = "Sehat",
                                    count = healthyCount,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Cari tanaman atau penyakit…") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Search, contentDescription = null)
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(Icons.Filled.Close, contentDescription = "Hapus pencarian")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("history_search_input")
                            )

                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HistoryFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = activeFilter == filter,
                                        onClick = { activeFilter = filter },
                                        label = { Text(filter.label) },
                                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                                    )
                                }
                            }

                            val filteredItems = remember(allItems, searchQuery, activeFilter) {
                                val q = searchQuery.trim().lowercase()
                                allItems.filter { item ->
                                    val matchesFilter = when (activeFilter) {
                                        HistoryFilter.ALL -> true
                                        HistoryFilter.DISEASED -> item.parsedHealthStatus == HealthStatus.DISEASED
                                        HistoryFilter.HEALTHY -> item.parsedHealthStatus == HealthStatus.HEALTHY
                                    }
                                    val matchesQuery = q.isEmpty() ||
                                        item.plantName.lowercase().contains(q) ||
                                        item.diseaseName.lowercase().contains(q)
                                    matchesFilter && matchesQuery
                                }
                            }

                            LazyColumn(
                                contentPadding = PaddingValues(bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(filteredItems, key = { it.id }) { item ->
                                    DiagnosisHistoryCard(
                                        item = item,
                                        filesDir = context.filesDir,
                                        onClick = { selectedDiagnosisId = item.id },
                                        onDelete = { pendingDeleteItem = item }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPillCard(
    label: String,
    count: Int,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DiagnosisHistoryCard(
    item: PlantDiagnosis,
    filesDir: File,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val status = item.parsedHealthStatus
    val (badgeBg, badgeFg) = StatusColors(status)
    val photoFile = remember(item.localPhotoName) {
        ImageUtils.resolveLocalPhotoFile(filesDir, item.localPhotoName)
    }
    val dateLabel = remember(item.updatedAt, item.createdAt) {
        val ts = item.updatedAt ?: item.createdAt ?: Timestamp.now()
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(ts.toDate())
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("history_card_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (photoFile != null) {
                    AsyncImage(
                        model = photoFile,
                        contentDescription = item.plantName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Eco,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = badgeBg,
                        contentColor = badgeFg,
                        shape = CircleShape
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = StatusIcon(status),
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = status.labelId,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Text(
                        text = "${item.confidencePercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = item.diseaseName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${item.plantName} • $dateLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_history_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Hapus riwayat ${item.diseaseName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryView(onGoToScan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_garden),
            contentDescription = stringResource(R.string.history_empty_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(200.dp)
                .clip(RoundedCornerShape(24.dp))
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.history_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onGoToScan,
            modifier = Modifier.testTag("empty_history_scan_button")
        ) {
            Icon(
                imageVector = Icons.Filled.CameraAlt,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Pindai Daun Sekarang")
        }
    }
}
