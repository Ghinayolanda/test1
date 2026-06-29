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

    LaunchedEffect(user.uid) {
        viewModel.init(user.uid)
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
                        RiwayatCard(obat = obat)
                    }
                }
            }
        }
    }
}

@Composable
fun RiwayatCard(obat: Obat) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
                Text("Jadwal: ${obat.tanggal} • ${obat.waktu1}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }

            // Badge Status kayak HouseCare
            val isSelesai = obat.status == "selesai"
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelesai) Color(0xEFE4F4E4) else Color(0xFFFCE8E6)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = if (isSelesai) "Selesai" else "Lewat",
                    color = if (isSelesai) Color(0xFF4CAF50) else Color(0xFFD32F2F),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}