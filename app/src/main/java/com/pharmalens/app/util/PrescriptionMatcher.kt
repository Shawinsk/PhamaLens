package com.pharmalens.app.util

import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.PrescriptionLineEntity
import com.pharmalens.app.data.local.entity.PrescriptionWithLines
import com.pharmalens.app.data.model.AiParsedLine
import com.pharmalens.app.data.model.AiParsedPrescription
import com.pharmalens.app.data.model.HeldLineSummary
import com.pharmalens.app.data.model.IssueMode
import com.pharmalens.app.data.model.LineMatchStatus
import com.pharmalens.app.data.model.LineReviewDecision
import com.pharmalens.app.data.model.StockDeduction
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Pure domain logic for matching parsed prescription lines against shelf inventory,
 * preserving exact prescription order, deriving medicine-cover schedule boxes,
 * and computing final stock deductions at issue confirmation time.
 */
object PrescriptionMatcher {

    fun matchParsedLines(
        prescriptionId: String,
        parsedLines: List<AiParsedLine>,
        inventory: List<InventoryItemEntity>
    ): List<PrescriptionLineEntity> {
        val ordered = parsedLines.sortedWith(
            compareBy<AiParsedLine> { if (it.lineOrder > 0) it.lineOrder else Int.MAX_VALUE }
        )
        return ordered.mapIndexed { index, parsed ->
            val cleanName = stripFormPrefix(parsed.medicineName)
            val nameCandidates = inventory.filter {
                it.name.equals(cleanName, ignoreCase = true) ||
                    it.name.equals(parsed.medicineName.trim(), ignoreCase = true)
            }

            val exactMatch = nameCandidates.firstOrNull { candidate ->
                parsed.strength.isNotBlank() &&
                    normalizeStrength(candidate.strength) == normalizeStrength(parsed.strength)
            }

            val availableStrengths = nameCandidates
                .map { it.strength }
                .distinct()
                .joinToString("|")

            val (status, matchedItem, detail) = when {
                parsed.isUnclear || (nameCandidates.isNotEmpty() && parsed.strength.isBlank()) -> {
                    val reason = parsed.unclearReason?.takeIf { it.isNotBlank() }
                        ?: "Strength unclear on written prescription. Select verified strength or hold for clarification."
                    Triple(LineMatchStatus.UNCLEAR, nameCandidates.firstOrNull(), reason)
                }

                exactMatch != null && exactMatch.stockQuantity <= 0 -> {
                    Triple(
                        LineMatchStatus.OUT_OF_STOCK,
                        exactMatch,
                        "${exactMatch.locationLabel} currently has 0 units in stock. Record as unavailable."
                    )
                }

                exactMatch != null -> {
                    Triple(LineMatchStatus.MATCHED, exactMatch, null)
                }

                nameCandidates.isNotEmpty() -> {
                    Triple(
                        LineMatchStatus.UNCLEAR,
                        nameCandidates.first(),
                        "Written strength '${parsed.strength}' did not exactly match shelf packs. Verify pack strength."
                    )
                }

                else -> {
                    Triple(
                        LineMatchStatus.UNCLEAR,
                        null,
                        "No matching shelf pack found in local inventory for '${parsed.medicineName}'."
                    )
                }
            }

            val resolvedStrength = when {
                status == LineMatchStatus.UNCLEAR && parsed.strength.isBlank() -> "Strength unclear"
                parsed.strength.isNotBlank() -> parsed.strength
                else -> matchedItem?.strength ?: "Strength unclear"
            }

            val qty = parsed.quantity.coerceAtLeast(1)
            val derivedCover = deriveCoverSchedule(
                doseText = parsed.doseText,
                strength = resolvedStrength,
                direction = parsed.direction,
                scheduleType = parsed.scheduleType,
                morningDose = parsed.morningDose,
                afternoonDose = parsed.afternoonDose,
                eveningDose = parsed.eveningDose,
                nightDose = parsed.nightDose,
                atATimeDose = parsed.atATimeDose,
                everyHours = parsed.everyHours
            )

            PrescriptionLineEntity(
                id = "${prescriptionId}_line_${index + 1}_${UUID.randomUUID().toString().take(6)}",
                prescriptionId = prescriptionId,
                lineNumber = if (parsed.lineOrder > 0) parsed.lineOrder else index + 1,
                rawSampleText = parsed.rawWrittenText,
                interpretedName = matchedItem?.name ?: cleanName,
                interpretedStrength = resolvedStrength,
                interpretedForm = matchedItem?.form ?: parsed.form.ifBlank { "Tablet" },
                quantityRequested = qty,
                unit = matchedItem?.unit ?: parsed.unit.ifBlank { "tablets" },
                matchStatus = status,
                matchedInventoryId = matchedItem?.id,
                clarificationDetail = detail,
                reviewDecision = LineReviewDecision.PENDING,
                confirmedQuantity = if (status == LineMatchStatus.OUT_OF_STOCK) 0 else qty,
                availableStrengthsCsv = availableStrengths,
                doseText = parsed.doseText,
                direction = parsed.direction,
                duration = parsed.duration,
                mealType = normalizeMealType(parsed.mealType),
                scheduleType = derivedCover.scheduleType,
                sosReason = parsed.sosReason,
                drugCategoryFlag = parsed.drugCategoryFlag,
                morningDose = derivedCover.morningDose,
                afternoonDose = derivedCover.afternoonDose,
                eveningDose = derivedCover.eveningDose,
                nightDose = derivedCover.nightDose,
                atATimeDose = derivedCover.atATimeDose,
                everyHours = derivedCover.everyHours
            )
        }
    }

    fun deriveCoverSchedule(
        doseText: String,
        strength: String,
        direction: String,
        scheduleType: String,
        morningDose: String = "",
        afternoonDose: String = "",
        eveningDose: String = "",
        nightDose: String = "",
        atATimeDose: String = "",
        everyHours: String = ""
    ): DerivedCoverSchedule {
        val dir = direction.trim().lowercase()
        val normSchedule = when {
            scheduleType.equals("EOD", ignoreCase = true) || dir.contains("eod") || dir.contains("alternate") -> "EOD"
            scheduleType.equals("SOS", ignoreCase = true) || dir.contains("sos") || dir.contains("prn") -> "SOS"
            else -> "DAILY"
        }

        val hasExplicitSlots = listOf(morningDose, afternoonDose, eveningDose, nightDose, atATimeDose)
            .any { it.isNotBlank() }

        if (hasExplicitSlots) {
            return DerivedCoverSchedule(
                scheduleType = normSchedule,
                morningDose = morningDose.trim(),
                afternoonDose = afternoonDose.trim(),
                eveningDose = eveningDose.trim(),
                nightDose = nightDose.trim(),
                atATimeDose = atATimeDose.trim(),
                everyHours = everyHours.trim()
            )
        }

        val perDose = computeUnitsPerDose(doseText, strength)

        return when {
            dir.contains("q6h") || dir.contains("6h") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                atATimeDose = perDose,
                everyHours = everyHours.ifBlank { "6" }
            )
            dir.contains("q8h") || dir.contains("8h") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                atATimeDose = perDose,
                everyHours = everyHours.ifBlank { "8" }
            )
            dir.contains("q12h") || dir.contains("12h") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                atATimeDose = perDose,
                everyHours = everyHours.ifBlank { "12" }
            )
            dir.contains("qds") || dir.contains("qid") || dir.contains("4 times") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                morningDose = perDose,
                afternoonDose = perDose,
                eveningDose = perDose,
                nightDose = perDose
            )
            dir.contains("tds") || dir.contains("tid") || dir.contains("3 times") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                morningDose = perDose,
                afternoonDose = perDose,
                nightDose = perDose
            )
            dir.contains("bd") || dir.contains("bid") || dir.contains("twice") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                morningDose = perDose,
                nightDose = perDose
            )
            dir.contains("nocte") || dir.contains("hs") || dir.contains("night") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                nightDose = perDose
            )
            dir.contains("od") || dir.contains("om") || dir.contains("mane") || dir.contains("once") -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                morningDose = perDose
            )
            normSchedule == "SOS" -> DerivedCoverSchedule(
                scheduleType = "SOS",
                atATimeDose = perDose
            )
            else -> DerivedCoverSchedule(
                scheduleType = normSchedule,
                morningDose = if (doseText.isNotBlank() && dir.isNotBlank()) perDose else ""
            )
        }
    }

    /**
     * Converts a dose like "1g" against "500 mg" -> "2", or "2 tablets" -> "2".
     */
    fun computeUnitsPerDose(doseText: String, strength: String): String {
        val cleanDose = doseText.trim().lowercase()
        if (cleanDose.isBlank()) return "1"

        // Direct tablet/capsule count e.g. "2 tabs", "2", "1.5"
        val unitMatch = Regex("""^(\d+(?:\.\d+)?)\s*(?:tab|tabs|tablet|tablets|cap|caps|capsule|capsules|puff|puffs)?$""")
            .find(cleanDose)
        if (unitMatch != null) {
            return formatUnits(unitMatch.groupValues[1].toDoubleOrNull() ?: 1.0)
        }

        val doseMg = parseMilligrams(cleanDose)
        val strengthMg = parseMilligrams(strength.trim().lowercase())
        if (doseMg != null && strengthMg != null && strengthMg > 0.0) {
            val ratio = doseMg / strengthMg
            if (ratio in 0.25..20.0) {
                return formatUnits(ratio)
            }
        }
        return "1"
    }

    private fun parseMilligrams(text: String): Double? {
        val match = Regex("""(\d+(?:\.\d+)?)\s*(mg|g|mcg)""").find(text) ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        return when (match.groupValues[2]) {
            "g" -> value * 1000.0
            "mg" -> value
            "mcg" -> value / 1000.0
            else -> null
        }
    }

    private fun formatUnits(value: Double): String {
        val rounded = (value * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
    }

    private fun stripFormPrefix(name: String): String =
        name.trim()
            .replace(Regex("""^(?:tab\.?|tabs\.?|cap\.?|caps\.?|syp\.?|inj\.?)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()

    fun normalizeMealType(raw: String): String {
        val lower = raw.trim().lowercase()
        return when {
            lower.contains("before") || lower.contains("ac") -> "Before meal"
            lower.contains("after") || lower.contains("pc") -> "After meal"
            lower.contains("with") -> "With meal"
            else -> raw.trim()
        }
    }

    fun buildIssueCalculations(
        lines: List<PrescriptionLineEntity>,
        inventory: List<InventoryItemEntity>
    ): IssueCalculationResult {
        val inventoryById = inventory.associateBy { it.id }

        val confirmedLines = lines.filter {
            it.reviewDecision == LineReviewDecision.CONFIRMED && it.confirmedQuantity > 0
        }
        val heldLines = lines.filter { it.reviewDecision == LineReviewDecision.HELD }

        val deductions = confirmedLines.mapNotNull { line ->
            val item = line.matchedInventoryId?.let { inventoryById[it] } ?: return@mapNotNull null
            val deductQty = line.confirmedQuantity.coerceIn(0, item.stockQuantity)
            StockDeduction(
                itemId = item.id,
                medicineName = line.interpretedName,
                strength = line.interpretedStrength,
                form = line.interpretedForm,
                quantityDeducted = deductQty,
                previousStock = item.stockQuantity,
                newStock = (item.stockQuantity - deductQty).coerceAtLeast(0),
                location = item.locationLabel
            )
        }

        val heldSummaries = heldLines.map { line ->
            HeldLineSummary(
                lineId = line.id,
                medicineName = line.interpretedName,
                writtenLine = line.rawSampleText,
                reason = line.clarificationDetail ?: "Held for clarification with prescriber"
            )
        }

        val mode = if (deductions.isEmpty() && heldSummaries.isNotEmpty()) {
            IssueMode.SAVE_REVIEW
        } else {
            IssueMode.COMMIT_ISSUE
        }

        return IssueCalculationResult(
            deductions = deductions,
            heldSummaries = heldSummaries,
            mode = mode
        )
    }

    /**
     * Detects whether a newly scanned/entered prescription already exists in the database.
     * Matches ONLY when ALL THREE match:
     * 1) Same patient name
     * 2) Same prescription date
     * 3) Same set of medicines (name + strength)
     * If the doctor gives the same medicines on the same date to a DIFFERENT patient,
     * it is NOT treated as a duplicate.
     */
    fun findDuplicatePrescription(
        parsed: AiParsedPrescription,
        resolvedDate: String,
        existing: List<PrescriptionWithLines>
    ): PrescriptionWithLines? {
        val targetPatient = normalizeText(parsed.patientName)
        val targetDate = normalizeDate(resolvedDate)
        val targetMeds = parsed.lines
            .map { medSignature(it.medicineName, it.strength) }
            .filter { it.isNotEmpty() }
            .sorted()

        if (targetPatient.isBlank() || targetDate.isBlank() || targetMeds.isEmpty()) {
            return null
        }

        return existing.firstOrNull { candidate ->
            val candPatient = normalizeText(candidate.prescription.patientName)
            val candDate = normalizeDate(candidate.prescription.date)
            val candMeds = candidate.lines
                .map { medSignature(it.interpretedName, it.interpretedStrength) }
                .filter { it.isNotEmpty() }
                .sorted()

            candPatient == targetPatient &&
                candDate == targetDate &&
                candMeds == targetMeds
        }
    }

    private fun medSignature(name: String, strength: String): String {
        val cleanName = normalizeText(stripFormPrefix(name))
        if (cleanName.isBlank()) return ""
        val cleanStrength = if (strength.equals("Strength unclear", ignoreCase = true)) {
            ""
        } else {
            normalizeStrength(strength)
        }
        return "$cleanName|$cleanStrength"
    }

    private fun normalizeText(raw: String): String =
        raw.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun normalizeDate(raw: String): String =
        raw.trim()
            .lowercase()
            .replace('-', '.')
            .replace('/', '.')
            .replace(Regex("\\s+"), " ")

    private fun normalizeStrength(raw: String): String =
        raw.lowercase().replace("\\s+".toRegex(), "")
}

data class DerivedCoverSchedule(
    val scheduleType: String,
    val morningDose: String = "",
    val afternoonDose: String = "",
    val eveningDose: String = "",
    val nightDose: String = "",
    val atATimeDose: String = "",
    val everyHours: String = ""
)

data class IssueCalculationResult(
    val deductions: List<StockDeduction>,
    val heldSummaries: List<HeldLineSummary>,
    val mode: IssueMode
)
