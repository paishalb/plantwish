package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.domain.model.LeafAnalysisResult
import com.example.domain.model.PlantDiagnosis
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class DiagnosisRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna harus masuk dengan Google terlebih dahulu.")
        check(uid == expectedUserId) { "Sesi akun berubah; menolak akses lintas pengguna." }
        return uid
    }

    fun observeDiagnoses(userId: String): Flow<List<PlantDiagnosis>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            throw IllegalStateException("Sesi pengguna tidak aktif.")
        }
        val path = "users/$uid/diagnoses"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("diagnoses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlantDiagnosis::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveDiagnosis(
        userId: String,
        analysis: LeafAnalysisResult,
        localPhotoName: String?
    ): Result<String> {
        var docPath = "users/$userId/diagnoses"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users")
                .document(uid)
                .collection("diagnoses")
                .document()
            docPath = docRef.path

            val payload = PlantDiagnosis.toCreateMap(
                uid = uid,
                analysis = analysis,
                localPhotoName = localPhotoName
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserNotes(
        userId: String,
        diagnosisId: String,
        notes: String
    ): Result<Unit> {
        val docPath = "users/$userId/diagnoses/$diagnosisId"
        return try {
            val uid = requireUserId(userId)
            require(diagnosisId.isNotBlank()) { "ID diagnosis tidak boleh kosong." }
            val trimmedNotes = notes.trim().take(500)
            db.collection("users")
                .document(uid)
                .collection("diagnoses")
                .document(diagnosisId)
                .update(
                    mapOf(
                        "userNotes" to trimmedNotes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDiagnosis(
        userId: String,
        diagnosisId: String
    ): Result<Unit> {
        val docPath = "users/$userId/diagnoses/$diagnosisId"
        return try {
            val uid = requireUserId(userId)
            require(diagnosisId.isNotBlank()) { "ID diagnosis tidak boleh kosong." }
            db.collection("users")
                .document(uid)
                .collection("diagnoses")
                .document(diagnosisId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
