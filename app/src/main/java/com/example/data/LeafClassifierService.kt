package com.example.data

import android.graphics.Bitmap
import com.example.domain.model.DiseaseSeverity
import com.example.domain.model.HealthStatus
import com.example.domain.model.LeafAnalysisResult
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

class LeafClassifierService {

    private val diagnosisSchema = Schema.obj(
        properties = mapOf(
            "isPlantLeaf" to Schema.boolean(
                description = "True if the image clearly shows a plant leaf or foliage suitable for pathology analysis, false otherwise."
            ),
            "nonLeafReason" to Schema.string(
                description = "If isPlantLeaf is false, short explanation in Indonesian why the photo cannot be analyzed as a plant leaf.",
                nullable = true
            ),
            "plantName" to Schema.string(
                description = "Common plant name in Indonesian (with species if identifiable), e.g., 'Tomat (Solanum lycopersicum)'."
            ),
            "diseaseName" to Schema.string(
                description = "Detected disease or pest name in Indonesian, or 'Daun Sehat' if healthy."
            ),
            "scientificName" to Schema.string(
                description = "Scientific name of pathogen or causal organism if diseased, or null if healthy/unknown.",
                nullable = true
            ),
            "healthStatus" to Schema.enumeration(
                values = listOf("HEALTHY", "DISEASED", "UNCERTAIN"),
                description = "Overall plant leaf health status."
            ),
            "severity" to Schema.enumeration(
                values = listOf("NONE", "LOW", "MODERATE", "HIGH", "CRITICAL"),
                description = "Infection or damage severity level on the leaf."
            ),
            "confidencePercent" to Schema.integer(
                description = "Model confidence score from 0 to 100."
            ),
            "summary" to Schema.string(
                description = "Concise 2-3 sentence pathology summary in Indonesian."
            ),
            "symptoms" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 observed visual symptoms on the leaf in Indonesian."
            ),
            "treatments" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 actionable treatment steps in Indonesian (or maintenance tips if healthy)."
            ),
            "preventions" to Schema.array(
                items = Schema.string(),
                description = "Up to 5 preventive agronomic practices in Indonesian."
            )
        ),
        optionalProperties = listOf("nonLeafReason", "scientificName")
    )

    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = diagnosisSchema
                temperature = 0.2f
            }
        )
    }

    suspend fun analyzeLeaf(bitmap: Bitmap): LeafAnalysisResult {
        val prompt = """
            Anda adalah sistem Machine Learning ahli fitopatologi tanaman dan agronomi presisi.
            Tugas Anda adalah menganalisis foto daun tanaman yang diberikan secara akurat dan objektif.

            Aturan analisis:
            1. Periksa apakah foto benar-benar menampilkan daun tanaman (setidaknya sebagian besar daun terlihat). Jika foto bukan daun tanaman (misal benda mati, wajah, layar kosong, atau terlalu buram), set isPlantLeaf = false dan jelaskan secara singkat pada nonLeafReason.
            2. Jika foto adalah daun tanaman (isPlantLeaf = true):
               - Identifikasi jenis tanaman (plantName) dalam Bahasa Indonesia.
               - Deteksi apakah daun sehat (HEALTHY), terinfeksi penyakit/hama/defisiensi nutrisi (DISEASED), atau kurang jelas (UNCERTAIN).
               - Sebutkan nama penyakit atau kondisi spesifik (diseaseName) dalam Bahasa Indonesia dan nama ilmiah patogen (scientificName) jika ada.
               - Tentukan tingkat keparahan (NONE jika sehat, atau LOW/MODERATE/HIGH/CRITICAL).
               - Berikan estimasi kepercayaan model (confidencePercent: 0-100).
               - Berikan ringkasan (summary), gejala visual yang tampak pada foto (symptoms), langkah penanganan praktis yang aman (treatments), dan langkah pencegahan (preventions) semuanya dalam Bahasa Indonesia yang jelas dan profesional.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )
        }

        val rawJson = response.text
            ?: throw IllegalStateException("Model AI tidak mengembalikan hasil analisis.")

        return parseDiagnosisJson(rawJson)
    }

    private fun parseDiagnosisJson(jsonText: String): LeafAnalysisResult {
        val json = JSONObject(jsonText)
        val isPlantLeaf = json.optBoolean("isPlantLeaf", true)
        val nonLeafReason = json.optString("nonLeafReason", "").takeIf {
            it.isNotBlank() && it != "null"
        }

        return LeafAnalysisResult(
            isPlantLeaf = isPlantLeaf,
            nonLeafReason = nonLeafReason,
            plantName = json.optString("plantName", "Tanaman Tidak Dikenal"),
            diseaseName = json.optString("diseaseName", "Kondisi Daun"),
            scientificName = json.optString("scientificName", "").takeIf {
                it.isNotBlank() && it != "null"
            },
            healthStatus = HealthStatus.fromRaw(json.optString("healthStatus", "UNCERTAIN")),
            severity = DiseaseSeverity.fromRaw(json.optString("severity", "NONE")),
            confidencePercent = json.optInt("confidencePercent", 0).coerceIn(0, 100),
            summary = json.optString("summary", "Analisis daun selesai."),
            symptoms = json.optJSONArray("symptoms").toStringList(),
            treatments = json.optJSONArray("treatments").toStringList(),
            preventions = json.optJSONArray("preventions").toStringList()
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val value = optString(i).trim()
                if (value.isNotEmpty() && value != "null") {
                    add(value)
                }
            }
        }
    }
}
