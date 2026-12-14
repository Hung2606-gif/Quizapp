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

## Secure grading deployment

The app now uses a callable Cloud Function, `submitQuizAttempt`, to calculate the score and enforce one attempt per student/quiz. Deploy it together with the rules:

```bash
cd functions
npm install
cd ..
firebase deploy --only functions,database
```

Questions are split into `/quizQuestions/{quizId}` (includes `correctOption`, teacher-only) and `/examQuestions/{quizId}` (student-safe copy without the answer). If the old database contains `/quizzes/{quizId}/questions`, migrate or delete that legacy child before deploying the stricter rules; the new app does not use it.

The Android app now consistently uses lowercase database paths: `/users`, `/quizzes`, and `/results`. If an older test database used the former uppercase paths (`Users`, `Quizzes`, `Results`), migrate that data once before enabling the new rules.
