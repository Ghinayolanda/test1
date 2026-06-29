package com.ghinachaniago0096.medbox.ui.screen.riwayat

import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.ghinachaniago0096.medbox.model.Obat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

enum class FilterTipe {
    TUJUH_HARI, TIGA_PULUH_HARI, TANGGAL_SPESIFIK
}

data class RiwayatUiState(
    val semuaJadwal   : List<Obat> = emptyList(),
    val jadwalFilter  : List<Obat> = emptyList(),
    val filterAktif   : FilterTipe = FilterTipe.TUJUH_HARI,
    val tanggalTerpilih: String     = "", // Format: dd-MM-yyyy
    val isLoading     : Boolean    = false
)

class RiwayatViewModel : ViewModel() {

    private val rtdb = Firebase.database.reference
    private val _uiState = MutableStateFlow(RiwayatUiState())
    val uiState: StateFlow<RiwayatUiState> = _uiState.asStateFlow()

    private var uid: String = ""

    fun init(userId: String) {
        if (userId == uid) return
        uid = userId
        loadSemuaRiwayat()
    }

    private fun loadSemuaRiwayat() {
        _uiState.update { it.copy(isLoading = true) }

        rtdb.child("jadwal").child(uid).addValueEventListener(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Obat>()
                for (child in snapshot.children) {
                    try {
                        val obat = Obat(
                            id          = child.child("id").getValue(String::class.java) ?: child.key ?: "",
                            userId      = child.child("userId").getValue(String::class.java) ?: uid,
                            namaObat    = child.child("namaObat").getValue(String::class.java) ?: "",
                            kotakNo     = child.child("kotak").getValue(Int::class.java) ?: 1,
                            dosis       = child.child("dosis").getValue(String::class.java) ?: "",
                            aturanMinum = child.child("aturanMinum").getValue(String::class.java) ?: "",
                            frekuensi   = child.child("frekuensi").getValue(Int::class.java) ?: 1,
                            waktu1      = child.child("waktu1").getValue(String::class.java) ?: "",
                            waktu2      = child.child("waktu2").getValue(String::class.java) ?: "",
                            waktu3      = child.child("waktu3").getValue(String::class.java) ?: "",
                            tanggal     = child.child("tanggal").getValue(String::class.java) ?: "",
                            status      = child.child("status").getValue(String::class.java) ?: "pending"
                        )
                        list.add(obat)
                    } catch (e: Exception) {
                        Log.e("RiwayatViewModel", "Gagal parse data", e)
                    }
                }

                // Urutkan riwayat dari tanggal terbaru ke terlama
                val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
                val sortedList = list.sortedByDescending {
                    try { sdf.parse(it.tanggal) } catch(e: Exception) { null }
                }

                _uiState.update {
                    it.copy(semuaJadwal = sortedList, isLoading = false)
                }
                // Langsung jalankan filter default
                terapkanFilter(_uiState.value.filterAktif, _uiState.value.tanggalTerpilih)
            }

            override fun onCancelled(error: DatabaseError) {
                _uiState.update { it.copy(isLoading = false) }
            }
        })
    }

    fun gantiFilter(tipe: FilterTipe, tanggal: String = "") {
        _uiState.update { it.copy(filterAktif = tipe, tanggalTerpilih = tanggal) }
        terapkanFilter(tipe, tanggal)
    }

    private fun terapkanFilter(tipe: FilterTipe, tanggal: String) {
        val semua = _uiState.value.semuaJadwal
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        val sdfJam = SimpleDateFormat("HH:mm", Locale.US)

        val hariIni = sdf.format(Calendar.getInstance().time)
        val jamSekarang = sdfJam.format(Calendar.getInstance().time)

        // Filter tambahan: kalau tanggalnya hari ini,
        // hanya masukkan obat yang jamnya sudah lewat
        fun isLayakMasukRiwayat(obat: Obat): Boolean {
            if (obat.tanggal != hariIni) return true  // tanggal lalu → selalu masuk
            // Tanggal hari ini → cek jam terakhirnya
            val jamTerakhir = when (obat.frekuensi) {
                3    -> obat.waktu3
                2    -> obat.waktu2
                else -> obat.waktu1
            }
            return jamTerakhir <= jamSekarang  // jam sudah lewat → masuk riwayat
        }

        val hasilFilter = when (tipe) {
            FilterTipe.TUJUH_HARI -> {
                val batasWaktu = getDaftarTanggalMundur(7)
                semua.filter { batasWaktu.contains(it.tanggal) && isLayakMasukRiwayat(it) }
            }
            FilterTipe.TIGA_PULUH_HARI -> {
                val batasWaktu = getDaftarTanggalMundur(30)
                semua.filter { batasWaktu.contains(it.tanggal) && isLayakMasukRiwayat(it) }
            }
            FilterTipe.TANGGAL_SPESIFIK -> {
                semua.filter { it.tanggal == tanggal && isLayakMasukRiwayat(it) }
            }
        }

        _uiState.update { it.copy(jadwalFilter = hasilFilter) }
    }

    // Helper bikin list string tanggal mundur dari hari ini
    private fun getDaftarTanggalMundur(jumlahHari: Int): List<String> {
        val list = mutableListOf<String>()
        val cal = Calendar.getInstance()
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        for (i in 0 until jumlahHari) {
            list.add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return list
    }
}