# Proyecto Basurero Inteligente (Android + ESP32 + Firebase)

Sistema IoT desarrollado en Android (Kotlin) e integrado con ESP32 (Arduino) y Firebase Realtime Database para monitoreo y control de un basurero inteligente.

## Entorno utilizado (Nota de respaldo — Android Studio)
Este proyecto fue desarrollado y compilado originalmente con:
- **IDE:** Android Studio `2026.2` (`AI-262.10968.63.2622.16730706`)
- **Android SDK:** `compileSdk 37` · `targetSdk 37` · `minSdk 33`
- **JVM / Java:** `JavaVersion.VERSION_11` (Gradle Wrapper incluido en `gradle/wrapper/`)
- **Firebase BOM:** `com.google.firebase:firebase-bom:34.2.0` (`firebase-database`, `firebase-analytics`)
- **Microcontrolador:** ESP32 (`arduino/esp32_basurero_firebase/esp32_basurero_firebase.ino`, NTP UTC-3, Servo pin 25)

## Estructura
- `app/` — Aplicación móvil Android (`cl.inacap.proyectobasurero`, Kotlin, SDK 33–37, Firebase Realtime Database).
- `arduino/esp32_basurero_firebase/` — Firmware para ESP32 con conexión Wi-Fi, control de servomotor, lectura de sensores y sincronización NTP/Firebase.

## Configuración previa antes de compilar
Las credenciales reales están excluidas del repositorio por seguridad:

1. **Android (`app/`):** copia `app/google-services.example.json` como `app/google-services.json` y reemplaza los valores con los de tu proyecto en Firebase Console.
2. **ESP32 (`arduino/esp32_basurero_firebase/`):** copia `secrets.example.h` como `secrets.h` y completa tu SSID/clave Wi-Fi y URLs de Firebase Realtime Database.
