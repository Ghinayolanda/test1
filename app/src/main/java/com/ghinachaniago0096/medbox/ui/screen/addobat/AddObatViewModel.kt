package com.ghinachaniago0096.medbox.ui.screen.addobat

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

data class AddObatUiState(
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

class AddObatViewModel : ViewModel() {

    private val rtdb = Firebase.database.reference

    private val _uiState = MutableStateFlow(AddObatUiState())
    val uiState: StateFlow<AddObatUiState> = _uiState.asStateFlow()

    fun onNamaChange(v: String)   { _uiState.update { it.copy(namaObat = v, errorMessage = "") } }
    fun onKotakChange(v: Int)     { _uiState.update { it.copy(kotakNo = v) } }
    fun onDosisChange(v: String)  { _uiState.update { it.copy(dosis = v) } }
    fun onAturanChange(v: String) { _uiState.update { it.copy(aturanMinum = v) } }
    fun onDurasiChange(v: String) { _uiState.update { it.copy(durasiHari = v) } }
    fun onFrekuensiChange(v: Int) { _uiState.update { it.copy(frekuensi = v) } }
    fun onWaktu1Change(v: String) { _uiState.update { it.copy(waktu1 = v) } }
    fun onWaktu2Change(v: String) { _uiState.update { it.copy(waktu2 = v) } }
    fun onWaktu3Change(v: String) { _uiState.update { it.copy(waktu3 = v) } }


    fun loadOccupiedBoxes(userId: String) {
        val hariIni = SimpleDateFormat("dd-MM-yyyy", Locale.US)
            .format(Calendar.getInstance().time)

        rtdb.child("jadwal").child(userId)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val occupied = mutableSetOf<Int>()
                    for (child in snapshot.children) {
                        val kotak   = child.child("kotak").getValue(Int::class.java)
                        val tanggal = child.child("tanggal").getValue(String::class.java) ?: ""
                        val status  = child.child("status").getValue(String::class.java) ?: "pending"

                        // Kotak dianggap terisi hanya kalau:
                        // tanggalnya hari ini DAN statusnya belum selesai
                        if (kotak != null && tanggal == hariIni && status != "selesai") {
                            occupied.add(kotak)
                        }
                    }
                    _uiState.update { it.copy(occupiedBoxes = occupied.toList()) }

                    val currentState = _uiState.value
                    if (occupied.contains(currentState.kotakNo)) {
                        val firstAvailable = (1..6).firstOrNull { !occupied.contains(it) } ?: 1
                        _uiState.update { it.copy(kotakNo = firstAvailable) }
                    }
                }
                override fun onCancelled(error: DatabaseError) {}
            })
    }

    fun simpan(userId: String) {
        val s = _uiState.value
        if (s.namaObat.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Nama obat tidak boleh kosong.") }
            return
        }
        _uiState.update { it.copy(isLoading = true) }

        // Minta izin ke Firebase buat ngecek isi kotak
        rtdb.child("jadwal").child(userId).addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                var namaObatLama = ""

                for (child in snapshot.children) {
                    val kNo = child.child("kotak").getValue(Int::class.java) ?: 0
                    val nObat = child.child("namaObat").getValue(String::class.java) ?: ""
                    val status = child.child("status").getValue(String::class.java) ?: ""

                    // CEK LOGIKA: Kotak sama, nama obat beda, dan status masih pending (belum habis)
                    if (kNo == s.kotakNo && !nObat.equals(s.namaObat.trim(), ignoreCase = true) && status == "pending") {
                        namaObatLama = nObat
                        break
                    }
                }

                if (namaObatLama.isNotEmpty()) {
                    // Tolak simpan, kasih tulisan merah ke layar
                    _uiState.update { it.copy(
                        isLoading = false,
                        errorMessage = "Kotak ${s.kotakNo} sedang dipakai untuk obat '$namaObatLama'!"
                    )}
                    return
                }

                // Kalau aman, panggil fungsi cetak tiket
                eksekusiSimpanJadwal(userId, s)
            }

            override fun onCancelled(error: DatabaseError) {
                _uiState.update { it.copy(isLoading = false, errorMessage = "Gagal mengecek data ke server.") }
            }
        })
    }

    private fun eksekusiSimpanJadwal(userId: String, s: AddObatUiState) {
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
                "konfirmasi1"  to "pending",
                "konfirmasi2"  to "pending",
                "konfirmasi3"  to "pending",
                "statusKonfirmasi" to "pending",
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
            .addOnFailureListener { e ->
                _uiState.update { it.copy(
                    isLoading    = false,
                    errorMessage = e.localizedMessage ?: "Gagal menyimpan."
                )}
            }
    }
}