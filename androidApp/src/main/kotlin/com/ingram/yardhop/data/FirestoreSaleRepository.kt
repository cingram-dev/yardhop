package com.ingram.yardhop.data

import android.content.Context
import android.net.Uri
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import com.ingram.yardhop.ui.state.SaleListing
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreSaleRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val salesCollection = firestore.collection("sales")
    private val usersCollection = firestore.collection("users")
    private val reportsCollection = firestore.collection("reports")

    fun observeLiveSales(): Flow<List<SaleListing>> = callbackFlow {
        val registration = salesCollection
            .orderBy("createdAtTimestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    return@addSnapshotListener
                }
                val now = System.currentTimeMillis()
                val items = snapshot.documents.mapNotNull { doc ->
                    try {
                        val endMillis = doc.getLong("endDateMillis") ?: 0L
                        if (endMillis > 0L && endMillis < now) return@mapNotNull null

                        SaleListing(
                            id = doc.id,
                            title = doc.getString("title") ?: return@mapNotNull null,
                            address = doc.getString("address") ?: "",
                            hours = doc.getString("hours") ?: "Today 8:00 AM – 2:00 PM",
                            status = doc.getString("status") ?: "Open Now",
                            categories = (doc.get("categories") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            highlights = doc.getString("highlights") ?: "",
                            tagPrice = doc.getString("tagPrice") ?: "Yard Sale",
                            payments = (doc.get("payments") as? List<*>)?.mapNotNull { it as? String } ?: listOf("Cash"),
                            latitude = doc.getDouble("latitude") ?: 0.0,
                            longitude = doc.getDouble("longitude") ?: 0.0,
                            hostUserId = doc.getString("hostUserId") ?: "",
                            hostName = doc.getString("hostName") ?: "",
                            photoUrls = (doc.get("photoUrls") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            startDateMillis = doc.getLong("startDateMillis") ?: 0L,
                            endDateMillis = endMillis,
                            boostedUntilMillis = doc.getLong("boostedUntilMillis") ?: 0L,
                            isUserPosted = true,
                            isSampleDemo = false
                        )
                    } catch (_: Exception) {
                        null
                    }
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    fun observeBookmarks(uid: String): Flow<Set<String>> = callbackFlow {
        val registration = usersCollection.document(uid)
            .collection("bookmarks")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                trySend(snapshot.documents.map { it.id }.toSet())
            }
        awaitClose { registration.remove() }
    }

    suspend fun saveSale(sale: SaleListing): Result<String> = runCatching {
        val docId = sale.id.ifBlank { UUID.randomUUID().toString() }
        val payload = hashMapOf(
            "title" to sale.title,
            "address" to sale.address,
            "hours" to sale.hours,
            "status" to sale.status,
            "categories" to sale.categories,
            "highlights" to sale.highlights,
            "tagPrice" to sale.tagPrice,
            "payments" to sale.payments,
            "latitude" to sale.latitude,
            "longitude" to sale.longitude,
            "hostUserId" to sale.hostUserId,
            "hostName" to sale.hostName,
            "photoUrls" to sale.photoUrls,
            "startDateMillis" to sale.startDateMillis,
            "endDateMillis" to sale.endDateMillis,
            "boostedUntilMillis" to sale.boostedUntilMillis,
            "createdAtTimestamp" to System.currentTimeMillis()
        )
        salesCollection.document(docId).set(payload).await()
        docId
    }

    suspend fun deleteSale(saleId: String): Result<Unit> = runCatching {
        salesCollection.document(saleId).delete().await()
    }

    suspend fun boostSale(saleId: String, durationHours: Int = 2): Result<Long> = runCatching {
        val boostedUntil = System.currentTimeMillis() + durationHours * 60L * 60L * 1000L
        salesCollection.document(saleId).update("boostedUntilMillis", boostedUntil).await()
        boostedUntil
    }

    suspend fun setBookmark(uid: String, saleId: String, saved: Boolean): Result<Unit> = runCatching {
        val docRef = usersCollection.document(uid).collection("bookmarks").document(saleId)
        if (saved) {
            docRef.set(mapOf("savedAt" to System.currentTimeMillis())).await()
        } else {
            docRef.delete().await()
        }
    }

    suspend fun reportSale(saleId: String, reporterUid: String, reason: String): Result<Unit> = runCatching {
        val report = hashMapOf(
            "saleId" to saleId,
            "reporterUserId" to reporterUid,
            "reason" to reason,
            "reportedAt" to System.currentTimeMillis()
        )
        reportsCollection.add(report).await()
    }

    suspend fun uploadSalePhotos(context: Context, saleId: String, photoUris: List<Uri>): List<String> {
        if (photoUris.isEmpty()) return emptyList()
        val uploadedUrls = mutableListOf<String>()
        for (uri in photoUris.take(5)) {
            try {
                val inputBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: continue
                val ref = storage.reference.child("sales/$saleId/${UUID.randomUUID()}.jpg")
                ref.putBytes(inputBytes).await()
                val downloadUrl = ref.downloadUrl.await().toString()
                uploadedUrls.add(downloadUrl)
            } catch (_: Exception) {
                // Gracefully skip if Firebase Storage bucket isn't enabled in console yet
            }
        }
        return uploadedUrls
    }

    suspend fun deleteAllUserData(uid: String) {
        // Delete user's posted sales
        val mySales = salesCollection.whereEqualTo("hostUserId", uid).get().await()
        for (doc in mySales.documents) {
            doc.reference.delete().await()
        }
        // Delete user's bookmarks
        val bookmarks = usersCollection.document(uid).collection("bookmarks").get().await()
        for (doc in bookmarks.documents) {
            doc.reference.delete().await()
        }
        // Delete user profile document
        usersCollection.document(uid).delete().await()
    }
}
