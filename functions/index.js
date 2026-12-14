const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

/**
 * Grades an attempt on the server. The mobile client never submits a score or
 * receives correctOption; it submits only selected options keyed by questionId.
 */
exports.submitQuizAttempt = functions.https.onCall(async (data, context) => {
  // Resolve this only inside the deployed function. It lets source validation run
  // locally without a production database URL or service credentials.
  const db = admin.database();
  if (!context.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Please sign in first.");
  }

  const uid = context.auth.uid;
  const email = context.auth.token.email;
  const quizId = typeof data.quizId === "string" ? data.quizId : "";
  const answers = data.answers && typeof data.answers === "object" ? data.answers : {};
  if (!quizId) {
    throw new functions.https.HttpsError("invalid-argument", "quizId is required.");
  }

  const [profileSnapshot, quizSnapshot, questionsSnapshot] = await Promise.all([
    db.ref(`users/${uid}`).once("value"),
    db.ref(`quizzes/${quizId}`).once("value"),
    db.ref(`quizQuestions/${quizId}`).once("value")
  ]);

  const profile = profileSnapshot.val();
  const quiz = quizSnapshot.val();
  const questions = questionsSnapshot.val();
  if (!profile || profile.role !== "student") {
    throw new functions.https.HttpsError("permission-denied", "Only students can submit attempts.");
  }
  if (!quiz || !questions) {
    throw new functions.https.HttpsError("not-found", "Quiz questions are unavailable.");
  }

  const questionEntries = Object.entries(questions);
  if (questionEntries.length === 0) {
    throw new functions.https.HttpsError("failed-precondition", "Quiz has no questions.");
  }

  const resultRef = db.ref("results").push();
  const resultId = resultRef.key;
  const attemptRef = db.ref(`attempts/${uid}/${quizId}`);
  const attemptTransaction = await attemptRef.transaction(current => {
    if (current !== null) return;
    return { resultId, submittedAt: admin.database.ServerValue.TIMESTAMP };
  });
  if (!attemptTransaction.committed) {
    const previousAttempt = attemptTransaction.snapshot.val();
    const previousResultId = previousAttempt && previousAttempt.resultId;
    const previousResultSnapshot = previousResultId
      ? await db.ref(`results/${previousResultId}`).once("value")
      : null;
    const previousResult = previousResultSnapshot && previousResultSnapshot.val();
    if (previousResult) {
      return {
        resultId: previousResult.resultId,
        score: previousResult.score,
        total: previousResult.total,
        quizTitle: previousResult.quizTitle,
        alreadySubmitted: true
      };
    }
    throw new functions.https.HttpsError("already-exists", "A submission is already being processed. Please try again.");
  }

  let score = 0;
  for (const [questionId, question] of questionEntries) {
    const selected = Number(answers[questionId]);
    if (Number.isInteger(selected) && selected === question.correctOption) {
      score += 1;
    }
  }

  const result = {
    resultId,
    quizId,
    quizTitle: quiz.title || "Quiz",
    studentId: uid,
    studentName: profile.name || (email ? email.split("@")[0] : "Student"),
    studentEmail: email || profile.email || "",
    score,
    total: questionEntries.length,
    timestamp: admin.database.ServerValue.TIMESTAMP
  };

  try {
    await resultRef.set(result);
  } catch (error) {
    await attemptRef.transaction(current => current && current.resultId === resultId ? null : current);
    throw new functions.https.HttpsError("internal", "Could not save the result.");
  }

  return { resultId, score, total: questionEntries.length, quizTitle: result.quizTitle };
});
