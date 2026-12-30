package com.pharmalens.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.data.local.entity.PrescriptionEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.data.model.PrescriptionStatus
import com.pharmalens.app.data.model.StockDeduction
import kotlinx.coroutines.flow.Flow

@Dao
interface PharmaLensDao {

    @Query("SELECT * FROM inventory_items ORDER BY rack ASC, shelf ASC, name ASC")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items")
    suspend fun getAllInventorySnapshot(): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory_items WHERE id = :id LIMIT 1")
    suspend fun getInventoryItemById(id: String): InventoryItemEntity?

    @Query("SELECT COUNT(*) FROM inventory_items")
    suspend fun getInventoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItems(items: List<InventoryItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryItemEntity)

    @Query("DELETE FROM inventory_items WHERE id = :itemId")
    suspend fun deleteInventoryItem(itemId: String)

    @Query("UPDATE inventory_items SET stockQuantity = :newStock WHERE id = :itemId")
    suspend fun updateStockQuantity(itemId: String, newStock: Int)

    @Transaction
    @Query("SELECT * FROM prescriptions ORDER BY createdAtMillis DESC")
    fun observePrescriptionsWithLines(): Flow<List<PrescriptionWithLines>>

    @Transaction
    @Query("SELECT * FROM prescriptions ORDER BY createdAtMillis DESC")
    suspend fun getAllPrescriptionsWithLinesSnapshot(): List<PrescriptionWithLines>

    @Transaction
    @Query("SELECT * FROM prescriptions WHERE id = :prescriptionId LIMIT 1")
    fun observePrescriptionById(prescriptionId: String): Flow<PrescriptionWithLines?>

    @Transaction
    @Query("SELECT * FROM prescriptions WHERE id = :prescriptionId LIMIT 1")
    suspend fun getPrescriptionByIdSnapshot(prescriptionId: String): PrescriptionWithLines?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrescriptions(prescriptions: List<PrescriptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLines(lines: List<PrescriptionLineEntity>)

    @Transaction
    suspend fun insertPrescriptionWithLines(
        prescription: PrescriptionEntity,
        lines: List<PrescriptionLineEntity>
    ) {
        insertPrescriptions(listOf(prescription))
        insertLines(lines)
    }

    @Query(
        """
        UPDATE prescription_lines
        SET reviewDecision = :decision,
            confirmedQuantity = :confirmedQty,
            interpretedStrength = :strength,
            matchStatus = :matchStatus,
            matchedInventoryId = :matchedInventoryId,
            clarificationDetail = :clarificationDetail,
            doseText = :doseText,
            direction = :direction,
            duration = :duration,
            mealType = :mealType,
            scheduleType = :scheduleType,
            sosReason = :sosReason,
            morningDose = :morningDose,
            afternoonDose = :afternoonDose,
            eveningDose = :eveningDose,
            nightDose = :nightDose,
            atATimeDose = :atATimeDose,
            everyHours = :everyHours
        WHERE id = :lineId
        """
    )
    suspend fun updateLineReview(
        lineId: String,
        decision: LineReviewDecision,
        confirmedQty: Int,
        strength: String,
        matchStatus: LineMatchStatus,
        matchedInventoryId: String?,
        clarificationDetail: String?,
        doseText: String,
        direction: String,
        duration: String,
        mealType: String,
        scheduleType: String,
        sosReason: String,
        morningDose: String,
        afternoonDose: String,
        eveningDose: String,
        nightDose: String,
        atATimeDose: String,
        everyHours: String
    )

    @Query("UPDATE prescriptions SET status = :status WHERE id = :prescriptionId")
    suspend fun updatePrescriptionStatus(prescriptionId: String, status: PrescriptionStatus)

    @Query("SELECT * FROM issue_records ORDER BY createdAtMillis DESC")
    fun observeIssueRecords(): Flow<List<IssueRecordEntity>>

    @Query("SELECT * FROM issue_records ORDER BY createdAtMillis DESC")
    suspend fun getAllIssueRecordsSnapshot(): List<IssueRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIssueRecord(record: IssueRecordEntity)

    @Query("UPDATE issue_records SET syncedToRemote = 1 WHERE id = :recordId")
    suspend fun markIssueRecordSynced(recordId: String)

    /**
     * Atomically commits the final issue record and deducts stock quantities.
     * Enforces Brand Book Principle 3 (Accountability): quantities are deducted
     * only when "Confirm issue" is triggered.
     */
    @Transaction
    suspend fun commitIssueAndDeductStock(
        prescriptionId: String,
        deductions: List<StockDeduction>,
        record: IssueRecordEntity
    ) {
        for (deduction in deductions) {
            val currentItem = getInventoryItemById(deduction.itemId) ?: continue
            val nextQuantity = (currentItem.stockQuantity - deduction.quantityDeducted).coerceAtLeast(0)
            updateStockQuantity(deduction.itemId, nextQuantity)
        }
        updatePrescriptionStatus(prescriptionId, PrescriptionStatus.COMPLETED)
        insertIssueRecord(record)
    }
}
