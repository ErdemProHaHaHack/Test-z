const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_1";
const BOB_UID = "bob_teacher_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("quizzes").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("students").doc("s1").set({
      userId: ALICE_UID,
      name: "Ali",
      classGroup: "9A",
      avatarColor: "cyan",
      callCount: 0,
      totalScore: 0,
      bestScore: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete quizzes matching Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const quizRef = aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("quiz_1");

  await assertSucceeds(
    quizRef.set({
      userId: ALICE_UID,
      title: "Fen Bilimleri Testi",
      category: "Fen",
      difficulty: "orta",
      rawJson: JSON.stringify({ title: "Fen", questions: [] }),
      questionCount: 5,
      timePerQuestion: 20,
      source: "gemini",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").get());

  await assertSucceeds(
    quizRef.update({
      title: "Fen Bilimleri Final",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & future timestamp & cross-user read
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("quiz_bad").set({
      id: "quiz_bad",
      userId: ALICE_UID,
      title: "Invalid",
      category: "Genel",
      difficulty: "kolay",
      rawJson: "{}",
      questionCount: 1,
      timePerQuestion: 15,
      source: "import",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    quizRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("quiz_future").set({
      userId: ALICE_UID,
      title: "Future",
      category: "Fen",
      difficulty: "zor",
      rawJson: "{}",
      questionCount: 1,
      timePerQuestion: 15,
      source: "import",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("quiz_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quizzes").get());
  await assertSucceeds(quizRef.delete());
});

test("Student roster ownership and MatchRecord immutability are enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  const studentRef = aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("st_1");
  await assertSucceeds(
    studentRef.set({
      userId: ALICE_UID,
      name: "Zeynep Yılmaz",
      classGroup: "10-B",
      avatarColor: "coral",
      callCount: 0,
      totalScore: 0,
      bestScore: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    studentRef.update({
      callCount: 1,
      totalScore: 450,
      bestScore: 450,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const matchRef = aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1");
  await assertSucceeds(
    matchRef.set({
      userId: ALICE_UID,
      quizTitle: "Tarih Testi",
      studentName: "Zeynep Yılmaz",
      score: 450,
      correctCount: 4,
      totalQuestions: 5,
      livesRemaining: 2,
      maxStreak: 3,
      mode: "sinif",
      createdAt: created,
    })
  );

  // Match records are immutable
  await assertFails(matchRef.update({ score: 9999 }));
  // Invalid livesRemaining > 3 rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_bad").set({
      userId: ALICE_UID,
      quizTitle: "Tarih",
      studentName: "Ali",
      score: 100,
      correctCount: 1,
      totalQuestions: 5,
      livesRemaining: 5,
      maxStreak: 1,
      mode: "bireysel",
      createdAt: created,
    })
  );
});
