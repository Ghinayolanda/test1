package com.ghinachaniago0096.medbox

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.google.firebase.auth.FirebaseAuth
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AddScheduleUITest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        // Reset status: Selalu mulai dari layar Login
        FirebaseAuth.getInstance().signOut()
    }

    @Test
    fun addObatTest() {
        composeTestRule.onNodeWithText("MedBox").assertIsDisplayed()

        composeTestRule.onNodeWithText("Email Pasien").performTextInput("pasien@medbox.com")
        composeTestRule.onNodeWithText("Kata Sandi").performTextInput("123456")

        composeTestRule.onNodeWithText("Masuk").assertIsEnabled().performClick()

        composeTestRule.waitUntil(30000) {
            composeTestRule.onAllNodesWithText("Daftar Obat").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithContentDescription("Tambah Obat").performClick()

        composeTestRule.onNodeWithText("Masukan nama obat").performTextInput("Paracetamol")

        composeTestRule.onNode(hasSetTextAction() and hasText("Paracetamol")).performImeAction()

        composeTestRule.onNodeWithContentDescription("Pilih Kotak").performClick()

        composeTestRule.onNode(hasText("Kotak 2") and !hasContentDescription("Pilih Kotak")).performClick()

        composeTestRule.onNodeWithText("Cth: 1 Tablet, 2 Kapsul").performTextInput("1 Tablet")
        composeTestRule.onNode(hasSetTextAction() and hasText("1 Tablet")).performImeAction()

        composeTestRule.onNodeWithText("Cth: sebelum makan").performTextInput("Sesudah Makan")
        composeTestRule.onNode(hasSetTextAction() and hasText("Sesudah Makan")).performImeAction()

        composeTestRule.onNodeWithText("7 Hari (Seminggu)").performClick()
        composeTestRule.onNodeWithText("3 Hari").performClick()

        composeTestRule.onNodeWithText("2x sehari").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Simpan").performScrollTo().performClick()

        composeTestRule.waitUntil(30000) {
            composeTestRule.onAllNodesWithText("Paracetamol").fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithText("Paracetamol").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 Tablet • Kotak Penyimpanan 2", substring = true).assertIsDisplayed()
    }
}
