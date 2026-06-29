package com.ghinachaniago0096.medbox.ui.screen.editobat

import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditObatScreen(
    namaObat : String,
    user     : FirebaseUser,
    viewModel: EditObatViewModel,
    onBack   : () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()

    // ── TRIGGER TARIK DATA LAMA ──
    LaunchedEffect(namaObat) {
        viewModel.loadDataObat(user.uid, namaObat)
    }

    // ── TRIGGER KEMBALI KALAU SUKSES ──
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Edit Jadwal Obat") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(innerPadding)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "💡", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Mengedit jadwal akan memperbarui seluruh tiket waktu untuk obat ini sesuai durasi baru yang Anda pilih.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                SectionLabel("Nama obat")
                OutlinedTextField(
                    value = uiState.namaObat,
                    onValueChange = viewModel::onNamaChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                SectionLabel("Kotak penyimpanan")
                var kotakExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = kotakExpanded,
                    onExpandedChange = { kotakExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "Kotak ${uiState.kotakNo}",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kotakExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = kotakExpanded,
                        onDismissRequest = { kotakExpanded = false }
                    ) {
                        (1..6).forEach { no ->
                            val isOccupied = uiState.occupiedBoxes.contains(no)

                            DropdownMenuItem(
                                text = {
                                    if (isOccupied) {
                                        Text("Kotak $no (Terisi)", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                                    } else {
                                        Text("Kotak $no")
                                    }
                                },
                                onClick = {
                                    if (!isOccupied) {
                                        viewModel.onKotakChange(no)
                                        kotakExpanded = false
                                    }
                                },
                                enabled = !isOccupied // ── otomatis jadi transparan & gak bisa dipencet
                            )
                        }
                    }
                }

                SectionLabel("Dosis dan satuan")
                OutlinedTextField(
                    value = uiState.dosis,
                    onValueChange = viewModel::onDosisChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                SectionLabel("Aturan minum")
                OutlinedTextField(
                    value = uiState.aturanMinum,
                    onValueChange = viewModel::onAturanChange,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                SectionLabel("Durasi konsumsi")
                var durasiExpanded by remember { mutableStateOf(false) }
                val pilihanDurasi = listOf(1 to "1 Hari", 3 to "3 Hari", 7 to "7 Hari (Seminggu)", 14 to "14 Hari (2 Minggu)", 30 to "30 Hari (Sebulan)")
                val durasiLabel = pilihanDurasi.find { it.first.toString() == uiState.durasiHari }?.second ?: "${uiState.durasiHari} Hari"

                ExposedDropdownMenuBox(
                    expanded = durasiExpanded,
                    onExpandedChange = { durasiExpanded = it }
                ) {
                    OutlinedTextField(
                        value = durasiLabel,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = durasiExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = durasiExpanded,
                        onDismissRequest = { durasiExpanded = false }
                    ) {
                        pilihanDurasi.forEach { (angka, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = { viewModel.onDurasiChange(angka.toString()); durasiExpanded = false }
                            )
                        }
                    }
                }

                SectionLabel("Frekuensi konsumsi")
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(1, 2, 3).forEach { f ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            RadioButton(selected = uiState.frekuensi == f, onClick = { viewModel.onFrekuensiChange(f) })
                            Text(text = "${f}x sehari", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                SectionLabel("Pengaturan waktu")
                WaktuPickerField(label = "Waktu 1", value = uiState.waktu1, onChange = viewModel::onWaktu1Change)
                if (uiState.frekuensi >= 2) WaktuPickerField(label = "Waktu 2", value = uiState.waktu2, onChange = viewModel::onWaktu2Change)
                if (uiState.frekuensi == 3) WaktuPickerField(label = "Waktu 3", value = uiState.waktu3, onChange = viewModel::onWaktu3Change)

                if (uiState.errorMessage.isNotEmpty()) {
                    Text(text = uiState.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = { viewModel.perbarui(user.uid) },
                    enabled = !uiState.isLoading && uiState.namaObat.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    } else {
                        Text("Perbarui Jadwal", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
}

@Composable
private fun WaktuPickerField(label: String, value: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()
    val currentHour = value.substringBefore(":").toIntOrNull() ?: calendar.get(Calendar.HOUR_OF_DAY)
    val currentMinute = value.substringAfter(":").toIntOrNull() ?: calendar.get(Calendar.MINUTE)

    val timePickerDialog = TimePickerDialog(context, { _, hourOfDay, minute ->
        onChange(String.format("%02d:%02d", hourOfDay, minute))
    }, currentHour, currentMinute, true)

    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(12.dp))
        OutlinedTextField(
            value = value, onValueChange = {}, singleLine = true, readOnly = true, placeholder = { Text(label) },
            modifier = Modifier.width(120.dp).clickable { timePickerDialog.show() },
            enabled = false,
            colors = OutlinedTextFieldDefaults.colors(
                disabledTextColor = MaterialTheme.colorScheme.onSurface,
                disabledBorderColor = MaterialTheme.colorScheme.outline,
                disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            shape = RoundedCornerShape(10.dp)
        )
    }
}