/* SAHAAY Box 1 — ESP32 sensor transmitter (LoRa 433 MHz)
 * IMPORTANT: confirm GPIO assignments with your physical wiring before flashing.
 * MQ135 AO MUST pass through a divider so ESP32 ADC pin stays <= 3.3V.
 */
#include <SPI.h>
#include <LoRa.h>

// ---- EDIT THESE PINS TO MATCH BOX 1 WIRING ----
#define LORA_SCK   18
#define LORA_MISO  19
#define LORA_MOSI  23
#define LORA_SS     5
#define LORA_RST   14
#define LORA_DIO0  26
#define TILT_PIN   27       // digital tilt switch input; not a degree sensor
#define SOIL_AO    34       // analog soil module output
#define RAIN_AO    32       // analog rain module output; calibrate to mm separately
#define MQ135_AO   35       // MQ135 AO through voltage divider
#define MQ135_DO   25       // optional DO; set -1 if not wired
#define DEVICE_ID "SAHAAY-BOX1-ESP32"
#define LORA_FREQ  433E6

unsigned long lastSend = 0;
const unsigned long SEND_INTERVAL_MS = 5000;

int readAdc(int pin) { return analogRead(pin); }

void setup() {
  Serial.begin(115200);
  pinMode(TILT_PIN, INPUT_PULLUP);
  if (MQ135_DO >= 0) pinMode(MQ135_DO, INPUT);
  analogReadResolution(12);
  analogSetPinAttenuation(SOIL_AO, ADC_11db);
  analogSetPinAttenuation(RAIN_AO, ADC_11db);
  analogSetPinAttenuation(MQ135_AO, ADC_11db);

  SPI.begin(LORA_SCK, LORA_MISO, LORA_MOSI, LORA_SS);
  LoRa.setPins(LORA_SS, LORA_RST, LORA_DIO0);
  if (!LoRa.begin(LORA_FREQ)) {
    Serial.println("LoRa init failed — check wiring/frequency");
    while (true) delay(1000);
  }
  LoRa.setSyncWord(0x34);
  Serial.println("SAHAAY Box 1 ready");
}

void loop() {
  if (millis() - lastSend < SEND_INTERVAL_MS) return;
  lastSend = millis();

  const int tiltTriggered = (digitalRead(TILT_PIN) == LOW) ? 1 : 0;
  const int soilRaw = readAdc(SOIL_AO);
  const int rainRaw = readAdc(RAIN_AO);
  const int mqRaw = readAdc(MQ135_AO);
  const float mqAdcVoltage = analogReadMilliVolts(MQ135_AO) / 1000.0f;
  const int mqDigitalAlarm = (MQ135_DO >= 0 && digitalRead(MQ135_DO) == LOW) ? 1 : 0;

  // Soil percentage and rainfall mm require calibration for your exact modules.
  // Until calibrated, send raw ADC values rather than fake engineering units.
  char packet[320];
  snprintf(packet, sizeof(packet),
    "{\"device_id\":\"%s\",\"sensor_kind\":\"SAHAAY_BOX1\",\"tilt_switch\":%d,\"soil_moisture_raw\":%d,\"rainfall_raw\":%d,\"mq135_raw_adc\":%d,\"mq135_voltage\":%.3f,\"mq135_digital_alarm\":%s,\"air_quality_status\":\"UNCALIBRATED\",\"air_quality_calibrated\":false,\"recorded_at_ms\":%lu}",
    DEVICE_ID, tiltTriggered, soilRaw, rainRaw, mqRaw, mqAdcVoltage,
    mqDigitalAlarm ? "true" : "false", millis());

  LoRa.beginPacket();
  LoRa.print(packet);
  LoRa.endPacket();
  Serial.println(packet);
}
