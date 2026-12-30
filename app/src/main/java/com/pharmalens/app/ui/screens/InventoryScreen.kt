package com.pharmalens.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pharmalens.app.data.local.entity.InventoryItemEntity
import com.pharmalens.app.data.local.entity.IssueRecordEntity
import com.pharmalens.app.ui.components.StatusPill
import com.pharmalens.app.ui.theme.PharmaColors
import java.util.UUID

/**
 * Shelf inventory, pharmacy medicine input/editing, & dispensing audit log screen.
 */
@Composable
fun InventoryScreen(
    inventory: List<InventoryItemEntity>,
    issueRecords: List<IssueRecordEntity>,
    onUpdateStock: (String, Int) -> Unit,
    onSaveInventoryItem: (InventoryItemEntity) -> Unit,
    onDeleteInventoryItem: (String) -> Unit,
    onSpeakLocation: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val filteredInventory = remember(inventory, searchQuery) {
        if (searchQuery.isBlank()) inventory
        else inventory.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                it.strength.contains(searchQuery, ignoreCase = true) ||
                it.rack.contains(searchQuery, ignoreCase = true) ||
                it.shelf.contains(searchQuery, ignoreCase = true) ||
                it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        containerColor = PharmaColors.WarmOffWhite,
        floatingActionButton = {
            if (selectedTab == 0) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = PharmaColors.DeepTeal,
                    contentColor = PharmaColors.SoftLime
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add medicine to pharmacy")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(PharmaColors.WarmOffWhite)
        ) {
            Surface(color = PharmaColors.White, border = BorderStroke(1.dp, PharmaColors.LightSage)) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = PharmaColors.DeepTeal
                                )
                            }
                            Text(
                                text = "Shelf inventory & audit",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        if (selectedTab == 0) {
                            Button(
                                onClick = { showAddDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PharmaColors.SoftLime,
                                    contentColor = PharmaColors.NewRxText
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add medicine", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    PrimaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = PharmaColors.White,
                        contentColor = PharmaColors.DeepTeal
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text("Shelf stock (${inventory.size})") }
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text("Audit log (${issueRecords.size})") }
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                Column(modifier = Modifier.fillMaxSize()) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search medicine, strength, rack, or shelf...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredInventory, key = { it.id }) { item ->
                            InventoryRowCard(
                                item = item,
                                onUpdateStock = { next -> onUpdateStock(item.id, next) },
                                onEdit = { editingItem = item },
                                onSpeak = {
                                    onSpeakLocation("${item.rack}, ${item.shelf}, ${item.stockQuantity} ${item.unit} in stock")
                                }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (issueRecords.isEmpty()) {
                        item {
                            Text(
                                text = "No dispensing records committed yet. Confirm an issue to log stock deductions here.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    items(issueRecords, key = { it.id }) { rec ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = PharmaColors.White,
                            border = BorderStroke(1.dp, PharmaColors.LightSage)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${rec.prescriptionCode} · ${rec.patientName}",
                                        fontWeight = FontWeight.Bold,
                                        color = PharmaColors.DarkInk
                                    )
                                    StatusPill(
                                        label = if (rec.syncedToRemote) "Synced" else "Local log",
                                        textColor = PharmaColors.PackMatchedText,
                                        backgroundColor = PharmaColors.PackMatchedBg
                                    )
                                }
                                Text(
                                    text = "Confirmed by ${rec.pharmacistName} · ${rec.timestampLabel}",
                                    fontSize = 12.sp,
                                    color = PharmaColors.MutedSage
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        MedicineEditorDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { newItem ->
                onSaveInventoryItem(newItem)
                showAddDialog = false
            },
            onDelete = null
        )
    }

    editingItem?.let { current ->
        MedicineEditorDialog(
            existing = current,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                onSaveInventoryItem(updated)
                editingItem = null
            },
            onDelete = {
                onDeleteInventoryItem(current.id)
                editingItem = null
            }
        )
    }
}

@Composable
private fun InventoryRowCard(
    item: InventoryItemEntity,
    onUpdateStock: (Int) -> Unit,
    onEdit: () -> Unit,
    onSpeak: () -> Unit
) {
    val isEmpty = item.stockQuantity <= 0
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PharmaColors.White,
        border = BorderStroke(1.dp, PharmaColors.LightSage)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${item.name} · ${item.strength}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${item.form} · Batch ${item.batchNumber} · Exp ${item.expiryDate}",
                        fontSize = 12.sp,
                        color = PharmaColors.MutedSage
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit medicine",
                            tint = PharmaColors.DeepTeal,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    StatusPill(
                        label = if (isEmpty) "Out of stock" else "In stock",
                        textColor = if (isEmpty) PharmaColors.AmberStatusText else PharmaColors.PackMatchedText,
                        backgroundColor = if (isEmpty) PharmaColors.AmberStatusBg else PharmaColors.PackMatchedBg
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.clickable(onClick = onSpeak),
                    shape = RoundedCornerShape(8.dp),
                    color = PharmaColors.SubtleTint
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.locationLabel,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = PharmaColors.DeepTeal
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Read location aloud",
                            tint = PharmaColors.DeepTeal,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = { if (item.stockQuantity > 0) onUpdateStock(item.stockQuantity - 1) },
                        modifier = Modifier
                            .size(32.dp)
                            .background(PharmaColors.SubtleTint, CircleShape)
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease stock", tint = PharmaColors.DeepTeal)
                    }
                    Text(
                        text = "${item.stockQuantity} ${item.unit}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = PharmaColors.DarkInk
                    )
                    IconButton(
                        onClick = { onUpdateStock(item.stockQuantity + 5) },
                        modifier = Modifier
                            .size(32.dp)
                            .background(PharmaColors.SubtleTint, CircleShape)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Restock +5", tint = PharmaColors.DeepTeal)
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicineEditorDialog(
    existing: InventoryItemEntity?,
    onDismiss: () -> Unit,
    onSave: (InventoryItemEntity) -> Unit,
    onDelete: (() -> Unit)?
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var strength by remember { mutableStateOf(existing?.strength ?: "") }
    var form by remember { mutableStateOf(existing?.form ?: "Tablet") }
    var rack by remember { mutableStateOf(existing?.rack ?: "Rack A") }
    var shelf by remember { mutableStateOf(existing?.shelf ?: "Shelf 1") }
    var stockQty by remember { mutableStateOf(existing?.stockQuantity?.toString() ?: "50") }
    var unit by remember { mutableStateOf(existing?.unit ?: "tablets") }
    var category by remember { mutableStateOf(existing?.category ?: "General Pharmacy") }
    var batchNumber by remember { mutableStateOf(existing?.batchNumber ?: "B-${(100..999).random()}") }
    var expiryDate by remember { mutableStateOf(existing?.expiryDate ?: "12/2028") }

    val formOptions = listOf(
        "Tablet" to "tablets",
        "Capsule" to "capsules",
        "Syrup" to "bottles",
        "Inhaler" to "inhalers",
        "Cream" to "tubes",
        "Injection" to "vials"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PharmaColors.White,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existing == null) "Add pharmacy medicine" else "Edit medicine",
                    style = MaterialTheme.typography.titleMedium
                )
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete medicine",
                            tint = PharmaColors.AmberStatusText
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Medicine name *") },
                    placeholder = { Text("e.g. Paracetamol") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = strength,
                    onValueChange = { strength = it },
                    label = { Text("Strength *") },
                    placeholder = { Text("e.g. 500 mg") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text("Dosage form", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = PharmaColors.MutedSage)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    formOptions.forEach { (formLabel, defaultUnit) ->
                        FilterChip(
                            selected = form.equals(formLabel, ignoreCase = true),
                            onClick = {
                                form = formLabel
                                if (existing == null) unit = defaultUnit
                            },
                            label = { Text(formLabel, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PharmaColors.DeepTeal,
                                selectedLabelColor = PharmaColors.White
                            )
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rack,
                        onValueChange = { rack = it },
                        label = { Text("Rack") },
                        placeholder = { Text("Rack A") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = shelf,
                        onValueChange = { shelf = it },
                        label = { Text("Shelf") },
                        placeholder = { Text("Shelf 1") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQty,
                        onValueChange = { stockQty = it.filter(Char::isDigit) },
                        label = { Text("Stock qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("tablets") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = batchNumber,
                        onValueChange = { batchNumber = it },
                        label = { Text("Batch") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = expiryDate,
                        onValueChange = { expiryDate = it },
                        label = { Text("Expiry") },
                        placeholder = { Text("12/2028") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = name.trim()
                    val cleanStrength = strength.trim()
                    if (cleanName.isNotEmpty() && cleanStrength.isNotEmpty()) {
                        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-")
                        val id = existing?.id ?: "med-$slug-${UUID.randomUUID().toString().take(4)}"
                        onSave(
                            InventoryItemEntity(
                                id = id,
                                name = cleanName,
                                strength = cleanStrength,
                                form = form.trim().ifEmpty { "Tablet" },
                                rack = rack.trim().ifEmpty { "Rack A" },
                                shelf = shelf.trim().ifEmpty { "Shelf 1" },
                                stockQuantity = stockQty.toIntOrNull()?.coerceAtLeast(0) ?: 0,
                                unit = unit.trim().ifEmpty { "units" },
                                barcode = existing?.barcode ?: "PL-${UUID.randomUUID().toString().take(6).uppercase()}",
                                category = category.trim().ifEmpty { "General" },
                                batchNumber = batchNumber.trim().ifEmpty { "N/A" },
                                expiryDate = expiryDate.trim().ifEmpty { "12/2028" }
                            )
                        )
                    }
                },
                enabled = name.isNotBlank() && strength.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PharmaColors.DeepTeal)
            ) {
                Text(if (existing == null) "Save medicine" else "Update medicine")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = PharmaColors.MutedSage)
            }
        }
    )
}
