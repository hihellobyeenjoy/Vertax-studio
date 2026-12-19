# Vortex Studio — Deployment & Dual-APK Setup Guide

This project ships with a live, role-verified **Customer Marketplace + Admin Control Panel** built natively in **Kotlin + Jetpack Compose**, connected to your provisioned **Cloud Firestore** database and **Firebase Auth (Google Sign-In)**, plus server-side assets (`firestore.rules`, `storage.rules`, and `functions/`).

## 1. Provisioned Firebase Project Details
- **Project ID:** `gen-lang-client-0554642150`
- **Named Firestore Database ID:** `ai-studio-android-vortexst-5639602f-f201-462c-b8b3-64177ea00ad7`
- **App Package ID:** `com.aistudio.vortexmarket.kqzvnp`
- **Bootstrap Admin Email (verified email claim):** `mahirgamesacc@gmail.com`

## 2. Database & Security Rules
- `firebase-blueprint.json` documents the complete schema IR.
- `firestore.rules` enforces zero-trust isolation (owner-only orders & profiles, private admin notes, verified admin RBAC, strict bounds & immutable timestamps).
- Tested locally via `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`.

## 3. Enabling Optional Production Services (Firebase Console)
These services require manual enablement in the Firebase Console:

### A. Phone OTP Authentication (with India `+91` default)
1. Open **Firebase Console → Authentication → Sign-in method → Phone**.
2. Enable Phone sign-in, configure SMS regions, and register your release SHA-1 / SHA-256 keys under **Project Settings → Your Android App**.
3. Wire `PhoneAuthProvider.verifyPhoneNumber(...)` into `AuthScreen.kt` (alongside Google Sign-In) with a 60-second resend cooldown.
4. For testing without burning SMS quota, add test phone numbers in the console.

### B. Firebase Storage (Binary Attachment Uploads)
1. Open **Firebase Console → Storage → Get Started** (requires Blaze plan for higher limits).
2. Deploy `storage.rules`:
   ```bash
   firebase deploy --only storage
   ```
3. Add `implementation(libs.firebase.storage)` in `app/build.gradle.kts` and upload the `Uri` returned by the document picker in `PlaceOrderScreen.kt` to `orders/{uid}/{orderId}/{fileName}`.

### C. Push Notifications (FCM) & Cloud Functions
1. Upgrade the Firebase project to the **Blaze (pay-as-you-go)** plan to deploy Cloud Functions.
2. Install dependencies and deploy:
   ```bash
   cd functions && npm install
   cd ..
   firebase deploy --only functions
   ```
3. Add `firebase-messaging` to the Android app, save each user's token to `/users/{uid}.fcmToken`, subscribe admins to topic `"admins"`, subscribe customers to topic `"all_users"`, and create notification channels matching `vortex_new_order`, `vortex_order_confirmed`, `vortex_order_rejected`, `vortex_order_progress`, `vortex_order_completed`, and `vortex_support_message` with custom `.mp3`/`.wav` files in `res/raw/`.

### D. Firebase App Check
1. Open **Firebase Console → App Check** and register the Android app with **Play Integrity** for production release builds.

## 4. Adding Additional Admin Accounts (Multi-Admin RBAC)
1. Have the team member sign in once to get their Firebase Auth `UID`.
2. In **Firestore → `admins` collection**, create a document with Document ID = `<UID>`:
   ```json
   {
     "email": "teammate@yourdomain.com",
     "role": "ADMIN",
     "displayName": "Operations Manager",
     "createdAt": "<Server Timestamp>"
   }
   ```
   Roles supported: `SUPER_ADMIN`, `ADMIN`, `SUPPORT`.

## 5. Exporting Separate Customer & Admin APKs (`DigitalServicesUser` / `DigitalServicesAdmin`)
After exporting this project to Android Studio:
1. Create two Gradle product flavors inside `app/build.gradle.kts` (kept single-flavor here for AI Studio preview compatibility):
   ```kotlin
   flavorDimensions += "appType"
   productFlavors {
       create("customer") {
           dimension = "appType"
           applicationIdSuffix = ".customer"
           buildConfigField("boolean", "ADMIN_APP", "false")
           resValue("string", "app_name", "Vortex Studio")
       }
       create("admin") {
           dimension = "appType"
           applicationIdSuffix = ".admin"
           buildConfigField("boolean", "ADMIN_APP", "true")
           resValue("string", "app_name", "Vortex Admin")
       }
   }
   ```
2. Gate the startup screen on `BuildConfig.ADMIN_APP` (while keeping server-side Firestore RBAC active!).
3. Register **both** package IDs (`...customer` and `...admin`) in Firebase Project Settings and download the updated `google-services.json`.
4. Build both release APKs:
   ```bash
   ./gradlew assembleCustomerRelease assembleAdminRelease
   ```
