package com.pharmalens.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.pharmalens.app.data.local.dao.PharmaLensDao
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.data.local.entity.PrescriptionEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.data.model.PrescriptionPriority
import com.pharmalens.app.data.model.PrescriptionStatus

class PharmaLensTypeConverters {
    @TypeConverter fun fromMatchStatus(v: LineMatchStatus): String = v.name
    @TypeConverter fun toMatchStatus(v: String): LineMatchStatus = LineMatchStatus.valueOf(v)

    @TypeConverter fun fromReviewDecision(v: LineReviewDecision): String = v.name
    @TypeConverter fun toReviewDecision(v: String): LineReviewDecision = LineReviewDecision.valueOf(v)

    @TypeConverter fun fromPriority(v: PrescriptionPriority): String = v.name
    @TypeConverter fun toPriority(v: String): PrescriptionPriority = PrescriptionPriority.valueOf(v)

    @TypeConverter fun fromRxStatus(v: PrescriptionStatus): String = v.name
    @TypeConverter fun toRxStatus(v: String): PrescriptionStatus = PrescriptionStatus.valueOf(v)

    @TypeConverter fun fromIssueMode(v: IssueMode): String = v.name
    @TypeConverter fun toIssueMode(v: String): IssueMode = IssueMode.valueOf(v)
}

@Database(
    entities = [
        InventoryItemEntity::class,
        PrescriptionEntity::class,
        PrescriptionLineEntity::class,
        IssueRecordEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(PharmaLensTypeConverters::class)
abstract class PharmaLensDatabase : RoomDatabase() {
    abstract fun dao(): PharmaLensDao

    companion object {
        @Volatile
        private var INSTANCE: PharmaLensDatabase? = null

        fun getInstance(context: Context): PharmaLensDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmaLensDatabase::class.java,
                    "pharmalens.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * Seed inventory & prescriptions including the Ceylon Pharma clinical example.
 */
object BrandBookSeedData {
    fun initialInventory(): List<InventoryItemEntity> = listOf(
        InventoryItemEntity(
            id = "med-paracetamol-500",
            name = "Paracetamol",
            strength = "500 mg",
            form = "Tablet",
            rack = "Rack A",
            shelf = "Shelf 1",
            stockQuantity = 120,
            unit = "tablets",
            barcode = "PL-PCM-500-001",
            category = "Analgesic / Antipyretic",
            batchNumber = "PC500-26A",
            expiryDate = "11/2028"
        ),
        InventoryItemEntity(
            id = "med-neralin-10",
            name = "Neralin",
            strength = "10 mg",
            form = "Tablet",
            rack = "Rack B",
            shelf = "Shelf 3",
            stockQuantity = 48,
            unit = "tablets",
            barcode = "PL-NER-10-848",
            category = "Cardiovascular / Blood Pressure",
            batchNumber = "NR8821B",
            expiryDate = "10/2028"
        ),
        InventoryItemEntity(
            id = "med-amox-250",
            name = "Amoxicillin",
            strength = "250 mg",
            form = "Capsule",
            rack = "Rack A",
            shelf = "Shelf 2",
            stockQuantity = 60,
            unit = "capsules",
            barcode = "PL-AMX-250-109",
            category = "Antibacterial / Penicillin",
            batchNumber = "AM250-9",
            expiryDate = "06/2027"
        ),
        InventoryItemEntity(
            id = "med-amox-500",
            name = "Amoxicillin",
            strength = "500 mg",
            form = "Capsule",
            rack = "Rack A",
            shelf = "Shelf 2",
            stockQuantity = 35,
            unit = "capsules",
            barcode = "PL-AMX-500-112",
            category = "Antibacterial / Penicillin",
            batchNumber = "AM500-4",
            expiryDate = "08/2027"
        ),
        InventoryItemEntity(
            id = "med-salbutamol-100",
            name = "Salbutamol Inhaler",
            strength = "100 mcg",
            form = "Inhaler",
            rack = "Rack C",
            shelf = "Shelf 1",
            stockQuantity = 0, // Intentionally empty shelf (Brand Book p. 11)
            unit = "inhalers",
            barcode = "PL-SLB-100-003",
            category = "Respiratory / Bronchodilator",
            batchNumber = "SB100-0",
            expiryDate = "12/2027"
        ),
        InventoryItemEntity(
            id = "med-cetirizine-10",
            name = "Cetirizine",
            strength = "10 mg",
            form = "Tablet",
            rack = "Rack B",
            shelf = "Shelf 1",
            stockQuantity = 85,
            unit = "tablets",
            barcode = "PL-CTZ-10-554",
            category = "Antihistamine",
            batchNumber = "CZ10-88",
            expiryDate = "03/2028"
        ),
        InventoryItemEntity(
            id = "med-omeprazole-20",
            name = "Omeprazole",
            strength = "20 mg",
            form = "Capsule",
            rack = "Rack C",
            shelf = "Shelf 2",
            stockQuantity = 32,
            unit = "capsules",
            barcode = "PL-OMP-20-411",
            category = "Gastrointestinal",
            batchNumber = "OM20-72",
            expiryDate = "09/2027"
        ),
        InventoryItemEntity(
            id = "med-metformin-500",
            name = "Metformin",
            strength = "500 mg",
            form = "Tablet",
            rack = "Rack B",
            shelf = "Shelf 4",
            stockQuantity = 90,
            unit = "tablets",
            barcode = "PL-MET-500-990",
            category = "Antidiabetic",
            batchNumber = "MF500-14",
            expiryDate = "01/2028"
        )
    )

    fun initialPrescriptions(): List<Pair<PrescriptionEntity, List<PrescriptionLineEntity>>> {
        val now = System.currentTimeMillis()
        val demoRx = PrescriptionEntity(
            id = "rx-brandbook-demo",
            code = "RX-2026-0814",
            patientName = "Mr. Samantha",
            patientAge = 55,
            doctorName = "Dr. Arthur Pendelton, MD",
            clinicName = "St. Jude Community Clinic",
            date = "2024.04.15",
            priority = PrescriptionPriority.NORMAL,
            status = PrescriptionStatus.NEW,
            createdAtMillis = now
        )
        val demoLines = listOf(
            PrescriptionLineEntity(
                id = "line-0",
                prescriptionId = demoRx.id,
                lineNumber = 1,
                rawSampleText = "Tab. Paracetamol 500mg · 1g tds x 5 days · After meal · Qty 30",
                interpretedName = "Paracetamol",
                interpretedStrength = "500 mg",
                interpretedForm = "Tablet",
                quantityRequested = 30,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-paracetamol-500",
                confirmedQuantity = 30,
                doseText = "1g",
                direction = "tds",
                duration = "5 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                morningDose = "2",
                afternoonDose = "2",
                eveningDose = "",
                nightDose = "2"
            ),
            PrescriptionLineEntity(
                id = "line-1",
                prescriptionId = demoRx.id,
                lineNumber = 2,
                rawSampleText = "Neralin 10 mg · 1 tab nocte x 6 days · Qty 6",
                interpretedName = "Neralin",
                interpretedStrength = "10 mg",
                interpretedForm = "Tablet",
                quantityRequested = 6,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-neralin-10",
                confirmedQuantity = 6,
                doseText = "10 mg",
                direction = "nocte",
                duration = "6 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                nightDose = "1"
            ),
            PrescriptionLineEntity(
                id = "line-2",
                prescriptionId = demoRx.id,
                lineNumber = 3,
                rawSampleText = "Amoxicillin [blur] · 1 cap tds x 7 days · Qty 20",
                interpretedName = "Amoxicillin",
                interpretedStrength = "Strength unclear",
                interpretedForm = "Capsule",
                quantityRequested = 20,
                unit = "capsules",
                matchStatus = LineMatchStatus.UNCLEAR,
                matchedInventoryId = "med-amox-500",
                clarificationDetail = "Written line dosage is unreadable. Could be 250 mg or 500 mg. Prescriber confirmation needed.",
                confirmedQuantity = 20,
                availableStrengthsCsv = "250 mg|500 mg",
                doseText = "1 cap",
                direction = "tds",
                duration = "7 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                drugCategoryFlag = "Antibiotics",
                morningDose = "1",
                afternoonDose = "1",
                nightDose = "1"
            ),
            PrescriptionLineEntity(
                id = "line-3",
                prescriptionId = demoRx.id,
                lineNumber = 4,
                rawSampleText = "Salbutamol Inhaler 100 mcg · 2 puffs SOS · Qty 1",
                interpretedName = "Salbutamol Inhaler",
                interpretedStrength = "100 mcg",
                interpretedForm = "Inhaler",
                quantityRequested = 1,
                unit = "inhalers",
                matchStatus = LineMatchStatus.OUT_OF_STOCK,
                matchedInventoryId = "med-salbutamol-100",
                clarificationDetail = "Rack C · Shelf 1 currently has 0 units in stock. Record as unavailable.",
                confirmedQuantity = 0,
                doseText = "2 puffs",
                direction = "sos",
                duration = "As needed",
                mealType = "",
                scheduleType = "SOS",
                sosReason = "Shortness of breath / wheezing",
                atATimeDose = "2"
            )
        )

        val acuteRx = PrescriptionEntity(
            id = "rx-acute-clinic",
            code = "RX-2026-0819",
            patientName = "Marcus Bennett",
            patientAge = 38,
            doctorName = "Dr. Clara Vance, MD",
            clinicName = "Harbor Urgent Care",
            date = "22 Nov 2026",
            priority = PrescriptionPriority.URGENT,
            status = PrescriptionStatus.NEW,
            createdAtMillis = now - 60_000L
        )
        val acuteLines = listOf(
            PrescriptionLineEntity(
                id = "line-201",
                prescriptionId = acuteRx.id,
                lineNumber = 1,
                rawSampleText = "Cetirizine 10 mg · 1 tab nocte x 10 days · Qty 10",
                interpretedName = "Cetirizine",
                interpretedStrength = "10 mg",
                interpretedForm = "Tablet",
                quantityRequested = 10,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-cetirizine-10",
                confirmedQuantity = 10,
                doseText = "10 mg",
                direction = "nocte",
                duration = "10 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                nightDose = "1"
            ),
            PrescriptionLineEntity(
                id = "line-202",
                prescriptionId = acuteRx.id,
                lineNumber = 2,
                rawSampleText = "Omeprazole 20 mg · 1 cap bd before meal x 7 days · Qty 14",
                interpretedName = "Omeprazole",
                interpretedStrength = "20 mg",
                interpretedForm = "Capsule",
                quantityRequested = 14,
                unit = "capsules",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-omeprazole-20",
                confirmedQuantity = 14,
                doseText = "20 mg",
                direction = "bd",
                duration = "7 days",
                mealType = "Before meal",
                scheduleType = "DAILY",
                morningDose = "1",
                nightDose = "1"
            )
        )

        val multiMedRx = PrescriptionEntity(
            id = "rx-multi-med-demo",
            code = "RX-2026-0920",
            patientName = "Mrs. Nimali Perera",
            patientAge = 46,
            doctorName = "Dr. Rohan Jayawardena, MBBS",
            clinicName = "Colombo Medical Centre",
            date = "2026.12.30",
            priority = PrescriptionPriority.NORMAL,
            status = PrescriptionStatus.NEW,
            createdAtMillis = now + 30_000L
        )
        val multiMedLines = listOf(
            PrescriptionLineEntity(
                id = "line-m1",
                prescriptionId = multiMedRx.id,
                lineNumber = 1,
                rawSampleText = "Tab. Paracetamol 500mg · 1g tds x 5 days · After meal · Qty 30",
                interpretedName = "Paracetamol",
                interpretedStrength = "500 mg",
                interpretedForm = "Tablet",
                quantityRequested = 30,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-paracetamol-500",
                confirmedQuantity = 30,
                doseText = "1g",
                direction = "tds",
                duration = "5 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                morningDose = "2",
                afternoonDose = "2",
                eveningDose = "",
                nightDose = "2"
            ),
            PrescriptionLineEntity(
                id = "line-m2",
                prescriptionId = multiMedRx.id,
                lineNumber = 2,
                rawSampleText = "Cap. Amoxicillin 500mg · 1 cap tds x 5 days · After meal · Qty 15",
                interpretedName = "Amoxicillin",
                interpretedStrength = "500 mg",
                interpretedForm = "Capsule",
                quantityRequested = 15,
                unit = "capsules",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-amox-500",
                confirmedQuantity = 15,
                doseText = "1 cap",
                direction = "tds",
                duration = "5 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                drugCategoryFlag = "Antibiotics",
                morningDose = "1",
                afternoonDose = "1",
                eveningDose = "",
                nightDose = "1"
            ),
            PrescriptionLineEntity(
                id = "line-m3",
                prescriptionId = multiMedRx.id,
                lineNumber = 3,
                rawSampleText = "Cap. Omeprazole 20mg · 1 cap bd before meal x 7 days · Qty 14",
                interpretedName = "Omeprazole",
                interpretedStrength = "20 mg",
                interpretedForm = "Capsule",
                quantityRequested = 14,
                unit = "capsules",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-omeprazole-20",
                confirmedQuantity = 14,
                doseText = "1 cap",
                direction = "bd",
                duration = "7 days",
                mealType = "Before meal",
                scheduleType = "DAILY",
                morningDose = "1",
                afternoonDose = "",
                eveningDose = "",
                nightDose = "1"
            ),
            PrescriptionLineEntity(
                id = "line-m4",
                prescriptionId = multiMedRx.id,
                lineNumber = 4,
                rawSampleText = "Tab. Cetirizine 10mg · 1 tab nocte x 7 days · After meal · Qty 7",
                interpretedName = "Cetirizine",
                interpretedStrength = "10 mg",
                interpretedForm = "Tablet",
                quantityRequested = 7,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-cetirizine-10",
                confirmedQuantity = 7,
                doseText = "1 tab",
                direction = "nocte",
                duration = "7 days",
                mealType = "After meal",
                scheduleType = "DAILY",
                morningDose = "",
                afternoonDose = "",
                eveningDose = "",
                nightDose = "1"
            ),
            PrescriptionLineEntity(
                id = "line-m5",
                prescriptionId = multiMedRx.id,
                lineNumber = 5,
                rawSampleText = "Tab. Metformin 500mg · 1 tab bd with meal x 14 days · Qty 28",
                interpretedName = "Metformin",
                interpretedStrength = "500 mg",
                interpretedForm = "Tablet",
                quantityRequested = 28,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-metformin-500",
                confirmedQuantity = 28,
                doseText = "1 tab",
                direction = "bd",
                duration = "14 days",
                mealType = "With meal",
                scheduleType = "DAILY",
                morningDose = "1",
                afternoonDose = "",
                eveningDose = "",
                nightDose = "1"
            )
        )

        return listOf(multiMedRx to multiMedLines, demoRx to demoLines, acuteRx to acuteLines)
    }
}
