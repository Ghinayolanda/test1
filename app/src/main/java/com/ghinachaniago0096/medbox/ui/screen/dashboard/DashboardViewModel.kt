package com.ghinachaniago0096.medbox.ui.screen.dashboard

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import com.google.firebase.Firebase
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.ValueEventListener
import com.google.firebase.database.database
import com.ghinachaniago0096.medbox.model.Obat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class DashboardViewModel : ViewModel() {

    private val rtdb = Firebase.database.reference
    private var uid: String = ""

    var data = mutableStateListOf<Obat>()
        private set

    // State untuk checklist manual (Hanya visual, tidak sinkron otomatis dari Firebase)
    var manualCheckedItems = mutableStateMapOf<String, Boolean>()
        private set

    private var valueEventListener: ValueEventListener? = null

    private fun getTanggalHariIni(): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun init(userId: String) {
        if (userId == uid) return
        uid = userId
        data.clear()

        valueEventListener?.let {
            rtdb.child("jadwal").child(uid).removeEventListener(it)
        }

        valueEventListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val tempList = mutableListOf<Obat>()
                val hariIni = getTanggalHariIni()

                for (child in snapshot.children) {
                    try {
                        val tanggal = child.child("tanggal")
                            .getValue(String::class.java) ?: ""
                        val status = child.child("status")
                            .getValue(String::class.java) ?: "pending"
                        val statusKonfirmasi = child.child("statusKonfirmasi")
                            .getValue(String::class.java) ?: "pending"

                        // Sembunyikan jika bukan hari ini ATAU sudah selesai dikonfirmasi
                        if (tanggal != hariIni || statusKonfirmasi == "selesai") continue

                        val obat = Obat(
                            id           = child.child("id").getValue(String::class.java)
                                ?: child.key ?: "",
                            userId       = child.child("userId").getValue(String::class.java)
                                ?: uid,
                            namaObat     = child.child("namaObat").getValue(String::class.java)
                                ?: "",
                            kotakNo      = child.child("kotak").getValue(Int::class.java) ?: 1,
                            dosis        = child.child("dosis").getValue(String::class.java)
                                ?: "",
                            aturanMinum  = child.child("aturanMinum").getValue(String::class.java)
                                ?: "",
                            frekuensi    = child.child("frekuensi").value.toString().toDoubleOrNull()?.toInt() ?: 1,
                            waktu1       = child.child("waktu1").getValue(String::class.java)
                                ?: "",
                            waktu2       = child.child("waktu2").getValue(String::class.java)
                                ?: "",
                            waktu3       = child.child("waktu3").getValue(String::class.java)
                                ?: "",
                            tanggal      = tanggal,
                            status       = status,
                            // ── Baca status per waktu ──
                            statusWaktu1 = child.child("statusWaktu1").getValue(String::class.java)
                                ?: "pending",
                            statusWaktu2 = child.child("statusWaktu2").getValue(String::class.java)
                                ?: "pending",
                            statusWaktu3 = child.child("statusWaktu3").getValue(String::class.java)
                                ?: "pending",
                            konfirmasi1 = child.child("konfirmasi1").getValue(String::class.java)
                                ?: "pending",
                            konfirmasi2 = child.child("konfirmasi2").getValue(String::class.java)
                                ?: "pending",
                            konfirmasi3 = child.child("konfirmasi3").getValue(String::class.java)
                                ?: "pending",
                            statusKonfirmasi = child.child("statusKonfirmasi").getValue(String::class.java)
                                ?: "pending"
                        )
                        tempList.add(obat)
                    } catch (e: Exception) {
                        Log.e("DashboardViewModel", "Error parse", e)
                    }
                }

                // Hapus distinctBy namaObat agar jika ada 2 obat berbeda (atau obat sama di jadwal berbeda) tetap muncul semua
                data.clear()
                data.addAll(tempList)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("DashboardViewModel", "Error: ", error.toException())
            }
        }

        rtdb.child("jadwal").child(uid).addValueEventListener(valueEventListener!!)
    }

    fun tandaiWaktu(userId: String, jadwalId: String, waktuIndex: Int) {
        val ref = rtdb.child("jadwal").child(userId).child(jadwalId)

        ref.get().addOnSuccessListener { snapshot ->
            if (!snapshot.exists()) return@addOnSuccessListener

            val frekuensi = snapshot.child("frekuensi").value.toString().toDoubleOrNull()?.toInt() ?: 1
            
            // Selalu set ke "selesai" (tidak jadi ada pilihan "tidak")
            val k1 = if (waktuIndex == 1) "selesai" else (snapshot.child("konfirmasi1").getValue(String::class.java) ?: "pending")
            val k2 = if (waktuIndex == 2) "selesai" else (snapshot.child("konfirmasi2").getValue(String::class.java) ?: "pending")
            val k3 = if (waktuIndex == 3) "selesai" else (snapshot.child("konfirmasi3").getValue(String::class.java) ?: "pending")

            val semuaTerisi = when (frekuensi) {
                1 -> k1 == "selesai"
                2 -> k1 == "selesai" && k2 == "selesai"
                3 -> k1 == "selesai" && k2 == "selesai" && k3 == "selesai"
                else -> false
            }

            val updates = mapOf(
                "konfirmasi$waktuIndex" to "selesai",
                "statusKonfirmasi" to if (semuaTerisi) "selesai" else "pending",
                // Sinkronkan dengan status IoT agar alarm berhenti
                "statusWaktu$waktuIndex" to "selesai",
                "status" to if (semuaTerisi) "selesai" else "pending"
            )

            ref.updateChildren(updates)
        }
    }

    fun deleteObat(namaObat: String) {
        rtdb.child("jadwal").child(uid).orderByChild("namaObat").equalTo(namaObat)
            .addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    for (child in snapshot.children) child.ref.removeValue()
                }
                override fun onCancelled(error: DatabaseError) {
                    Log.e("DashboardViewModel", "Gagal hapus", error.toException())
                }
            })
    }

    override fun onCleared() {
        valueEventListener?.let {
            rtdb.child("jadwal").child(uid).removeEventListener(it)
        }
        super.onCleared()
    }
}