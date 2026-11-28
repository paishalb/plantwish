package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.ImageUtils
import com.example.data.DiagnosisRepository
import com.example.data.LeafClassifierService
import com.example.domain.model.LeafAnalysisResult
import com.example.domain.model.PlantDiagnosis
import com.example.domain.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

sealed interface ScanUiState {
    data object Idle : ScanUiState
    data class Analyzing(val previewBitmap: Bitmap) : ScanUiState
    data class ResultReady(
        val analysis: LeafAnalysisResult,
        val previewBitmap: Bitmap,
        val savedDiagnosisId: String? = null,
        val isSaving: Boolean = false,
        val saveError: String? = null
    ) : ScanUiState
    data class NotALeaf(
        val reason: String,
        val previewBitmap: Bitmap
    ) : ScanUiState
    data class Error(
        val message: String,
        val previewBitmap: Bitmap? = null
    ) : ScanUiState
}

class PhytoScanViewModel(
    private val classifierService: LeafClassifierService,
    private val repository: DiagnosisRepository,
    private val currentUserId: String
) : ViewModel() {

    val diagnosesState: StateFlow<UiState<List<PlantDiagnosis>>> =
        repository.observeDiagnoses(currentUserId)
            .map<List<PlantDiagnosis>, UiState<List<PlantDiagnosis>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing diagnoses", rootError)
                emit(
                    UiState.Error(
                        rootError.message ?: "Gagal memuat riwayat diagnosis."
                    )
                )
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _scanState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val scanState: StateFlow<ScanUiState> = _scanState.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun resetScan() {
        _scanState.value = ScanUiState.Idle
    }

    fun analyzeLeafUri(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            var decodedBitmap: Bitmap? = null
            try {
                decodedBitmap = ImageUtils.decodeScaledBitmap(appContext, uri)
                _scanState.value = ScanUiState.Analyzing(decodedBitmap)

                val analysis = classifierService.analyzeLeaf(decodedBitmap)
                if (!analysis.isPlantLeaf) {
                    _scanState.value = ScanUiState.NotALeaf(
                        reason = analysis.nonLeafReason
                            ?: "Foto tidak tampak menampilkan daun tanaman yang jelas. Pastikan daun berada di tengah frame dan pencahayaan cukup.",
                        previewBitmap = decodedBitmap
                    )
                    return@launch
                }

                _scanState.value = ScanUiState.ResultReady(
                    analysis = analysis,
                    previewBitmap = decodedBitmap,
                    isSaving = true
                )

                val localPhotoName = try {
                    ImageUtils.saveLeafPhotoLocally(appContext.filesDir, decodedBitmap)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to save local thumbnail", e)
                    null
                }

                val saveResult = repository.saveDiagnosis(
                    userId = currentUserId,
                    analysis = analysis,
                    localPhotoName = localPhotoName
                )

                saveResult.fold(
                    onSuccess = { docId ->
                        _scanState.value = ScanUiState.ResultReady(
                            analysis = analysis,
                            previewBitmap = decodedBitmap,
                            savedDiagnosisId = docId,
                            isSaving = false
                        )
                    },
                    onFailure = { error ->
                        _scanState.value = ScanUiState.ResultReady(
                            analysis = analysis,
                            previewBitmap = decodedBitmap,
                            savedDiagnosisId = null,
                            isSaving = false,
                            saveError = error.localizedMessage ?: "Gagal menyimpan ke riwayat cloud."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Leaf analysis timed out", e)
                _scanState.value = ScanUiState.Error(
                    message = "Analisis AI melebihi batas waktu 60 detik. Periksa koneksi internet dan coba lagi.",
                    previewBitmap = decodedBitmap
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Leaf analysis failed", e)
                _scanState.value = ScanUiState.Error(
                    message = e.localizedMessage ?: "Gagal menganalisis foto daun.",
                    previewBitmap = decodedBitmap
                )
            }
        }
    }

    fun updateUserNotes(diagnosisId: String, notes: String) {
        viewModelScope.launch {
            val result = repository.updateUserNotes(currentUserId, diagnosisId, notes)
            result.fold(
                onSuccess = {
                    _feedbackMessage.value = "Catatan lapangan berhasil disimpan."
                },
                onFailure = { error ->
                    _feedbackMessage.value =
                        error.localizedMessage ?: "Gagal menyimpan catatan lapangan."
                }
            )
        }
    }

    fun deleteDiagnosis(diagnosisId: String, localPhotoName: String?, filesDir: File) {
        viewModelScope.launch {
            val result = repository.deleteDiagnosis(currentUserId, diagnosisId)
            result.fold(
                onSuccess = {
                    ImageUtils.deleteLocalPhoto(filesDir, localPhotoName)
                    _feedbackMessage.value = "Riwayat diagnosis dihapus."
                },
                onFailure = { error ->
                    _feedbackMessage.value =
                        error.localizedMessage ?: "Gagal menghapus riwayat diagnosis."
                }
            )
        }
    }

    private companion object {
        const val TAG = "PhytoScanVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
