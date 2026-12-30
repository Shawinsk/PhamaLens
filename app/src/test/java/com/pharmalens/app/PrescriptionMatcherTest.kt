package com.pharmalens.app

import com.pharmalens.app.data.local.BrandBookSeedData
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.AiParsedLine
import com.pharmalens.app.data.model.AiParsedPrescription
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.util.PrescriptionMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrescriptionMatcherTest {

    private val seedInventory = BrandBookSeedData.initialInventory()

    @Test
    fun matchParsedLines_classifiesMatchedUnclearAndOutOfStock() {
        val parsed = listOf(
            AiParsedLine(
                rawWrittenText = "Neralin 10 mg · Qty 6",
                medicineName = "Neralin",
                strength = "10 mg",
                quantity = 6
            ),
            AiParsedLine(
                rawWrittenText = "Amoxicillin [blur] · Qty 20",
                medicineName = "Amoxicillin",
                strength = "",
                quantity = 20,
                isUnclear = true
            ),
            AiParsedLine(
                rawWrittenText = "Salbutamol Inhaler 100 mcg · Qty 1",
                medicineName = "Salbutamol Inhaler",
                strength = "100 mcg",
                quantity = 1
            )
        )

        val matched = PrescriptionMatcher.matchParsedLines("rx-test", parsed, seedInventory)

        assertEquals(3, matched.size)
        assertEquals(LineMatchStatus.MATCHED, matched[0].matchStatus)
        assertEquals("med-neralin-10", matched[0].matchedInventoryId)

        assertEquals(LineMatchStatus.UNCLEAR, matched[1].matchStatus)
        assertEquals(listOf("250 mg", "500 mg"), matched[1].availableStrengths)

        assertEquals(LineMatchStatus.OUT_OF_STOCK, matched[2].matchStatus)
        assertEquals(0, matched[2].confirmedQuantity)
    }

    @Test
    fun buildIssueCalculations_deductsOnlyConfirmedAndComputesNewStock() {
        val lines = listOf(
            PrescriptionLineEntity(
                id = "l1",
                prescriptionId = "rx-1",
                lineNumber = 1,
                rawSampleText = "Neralin 10 mg · Qty 6",
                interpretedName = "Neralin",
                interpretedStrength = "10 mg",
                interpretedForm = "Tablet",
                quantityRequested = 6,
                unit = "tablets",
                matchStatus = LineMatchStatus.MATCHED,
                matchedInventoryId = "med-neralin-10",
                reviewDecision = LineReviewDecision.CONFIRMED,
                confirmedQuantity = 6
            ),
            PrescriptionLineEntity(
                id = "l2",
                prescriptionId = "rx-1",
                lineNumber = 2,
                rawSampleText = "Amoxicillin [blur] · Qty 20",
                interpretedName = "Amoxicillin",
                interpretedStrength = "Strength unclear",
                interpretedForm = "Capsule",
                quantityRequested = 20,
                unit = "capsules",
                matchStatus = LineMatchStatus.UNCLEAR,
                matchedInventoryId = "med-amox-500",
                clarificationDetail = "Verify strength",
                reviewDecision = LineReviewDecision.HELD,
                confirmedQuantity = 0
            )
        )

        val result = PrescriptionMatcher.buildIssueCalculations(lines, seedInventory)

        assertEquals(IssueMode.COMMIT_ISSUE, result.mode)
        assertEquals(1, result.deductions.size)
        assertEquals(48, result.deductions[0].previousStock)
        assertEquals(42, result.deductions[0].newStock)
        assertEquals(1, result.heldSummaries.size)
        assertEquals("Amoxicillin", result.heldSummaries[0].medicineName)
    }

    @Test
    fun buildIssueCalculations_usesSaveReviewModeWhenAllLinesHeld() {
        val lines = listOf(
            PrescriptionLineEntity(
                id = "l2",
                prescriptionId = "rx-1",
                lineNumber = 1,
                rawSampleText = "Amoxicillin [blur] · Qty 20",
                interpretedName = "Amoxicillin",
                interpretedStrength = "Strength unclear",
                interpretedForm = "Capsule",
                quantityRequested = 20,
                unit = "capsules",
                matchStatus = LineMatchStatus.UNCLEAR,
                reviewDecision = LineReviewDecision.HELD,
                confirmedQuantity = 0
            )
        )

        val result = PrescriptionMatcher.buildIssueCalculations(lines, seedInventory)

        assertTrue(result.deductions.isEmpty())
        assertEquals(1, result.heldSummaries.size)
        assertEquals(IssueMode.SAVE_REVIEW, result.mode)
    }

    @Test
    fun matchParsedLines_preservesOrderAndDerivesMedicineCoverSchedule() {
        val parsed = listOf(
            AiParsedLine(
                lineOrder = 2,
                rawWrittenText = "Neralin 10 mg nocte x 6 days",
                medicineName = "Neralin",
                strength = "10 mg",
                doseText = "10 mg",
                direction = "nocte",
                duration = "6 days",
                quantity = 6,
                mealType = "After meal"
            ),
            AiParsedLine(
                lineOrder = 1,
                rawWrittenText = "Tab. Paracetamol 500mg 1g tds x 5 days",
                medicineName = "Tab. Paracetamol",
                strength = "500 mg",
                doseText = "1g",
                direction = "tds",
                duration = "5 days",
                quantity = 30,
                mealType = "After meal"
            )
        )

        val matched = PrescriptionMatcher.matchParsedLines("rx-order", parsed, seedInventory)

        assertEquals(2, matched.size)
        assertEquals(1, matched[0].lineNumber)
        assertEquals("Paracetamol", matched[0].interpretedName)
        assertEquals("2", matched[0].morningDose)
        assertEquals("2", matched[0].afternoonDose)
        assertEquals("", matched[0].eveningDose)
        assertEquals("2", matched[0].nightDose)
        assertEquals("DAILY", matched[0].scheduleType)
        assertEquals("After meal", matched[0].mealType)
        assertEquals("5 days", matched[0].duration)

        assertEquals(2, matched[1].lineNumber)
        assertEquals("Neralin", matched[1].interpretedName)
        assertEquals("1", matched[1].nightDose)
    }

    @Test
    fun findDuplicatePrescription_requiresSamePatientDateAndMedicines() {
        val existing = BrandBookSeedData.initialPrescriptions().map { (rx, lines) ->
            PrescriptionWithLines(prescription = rx, lines = lines)
        }

        val sameAll = AiParsedPrescription(
            patientName = "Mrs. Nimali Perera",
            doctorName = "Dr. Rohan Jayawardena, MBBS",
            prescriptionDate = "2026-12-30",
            lines = listOf(
                AiParsedLine(rawWrittenText = "Paracetamol 500mg", medicineName = "Tab. Paracetamol", strength = "500mg"),
                AiParsedLine(rawWrittenText = "Amoxicillin 500mg", medicineName = "Amoxicillin", strength = "500 mg"),
                AiParsedLine(rawWrittenText = "Omeprazole 20mg", medicineName = "Omeprazole", strength = "20 mg"),
                AiParsedLine(rawWrittenText = "Cetirizine 10mg", medicineName = "Cetirizine", strength = "10 mg"),
                AiParsedLine(rawWrittenText = "Metformin 500mg", medicineName = "Metformin", strength = "500 mg")
            )
        )
        val found = PrescriptionMatcher.findDuplicatePrescription(sameAll, "2026-12-30", existing)
        assertEquals("rx-multi-med-demo", found?.prescription?.id)

        // Same doctor, same date, same medicines, DIFFERENT patient -> NOT duplicate!
        val differentPatient = sameAll.copy(patientName = "Mr. Kamal Silva")
        assertEquals(
            null,
            PrescriptionMatcher.findDuplicatePrescription(differentPatient, "2026-12-30", existing)
        )

        // Same patient, same medicines, DIFFERENT date -> NOT duplicate!
        assertEquals(
            null,
            PrescriptionMatcher.findDuplicatePrescription(sameAll, "2026.12.31", existing)
        )

        // Same patient, same date, DIFFERENT medicines -> NOT duplicate!
        val differentMeds = sameAll.copy(
            lines = listOf(AiParsedLine(rawWrittenText = "Paracetamol 500mg", medicineName = "Paracetamol", strength = "500 mg"))
        )
        assertEquals(
            null,
            PrescriptionMatcher.findDuplicatePrescription(differentMeds, "2026.12.30", existing)
        )
    }
}
