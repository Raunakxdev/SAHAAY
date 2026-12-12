# SAHAAY Firebase Cloud Messaging setup

## What this integration does

1. The Android app obtains an FCM registration token.
2. After backend login, the app registers the token with `POST /api/v1/notifications/fcm-token` using its existing JWT.
3. Box 2 sends a hardware alert to `POST /api/v1/gateway/alerts` using the gateway API key.
4. The backend resolves the gateway's registered owner, persists the alert, and sends an FCM notification to that owner's registered Android devices.

## Firebase Admin credentials

The Android `app/google-services.json` belongs to the Firebase project configured in this app. The backend separately requires a Firebase Admin service-account credential. Create/download a service-account JSON for the same Firebase project in Firebase Console / Project settings / Service accounts. Keep the JSON private and do not commit it.

For local development, base64-encode the JSON and set `FIREBASE_SERVICE_ACCOUNT_BASE64` in `backend/.env`. For a hosted backend, add the same value as a secret environment variable in the hosting provider. Never put this service-account JSON or its private key in Android code, firmware, Git, or a public ZIP.

## Install backend dependency and migrate database

From the `backend` directory:

```bash
npm install
```

Apply the new migration after the existing migrations:

```bash
psql "$DATABASE_URL" -f ../database/migrations/005_fcm_tokens.sql
```

Restart the backend. If Firebase Admin credentials are not configured, the backend still starts but logs that push delivery is disabled.

## Register a gateway

Sign in to the Android app against the backend, then register the gateway under the same account. The `gateway_id` sent by Box 2 must match the registered gateway. This associates hardware alerts with the user's FCM tokens.

## Register an Android token

After signing in, the app automatically uploads its FCM token using the existing JWT. The token endpoint accepts `{ "token": "...", "platform": "ANDROID" }`.

## Test push delivery

With the app installed, notifications allowed, a backend user signed in, and Firebase Admin credentials configured, send:

```http
POST /api/v1/notifications/test-push
Authorization: Bearer <user JWT>
```

A successful response reports delivered and failed token counts. The endpoint does not reveal registration tokens.

## Hardware alert contract

Box 2 must send a JSON object to `POST /api/v1/gateway/alerts` with header `X-Gateway-API-Key` and fields:

```json
{
  "alert_id": "BOX1-ALERT-UNIQUE-ID",
  "device_id": "SAHAAY-BOX1-ESP32",
  "gateway_id": "SAHAAY-GATEWAY-01",
  "alert_type": "LANDSLIDE",
  "message": "Landslide movement detected",
  "source": "hardware",
  "status": "RECEIVED",
  "region_name": "Himalayan Mesh Sector"
}
```

Supported `alert_type` values include `LANDSLIDE`, `FLOOD`, and `FIRE`. The alert is only routed to a user after that gateway is registered to that user. Do not send an alert for MQ135 air-quality readings as if they prove a fire; MQ135 is not a dedicated fire detector.

## Hosting

Deploy the Node.js backend and PostgreSQL database to a reachable cloud host. Set `DATABASE_URL`, `JWT_SECRET`, `GATEWAY_API_KEY`, and `FIREBASE_SERVICE_ACCOUNT_BASE64` as host secrets. Use HTTPS for the public API. Update the Android app's backend server URL and the Box 2 API URL to the hosted HTTPS endpoint (ESP32 firmware must support TLS before using an `https://` endpoint). The backend no longer depends on your Mac once hosted.
