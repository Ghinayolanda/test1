package com.ghinachaniago0096.medbox.ui.screen.editobat

import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class EditObatUiState(
    val namaObatLama: String  = "", // Buat nyatet nama obat sebelum diedit
    val namaObat    : String  = "",
    val kotakNo     : Int     = 1,
    val dosis       : String  = "",
    val aturanMinum : String  = "",
    val durasiHari  : String  = "7",
    val frekuensi   : Int     = 1,
    val waktu1      : String  = "07:00",
    val waktu2      : String  = "12:00",
    val waktu3      : String  = "18:00",
    val isLoading   : Boolean = false,
    val errorMessage: String  = "",
    val isSaved     : Boolean = false,
    val occupiedBoxes: List<Int> = emptyList()
)

class EditObatViewModel : ViewModel() {

    private val rtdb = Firebase.database.reference
    private val _uiState = MutableStateFlow(EditObatUiState())
    val uiState: StateFlow<EditObatUiState> = _uiState.asStateFlow()

    fun onNamaChange(v: String)   { _uiState.update { it.copy(namaObat = v, errorMessage = "") } }
    fun onKotakChange(v: Int)     { _uiState.update { it.copy(kotakNo = v) } }
    fun onDosisChange(v: String)  { _uiState.update { it.copy(dosis = v) } }
    fun onAturanChange(v: String) { _uiState.update { it.copy(aturanMinum = v) } }
    fun onDurasiChange(v: String) { _uiState.update { it.copy(durasiHari = v) } }
    fun onFrekuensiChange(v: Int) { _uiState.update { it.copy(frekuensi = v) } }
    fun onWaktu1Change(v: String) { _uiState.update { it.copy(waktu1 = v) } }
    fun onWaktu2Change(v: String) { _uiState.update { it.copy(waktu2 = v) } }
    fun onWaktu3Change(v: String) { _uiState.update { it.copy(waktu3 = v) } }

    // Fungsinya narik data lama buat ngisi form otomatis pas layar Edit dibuka
    fun loadDataObat(userId: String, namaObat: String) {
        _uiState.update { it.copy(isLoading = true, namaObatLama = namaObat) }

        // 1. Narik data detail obat yang mau diedit
        rtdb.child("jadwal").child(userId).orderByChild("namaObat").equalTo(namaObat)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        val child = snapshot.children.first()
                        _uiState.update {
                            it.copy(
                                namaObat    = child.child("namaObat").getValue(String::class.java) ?: "",
                                kotakNo     = child.child("kotak").getValue(Int::class.java) ?: 1,
                                dosis       = child.child("dosis").getValue(String::class.java) ?: "",
                                aturanMinum = child.child("aturanMinum").getValue(String::class.java) ?: "",
                                frekuensi   = child.child("frekuensi").getValue(Int::class.java) ?: 1,
                                waktu1      = child.child("waktu1").getValue(String::class.java) ?: "07:00",
                                waktu2      = child.child("waktu2").getValue(String::class.java) ?: "12:00",
                                waktu3      = child.child("waktu3").getValue(String::class.java) ?: "18:00",
                                // Durasi default diset 7 hari buat edit awal, bisa diubah sama user
                                durasiHari  = "7",
                                isLoading   = false
                            )
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false, errorMessage = "Data tidak ditemukan") }
                    }
                }
                override fun onCancelled(error: DatabaseError) {
                    _uiState.update { it.copy(isLoading = false) }
                }
            })
        // ── 2. ngecek kotak yang udah di-booking obat lain ──
        rtdb.child("jadwal").child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val occupied = mutableSetOf<Int>()
                for (child in snapshot.children) {
                    val medName = child.child("namaObat").getValue(String::class.java) ?: ""
                    val kotak = child.child("kotak").getValue(Int::class.java)
                    // Kalau ada obat di kotak itu dan namanya BUKAN obat yang lagi kita edit
                    if (kotak != null && medName.trim().lowercase() != namaObat.trim().lowercase()) {
                        occupied.add(kotak)
                    }
                }
                _uiState.update { it.copy(occupiedBoxes = occupied.toList()) }
            }
            override fun onCancelled(error: DatabaseError) {}
        })
    }



    fun perbarui(userId: String) {
        val s = _uiState.value
        if (s.namaObat.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Nama obat tidak boleh kosong.") }
            return
        }
        _uiState.update { it.copy(isLoading = true) }

        // Logic "Reset & Cetak Ulang": Hapus semua record jadwal lama dulu
        rtdb.child("jadwal").child(userId).orderByChild("namaObat").equalTo(s.namaObatLama)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (child in snapshot.children) {
                        child.ref.removeValue()
                    }
                    // Setelah bersih, panggil fungsi buat nyetak barisan record jadwal yang baru
                    cetakJadwalBaru(userId, s)
                }
                override fun onCancelled(error: DatabaseError) {
                    _uiState.update { it.copy(isLoading = false, errorMessage = "Gagal memperbarui") }
                }
            })
    }

    private fun cetakJadwalBaru(userId: String, s: EditObatUiState) {
        val fixWaktu1 = s.waktu1
        val fixWaktu2 = if (s.frekuensi >= 2) s.waktu2 else ""
        val fixWaktu3 = if (s.frekuensi == 3) s.waktu3 else ""
        val durasiInt = s.durasiHari.toIntOrNull() ?: 1

        val calendar = Calendar.getInstance()
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        val updates = mutableMapOf<String, Any>()

        for (i in 0 until durasiInt) {
            val dateStr = sdf.format(calendar.time)
            val newRef = rtdb.child("jadwal").child(userId).push()
            val generatedId = newRef.key ?: continue

            val jadwalData = mapOf(
                "id"           to generatedId,
                "userId"       to userId,
                "namaObat"     to s.namaObat.trim(),
                "kotak"        to s.kotakNo,
                "dosis"        to s.dosis.trim(),
                "aturanMinum"  to s.aturanMinum.trim(),
                "frekuensi"    to s.frekuensi,
                "waktu1"       to fixWaktu1,
                "waktu2"       to fixWaktu2,
                "waktu3"       to fixWaktu3,
                "statusWaktu1" to "pending",
                "statusWaktu2" to "pending",
                "statusWaktu3" to "pending",
                "tanggal"      to dateStr,
                "status"       to "pending"
            )
            updates[generatedId] = jadwalData
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        rtdb.child("jadwal").child(userId).updateChildren(updates)
            .addOnSuccessListener {
                _uiState.update { it.copy(isLoading = false, isSaved = true) }
            }
            .addOnFailureListener {
                _uiState.update { state -> state.copy(isLoading = false, errorMessage = "Gagal menyimpan") }
            }
    }
}