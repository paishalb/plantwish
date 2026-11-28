package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class HealthStatus(val labelId: String) {
    HEALTHY("Sehat"),
    DISEASED("Terinfeksi"),
    UNCERTAIN("Perlu Cek Ulang");

    companion object {
        fun fromRaw(raw: String?): HealthStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNCERTAIN
    }
}

enum class DiseaseSeverity(val labelId: String) {
    NONE("Tidak Ada"),
    LOW("Ringan"),
    MODERATE("Sedang"),
    HIGH("Tinggi"),
    CRITICAL("Kritis");

    companion object {
        fun fromRaw(raw: String?): DiseaseSeverity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

data class LeafAnalysisResult(
    val isPlantLeaf: Boolean,
    val nonLeafReason: String?,
    val plantName: String,
    val diseaseName: String,
    val scientificName: String?,
    val healthStatus: HealthStatus,
    val severity: DiseaseSeverity,
    val confidencePercent: Int,
    val summary: String,
    val symptoms: List<String>,
    val treatments: List<String>,
    val preventions: List<String>
)

@Keep
@IgnoreExtraProperties
data class PlantDiagnosis(
    @DocumentId val id: String = "",
    val userId: String = "",
    val plantName: String = "",
    val diseaseName: String = "",
    val scientificName: String? = null,
    val healthStatus: String = HealthStatus.UNCERTAIN.name,
    val severity: String = DiseaseSeverity.NONE.name,
    val confidencePercent: Long = 0L,
    val summary: String = "",
    val symptoms: List<String> = emptyList(),
    val treatments: List<String> = emptyList(),
    val preventions: List<String> = emptyList(),
    val userNotes: String? = null,
    val localPhotoName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedHealthStatus: HealthStatus
        get() = HealthStatus.fromRaw(healthStatus)

    val parsedSeverity: DiseaseSeverity
        get() = DiseaseSeverity.fromRaw(severity)

    companion object {
        fun toCreateMap(
            uid: String,
            analysis: LeafAnalysisResult,
            localPhotoName: String?
        ): Map<String, Any> {
            val cleanPlant = analysis.plantName.trim().ifEmpty { "Tanaman Tidak Dikenal" }.take(120)
            val cleanDisease = analysis.diseaseName.trim().ifEmpty { "Hasil Analisis Daun" }.take(150)
            val cleanScientific = analysis.scientificName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)
            val cleanSummary = analysis.summary.trim().ifEmpty { "Analisis selesai." }.take(1000)
            val cleanSymptoms = analysis.symptoms.mapNotNull { s ->
                s.trim().takeIf { it.isNotEmpty() }?.take(300)
            }.take(10)
            val cleanTreatments = analysis.treatments.mapNotNull { t ->
                t.trim().takeIf { it.isNotEmpty() }?.take(300)
            }.take(10)
            val cleanPreventions = analysis.preventions.mapNotNull { p ->
                p.trim().takeIf { it.isNotEmpty() }?.take(300)
            }.take(10)
            val cleanPhoto = localPhotoName?.trim()?.takeIf { it.isNotEmpty() }?.take(120)

            val rawMap = mapOf<String, Any?>(
                "userId" to uid,
                "plantName" to cleanPlant,
                "diseaseName" to cleanDisease,
                "scientificName" to cleanScientific,
                "healthStatus" to analysis.healthStatus.name,
                "severity" to analysis.severity.name,
                "confidencePercent" to analysis.confidencePercent.coerceIn(0, 100).toLong(),
                "summary" to cleanSummary,
                "symptoms" to cleanSymptoms,
                "treatments" to cleanTreatments,
                "preventions" to cleanPreventions,
                "localPhotoName" to cleanPhoto,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            return rawMap.filterValues { it != null } as Map<String, Any>
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
