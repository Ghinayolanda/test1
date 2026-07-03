package com.ghinachaniago0096.medbox.ui.screen.riwayat

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser
import com.ghinachaniago0096.medbox.model.Obat
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiwayatScreen(
    user     : FirebaseUser,
    viewModel: RiwayatViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var dropdownExpanded by remember { mutableStateOf(false) }

    // State untuk Popup Detail
    var selectedObatForDetail by remember { mutableStateOf<Obat?>(null) }

    LaunchedEffect(user.uid) {
        viewModel.init(user.uid)
    }

    // Popup Detail Riwayat
    selectedObatForDetail?.let { obat ->
        AlertDialog(
            onDismissRequest = { selectedObatForDetail = null },
            title = {
                Text(
                    text = "Detail Riwayat: ${obat.namaObat}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DetailRow("Tanggal", obat.tanggal)
                    DetailRow("Dosis", obat.dosis)
                    DetailRow("Aturan", obat.aturanMinum.ifEmpty { "-" })
                    DetailRow("Kotak No", obat.kotakNo.toString())
                    
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    
                    Text("Status per Waktu:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                    
                    val daftarWaktu = buildList {
                        if (obat.waktu1.isNotEmpty()) add(Triple("Waktu 1", obat.waktu1, Triple(obat.statusWaktu1, obat.konfirmasi1, 1)))
                        if (obat.frekuensi >= 2 && obat.waktu2.isNotEmpty()) add(Triple("Waktu 2", obat.waktu2, Triple(obat.statusWaktu2, obat.konfirmasi2, 2)))
                        if (obat.frekuensi == 3 && obat.waktu3.isNotEmpty()) add(Triple("Waktu 3", obat.waktu3, Triple(obat.statusWaktu3, obat.konfirmasi3, 3)))
                    }

                    daftarWaktu.forEach { (label, waktu, statusTriple) ->
                        val (iotStatus, userStatus, _) = statusTriple
                        Column(modifier = Modifier.padding(bottom = 4.dp)) {
                            Text("$label ($waktu):", style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatusBadge(label = "Sensor IoT", isDone = iotStatus == "selesai")
                                // Badge konfirmasi user sekarang dukung status "tidak"
                                StatusBadgeManual(label = "User", status = userStatus)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedObatForDetail = null }) {
                    Text("Tutup")
                }
            }
        )
    }

    // Setup DatePickerDialog Kalender
    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            val formattedDate = String.format(java.util.Locale.US, "%02d-%02d-%04d", dayOfMonth, month + 1, year)
            viewModel.gantiFilter(FilterTipe.TANGGAL_SPESIFIK, formattedDate)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Riwayat Konsumsi") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor    = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // ── DROPDOWN FILTER LAYOUT ──
            val labelFilter = when (uiState.filterAktif) {
                FilterTipe.TUJUH_HARI -> "7 Hari Terakhir"
                FilterTipe.TIGA_PULUH_HARI -> "30 Hari Terakhir"
                FilterTipe.TANGGAL_SPESIFIK -> "Tanggal: ${uiState.tanggalTerpilih}"
            }

            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = it }
            ) {
                OutlinedTextField(
                    value = labelFilter,
                    onValueChange = {},
                    readOnly = true,
                    leadingIcon = { Icon(Icons.Default.DateRange, null, tint = MaterialTheme.colorScheme.primary) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    shape = RoundedCornerShape(12.dp)
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("7 Hari Terakhir") },
                        onClick = { viewModel.gantiFilter(FilterTipe.TUJUH_HARI); dropdownExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("30 Hari Terakhir") },
                        onClick = { viewModel.gantiFilter(FilterTipe.TIGA_PULUH_HARI); dropdownExpanded = false }
                    )
                    DropdownMenuItem(
                        text = { Text("Pilih Tanggal Spesifik...") },
                        onClick = {
                            dropdownExpanded = false
                            datePickerDialog.show()
                        }
                    )
                }
            }

            // ── LIST RIWAYAT OBAT ──
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (uiState.jadwalFilter.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Tidak ada riwayat konsumsi obat pada periode ini.", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.jadwalFilter) { obat ->
                        RiwayatCard(
                            obat = obat,
                            onClick = { selectedObatForDetail = obat }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = "$label:", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
        Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun StatusBadgeManual(label: String, status: String) {
    val isDone = status == "selesai"
    val isNo = status == "tidak"
    
    val color = when(status) {
        "selesai" -> Color(0xFFE8F5E9)
        "tidak"   -> Color(0xFFFFEBEE)
        else      -> Color(0xFFF5F5F5)
    }
    val contentColor = when(status) {
        "selesai" -> Color(0xFF2E7D32)
        "tidak"   -> Color(0xFFC62828)
        else      -> Color(0xFF757575)
    }
    val icon = when(status) {
        "selesai" -> "✓"
        "tidak"   -> "✕"
        else      -> "?"
    }

    Surface(
        color = color,
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Text(
            text = "$label: $icon",
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusBadge(label: String, isDone: Boolean) {
    Surface(
        color = if (isDone) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
        shape = RoundedCornerShape(4.dp),
        modifier = Modifier.padding(top = 2.dp)
    ) {
        Text(
            text = "$label: ${if (isDone) "✓" else "✕"}",
            style = MaterialTheme.typography.labelSmall,
            color = if (isDone) Color(0xFF2E7D32) else Color(0xFFC62828),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun RiwayatCard(obat: Obat, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(obat.namaObat, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Dosis: ${obat.dosis} • Kotak ${obat.kotakNo}", style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
                Text("Tanggal: ${obat.tanggal}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                
                Spacer(modifier = Modifier.height(8.dp))

                // Detail per waktu minum (Tampilkan status Konfirmasi Manual)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val daftarWaktu = buildList {
                        if (obat.waktu1.isNotEmpty()) add(Triple(obat.waktu1, obat.konfirmasi1, 1))
                        if (obat.frekuensi >= 2 && obat.waktu2.isNotEmpty()) add(Triple(obat.waktu2, obat.konfirmasi2, 2))
                        if (obat.frekuensi == 3 && obat.waktu3.isNotEmpty()) add(Triple(obat.waktu3, obat.konfirmasi3, 3))
                    }

                    daftarWaktu.forEach { (waktu, status, _) ->
                        val color = when(status) {
                            "selesai" -> Color(0xFF2E7D32)
                            "tidak"   -> Color(0xFFC62828)
                            else      -> Color(0xFF757575)
                        }
                        val bgColor = when(status) {
                            "selesai" -> Color(0xFFE8F5E9)
                            "tidak"   -> Color(0xFFFFEBEE)
                            else      -> Color(0xFFF5F5F5)
                        }
                        val icon = when(status) {
                            "selesai" -> "✓"
                            "tidak"   -> "✕"
                            else      -> "?"
                        }

                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$waktu $icon",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Badge Status berdasarkan konfirmasi manual
            val hariIni = java.text.SimpleDateFormat("dd-MM-yyyy", java.util.Locale.US).format(java.util.Calendar.getInstance().time)
            
            // Cek apakah ada yang statusnya "tidak"
            val adaYangTidakDiminum = obat.konfirmasi1 == "tidak" || obat.konfirmasi2 == "tidak" || obat.konfirmasi3 == "tidak"
            val isSelesai = obat.statusKonfirmasi == "selesai"

            val statusTeks = when {
                adaYangTidakDiminum -> "Kurang"
                isSelesai -> "Selesai"
                obat.tanggal == hariIni -> "Menunggu"
                else -> "Terlewat"
            }
            
            val badgeColor = when (statusTeks) {
                "Selesai" -> Color(0xFF4CAF50)
                "Kurang" -> Color(0xFFE91E63) // Pink/Magenta untuk Kurang
                "Menunggu" -> Color(0xFFFBC02D)
                else -> Color(0xFFD32F2F)
            }

            val containerColor = when (statusTeks) {
                "Selesai" -> Color(0xEFE4F4E4)
                "Kurang" -> Color(0xFFFCE4EC)
                "Menunggu" -> Color(0xFFFFF9C4)
                else -> Color(0xFFFCE8E6)
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = containerColor),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = statusTeks,
                    color = badgeColor,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}