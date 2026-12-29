+#include <Arduino.h>
#include <WiFi.h>
#include <DHT.h>
#include <ArduinoWebsockets.h>

using namespace websockets;

const char *WIFI_SSID = "YOUR_WIFI_NAME";
const char *WIFI_PASSWORD = "YOUR_WIFI_PASSWORD";
const char *WEBSOCKET_URL =
    "wss://crop-disease-detector-8nqt.onrender.com/sensor-stream";

// Leave empty to save readings without linking them to a registered detector.
// To link readings, set this to a MAC/device ID already registered on the server.
const char *DEVICE_ID = "";

constexpr uint8_t DHT_PIN = 4;
constexpr uint8_t DHT_TYPE = DHT22;
constexpr uint8_t SOIL_PIN = 34;
constexpr int SOIL_DRY_RAW = 3200;
constexpr int SOIL_WET_RAW = 1400;
constexpr unsigned long SEND_INTERVAL_MS = 10000;
constexpr unsigned long RECONNECT_INTERVAL_MS = 5000;

DHT dht(DHT_PIN, DHT_TYPE);
WebsocketsClient client;
unsigned long lastSentAt = 0;
unsigned long lastConnectAttemptAt = 0;
unsigned long lastWifiAttemptAt = 0;

void connectWebSocket() {
  if (WiFi.status() != WL_CONNECTED || client.available()) {
    return;
  }

  const unsigned long now = millis();
  if (now - lastConnectAttemptAt < RECONNECT_INTERVAL_MS) {
    return;
  }

  lastConnectAttemptAt = now;
  Serial.println("Connecting to sensor WebSocket...");
  if (client.connect(WEBSOCKET_URL)) {
    Serial.println("Sensor WebSocket connected.");
  } else {
    Serial.println("WebSocket connection failed; retrying.");
  }
}

float readSoilMoisturePercent() {
  const int raw = analogRead(SOIL_PIN);
  const float percent =
      100.0f * (SOIL_DRY_RAW - raw) / (SOIL_DRY_RAW - SOIL_WET_RAW);
  return constrain(percent, 0.0f, 100.0f);
}

void sendSensorReading() {
  const float temperature = dht.readTemperature();
  const float humidity = dht.readHumidity();

  if (isnan(temperature) || isnan(humidity)) {
    Serial.println("DHT read failed; skipping this sample.");
    return;
  }

  const float soilMoisture = readSoilMoisturePercent();
  char payload[192];

  if (DEVICE_ID[0] == '\0') {
    snprintf(payload, sizeof(payload),
             "{\"temperature\":%.1f,\"humidity\":%.1f,\"soilMoisture\":%.1f}",
             temperature, humidity, soilMoisture);
  } else {
    snprintf(payload, sizeof(payload),
             "{\"deviceId\":\"%s\",\"temperature\":%.1f,"
             "\"humidity\":%.1f,\"soilMoisture\":%.1f}",
             DEVICE_ID, temperature, humidity, soilMoisture);
  }

  if (client.send(payload)) {
    Serial.print("Sent: ");
    Serial.println(payload);
  } else {
    Serial.println("Send failed; reconnecting.");
    client.close();
  }
}

void setup() {
  Serial.begin(115200);
  dht.begin();
  analogReadResolution(12);
  pinMode(SOIL_PIN, INPUT);

  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  Serial.print("Connecting to Wi-Fi");
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
    Serial.print(".");
  }
  Serial.println();
  Serial.print("Wi-Fi connected. ESP32 IP: ");
  Serial.println(WiFi.localIP());

  connectWebSocket();
}

void loop() {
  if (WiFi.status() != WL_CONNECTED) {
    if (millis() - lastWifiAttemptAt >= RECONNECT_INTERVAL_MS) {
      lastWifiAttemptAt = millis();
      WiFi.reconnect();
    }
    delay(100);
    return;
  }

  connectWebSocket();
  if (client.available()) {
    client.poll();
  }

  const unsigned long now = millis();
  if (client.available() && now - lastSentAt >= SEND_INTERVAL_MS) {
    lastSentAt = now;
    sendSensorReading();
  }
  delay(10);
}
