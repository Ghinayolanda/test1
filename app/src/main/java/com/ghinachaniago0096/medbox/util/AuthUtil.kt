package com.ghinachaniago0096.medbox.util

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn

object AuthUtil {

    /**
     * Menghasilkan StateFlow yang mendeteksi perubahan status login.
     * Nilai null  = pengguna belum login.
     * Nilai !null = pengguna sedang login (FirebaseUser).
     */
    fun getUserFlow(scope: CoroutineScope) = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        Firebase.auth.addAuthStateListener(listener)
        awaitClose { Firebase.auth.removeAuthStateListener(listener) }
    }.stateIn(
        scope        = scope,
        started      = SharingStarted.WhileSubscribed(),
        initialValue = Firebase.auth.currentUser
    )
}
