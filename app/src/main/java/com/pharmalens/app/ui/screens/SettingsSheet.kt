package com.pharmalens.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.local.AppSettings
import com.pharmalens.app.ui.theme.PharmaColors
import kotlinx.coroutines.launch

/**
 * Configuration modal for Pharmacist profile, Gemini Live AI reading,
 * and Supabase Shared Pharmacy Database (Brand Book p. 11 planned integrations).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
    currentSettings: AppSettings,
    onSave: (
        pharmacistName: String,
        soundEnabled: Boolean,
        geminiApiKey: String,
        supabaseUrl: String,
        supabaseAnonKey: String
    ) -> Unit,
    onTestSupabase: suspend (String, String) -> Result<Boolean>,
    onResetDemoData: () -> Unit,
    onDismiss: () -> Unit
) {
    var pharmacistName by remember { mutableStateOf(currentSettings.pharmacistName) }
    var soundEnabled by remember { mutableStateOf(currentSettings.soundEnabled) }
    var geminiKey by remember { mutableStateOf(currentSettings.geminiApiKey) }
    var supabaseUrl by remember { mutableStateOf(currentSettings.supabaseUrl) }
    var supabaseKey by remember { mutableStateOf(currentSettings.supabaseAnonKey) }
    var connectionMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PharmaColors.WarmOffWhite
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Counter & Integrations",
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = PharmaColors.DarkInk
            )

            OutlinedTextField(
                value = pharmacistName,
                onValueChange = { pharmacistName = it },
                label = { Text("Pharmacist on duty") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Read shelf locations aloud (TTS)", color = PharmaColors.DarkInk)
                Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Live AI Prescription Reading (Gemini)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = PharmaColors.DeepTeal
                    )
                    OutlinedTextField(
                        value = geminiKey,
                        onValueChange = { geminiKey = it },
                        label = { Text("Gemini API Key (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PharmaColors.White,
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Shared Pharmacy Database (Supabase)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = PharmaColors.DeepTeal
                    )
                    OutlinedTextField(
                        value = supabaseUrl,
                        onValueChange = { supabaseUrl = it },
                        label = { Text("Supabase Project URL") },
                        placeholder = { Text("https://xxxx.supabase.co") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = supabaseKey,
                        onValueChange = { supabaseKey = it },
                        label = { Text("Supabase Anon Key") },
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                connectionMessage = "Testing..."
                                val res = onTestSupabase(supabaseUrl, supabaseKey)
                                connectionMessage = if (res.isSuccess) {
                                    "Connected to Supabase inventory."
                                } else {
                                    "Connection failed: ${res.exceptionOrNull()?.message}"
                                }
                            }
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Test connection", color = PharmaColors.DeepTeal)
                    }
                    if (connectionMessage != null) {
                        Text(
                            text = connectionMessage!!,
                            fontSize = 12.sp,
                            color = PharmaColors.MutedSage
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    onResetDemoData()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, PharmaColors.LightSage)
            ) {
                Text("Reset Brand Book demo stock & Rx", color = PharmaColors.MutedSage)
            }

            Button(
                onClick = {
                    onSave(pharmacistName, soundEnabled, geminiKey, supabaseUrl, supabaseKey)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PharmaColors.DeepTeal)
            ) {
                Text("Save settings", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
