const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_alice_01";
const STUDENT_B = "student_bob_02";
const ADMIN_UID = "admin_owner_99";
const DELEGATED_ADMIN_UID = "admin_teacher_07";
const BOOTSTRAP_ADMIN_EMAIL = "preetamking45@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validStudentProfile(uid, ts = pastDate()) {
  return {
    userId: uid,
    displayName: "Aarav Kulkarni",
    schoolName: "National Public High School, Bengaluru",
    studentClass: "Class 10 (SSLC)",
    academicYear: "2026-2027",
    medium: "English Medium",
    selectedFirstLang: "First Language English",
    selectedSecondLang: "Kannada",
    selectedThirdLang: "Hindi",
    targetPercent: 98,
    completedChaptersCount: 0,
    totalMockTests: 0,
    averageScorePercent: 0,
    studyStreakDays: 1,
    bonusPracticeUnlockedCount: 0,
    adNonBehavioral: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPaper(uploaderUid, status = "published", ts = pastDate()) {
  return {
    title: "SSLC 2027 Mathematics Model Paper 1",
    category: "model",
    subjectId: "mathematics",
    examYear: 2027,
    modelNumber: 1,
    sourceLabel: "official_kseab",
    status,
    pdfUrl: "https://kseab.karnataka.gov.in/sample-math-1.pdf",
    answerKeyText: "1. (B), 2. (A), 3. (C)",
    pageCount: 12,
    fileSizeKb: 840,
    uploadedBy: uploaderUid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validStudyMaterial(adminUid, status = "published", ts = pastDate()) {
  return {
    subjectId: "mathematics",
    chapterId: "math_ch04",
    chapterName: "Quadratic Equations",
    materialType: "two_mark",
    title: "Discriminant Nature of Roots",
    content: "Find the discriminant of 2x^2 - 4x + 3 = 0 and state the nature of its roots.",
    answer: "D = b^2 - 4ac = 16 - 24 = -8 < 0, hence no real roots.",
    marks: 2,
    status,
    updatedBy: adminUid,
    createdAt: ts,
    updatedAt: ts,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(STUDENT_A).get());
  await assertFails(db.collection("papers").where("status", "==", "published").get());
  await assertFails(db.collection("study_materials").where("status", "==", "published").get());
  await assertFails(db.collection("app_config").doc("languages").get());
  await assertFails(db.collection("admins").doc(ADMIN_UID).get());
  await assertFails(db.collection("users").doc(STUDENT_A).set(validStudentProfile(STUDENT_A)));
});

test("Student profile: owner CRUD works; cross-user PII, ghost fields, RBAC escalation & future timestamp rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  const created = pastDate(10000);

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).set(validStudentProfile(STUDENT_A, created))
  );

  // Owner read succeeds; list all users denied
  await assertSucceeds(aliceDb.collection("users").doc(STUDENT_A).get());
  await assertFails(aliceDb.collection("users").get());

  // Cross-user PII read & write denied
  await assertFails(bobDb.collection("users").doc(STUDENT_A).get());
  await assertFails(
    bobDb.collection("users").doc(STUDENT_A).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial profile edit
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).update({
      displayName: "Aarav K.",
      targetPercent: 100,
      adNonBehavioral: true,
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial study stats update
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).update({
      totalMockTests: 3,
      averageScorePercent: 86.5,
      bonusPracticeUnlockedCount: 1,
      updatedAt: pastDate(500),
    })
  );

  // Shadow update / RBAC privilege escalation denied
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      role: "admin",
      updatedAt: pastDate(200),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(STUDENT_B).set(validStudentProfile(STUDENT_B, futureDate()))
  );

  // Extra @DocumentId `id` field rejected
  await assertFails(
    bobDb.collection("users").doc(STUDENT_B).set({
      id: STUDENT_B,
      ...validStudentProfile(STUDENT_B),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofedDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: BOOTSTRAP_ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofedDb.collection("papers").doc("paper_spoof").set(validPaper("spoof_uid"))
  );
  await assertFails(
    spoofedDb.collection("admins").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: BOOTSTRAP_ADMIN_EMAIL,
      label: "Fake Admin",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Question papers: verified admin manages papers; students read only published with filtered query", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: BOOTSTRAP_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const ts = pastDate(8000);

  // Admin creates published and draft papers
  await assertSucceeds(adminDb.collection("papers").doc("math_m1_2027").set(validPaper(ADMIN_UID, "published", ts)));
  await assertSucceeds(adminDb.collection("papers").doc("math_m2_draft").set(validPaper(ADMIN_UID, "draft", ts)));

  // Reject non-HTTPS pdfUrl (cleartext HTTP / javascript:)
  await assertFails(
    adminDb.collection("papers").doc("bad_url").set({
      ...validPaper(ADMIN_UID, "published", ts),
      pdfUrl: "http://insecure.example.com/a.pdf",
    })
  );

  // Student cannot create, update, or delete papers
  await assertFails(studentDb.collection("papers").doc("student_paper").set(validPaper(STUDENT_A)));
  await assertFails(
    studentDb.collection("papers").doc("math_m1_2027").update({
      title: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(studentDb.collection("papers").doc("math_m1_2027").delete());

  // Student filtered query succeeds; unfiltered query fails (rules are not filters!)
  await assertSucceeds(studentDb.collection("papers").where("status", "==", "published").get());
  await assertFails(studentDb.collection("papers").get());

  // Student can get published, cannot get draft
  await assertSucceeds(studentDb.collection("papers").doc("math_m1_2027").get());
  await assertFails(studentDb.collection("papers").doc("math_m2_draft").get());

  // Admin partial update succeeds (preserving createdAt & uploadedBy)
  await assertSucceeds(
    adminDb.collection("papers").doc("math_m1_2027").update({
      title: "SSLC 2027 Mathematics Official Model Paper 1",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can delete paper
  await assertSucceeds(adminDb.collection("papers").doc("math_m2_draft").delete());
});

test("Delegated admin & study materials + language config", async () => {
  const bootstrapAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: BOOTSTRAP_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const teacherDb = testEnv.authenticatedContext(DELEGATED_ADMIN_UID).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const ts = pastDate(5000);

  // Teacher cannot self-register as admin
  await assertFails(
    teacherDb.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      uid: DELEGATED_ADMIN_UID,
      email: "teacher@school.edu",
      label: "Math Teacher",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bootstrap admin promotes teacher
  await assertSucceeds(
    bootstrapAdminDb.collection("admins").doc(DELEGATED_ADMIN_UID).set({
      uid: DELEGATED_ADMIN_UID,
      email: "teacher@school.edu",
      label: "Math Teacher",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Delegated admin can create study material & update app_config/languages
  await assertSucceeds(
    teacherDb.collection("study_materials").doc("mat_quad_01").set(validStudyMaterial(DELEGATED_ADMIN_UID, "published", ts))
  );
  await assertSucceeds(
    teacherDb.collection("app_config").doc("languages").set({
      enabledSubjectIds: ["first_lang_english", "kannada", "hindi", "mathematics", "science", "social_science"],
      firstLanguageLabel: "First Language English",
      secondLanguageLabel: "Kannada",
      thirdLanguageLabel: "Hindi",
      examDateEpochMillis: 1805500800000,
      updatedBy: DELEGATED_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student reads published study materials with filter & reads app_config doc
  await assertSucceeds(studentDb.collection("study_materials").where("status", "==", "published").get());
  await assertFails(studentDb.collection("study_materials").get());
  await assertSucceeds(studentDb.collection("app_config").doc("languages").get());
  await assertFails(studentDb.collection("app_config").get());
});

test("User subcollections: bookmarks, immutable test_attempts, timetable, chapter_progress", async () => {
  const aliceDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const bobDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  const ts = pastDate(4000);

  // Bookmarks
  await assertSucceeds(aliceDb.collection("users").doc(STUDENT_A).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(STUDENT_A).collection("bookmarks").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("bookmarks").doc("bm_1").set({
      userId: STUDENT_A,
      itemType: "question",
      itemId: "q_math_1",
      subjectId: "mathematics",
      title: "State Euclid's division lemma",
      subtitle: "Real Numbers • 1 Mark",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Test attempts (terminal state immutable)
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("test_attempts").doc("att_1").set({
      userId: STUDENT_A,
      testMode: "mock",
      subjectId: "mathematics",
      subjectName: "Mathematics",
      title: "Mathematics Mock Examination",
      totalQuestions: 10,
      correctCount: 8,
      incorrectCount: 1,
      unansweredCount: 1,
      scorePercent: 80,
      durationSeconds: 540,
      status: "completed",
      createdAt: ts,
    })
  );
  // Updating completed test attempt denied
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).collection("test_attempts").doc("att_1").update({
      correctCount: 10,
      scorePercent: 100,
    })
  );
  // Mismatched counts denied
  await assertFails(
    aliceDb.collection("users").doc(STUDENT_A).collection("test_attempts").doc("att_bad").set({
      userId: STUDENT_A,
      testMode: "mock",
      subjectId: "mathematics",
      subjectName: "Mathematics",
      title: "Tampered Exam",
      totalQuestions: 10,
      correctCount: 9,
      incorrectCount: 5,
      unansweredCount: 0,
      scorePercent: 90,
      durationSeconds: 100,
      status: "completed",
      createdAt: ts,
    })
  );

  // Timetable
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("timetable").doc("slot_1").set({
      userId: STUDENT_A,
      dayOfWeek: "Mon",
      timeLabel: "06:00 AM - 07:00 AM",
      subjectId: "mathematics",
      topic: "Quadratic Equations Practice",
      durationMinutes: 60,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("timetable").doc("slot_1").update({
      completed: true,
      updatedAt: pastDate(500),
    })
  );

  // Chapter progress
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_A).collection("chapter_progress").doc("math_ch01").set({
      userId: STUDENT_A,
      subjectId: "mathematics",
      chapterId: "math_ch01",
      completed: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(STUDENT_A).collection("chapter_progress").get());
});
