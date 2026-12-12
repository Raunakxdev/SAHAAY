export function createSmsGateway({ webhookUrl = '', apiKey = '' } = {}) {
  return {
    isConfigured() {
      return Boolean(webhookUrl);
    },

    async dispatchEmergencySms({ alert, recipients }) {
      if (!webhookUrl) {
        return {
          dispatched: false,
          reason: 'SMS_GATEWAY_WEBHOOK_URL not configured; rely on on-device Android SMS fallback.'
        };
      }
      const response = await fetch(webhookUrl, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(apiKey ? { Authorization: `Bearer ${apiKey}` } : {})
        },
        body: JSON.stringify({
          alert_id: alert.alert_id,
          alert_type: alert.alert_type,
          message: alert.message,
          recipients
        })
      });
      if (!response.ok) {
        throw new Error(`SMS webhook returned HTTP ${response.status}`);
      }
      return { dispatched: true };
    }
  };
}
