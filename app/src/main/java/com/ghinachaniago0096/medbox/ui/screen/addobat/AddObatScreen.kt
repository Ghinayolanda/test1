package com.ghinachaniago0096.medbox.ui.screen.addobat

 import android.app.TimePickerDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddObatScreen(
    user      : FirebaseUser,
    viewModel : AddObatViewModel,
    onBack    : () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    // ── TRIGGER CEK KOTAK PAS LAYAR DIBUKA ──
    LaunchedEffect(user.uid) {
        viewModel.loadOccupiedBoxes(user.uid)
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tambah Obat") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor         = MaterialTheme.colorScheme.surface,
                    titleContentColor      = MaterialTheme.colorScheme.primary,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── INFO CARD (BANNER UTAMA) ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💡",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Aturan MedBox: Setiap 1 kotak fisik hanya boleh diisi oleh 1 jenis obat saja (bukan digabung berdasarkan waktu pagi/malam).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Nama Obat
            SectionLabel("Nama obat")
            OutlinedTextField(
                value         = uiState.namaObat,
                onValueChange = viewModel::onNamaChange,
                placeholder   = { Text("Masukan nama obat") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
                shape         = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            // Kotak Penyimpanan (Dengan Logic Anti-Tabrakan)
            SectionLabel("Kotak penyimpanan")
            var kotakExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded        = kotakExpanded,
                onExpandedChange = { kotakExpanded = it }
            ) {
                OutlinedTextField(
                    value         = "Kotak ${uiState.kotakNo}",
                    onValueChange = {},
                    readOnly      = true,
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = kotakExpanded) },
                    modifier = Modifier.fillMaxWidth()
                        .menuAnchor(type = MenuAnchorType.PrimaryNotEditable)
                        .semantics { contentDescription = "Pilih Kotak" },
                    shape         = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded        = kotakExpanded,
                    onDismissRequest = { kotakExpanded = false }
                ) {
                    (1..6).forEach { no ->
                        val isOccupied = uiState.occupiedBoxes.contains(no)

                        DropdownMenuItem(
                            text    = {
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
                            enabled = !isOccupied
                        )
                    }
                }
            }

            // Dosis dan Satuan
            SectionLabel("Jumlah konsumsi")
            OutlinedTextField(
                value         = uiState.dosis,
                onValueChange = viewModel::onDosisChange,
                placeholder   = { Text("Cth: 1 Tablet, 2 Kapsul") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
                shape         = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            // Aturan Minum
            SectionLabel("Aturan minum")
            OutlinedTextField(
                value         = uiState.aturanMinum,
                onValueChange = viewModel::onAturanChange,
                placeholder   = { Text("Cth: sebelum makan") },
                singleLine    = true,
                modifier      = Modifier.fillMaxWidth(),
                shape         = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
            )

            // Durasi Konsumsi
            SectionLabel("Durasi konsumsi")
            var durasiExpanded by remember { mutableStateOf(false) }

            val pilihanDurasi = listOf(
                1 to "1 Hari",
                3 to "3 Hari",
                7 to "7 Hari (Seminggu)",
                14 to "14 Hari (2 Minggu)",
                30 to "30 Hari (Sebulan)"
            )

            val durasiLabel = pilihanDurasi.find { it.first.toString() == uiState.durasiHari }?.second ?: "${uiState.durasiHari} Hari"

            ExposedDropdownMenuBox(
                expanded        = durasiExpanded,
                onExpandedChange = { durasiExpanded = it }
            ) {
                OutlinedTextField(
                    value         = durasiLabel,
                    onValueChange = {},
                    readOnly      = true,
                    trailingIcon  = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = durasiExpanded) },
                    modifier = Modifier.fillMaxWidth()
                        .menuAnchor(type = MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded        = durasiExpanded,
                    onDismissRequest = { durasiExpanded = false }
                ) {
                    pilihanDurasi.forEach { (angka, label) ->
                        DropdownMenuItem(
                            text    = { Text(label) },
                            onClick = {
                                viewModel.onDurasiChange(angka.toString())
                                durasiExpanded = false
                            }
                        )
                    }
                }
            }

            // Frekuensi Konsumsi
            SectionLabel("Frekuensi konsumsi")
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment     = Alignment.CenterVertically
            ) {
                listOf(1, 2, 3).forEach { f ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier          = Modifier
                            .weight(1f)
                            .clickable { viewModel.onFrekuensiChange(f) }
                    ) {
                        RadioButton(
                            selected = uiState.frekuensi == f,
                            onClick  = null
                        )
                        Text(
                            text  = "${f}x sehari",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Pengaturan Waktu
            SectionLabel("Pengaturan waktu")
            WaktuPickerField(
                label  = "Waktu 1",
                value  = uiState.waktu1,
                onChange = viewModel::onWaktu1Change
            )
            if (uiState.frekuensi >= 2) {
                WaktuPickerField(
                    label  = "Waktu 2",
                    value  = uiState.waktu2,
                    onChange = viewModel::onWaktu2Change
                )
            }
            if (uiState.frekuensi == 3) {
                WaktuPickerField(
                    label  = "Waktu 3",
                    value  = uiState.waktu3,
                    onChange = viewModel::onWaktu3Change
                )
            }
            if (uiState.errorMessage.isNotEmpty()) {
                Text(
                    text      = uiState.errorMessage,
                    color     = MaterialTheme.colorScheme.error,
                    style     = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier  = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick  = { viewModel.simpan(user.uid) },
                enabled  = !uiState.isLoading && uiState.namaObat.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape    = RoundedCornerShape(26.dp)
            ) {
                if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier    = Modifier.size(20.dp),
                        color       = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Simpan", style = MaterialTheme.typography.titleMedium)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text  = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun WaktuPickerField(
    label   : String,
    value   : String,
    onChange: (String) -> Unit
) {
    val context = LocalContext.current
    val calendar = Calendar.getInstance()

    val currentHour = value.substringBefore(":").toIntOrNull() ?: calendar.get(Calendar.HOUR_OF_DAY)
    val currentMinute = value.substringAfter(":").toIntOrNull() ?: calendar.get(Calendar.MINUTE)

    val timePickerDialog = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", hourOfDay, minute)
            onChange(formattedTime)
        },
        currentHour,
        currentMinute,
        true
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier          = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector        = Icons.Default.AccessTime,
            contentDescription = null,
            tint               = MaterialTheme.colorScheme.primary,
            modifier           = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))

        // Menggunakan Box untuk membungkus TextField agar klik terdeteksi dengan pasti
        Box(modifier = Modifier.width(140.dp)) {
            OutlinedTextField(
                value = value,
                onValueChange = {},
                singleLine = true,
                readOnly = true,
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                shape = RoundedCornerShape(10.dp)
            )
            // Layer transparan untuk menangkap klik
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { timePickerDialog.show() }
            )
        }
    }
}