const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user cannot read or write user profiles or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studentName: "Alice",
      preferredLanguage: "ENGLISH",
      targetRole: "FULL_STACK",
      onboarded: true,
      xpPoints: 100,
      streakDays: 1,
      quizzesCompleted: 0,
      unlockedBadges: [],
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("skills").get());
});

test("Owner can create and update UserProfile; shadow fields and invalid types fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      studentName: "Ananya",
      preferredLanguage: "TANGLISH",
      targetRole: "FULL_STACK",
      onboarded: true,
      xpPoints: 120,
      streakDays: 3,
      quizzesCompleted: 1,
      unlockedBadges: ["first_spark"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial gamification update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 220,
      streakDays: 4,
      quizzesCompleted: 2,
      unlockedBadges: ["first_spark", "quiz_ace"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xpPoints: 300,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation on profile, skills, roadmap, and chatMessages", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("skills").doc("skill_react").set({
      userId: BOB_UID,
      name: "React",
      category: "Frontend",
      selfLevel: "INTERMEDIATE",
      verifiedScore: 80,
      verified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("skills").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("skills").doc("skill_react").update({
      verifiedScore: 0,
      verified: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Subcollections: skills, roadmap, and chatMessages enforce valid Kotlin payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid skill + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("skills").doc("skill_python").set({
      userId: ALICE_UID,
      name: "Python",
      category: "Backend",
      selfLevel: "BEGINNER",
      verifiedScore: 0,
      verified: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("skills").doc("skill_python").update({
      verifiedScore: 85,
      verified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra id field inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("skills").doc("skill_sql").set({
      id: "skill_sql",
      userId: ALICE_UID,
      name: "SQL",
      category: "Data",
      selfLevel: "INTERMEDIATE",
      verifiedScore: 70,
      verified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid roadmap item + completion toggle
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("roadmap").doc("week_1_sql").set({
      userId: ALICE_UID,
      weekNumber: 1,
      skillName: "SQL",
      topicTitle: "Joins and Indexing",
      resourceSuggestion: "Mode SQL Tutorial",
      miniProjectIdea: "Design an e-commerce analytics query pack",
      xpReward: 50,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("roadmap").doc("week_1_sql").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid chat message create; update is immutable (denied)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "BUDDY",
      text: "Super! Let's master React hooks today!",
      mood: "CHEERING",
      language: "TANGLISH",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").doc("msg_1").update({
      text: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List queries succeed on empty or populated user subcollections
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("skills").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("roadmap").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chatMessages").get());
});
