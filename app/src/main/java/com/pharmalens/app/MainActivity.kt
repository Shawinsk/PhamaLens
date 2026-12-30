package com.pharmalens.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pharmalens.app.data.model.PrescriptionStatus
import com.pharmalens.app.ui.screens.CameraCaptureScreen
import com.pharmalens.app.ui.screens.InventoryScreen
import com.pharmalens.app.ui.screens.IssueSummaryScreen
import com.pharmalens.app.ui.screens.PrescriptionDeskScreen
import com.pharmalens.app.ui.screens.ReviewLineScreen
import com.pharmalens.app.ui.screens.SettingsBottomSheet
import com.pharmalens.app.ui.theme.PharmaLensTheme
import com.pharmalens.app.ui.viewmodel.PharmaLensViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PharmaLensTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding()
                ) {
                    PharmaLensAppRoot()
                }
            }
        }
    }
}

private object Routes {
    const val DESK = "desk"
    const val CAMERA = "camera"
    const val INVENTORY = "inventory"
    const val REVIEW = "review/{rxId}"
    const val SUMMARY = "summary/{rxId}"

    fun review(rxId: String) = "review/$rxId"
    fun summary(rxId: String) = "summary/$rxId"
}

@Composable
fun PharmaLensAppRoot(
    vm: PharmaLensViewModel = viewModel()
) {
    val navController = rememberNavController()
    val settings by vm.settings.collectAsState()
    val prescriptions by vm.prescriptions.collectAsState()
    val inventory by vm.inventory.collectAsState()
    val issueRecords by vm.issueRecords.collectAsState()
    val scanState by vm.aiScanState.collectAsState()

    var showSettings by remember { mutableStateOf(false) }

    NavHost(
        navController = navController,
        startDestination = Routes.DESK
    ) {
        composable(Routes.DESK) {
            PrescriptionDeskScreen(
                prescriptions = prescriptions,
                soundEnabled = settings.soundEnabled,
                isAiConfigured = settings.isGeminiConfigured,
                isSupabaseConfigured = settings.isSupabaseConfigured,
                onToggleSound = vm::toggleSound,
                onOpenSettings = { showSettings = true },
                onNewPrescription = {
                    vm.resetScanState()
                    navController.navigate(Routes.CAMERA)
                },
                onOpenSampleScan = {
                    val demo = prescriptions.firstOrNull { it.prescription.id == "rx-brandbook-demo" }
                        ?: prescriptions.firstOrNull()
                    if (demo != null) {
                        val dest = if (demo.prescription.status == PrescriptionStatus.COMPLETED) {
                            Routes.summary(demo.prescription.id)
                        } else {
                            Routes.review(demo.prescription.id)
                        }
                        navController.navigate(dest)
                    }
                },
                onSelectPrescription = { item ->
                    val dest = if (item.prescription.status == PrescriptionStatus.COMPLETED) {
                        Routes.summary(item.prescription.id)
                    } else {
                        Routes.review(item.prescription.id)
                    }
                    navController.navigate(dest)
                },
                onOpenInventory = { navController.navigate(Routes.INVENTORY) }
            )
        }

        composable(Routes.CAMERA) {
            CameraCaptureScreen(
                scanState = scanState,
                isAiConfigured = settings.isGeminiConfigured,
                onBack = { navController.popBackStack() },
                onImageReady = { file ->
                    vm.processCapturedImage(file) { newRxId ->
                        navController.navigate(Routes.review(newRxId)) {
                            popUpTo(Routes.DESK)
                        }
                    }
                },
                onManualSubmit = { patient, age, doctor, clinic, date, priority, lines, imageUri ->
                    vm.submitManualPrescription(
                        patientName = patient,
                        patientAge = age,
                        doctorName = doctor,
                        clinicName = clinic,
                        prescriptionDate = date,
                        priority = priority,
                        lines = lines,
                        imageUri = imageUri
                    ) { newRxId ->
                        navController.navigate(Routes.review(newRxId)) {
                            popUpTo(Routes.DESK)
                        }
                    }
                },
                onOpenExistingPrescription = { existing ->
                    vm.resetScanState()
                    val dest = if (existing.prescription.status == PrescriptionStatus.COMPLETED) {
                        Routes.summary(existing.prescription.id)
                    } else {
                        Routes.review(existing.prescription.id)
                    }
                    navController.navigate(dest) {
                        popUpTo(Routes.DESK)
                    }
                },
                onSaveDuplicateAnyway = { dupState ->
                    vm.saveDuplicateAnyway(dupState) { newRxId ->
                        navController.navigate(Routes.review(newRxId)) {
                            popUpTo(Routes.DESK)
                        }
                    }
                },
                onDismissDuplicate = vm::resetScanState
            )
        }

        composable(
            route = Routes.REVIEW,
            arguments = listOf(navArgument("rxId") { type = NavType.StringType })
        ) { backStackEntry ->
            val rxId = backStackEntry.arguments?.getString("rxId") ?: return@composable
            val rxWithLines by vm.observePrescription(rxId).collectAsState(initial = null)
            var currentLineIndex by remember(rxId) { mutableIntStateOf(0) }

            rxWithLines?.let { active ->
                ReviewLineScreen(
                    rxWithLines = active,
                    inventory = inventory,
                    currentLineIndex = currentLineIndex,
                    onSelectLineIndex = { currentLineIndex = it },
                    onConfirmLine = { line, qty, strength, updated ->
                        vm.confirmLine(rxId, line, qty, strength, updated)
                    },
                    onHoldLine = { line, reason ->
                        vm.holdLine(rxId, line, reason)
                    },
                    onSpeakLocation = vm::speakShelfLocation,
                    onFinishReview = {
                        navController.navigate(Routes.summary(rxId))
                    },
                    onBackToDesk = {
                        navController.popBackStack(Routes.DESK, inclusive = false)
                    }
                )
            }
        }

        composable(
            route = Routes.SUMMARY,
            arguments = listOf(navArgument("rxId") { type = NavType.StringType })
        ) { backStackEntry ->
            val rxId = backStackEntry.arguments?.getString("rxId") ?: return@composable
            val rxWithLines by vm.observePrescription(rxId).collectAsState(initial = null)

            rxWithLines?.let { active ->
                IssueSummaryScreen(
                    rxWithLines = active,
                    inventory = inventory,
                    defaultPharmacistName = settings.pharmacistName,
                    onCommitIssue = { deductions, held, mode, pharmacist, onDone ->
                        vm.commitIssue(
                            prescription = active.prescription,
                            deductions = deductions,
                            heldSummaries = held,
                            mode = mode,
                            pharmacistName = pharmacist,
                            totalLines = active.lines.size,
                            onCommitted = onDone
                        )
                    },
                    onBackToReview = { navController.popBackStack() },
                    onBackToDesk = {
                        navController.popBackStack(Routes.DESK, inclusive = false)
                    }
                )
            }
        }

        composable(Routes.INVENTORY) {
            InventoryScreen(
                inventory = inventory,
                issueRecords = issueRecords,
                onUpdateStock = vm::updateStock,
                onSaveInventoryItem = vm::saveInventoryItem,
                onDeleteInventoryItem = vm::deleteInventoryItem,
                onSpeakLocation = vm::speakShelfLocation,
                onBack = { navController.popBackStack() }
            )
        }
    }

    if (showSettings) {
        SettingsBottomSheet(
            currentSettings = settings,
            onSave = vm::updateSettings,
            onTestSupabase = vm::testSupabase,
            onResetDemoData = vm::resetDemoData,
            onDismiss = { showSettings = false }
        )
    }
}
