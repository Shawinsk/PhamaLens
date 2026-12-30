package com.pharmalens.app.data.model

import kotlinx.serialization.Serializable

/**
 * Match status for a prescription line against pharmacy stock.
 * Mirrors Brand Book functional colour pairs (Page 7).
 */
enum class LineMatchStatus(val label: String) {
    MATCHED("Pack matched"),
    UNCLEAR("Needs clarification"),
    OUT_OF_STOCK("Out of stock")
}

/**
 * Staff review decision for an individual prescription line.
 */
enum class LineReviewDecision {
    PENDING,
    CONFIRMED,
    HELD
}

enum class PrescriptionPriority(val label: String) {
    NORMAL("Normal"),
    URGENT("Urgent")
}

enum class PrescriptionStatus(val label: String) {
    NEW("New prescription"),
    REVIEWING("In review"),
    COMPLETED("Issued"),
    CLARIFICATION_NEEDED("Needs clarification")
}

enum class IssueMode(val label: String) {
    COMMIT_ISSUE("commit_issue"),
    SAVE_REVIEW("save_review")
}

enum class MealTiming(val label: String, val sinhalaLabel: String) {
    BEFORE_MEAL("Before meal", "කෑමට පෙර"),
    AFTER_MEAL("After meal", "කෑමට පසු"),
    WITH_MEAL("With meal", "කෑම සමඟ"),
    NONE("Not specified", "")
}

enum class FrequencySchedule(val label: String, val shortLabel: String, val sinhalaLabel: String) {
    DAILY("Daily", "D (Daily)", "දිනපතා"),
    EOD("Every Other Day", "EOD (Every Other Day)", "දිනක් හැර දිනක්"),
    SOS("If necessary", "SOS (If necessary)", "අවශ්‍ය වූ විට")
}

@Serializable
data class StockDeduction(
    val itemId: String,
    val medicineName: String,
    val strength: String,
    val form: String,
    val quantityDeducted: Int,
    val previousStock: Int,
    val newStock: Int,
    val location: String
)

@Serializable
data class HeldLineSummary(
    val lineId: String,
    val medicineName: String,
    val writtenLine: String,
    val reason: String
)

/**
 * Structured output returned by Live AI prescription reading (Gemini Vision)
 * or manual/demo prescription intake.
 */
@Serializable
data class AiParsedPrescription(
    val patientName: String = "Walk-in Patient",
    val patientAge: Int = 0,
    val doctorName: String = "Prescriber",
    val clinicName: String = "Outpatient Clinic",
    val prescriptionDate: String = "",
    val priority: String = "Normal",
    val lines: List<AiParsedLine> = emptyList()
)

@Serializable
data class AiParsedLine(
    val rawWrittenText: String,
    val medicineName: String,
    val strength: String = "",
    val form: String = "Tablet",
    val quantity: Int = 1,
    val unit: String = "tablets",
    val isUnclear: Boolean = false,
    val unclearReason: String? = null,
    val lineOrder: Int = 0,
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
)
