package com.pharmalens.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.data.model.PrescriptionPriority
import com.pharmalens.app.data.model.PrescriptionStatus

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val strength: String,
    val form: String,
    val rack: String,
    val shelf: String,
    val stockQuantity: Int,
    val unit: String,
    val barcode: String,
    val category: String,
    val batchNumber: String,
    val expiryDate: String
) {
    val locationLabel: String get() = "$rack · $shelf"
    val stockLabel: String get() = "$stockQuantity $unit in stock"
}

@Entity(tableName = "prescriptions")
data class PrescriptionEntity(
    @PrimaryKey val id: String,
    val code: String,
    val patientName: String,
    val patientAge: Int,
    val doctorName: String,
    val clinicName: String,
    val date: String,
    val priority: PrescriptionPriority,
    val status: PrescriptionStatus,
    val imageUri: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "prescription_lines",
    foreignKeys = [
        ForeignKey(
            entity = PrescriptionEntity::class,
            parentColumns = ["id"],
            childColumns = ["prescriptionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("prescriptionId")]
)
data class PrescriptionLineEntity(
    @PrimaryKey val id: String,
    val prescriptionId: String,
    val lineNumber: Int,
    val rawSampleText: String,
    val interpretedName: String,
    val interpretedStrength: String,
    val interpretedForm: String,
    val quantityRequested: Int,
    val unit: String,
    val matchStatus: LineMatchStatus,
    val matchedInventoryId: String? = null,
    val clarificationDetail: String? = null,
    val reviewDecision: LineReviewDecision = LineReviewDecision.PENDING,
    val confirmedQuantity: Int = quantityRequested,
    val availableStrengthsCsv: String = "",
    // Clinical dispensing table & Medicine Cover fields (Ceylon Pharma layout)
    val doseText: String = "",
    val direction: String = "",
    val duration: String = "",
    val mealType: String = "",
    val scheduleType: String = "DAILY",
    val sosReason: String = "",
    val drugCategoryFlag: String = "",
    val morningDose: String = "",
    val afternoonDose: String = "",
    val eveningDose: String = "",
    val nightDose: String = "",
    val atATimeDose: String = "",
    val everyHours: String = ""
) {
    val availableStrengths: List<String>
        get() = availableStrengthsCsv
            .split("|")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
}

data class PrescriptionWithLines(
    @Embedded val prescription: PrescriptionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "prescriptionId"
    )
    val lines: List<PrescriptionLineEntity>
)

@Entity(tableName = "issue_records")
data class IssueRecordEntity(
    @PrimaryKey val id: String,
    val prescriptionId: String,
    val prescriptionCode: String,
    val patientName: String,
    val pharmacistName: String,
    val timestampLabel: String,
    val mode: IssueMode,
    val deductionsJson: String,
    val heldLinesJson: String,
    val totalLinesProcessed: Int,
    val syncedToRemote: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis()
)
