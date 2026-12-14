# Provisioning Teacher Accounts

Public registration intentionally creates only `student` accounts. A role selected in an Android client cannot be trusted as an authorization decision.

Create teacher accounts through a trusted environment such as Firebase Admin SDK, the Firebase Authentication console plus the Realtime Database console, or an internal admin service. The database profile must use the same UID created in Firebase Authentication:

```json
{
  "uid": "FIREBASE_AUTH_UID",
  "name": "Teacher name",
  "email": "teacher@example.edu",
  "role": "teacher"
}
```

Write this object to `/users/FIREBASE_AUTH_UID`. Admin SDK and Firebase Console administration bypass client Realtime Database Rules; a normal app client cannot create or change a teacher role.

Before releasing, deploy the checked-in rules with:

```bash
firebase deploy --only database
```

## Direct grading without Blaze

This version calculates a student's score directly in the Android app and saves it to `/results`. It does not require Cloud Functions or the Blaze plan. The result key is `{studentUid}_{quizId}`, and the database rules allow only the first submission for that key.

Because the Android client must download `correctOption` to calculate the score, this mode is suitable only for a demo or classroom prototype: a determined user can inspect or alter the client data. Use a callable Cloud Function for authoritative, tamper-resistant grading in a production app.

Deploy only the Realtime Database rules:

```bash
firebase deploy --only database
```

Questions are stored in `/quizQuestions/{quizId}`. If the old database contains `/quizzes/{quizId}/questions`, migrate or delete that legacy child before deploying the current rules; the app does not use it.

The Android app now consistently uses lowercase database paths: `/users`, `/quizzes`, and `/results`. If an older test database used the former uppercase paths (`Users`, `Quizzes`, `Results`), migrate that data once before enabling the new rules.
