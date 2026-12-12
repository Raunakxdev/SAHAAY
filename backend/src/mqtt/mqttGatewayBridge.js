import mqtt from 'mqtt';

export function startMqttGatewayBridge({ brokerUrl, topicFilter, username, password, sahaayService }) {
  if (!brokerUrl) {
    return null;
  }

  const client = mqtt.connect(brokerUrl, {
    ...(username ? { username } : {}),
    ...(password ? { password } : {}),
    reconnectPeriod: 5000
  });

  client.on('connect', () => {
    const topics = [topicFilter, 'sahaay/+/sensors'];
    client.subscribe(topics, { qos: 1 }, (err) => {
      if (err) {
        console.error('[SAHAAY-MQTT] Subscription failed:', err.message);
      } else {
        console.log(`[SAHAAY-MQTT] Subscribed to ${topics.join(', ')}`);
      }
    });
  });

  client.on('message', async (topic, payloadBuffer) => {
    try {
      const parsed = JSON.parse(payloadBuffer.toString('utf8'));
      if (topic.endsWith('/sensors') || parsed?.reading_id) {
        await sahaayService.ingestSensorReading(parsed, null);
      } else {
        await sahaayService.ingestAlert(parsed, null);
      }
    } catch (err) {
      console.error('[SAHAAY-MQTT] Ignored invalid LoRa gateway message:', err.message);
    }
  });

  return client;
}
