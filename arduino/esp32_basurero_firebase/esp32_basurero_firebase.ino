#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <HTTPClient.h>
#include <time.h>
#include <ArduinoJson.h>
#include <ESP32Servo.h>
#include <Preferences.h>

// ==========================
// WIFI 2.4G Y FIREBASE
// ==========================
#include "secrets.h"

// === PARA OBTENER FECHA y HORA DESDE INTERNET (Chile UTC-3) ===
const char* ntpServer = "pool.ntp.org";
const long  gmtOffset_sec      = -3 * 3600;
const int   daylightOffset_sec = 0;

// ==========================
// PINES DE TU CIRCUITO
// ==========================
const int pinServo = 25;

const int ledRojo = 26;
const int ledVerde = 27;

const int boton = 14;

const int trig = 33;
const int echo = 32;

// ==========================
// SERVO Y CONFIGURACION
// ==========================
Servo servo1;
Preferences preferences;

const int distanciaActivacion = 15;
const int anguloCerrado = 0;
const int anguloAbierto = 90;

unsigned long tiempoAnteriorComando = 0;
unsigned long tiempoReintentoWiFi = 0;
const unsigned long INTERVALO_COMANDO_MS = 3000;
const unsigned long INTERVALO_REINTENTO_WIFI_MS = 5000;
const int MAX_PENDIENTES = 30;

bool abiertoPorApp = false;
bool wifiEstabaConectado = false;
bool ntpConfigurado = false;

volatile bool botonPendiente = false;
volatile unsigned long ultimaInterrupcionBoton = 0;

void IRAM_ATTR detectarBotonISR() {
  unsigned long ahora = millis();
  if (ahora - ultimaInterrupcionBoton > 200) {
    botonPendiente = true;
    ultimaInterrupcionBoton = ahora;
  }
}

// ==========================
// RECONEXION AUTOMATICA WIFI
// ==========================
void conectarWiFi(int timeoutMs = 8000) {
  if (WiFi.status() == WL_CONNECTED) return;

  Serial.print("Conectando a WiFi");
  WiFi.mode(WIFI_STA);
  WiFi.begin(ssid.c_str(), password.c_str());

  unsigned long inicio = millis();
  while (WiFi.status() != WL_CONNECTED && (millis() - inicio < (unsigned long)timeoutMs)) {
    delay(400);
    Serial.print(".");
  }

  Serial.println();
  if (WiFi.status() == WL_CONNECTED) {
    wifiEstabaConectado = true;
    Serial.println("Conectado a Wi-Fi!");
    Serial.print("Dirección IP: ");
    Serial.println(WiFi.localIP());

    if (!ntpConfigurado) {
      configTime(gmtOffset_sec, daylightOffset_sec, ntpServer);
      ntpConfigurado = true;
      delay(1000);
    }
    sincronizarPendientes();
  } else {
    Serial.println("Sin conexión WiFi (modo local + almacenamiento temporal activo)");
  }
}

// ==========================
// ALMACENAMIENTO TEMPORAL EN MEMORIA FLASH (NVS)
// ==========================
void guardarTemporalmente(String descripcion, int distanciaCm, String fecha, String hora) {
  preferences.begin("basurero_buf", false);
  int count = preferences.getInt("count", 0);

  if (count >= MAX_PENDIENTES) {
    Serial.println("Buffer temporal lleno (" + String(count) + " de " + String(MAX_PENDIENTES) + " registros).");
    preferences.end();
    return;
  }

  String descTemporal = descripcion;
  if (!descTemporal.endsWith("[Offline]")) {
    descTemporal += " [Offline]";
  }

  String idx = String(count);
  preferences.putString(("d_" + idx).c_str(), descTemporal);
  preferences.putInt(("cm_" + idx).c_str(), distanciaCm);
  preferences.putString(("f_" + idx).c_str(), fecha);
  preferences.putString(("h_" + idx).c_str(), hora);
  preferences.putInt("count", count + 1);
  preferences.end();

  Serial.println("Sin red -> Guardado en almacenamiento temporal (" + String(count + 1) + " de " + String(MAX_PENDIENTES) + ")");
}

void sincronizarPendientes() {
  if (WiFi.status() != WL_CONNECTED) return;

  preferences.begin("basurero_buf", false);
  int count = preferences.getInt("count", 0);

  if (count == 0) {
    preferences.end();
    return;
  }

  Serial.println(">>> RECONEXION DETECTADA: Sincronizando " + String(count) + " registro(s) temporal(es) <<<");

  int enviados = 0;
  int ultimoDist = 0;
  for (int i = 0; i < count; i++) {
    String idx = String(i);
    String desc = preferences.getString(("d_" + idx).c_str(), "");
    int dist = preferences.getInt(("cm_" + idx).c_str(), 0);
    String fecha = preferences.getString(("f_" + idx).c_str(), "00-00-0000");
    String hora = preferences.getString(("h_" + idx).c_str(), "00:00:00");

    if (fecha == "00-00-0000") {
      obtenerFechaHora(fecha, hora);
    }

    if (enviarHttpPostDatos(desc, dist, fecha, hora)) {
      enviados++;
      ultimoDist = dist;
    } else {
      // Si vuelve a caer la red a mitad de sincronización, conservar los restantes
      int restantes = count - i;
      for (int j = 0; j < restantes; j++) {
        String src = String(i + j);
        String dst = String(j);
        preferences.putString(("d_" + dst).c_str(), preferences.getString(("d_" + src).c_str(), ""));
        preferences.putInt(("cm_" + dst).c_str(), preferences.getInt(("cm_" + src).c_str(), 0));
        preferences.putString(("f_" + dst).c_str(), preferences.getString(("f_" + src).c_str(), ""));
        preferences.putString(("h_" + dst).c_str(), preferences.getString(("h_" + src).c_str(), ""));
      }
      preferences.putInt("count", restantes);
      preferences.end();
      Serial.println("Sincronizacion pausada; quedan " + String(restantes) + " pendientes.");
      return;
    }
  }

  preferences.clear();
  preferences.end();
  actualizarEstadoFirebase(ultimoDist, "Cerrada");
  Serial.println(">>> Sincronizacion completa (" + String(enviados) + " registros subidos a Firebase) <<<");
}

// ==========================
// SETUP
// ==========================
void setup() {
  Serial.begin(115200);

  // SERVO
  servo1.attach(pinServo);
  servo1.write(anguloCerrado);

  // LEDS
  pinMode(ledRojo, OUTPUT);
  pinMode(ledVerde, OUTPUT);

  // BOTON (conectado entre GPIO14 y GND, con interrupcion instantanea)
  pinMode(boton, INPUT_PULLUP);
  attachInterrupt(digitalPinToInterrupt(boton), detectarBotonISR, FALLING);

  // SENSOR HC-SR04
  pinMode(trig, OUTPUT);
  pinMode(echo, INPUT);

  // ESTADO INICIAL
  digitalWrite(ledRojo, HIGH);
  digitalWrite(ledVerde, LOW);

  // Conexion inicial a WiFi + sincronizacion de pendientes si quedaron guardados
  conectarWiFi(8000);

  Serial.println("BASURERO LISTO");
  Serial.println("ESTADO: CERRADO");
}

// ==========================
// LOOP
// ==========================
void loop() {
  unsigned long ahora = millis();

  // Detectar pérdida de conexión y ejecutar reconexión automática
  if (WiFi.status() != WL_CONNECTED) {
    if (wifiEstabaConectado) {
      wifiEstabaConectado = false;
      Serial.println("!!! CONEXION WIFI PERDIDA - Activando almacenamiento temporal !!!");
    }
    if (ahora - tiempoReintentoWiFi >= INTERVALO_REINTENTO_WIFI_MS) {
      tiempoReintentoWiFi = ahora;
      Serial.println("Intentando reconexion automatica WiFi...");
      conectarWiFi(4000);
    }
  } else {
    if (!wifiEstabaConectado) {
      wifiEstabaConectado = true;
      Serial.println("Reconexion WiFi restaurada!");
      sincronizarPendientes();
    }
  }

  float distancia = medirDistancia();
  int distanciaInt = (int)distancia;

  bool sensorAcciona = (distancia > 0 && distancia <= distanciaActivacion);
  bool botonPresionado = (digitalRead(boton) == LOW) || botonPendiente;

  Serial.print("Distancia: ");
  Serial.print(distancia);
  Serial.println(" cm");

  // =====================================
  // PRIORIDAD 1: SENSOR (si el sensor acciona, el boton no acciona nada)
  // =====================================
  if (sensorAcciona) {
    botonPendiente = false;

    abrirBasurero();
    enviarDatosFirebase("Obstaculo Detectado", distanciaInt);
    actualizarEstadoFirebase(distanciaInt, "Abierta");

    // Mantener abierto 3 segundos
    delay(3000);

    cerrarBasurero();
    actualizarEstadoFirebase(distanciaInt, "Cerrada");

    // Evitar que se abra repetidamente mientras la mano siga cerca
    while (true) {
      distancia = medirDistancia();
      if (distancia > 20) {
        break;
      }
      delay(50);
    }
    botonPendiente = false;
  }
  // =====================================
  // PRIORIDAD 2: BOTON (funciona en todo momento cuando el sensor NO acciona)
  // =====================================
  else if (botonPresionado) {
    botonPendiente = false;
    Serial.println(">>> BOTON FISICO PRESIONADO <<<");

    abrirBasurero();
    enviarDatosFirebase("Apertura Manual (Boton)", distanciaInt);
    actualizarEstadoFirebase(distanciaInt, "Abierta");

    // Mantener abierto 3 segundos
    delay(3000);

    cerrarBasurero();
    actualizarEstadoFirebase(distanciaInt, "Cerrada");

    // Esperar a que suelte el boton
    while (digitalRead(boton) == LOW) {
      delay(50);
    }
    botonPendiente = false;
  }

  // Consultar comando remoto desde la App cada 3s
  if (WiFi.status() == WL_CONNECTED && (ahora - tiempoAnteriorComando >= INTERVALO_COMANDO_MS)) {
    tiempoAnteriorComando = ahora;
    consultarComandoApp(distanciaInt);
  }

  delay(50);
}

// ==========================
// OBTENER FECHA Y HORA NTP
// ==========================
void obtenerFechaHora(String &fechaOut, String &horaOut) {
  struct tm timeinfo;
  if (!getLocalTime(&timeinfo, 500)) {
    fechaOut = "00-00-0000";
    horaOut = "00:00:00";
  } else {
    char bufferFecha[20];
    char bufferHora[20];
    strftime(bufferFecha, sizeof(bufferFecha), "%d-%m-%Y", &timeinfo);
    strftime(bufferHora, sizeof(bufferHora), "%H:%M:%S", &timeinfo);
    fechaOut = String(bufferFecha);
    horaOut = String(bufferHora);
  }
}

// ==========================
// ENVIAR HTTP POST A FIREBASE (/Datos.json)
// ==========================
bool enviarHttpPostDatos(String descripcion, int distanciaCm, String fecha, String hora) {
  StaticJsonDocument<200> doc;
  doc["descripcion"] = descripcion;
  doc["distancia"] = distanciaCm;
  doc["fecha"] = fecha;
  doc["hora"] = hora;

  String jsonString;
  serializeJson(doc, jsonString);

  WiFiClientSecure client;
  client.setInsecure();
  HTTPClient http;
  http.setTimeout(3000);
  http.begin(client, firebaseDatosURL);
  http.addHeader("Content-Type", "application/json");

  int httpResponseCode = http.POST(jsonString);
  http.end();

  if (httpResponseCode > 0 && httpResponseCode < 300) {
    Serial.println("Datos enviados correctamente: " + String(httpResponseCode));
    Serial.println(jsonString);
    return true;
  } else {
    Serial.println("Error enviando: " + String(httpResponseCode));
    return false;
  }
}

void enviarDatosFirebase(String descripcion, int distanciaCm) {
  String fecha, hora;
  obtenerFechaHora(fecha, hora);

  if (WiFi.status() == WL_CONNECTED) {
    if (!enviarHttpPostDatos(descripcion, distanciaCm, fecha, hora)) {
      guardarTemporalmente(descripcion, distanciaCm, fecha, hora);
    }
  } else {
    guardarTemporalmente(descripcion, distanciaCm, fecha, hora);
  }
}

// ==========================
// ACTUALIZAR ESTADO EN FIREBASE (/Basurero.json)
// ==========================
void actualizarEstadoFirebase(int distanciaCm, String estadoTapa) {
  if (WiFi.status() == WL_CONNECTED) {
    StaticJsonDocument<200> doc;
    doc["ultimaDistancia"] = distanciaCm;
    doc["estadoTapa"] = estadoTapa;
    doc["tiempoApertura"] = "3s";

    String jsonString;
    serializeJson(doc, jsonString);

    WiFiClientSecure client;
    client.setInsecure();
    HTTPClient http;
    http.setTimeout(3000);
    http.begin(client, firebaseBasureroURL);
    http.addHeader("Content-Type", "application/json");
    http.PATCH(jsonString);
    http.end();
  }
}

// ==========================
// CONSULTAR COMANDO REMOTO DESDE LA APP
// ==========================
void consultarComandoApp(int distanciaActual) {
  if (WiFi.status() == WL_CONNECTED) {
    WiFiClientSecure client;
    client.setInsecure();
    HTTPClient http;
    http.setTimeout(3000);
    http.begin(client, firebaseComandoURL);
    int httpCode = http.GET();

    if (httpCode == 200) {
      String payload = http.getString();
      payload.trim();
      payload.replace("\"", "");

      if (payload == "ON" && !abiertoPorApp) {
        abiertoPorApp = true;
        abrirBasurero();
        actualizarEstadoFirebase(distanciaActual, "Abierta");
      } else if (payload == "OFF" && abiertoPorApp) {
        abiertoPorApp = false;
        cerrarBasurero();
        actualizarEstadoFirebase(distanciaActual, "Cerrada");
      }
    }
    http.end();
  }
}

// ==========================
// MEDIR DISTANCIA HC-SR04
// ==========================
float medirDistancia() {
  digitalWrite(trig, LOW);
  delayMicroseconds(2);
  digitalWrite(trig, HIGH);
  delayMicroseconds(10);
  digitalWrite(trig, LOW);

  long duracion = pulseIn(echo, HIGH, 30000);
  if (duracion == 0) {
    return 999;
  }
  return duracion * 0.0343 / 2;
}

// ==========================
// ABRIR BASURERO
// ==========================
void abrirBasurero() {
  Serial.println("BASURERO ABIERTO (LED Verde ON / LED Rojo OFF)");
  servo1.write(anguloAbierto);
  digitalWrite(ledRojo, LOW);
  digitalWrite(ledVerde, HIGH);
}

// ==========================
// CERRAR BASURERO
// ==========================
void cerrarBasurero() {
  Serial.println("BASURERO CERRADO (LED Rojo ON / LED Verde OFF)");
  servo1.write(anguloCerrado);
  digitalWrite(ledRojo, HIGH);
  digitalWrite(ledVerde, LOW);
}
