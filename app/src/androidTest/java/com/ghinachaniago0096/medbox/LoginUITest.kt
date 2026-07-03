package com.ghinachaniago0096.medbox

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.google.firebase.auth.FirebaseAuth
import org.junit.Rule
import org.junit.Test

class LoginUITest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun loginTest() {
        // Jika sedang login, logout agar bisa menguji form login
        if (FirebaseAuth.getInstance().currentUser != null) {
            FirebaseAuth.getInstance().signOut()
        }

        // Tunggu layar login tampil
        composeTestRule.onNodeWithText("MedBox").assertIsDisplayed()

        composeTestRule.onNodeWithText("Email Pasien").performTextInput("pasien@maedbox.com")
        composeTestRule.onNodeWithText("Kata Sandi").performTextInput("123456")
        composeTestRule.onNodeWithText("Masuk").performClick()

        // Verifikasi transisi ke Dashboard
        composeTestRule.waitUntil(30000) {
            composeTestRule.onAllNodesWithText("Daftar Obat").fetchSemanticsNodes().isNotEmpty()
        }
        
        composeTestRule.onNodeWithText("Daftar Obat").assertIsDisplayed()
    }
}
