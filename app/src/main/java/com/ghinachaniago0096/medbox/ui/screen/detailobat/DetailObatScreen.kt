package com.ghinachaniago0096.medbox.ui.screen.detailobat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseUser

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailObatScreen(
    namaObat  : String,
    user      : FirebaseUser,
    viewModel : DetailObatViewModel,
    onBack    : () -> Unit,
    onEdit    : () -> Unit,
    onDelete  : () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    var showConfirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(namaObat) {
        viewModel.fetchDetailObat(user.uid, namaObat)
    }

    if (showConfirmDelete) {
        AlertDialog(
            onDismissRequest = { showConfirmDelete = false },
            title   = { Text("Hapus Jadwal") },
            text    = { Text("Yakin ingin menghapus semua jadwal obat $namaObat?") },
            confirmButton = {
                TextButton(onClick = { onDelete(); showConfirmDelete = false }) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDelete = false }) { Text("Batal") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Obat") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else if (uiState.obat != null) {
            val obat = uiState.obat!!
            Column(modifier = Modifier.padding(innerPadding).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Nama Obat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(obat.namaObat, style = MaterialTheme.typography.headlineSmall)

                        Divider(modifier = Modifier.padding(vertical = 4.dp))

                        // REVISI 1: Tulisannya jadi "Kotak X" doang
                        DetailRow("Jumlah konsumsi", obat.dosis)
                        DetailRow("Lokasi Penyimpanan", "Kotak ${obat.kotakNo}")
                        DetailRow("Aturan Minum", obat.aturanMinum.ifEmpty { "-" })

                        // REVISI 2: Tampilkan frekuensi konsumsi
                        DetailRow("Frekuensi Konsumsi", "${obat.frekuensi}x sehari")

                        Divider(modifier = Modifier.padding(vertical = 4.dp))

                        Text("Jadwal Konsumsi", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)

                        // Nampilin jam sesuai frekuensi (Tetap pake if buat handle jam 1, 2, atau 3)
                        Text("• Waktu 1 : ${obat.waktu1}", style = MaterialTheme.typography.bodyLarge)
                        if (obat.frekuensi >= 2 && obat.waktu2.isNotEmpty()) {
                            Text("• Waktu 2 : ${obat.waktu2}", style = MaterialTheme.typography.bodyLarge)
                        }
                        if (obat.frekuensi == 3 && obat.waktu3.isNotEmpty()) {
                            Text("• Waktu 3 : ${obat.waktu3}", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(onClick = onEdit, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Icon(Icons.Filled.Edit, null); Spacer(Modifier.width(8.dp)); Text("Edit Jadwal")
                }
                OutlinedButton(onClick = { showConfirmDelete = true }, modifier = Modifier.fillMaxWidth().height(52.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) {
                    Icon(Icons.Filled.Delete, null); Spacer(Modifier.width(8.dp)); Text("Hapus Obat")
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}