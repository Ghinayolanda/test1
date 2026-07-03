package com.ghinachaniago0096.medbox.ui.screen.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.firebase.ui.auth.AuthUI
import com.google.firebase.auth.FirebaseUser
import com.ghinachaniago0096.medbox.model.Obat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    user        : FirebaseUser,
    viewModel   : DashboardViewModel,
    onTambahObat: () -> Unit,
    onDetailObat: (String) -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(user.uid) {
        viewModel.init(user.uid)
    }

    var showMenu by remember { mutableStateOf(false) }

    // State untuk Dialog Konfirmasi
    var showConfirmDialog by remember { mutableStateOf(false) }
    var selectedObatId by remember { mutableStateOf("") }
    var selectedWaktuIndex by remember { mutableStateOf(0) }
    var selectedNamaObat by remember { mutableStateOf("") }
    var isConfirmedStep by remember { mutableStateOf(false) } // Untuk verifikasi langkah 2

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { 
                showConfirmDialog = false 
                isConfirmedStep = false
            },
            title = { Text("Konfirmasi Konsumsi Obat") },
            text = { 
                Column {
                    Text("Apakah Anda meminum obat $selectedNamaObat pada waktu ini?")
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Checkbox(
                            checked = isConfirmedStep,
                            onCheckedChange = { isConfirmedStep = it }
                        )
                        Text(
                            text = "Saya memberikan informasi yang jujur.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Pilihan: TIDAK DIMINUM
                    OutlinedButton(
                        onClick = {
                            viewModel.tandaiWaktu(user.uid, selectedObatId, selectedWaktuIndex, "tidak")
                            showConfirmDialog = false
                            isConfirmedStep = false
                        },
                        enabled = isConfirmedStep,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)
                    ) {
                        Text("Tidak")
                    }
                    
                    // Pilihan: SUDAH DIMINUM
                    Button(
                        onClick = {
                            viewModel.tandaiWaktu(user.uid, selectedObatId, selectedWaktuIndex, "selesai")
                            showConfirmDialog = false
                            isConfirmedStep = false
                        },
                        enabled = isConfirmedStep
                    ) {
                        Text("Sudah")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { 
                    showConfirmDialog = false 
                    isConfirmedStep = false
                }) {
                    Text("Batal")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Daftar Obat") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor         = MaterialTheme.colorScheme.primary,
                    titleContentColor      = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                ),
                actions = {
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Opsi")
                    }
                    DropdownMenu(
                        expanded         = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text    = { Text("Keluar") },
                            onClick = {
                                showMenu = false
                                AuthUI.getInstance().signOut(context)
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick        = onTambahObat,
                modifier       = Modifier.semantics { contentDescription = "Tambah Obat" },
                icon           = { Icon(Icons.Filled.Add, contentDescription = null) },
                text           = { Text("Tambah Obat") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor   = MaterialTheme.colorScheme.onPrimary,
                shape          = RoundedCornerShape(50.dp)
            )
        }
    ) { innerPadding ->
        if (viewModel.data.isEmpty()) {
            Box(
                modifier         = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text  = "Belum ada obat terdaftar.",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text  = "Tekan tombol + untuk menambahkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier            = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(viewModel.data, key = { it.id }) { obat ->
                    ObatCard(
                        obat    = obat,
                        onClick = { onDetailObat(obat.namaObat) },
                        onTandaiWaktu = { waktuIndex ->
                            selectedObatId = obat.id
                            selectedWaktuIndex = waktuIndex
                            selectedNamaObat = obat.namaObat
                            showConfirmDialog = true
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ObatCard(
    obat         : Obat,
    onClick      : () -> Unit,
    onTandaiWaktu: (Int) -> Unit
) {
    val colorSelesai = Color(0xFF4CAF50)
    val colorGray    = Color.Gray

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick   = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // ── Baris atas: nama obat ──
            Text(
                text     = obat.namaObat,
                style    = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text  = "${obat.dosis} • Kotak Penyimpanan ${obat.kotakNo}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (obat.aturanMinum.isNotEmpty()) {
                Text(
                    text  = obat.aturanMinum,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            // ── Ceklis per waktu ──
            val daftarWaktu = buildList {
                if (obat.waktu1.isNotEmpty()) add(Triple(1, obat.waktu1, obat.statusWaktu1))
                if (obat.frekuensi >= 2 && obat.waktu2.isNotEmpty())
                    add(Triple(2, obat.waktu2, obat.statusWaktu2))
                if (obat.frekuensi == 3 && obat.waktu3.isNotEmpty())
                    add(Triple(3, obat.waktu3, obat.statusWaktu3))
            }

            daftarWaktu.forEach { (index, waktu, statusWaktu) ->
                Row(
                    modifier          = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector        = Icons.Default.Add,
                            contentDescription = null,
                            tint               = MaterialTheme.colorScheme.primary,
                            modifier           = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text  = "Waktu $index: $waktu",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (statusWaktu == "selesai") colorSelesai
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (statusWaktu == "selesai") {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text  = "✓ Diminum",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorSelesai
                            )
                        }
                    }

                    // Tombol ceklis: sinkron dengan 'konfirmasiX' (Manual User)
                    // Teks diminum: sinkron dengan 'statusWaktuX' (Otomatis IoT)
                    val isConfirmed = when(index) {
                        1 -> obat.konfirmasi1 == "selesai"
                        2 -> obat.konfirmasi2 == "selesai"
                        3 -> obat.konfirmasi3 == "selesai"
                        else -> false
                    }

                    IconButton(
                        onClick  = { if (!isConfirmed) onTandaiWaktu(index) },
                        enabled  = !isConfirmed,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector        = if (isConfirmed)
                                Icons.Filled.CheckCircle
                            else
                                Icons.Outlined.CheckCircle,
                            contentDescription = "Tandai waktu $index",
                            tint               = if (isConfirmed) colorSelesai
                            else colorGray,
                            modifier           = Modifier.size(28.dp)
                        )
                    }
                }
                if (index < daftarWaktu.size) {
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}