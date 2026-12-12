SAHAAY FCM PATCH — APPLY TO THE PROJECT ROOT

This patch modifies the existing SAHAAY project. It is not a replacement project.

1. Make a backup of your existing project folder.
2. Extract this ZIP into the ROOT of the SAHAAY project (the folder that contains app/, backend/, database/, and gradle/). Allow files to merge/overwrite.
3. Do NOT copy any .env file from another machine, and do not put Firebase service-account credentials in this patch.
4. In Terminal, enter the backend directory and run:

   npm install

   This installs firebase-admin and refreshes package-lock.json to match package.json.
5. Apply database/migrations/005_fcm_tokens.sql after migrations 001–004.
6. Configure FIREBASE_SERVICE_ACCOUNT_BASE64 as a private environment secret in backend/.env for local testing, or in your hosting provider's secret settings. Use a service-account JSON from the SAME Firebase project as app/google-services.json. Never share or commit it.
7. Restart the backend and follow documentation/fcm_setup.md.

Backend verification performed in the patch workspace: JavaScript syntax checks passed; existing backend tests passed (2/2). Android compilation and live FCM delivery have NOT yet been verified in this environment.
