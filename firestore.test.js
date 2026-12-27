const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_123";
const BOB = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("tasks").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("notes").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("subjects").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("study_sessions").get());
  await assertFails(unauth.collection("users").doc(ALICE).collection("ai_messages").get());
});

test("UserProfile: owner can create/read/update, cross-user blocked, ghost fields blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Alice Sharma",
      email: "alice@college.edu",
      major: "B.Tech CS",
      semester: "6th Semester",
      dailyStudyGoalHours: 4.5,
      themeMode: "DARK",
      notificationsEnabled: true,
      taskRemindersEnabled: true,
      studyStreakRemindersEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner read succeeds; list denied; cross-user read denied
  await assertSucceeds(alice.collection("users").doc(ALICE).get());
  await assertFails(alice.collection("users").get());
  await assertFails(bob.collection("users").doc(ALICE).get());

  // Partial update preserving createdAt
  await assertSucceeds(
    alice.collection("users").doc(ALICE).update({
      displayName: "Alice S.",
      dailyStudyGoalHours: 5,
      updatedAt: nowPast(1000),
    })
  );

  // Ghost field & future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: nowPast(1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).update({
      displayName: "Future",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
  // Immutable createdAt change rejected
  await assertFails(
    alice.collection("users").doc(ALICE).update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );
});

test("Tasks: owner CRUD, toggle completion, cross-user & @DocumentId id-field denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = nowPast(5000);

  // Create without `id` field
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("tasks").doc("task_1").set({
      userId: ALICE,
      title: "Finish OS Assignment",
      description: "Implement banker's algorithm in C++",
      priority: "HIGH",
      category: "COLLEGE",
      subjectName: "Operating Systems",
      dueDateEpochDay: 20815,
      dueTimeMinutes: 1080,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List succeeds for owner (including empty subcollection)
  await assertSucceeds(alice.collection("users").doc(ALICE).collection("tasks").get());
  await assertFails(bob.collection("users").doc(ALICE).collection("tasks").get());

  // Toggle completed branch
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("tasks").doc("task_1").update({
      completed: true,
      completedAtEpochDay: 20814,
      updatedAt: nowPast(1000),
    })
  );

  // Reject invalid priority, @DocumentId 'id' key, and cross-user delete
  await assertFails(
    alice.collection("users").doc(ALICE).collection("tasks").doc("task_2").set({
      id: "task_2",
      userId: ALICE,
      title: "Bad id key",
      priority: "HIGH",
      category: "COLLEGE",
      dueDateEpochDay: 20815,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("tasks").doc("task_1").update({
      priority: "URGENT",
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE).collection("tasks").doc("task_1").delete()
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("tasks").doc("task_1").delete()
  );
});

test("Subjects, StudySessions, Notes, and AiMessages enforce ownership and schema", async () => {
  const alice = testEnv.authenticatedContext(ALICE).firestore();
  const bob = testEnv.authenticatedContext(BOB).firestore();
  const ts = nowPast(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("subjects").doc("sub_1").set({
      userId: ALICE,
      name: "Data Structures",
      code: "CS201",
      colorKey: "INDIGO",
      targetHoursWeekly: 6,
      completedHours: 2.5,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("subjects").doc("sub_1").update({
      completedHours: 4,
      updatedAt: nowPast(1000),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("study_sessions").doc("sess_1").set({
      userId: ALICE,
      title: "Trees & Graphs Revision",
      subjectId: "sub_1",
      subjectName: "Data Structures",
      dateEpochDay: 20814,
      startMinutes: 600,
      durationMinutes: 90,
      sessionNotes: "Focus on BFS/DFS",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE).collection("study_sessions").doc("sess_bad").set({
      userId: ALICE,
      title: "Too short",
      subjectName: "DS",
      dateEpochDay: 20814,
      startMinutes: 600,
      durationMinutes: 5,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("notes").doc("note_1").set({
      userId: ALICE,
      title: "Dijkstra Algorithm",
      content: "Shortest path algorithm using a priority queue.",
      subjectName: "Data Structures",
      tags: ["graphs", "midterm"],
      pinned: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("notes").doc("note_1").update({
      pinned: false,
      updatedAt: nowPast(1000),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE).collection("ai_messages").doc("msg_1").set({
      userId: ALICE,
      role: "USER",
      mode: "DOUBT",
      content: "Explain time complexity of Dijkstra.",
      createdAt: ts,
    })
  );
  // ai_messages are append-only (no update)
  await assertFails(
    alice.collection("users").doc(ALICE).collection("ai_messages").doc("msg_1").update({
      content: "Tampered",
    })
  );
  await assertFails(bob.collection("users").doc(ALICE).collection("notes").get());
  await assertFails(bob.collection("users").doc(ALICE).collection("ai_messages").get());
});
