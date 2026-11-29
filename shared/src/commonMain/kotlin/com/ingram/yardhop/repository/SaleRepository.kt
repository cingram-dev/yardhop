package com.ingram.yardhop.repository

import com.ingram.yardhop.model.GarageSale
import com.ingram.yardhop.model.SaleCategory
import kotlinx.coroutines.flow.Flow

interface SaleRepository {
    fun getNearbySales(latitude: Double, longitude: Double, radiusKm: Double): Flow<List<GarageSale>>
    fun getSalesByCategory(category: SaleCategory): Flow<List<GarageSale>>
    suspend fun getSaleById(id: String): Result<GarageSale?>
    suspend fun createSale(sale: GarageSale): Result<String>
    suspend fun updateSale(sale: GarageSale): Result<Unit>
    suspend fun deleteSale(id: String): Result<Unit>
    suspend fun bookmarkSale(userId: String, saleId: String): Result<Unit>
    suspend fun unbookmarkSale(userId: String, saleId: String): Result<Unit>
    fun getSavedSales(userId: String): Flow<List<GarageSale>>
}
