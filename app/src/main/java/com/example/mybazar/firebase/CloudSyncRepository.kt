package com.example.mybazar.firebase

import android.content.Context
import com.example.mybazar.R
import com.example.mybazar.data.ShoppingItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun transactionsCollection(userId: String) =
        db.collection("users").document(userId).collection("transactions")

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing cloud backup." }
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    fun observeTransactions(userId: String): Flow<List<CloudTransaction>> =
        transactionsCollection(userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    CloudTransaction::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun fetchAllTransactions(userId: String): Result<List<CloudTransaction>> = try {
        val uid = requireUserId(userId)
        val snapshot = transactionsCollection(uid).get().await()
        val items = snapshot.toObjects(
            CloudTransaction::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        Result.success(items)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "users/$userId/transactions")
        Result.failure(e)
    }

    suspend fun upsertTransaction(userId: String, item: ShoppingItem): Result<Unit> = try {
        val uid = requireUserId(userId)
        val docId = item.cloudId
        require(VALID_ID_REGEX.matches(docId)) { "Invalid cloud document ID" }

        val cleanName = item.name.trim().take(MAX_NAME_LENGTH)
        require(cleanName.isNotEmpty()) { "Transaction name must not be blank" }
        require(item.amountPaise in 1L..MAX_AMOUNT_PAISE) { "Amount out of valid range" }
        require(item.timestamp > 0L) { "Timestamp must be positive" }

        val docRef = transactionsCollection(uid).document(docId)
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "name" to cleanName,
                    "amountPaise" to item.amountPaise,
                    "type" to item.type.name,
                    "timestampMs" to item.timestamp,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "amountPaise" to item.amountPaise,
                    "type" to item.type.name,
                    "timestampMs" to item.timestamp,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$userId/transactions/${item.cloudId}")
        Result.failure(e)
    }

    suspend fun deleteTransaction(userId: String, cloudId: String): Result<Unit> = try {
        val uid = requireUserId(userId)
        require(VALID_ID_REGEX.matches(cloudId)) { "Invalid cloud document ID" }
        transactionsCollection(uid).document(cloudId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "users/$userId/transactions/$cloudId")
        Result.failure(e)
    }

    companion object {
        private const val MAX_NAME_LENGTH = 200
        private const val MAX_AMOUNT_PAISE = 100_000_000_000L
        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    }
}
