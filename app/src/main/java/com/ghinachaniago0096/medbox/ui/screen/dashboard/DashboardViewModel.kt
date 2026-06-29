package com.ghinachaniago0096.medbox.ui.screen.dashboard

import android.util.Log
import androidx.compose.runtime.mutableStateListOf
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

                        if (tanggal != hariIni) continue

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
                            frekuensi    = child.child("frekuensi").getValue(Int::class.java)
                                ?: 1,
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
                                ?: "pending"
                        )
                        tempList.add(obat)
                    } catch (e: Exception) {
                        Log.e("DashboardViewModel", "Error parse", e)
                    }
                }

                val distinctList = tempList.distinctBy { it.namaObat.lowercase() }
                data.clear()
                data.addAll(distinctList)
            }

            override fun onCancelled(error: DatabaseError) {
                Log.e("DashboardViewModel", "Error: ", error.toException())
            }
        }

        rtdb.child("jadwal").child(uid).addValueEventListener(valueEventListener!!)
    }

    // ── Tandai salah satu waktu sudah diminum ──
    fun tandaiWaktu(userId: String, jadwalId: String, waktuIndex: Int) {
        val fieldName = "statusWaktu$waktuIndex"
        val ref = rtdb.child("jadwal").child(userId).child(jadwalId)

        ref.child(fieldName).setValue("selesai")
            .addOnSuccessListener {
                // Cek apakah semua waktu sudah selesai
                // Kalau iya, update status utama jadi "selesai"
                ref.get().addOnSuccessListener { snapshot ->
                    val frekuensi = snapshot.child("frekuensi")
                        .getValue(Int::class.java) ?: 1
                    val sw1 = snapshot.child("statusWaktu1")
                        .getValue(String::class.java) ?: "pending"
                    val sw2 = snapshot.child("statusWaktu2")
                        .getValue(String::class.java) ?: "pending"
                    val sw3 = snapshot.child("statusWaktu3")
                        .getValue(String::class.java) ?: "pending"

                    val semuaSelesai = when (frekuensi) {
                        1 -> sw1 == "selesai"
                        2 -> sw1 == "selesai" && sw2 == "selesai"
                        3 -> sw1 == "selesai" && sw2 == "selesai" && sw3 == "selesai"
                        else -> false
                    }

                    if (semuaSelesai) {
                        ref.child("status").setValue("selesai")
                    }
                }
            }
            .addOnFailureListener {
                Log.e("DashboardViewModel", "Gagal update $fieldName", it)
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