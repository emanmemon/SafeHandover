# SafeHandover – Child Safety & Secure Handover (Android, Java, XML, Firebase)

Mbl App Dev project – Eman Habib (242201039), CS 5A.
One app, four role-based dashboards: **Parent, School Staff, Guardian, Admin**. Teal & white theme.

## 1. Firebase setup
1. Create a project at https://console.firebase.google.com
2. Add an Android app with package name **com.safehandover.app**
3. Download **google-services.json** and put it in the `app/` folder.
4. Enable: **Authentication → Email/Password** and **Cloud Firestore**. (Firebase Storage is NOT needed – guardian photos are stored as small compressed images inside Firestore, so the free Spark plan is enough.)
5. Firestore → Rules: paste `firestore.rules` → Publish.
6. (Optional) Google Maps: get a "Maps SDK for Android" key and put it in
   `app/src/main/res/values/strings.xml` (`google_maps_key`). Only the live-map screen needs it.
7. Open the folder in Android Studio, let Gradle sync, run.

## 2. Demo access codes (prototype)
When registering as **School Staff** use code `STAFF2026`; as **Admin** use `ADMIN2026`
(see `util/C.java`). In a real system staff/admin accounts would be created by the backend.

## 3. Demo flow
1. Register a Parent, a Guardian, a Staff and an Admin account (4 emulators / logout-login).
2. Admin: add a school. Parent: *Add Child* → *Authorize New Guardian* (guardian's email + photo).
3. Parent: *Create Pickup Request* (optionally tick location consent).
4. Staff: *Review Pickup Requests* → Approve.
5. Guardian: *My Authorized Pickups* → open request → *Generate QR / OTP* (valid 10 min, single use).
6. Staff: *Scan Guardian QR* (or open Approved Pickups and type the OTP), tick *photo matches*, *Confirm handover*.
7. Parent gets an alert. A wrong/expired/used code or photo mismatch blocks the handover and creates an incident.
8. Guardian: *Safety journey* → Start sharing; Parent: *Handover/Requests → Track journey*.
9. Admin: users, incidents, audit logs, reports.

## 4. Project structure
- `util/` – constants, Firebase helpers (audit, notifications), session, navigation, list adapter
- `*DashboardActivity` – four role dashboards (shared `BaseDashboardActivity`)
- `RecordListActivity` – one generic list screen (children, guardians, requests, history, alerts, users, logs...)
- `VerifyPickupActivity` – QR/OTP + photo verification inside a Firestore **transaction** (expiry + single use)
- `JourneyActivity` / `ParentJourneyActivity` – consent-based, time-limited location sharing
- `firestore.rules` – least-privilege security rules
- `functions/` – optional Cloud Function to send FCM push for notifications (needs Blaze plan)

## 5. Notes for viva / report
- Sensitive validation (OTP expiry, single-use, authorization still active) runs in a Firestore transaction
  and is protected by security rules. For production, move it to a Cloud Function.
- Location: opt-in per request by parent, visible status, auto-stops after 60 min, works while the screen is open.
- Data minimisation, audit logging (`auditLogs`), role-based access, limited retention (add TTL policy in Firestore).
- Academic prototype – does not replace school safeguarding policies or emergency services.
