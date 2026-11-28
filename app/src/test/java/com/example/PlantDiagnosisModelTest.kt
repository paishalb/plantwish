package com.example

import com.example.domain.model.DiseaseSeverity
import com.example.domain.model.HealthStatus
import com.example.domain.model.LeafAnalysisResult
import com.example.domain.model.PlantDiagnosis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlantDiagnosisModelTest {

    @Test
    fun `enum parsing falls back safely on unknown values`() {
        assertEquals(HealthStatus.HEALTHY, HealthStatus.fromRaw("healthy"))
        assertEquals(HealthStatus.UNCERTAIN, HealthStatus.fromRaw("UNKNOWN_VALUE"))
        assertEquals(DiseaseSeverity.MODERATE, DiseaseSeverity.fromRaw("MODERATE"))
        assertEquals(DiseaseSeverity.NONE, DiseaseSeverity.fromRaw(null))
    }

    @Test
    fun `toCreateMap excludes id and nulls and clamps bounds`() {
        val analysis = LeafAnalysisResult(
            isPlantLeaf = true,
            nonLeafReason = null,
            plantName = "Tomat".repeat(40),
            diseaseName = "Bercak Daun",
            scientificName = null,
            healthStatus = HealthStatus.DISEASED,
            severity = DiseaseSeverity.HIGH,
            confidencePercent = 145,
            summary = "Terdeteksi bercak nekrotik pada daun.",
            symptoms = (1..15).map { "Gejala $it" },
            treatments = listOf("Pangkas daun terinfeksi"),
            preventions = listOf("Jaga sirkulasi udara")
        )

        val payload = PlantDiagnosis.toCreateMap(
            uid = "user_123",
            analysis = analysis,
            localPhotoName = null
        )

        assertFalse(payload.containsKey("id"))
        assertFalse(payload.containsKey("scientificName"))
        assertFalse(payload.containsKey("localPhotoName"))
        assertEquals("user_123", payload["userId"])
        assertEquals(100L, payload["confidencePercent"])
        assertTrue((payload["plantName"] as String).length <= 120)
        assertEquals(10, (payload["symptoms"] as List<*>).size)
    }
}
