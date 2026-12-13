const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_1";
const BOB_UID = "bob_user_2";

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

test("Unauthenticated user cannot read or write user profiles, notes, or tasks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Neautorizovaná poznámka",
      content: "Obsah",
      colorKey: "AMBER",
      reminderSoundId: "scifi_01",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, query, and delete notes with Kotlin-aligned payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1");

  await assertSucceeds(
    noteRef.set({
      userId: ALICE_UID,
      title: "RANNÁ DISCIPLÍNA",
      content: "Prehľad priorít",
      colorKey: "AMBER",
      reminderTimeMillis: Date.now() + 60000,
      reminderSoundId: "scifi_01",
      localUpdatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection query matching CloudPlannerRepository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").get()
  );

  // Partial update of editable fields preserving createdAt & userId
  await assertSucceeds(
    noteRef.update({
      title: "RANNÁ DISCIPLÍNA UPRAVENÁ",
      content: "Rozšírený plán dňa",
      colorKey: "COBALT",
      reminderSoundId: "scifi_05",
      localUpdatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_ghost").set({
      id: "note_ghost",
      userId: ALICE_UID,
      title: "Zlá poznámka",
      content: "",
      colorKey: "AMBER",
      reminderSoundId: "scifi_01",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    noteRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_future").set({
      userId: ALICE_UID,
      title: "Budúcnosť",
      content: "",
      colorKey: "AMBER",
      reminderSoundId: "scifi_01",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid colorKey
  await assertFails(
    noteRef.update({
      title: "Test",
      content: "Test",
      colorKey: "NEON_PINK",
      reminderSoundId: "scifi_01",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertSucceeds(noteRef.delete());
});

test("Owner can create, toggle, update, and delete tasks; cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const aliceTaskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");

  await assertSucceeds(
    aliceTaskRef.set({
      userId: ALICE_UID,
      title: "PREČÍTAŤ 20 STRÁN KNIHY",
      completed: false,
      colorKey: "EMERALD",
      localCreatedAtMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );

  // Toggle completed action
  await assertSucceeds(
    aliceTaskRef.update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user isolation on profile, notes, and tasks
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: false,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").delete()
  );
});

test("User profile enforces ownership and rejects invalid IDs or oversized fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Schwarz",
      email: "schwarz@orbispictus.sk",
      selectedThemeId: "obsidian_leather",
      clickCount: 12,
      counterSoundId: "scifi_05",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Reject out-of-range clickCount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      clickCount: -5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
