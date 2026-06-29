package com.ghinachaniago0096.medbox.ui.screen.detailobat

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

data class DetailUiState(
    val obat       : Obat?  = null,
    val durasiHari : Int    = 0,   // ── TAMBAHAN: total hari konsumsi
    val isLoading  : Boolean = true
)

class DetailObatViewModel : ViewModel() {
    private val rtdb = Firebase.database.reference
    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    fun fetchDetailObat(userId: String, namaObat: String) {
        _uiState.update { it.copy(isLoading = true) }

        rtdb.child("jadwal").child(userId)
            .orderByChild("namaObat").equalTo(namaObat)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (snapshot.exists()) {
                        // Hitung durasi = jumlah node dengan nama obat yang sama
                        // karena AddObatViewModel bikin 1 node per hari
                        val durasiHari = snapshot.childrenCount.toInt()

                        val child = snapshot.children.first()
                        try {
                            val dataObat = Obat(
                                id          = child.child("id").getValue(String::class.java) ?: "",
                                userId      = child.child("userId").getValue(String::class.java) ?: userId,
                                namaObat    = child.child("namaObat").getValue(String::class.java) ?: "",
                                kotakNo     = child.child("kotak").getValue(Int::class.java) ?: 1,
                                dosis       = child.child("dosis").getValue(String::class.java) ?: "",
                                aturanMinum = child.child("aturanMinum").getValue(String::class.java) ?: "",
                                frekuensi   = child.child("frekuensi").getValue(Int::class.java) ?: 1,
                                waktu1      = child.child("waktu1").getValue(String::class.java) ?: "",
                                waktu2      = child.child("waktu2").getValue(String::class.java) ?: "",
                                waktu3      = child.child("waktu3").getValue(String::class.java) ?: ""
                            )
                            _uiState.update { it.copy(
                                obat       = dataObat,
                                durasiHari = durasiHari,
                                isLoading  = false
                            )}
                        } catch (e: Exception) {
                            Log.e("DetailObat", "Gagal parse data", e)
                            _uiState.update { it.copy(isLoading = false) }
                        }
                    } else {
                        _uiState.update { it.copy(isLoading = false) }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    Log.e("DetailObat", "Error database", error.toException())
                    _uiState.update { it.copy(isLoading = false) }
                }
            })
    }
}