#include <WiFi.h>
#include <Firebase_ESP_Client.h>
#include <Wire.h>
#include <U8g2lib.h>
#include <time.h>

#define WIFI_SSID     "ghina"
#define WIFI_PASSWORD "ghina123"

#define FIREBASE_HOST "medbox-b7194-default-rtdb.asia-southeast1.firebasedatabase.app"
#define FIREBASE_AUTH "QPPirlejdRrXHXrqgQH3cP22XALm6RlfToxO2V2c"
#define USER_ID       "vb3mfuQGsIhzDt629aRKqD2v6uI3"

#define BUZZER_PIN 17
const int REED_PINS[6] = {27, 25, 32, 26, 23, 19};

U8G2_SH1106_128X64_NONAME_F_HW_I2C oled(
U8G2_R0,
U8X8_PIN_NONE
);

FirebaseData fbdo;
FirebaseAuth auth;
FirebaseConfig config;

bool isWaktuObat = false;
String activeDocId = "";
int activeKotak = 0;
String activeNamaObat = "";
int activeWaktuIndex = 0; // Menandai waktu ke berapa yang sedang berbunyi

unsigned long previousMillis = 0;
const long interval = 10000;


// ================= OLED =================

void oledShowDua(String baris1, String baris2){
oled.clearBuffer();
oled.setFont(u8g2_font_6x10_tf);
oled.drawStr(0,14,baris1.c_str());
oled.drawStr(0,30,baris2.c_str());
oled.sendBuffer();
}

void oledShowAlarm(String namaObat, int kotak){
if(namaObat.length()>20){
namaObat = namaObat.substring(0,20);
}
String baris2 = "BUKA KOTAK: " + String(kotak);
oled.clearBuffer();
oled.setFont(u8g2_font_6x10_tf);
oled.drawStr(0,12,"== MINUM OBAT ==");
oled.drawStr(0, 28, ("Obat: "+namaObat).c_str());
oled.drawStr(0, 44, baris2.c_str());
oled.sendBuffer();
}

void oledShowJam(String jam){
oled.clearBuffer();
oled.setFont(u8g2_font_6x10_tf);
oled.drawStr(0, 14, ("Jam: "+jam+" WIB").c_str());
oled.drawStr(0, 30, "MedBox Standby");
oled.sendBuffer();
}

// ================= WAKTU =================

String getCurrentDate(){
struct tm timeinfo;
if(!getLocalTime(&timeinfo))
return "";
char buf[15];
strftime(buf, sizeof(buf), "%d-%m-%Y", &timeinfo);
return String(buf);
}

String getCurrentTime(){
struct tm timeinfo;
if(!getLocalTime(&timeinfo))
return "";
char buf[6];
strftime(buf, sizeof(buf), "%H:%M", &timeinfo);
return String(buf);
}


// ================= SETUP =================

void setup(){
Serial.begin(115200);
for(int i=0;i<6;i++){
pinMode(REED_PINS[i], INPUT_PULLUP);
}
pinMode(BUZZER_PIN, OUTPUT);

    // OLED
    Wire.begin(21,22);
    oled.begin();
    oledShowDua("Menghubungkan...", "");

    // WIFI
    WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
    while(WiFi.status()!=WL_CONNECTED){
        delay(500);
        Serial.print(".");
    }
    Serial.println("\nWiFi Connected!");
    oledShowDua("WiFi OK!", WiFi.localIP().toString());

    // NTP
    configTime(7*3600, 0, "pool.ntp.org", "time.nist.gov");

    // FIREBASE
    config.database_url = FIREBASE_HOST;
    config.signer.tokens.legacy_token = FIREBASE_AUTH;
    Firebase.begin(&config, &auth);
    Firebase.reconnectWiFi(true);

    delay(2000);
    oled.clearBuffer();
    oled.sendBuffer();
}


// ================= LOOP =================

void loop(){
String currentTime = getCurrentTime();
String currentDate = getCurrentDate();
unsigned long currentMillis = millis();

    if(!isWaktuObat && currentMillis - previousMillis >= interval){
        previousMillis = currentMillis;
        Serial.println("Cek DB... Tgl: " + currentDate + " Jam: " + currentTime);

        String path = "/jadwal/" + String(USER_ID);

        if(Firebase.RTDB.getJSON(&fbdo, path)){
            FirebaseJson json = fbdo.to<FirebaseJson>();
            size_t len = json.iteratorBegin();

            for(size_t i = 0; i < len; i++){
                int type;
                String docId, docData;
                json.iteratorGet(i, type, docId, docData);

                FirebaseJsonData w1, w2, w3, statusUtama;
                FirebaseJsonData sw1, sw2, sw3;
                FirebaseJsonData namaObatData, kotakData, tanggalData;

                json.get(statusUtama, docId + "/status");
                json.get(w1, docId + "/waktu1");
                json.get(w2, docId + "/waktu2");
                json.get(w3, docId + "/waktu3");
                
                // Ambil status per waktu yang kita buat di Android
                json.get(sw1, docId + "/statusWaktu1");
                json.get(sw2, docId + "/statusWaktu2");
                json.get(sw3, docId + "/statusWaktu3");

                json.get(namaObatData, docId + "/namaObat");
                json.get(kotakData, docId + "/kotak");
                json.get(tanggalData, docId + "/tanggal");

                // Filter: Harus tanggal hari ini dan status utama "pending"
                if(tanggalData.stringValue == currentDate && statusUtama.stringValue == "pending"){
                    int matchIndex = 0;

                    // Cek waktu 1
                    if(w1.stringValue == currentTime && sw1.stringValue == "pending") matchIndex = 1;
                    // Cek waktu 2 (hanya jika ada)
                    else if(w2.stringValue != "" && w2.stringValue == currentTime && sw2.stringValue == "pending") matchIndex = 2;
                    // Cek waktu 3 (hanya jika ada)
                    else if(w3.stringValue != "" && w3.stringValue == currentTime && sw3.stringValue == "pending") matchIndex = 3;

                    if(matchIndex > 0){
                        isWaktuObat = true;
                        activeDocId = docId;
                        activeKotak = kotakData.intValue;
                        activeNamaObat = namaObatData.stringValue;
                        activeWaktuIndex = matchIndex;

                        Serial.println("ALARM AKTIF! Waktu ke-" + String(activeWaktuIndex));
                        break;
                    }
                }
            }
            json.iteratorEnd();
        }
    }

    if(isWaktuObat){
        // Buzzer ON
        tone(BUZZER_PIN, 1000);
        oledShowAlarm(activeNamaObat, activeKotak);

        int sensorState = digitalRead(REED_PINS[activeKotak - 1]);

        if(sensorState == HIGH){
            noTone(BUZZER_PIN);
            Serial.println("Kotak dibuka - Matikan Alarm");

            // Update statusWaktuX yang spesifik ke "selesai"
            String updatePath = "/jadwal/" + String(USER_ID) + "/" + 
                                activeDocId + "/statusWaktu" + String(activeWaktuIndex);

            if(Firebase.RTDB.setString(&fbdo, updatePath, "selesai")){
                Serial.println("Update Berhasil: statusWaktu" + String(activeWaktuIndex));
            }

            oledShowDua("Obat Diambil!", "Terima kasih :)");
            delay(3000);
            isWaktuObat = false;
        }

    } else {
        noTone(BUZZER_PIN);
        if(currentTime == ""){
            oledShowDua("Sync Time...", "");
        } else {
            oledShowJam(currentTime);
        }
    }

    delay(200);
}