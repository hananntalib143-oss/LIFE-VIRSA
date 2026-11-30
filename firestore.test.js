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

function validProfilePayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    characterName: "Zainab Tariq",
    ageYears: 22,
    birthCity: "Attock",
    birthCountry: "Pakistan",
    currentCity: "Islamabad",
    currentCountry: "Pakistan",
    occupation: "Junior Software Engineer",
    educationLevel: "BS Computer Science",
    currentActivity: "Working at Tech Park",
    generalCondition: "Thriving",
    weatherSummary: "Clear 24°C",
    simDay: 14,
    simTimeLabel: "09:30 AM",
    health: 88,
    energy: 82,
    mood: 85,
    happiness: 84,
    socialStatus: 70,
    cashBalance: 1500,
    bankBalance: 18500,
    monthlySalary: 4200,
    monthlyExpenses: 1800,
    codingSkill: 65,
    leadershipSkill: 48,
    communicationSkill: 60,
    financeSkill: 42,
    medicalSkill: 25,
    publicDiscoverable: true,
    savedLocationIds: ["attock_comsats"],
    favoriteLocationIds: ["isb_faisal_mosque"],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("public_players").where("discoverable", "==", true).get());
});

test("Player profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));

  // Partial update on allowed fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      energy: 75,
      currentActivity: "Attending Evening Seminar",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      energy: 60,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ energy: 10, updatedAt: new Date(Date.now() - 500) }));
});

test("Subcollections (family, academics, applications, messages) enforce owner isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Family member create + update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("family").doc("fam_1").set({
      userId: ALICE_UID,
      fullName: "Tariq Mahmood",
      relationType: "PARENT",
      generationLevel: -1,
      ageYears: 52,
      occupation: "Civil Engineer",
      personality: "Warm & Principled",
      currentActivity: "Reading morning news",
      relationshipScore: 86,
      familyHistory: "Raised in Attock District, mentored two generations.",
      birthCity: "Attock",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("family").doc("fam_2").set({
      id: "fam_2",
      userId: ALICE_UID,
      fullName: "Bad Payload",
      relationType: "SIBLING",
      generationLevel: 0,
      ageYears: 20,
      occupation: "Student",
      personality: "Curious",
      currentActivity: "Studying",
      relationshipScore: 70,
      familyHistory: "Test",
      birthCity: "Attock",
      createdAt: now,
      updatedAt: now,
    })
  );

  // List subcollection as owner succeeds; cross-user fails
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("family").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("family").get());

  // Career application terminal state lock test
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").set({
      userId: ALICE_UID,
      jobId: "job_dev",
      jobTitle: "Android Engineer",
      companyName: "Margalla Systems",
      category: "Technology",
      city: "Islamabad",
      salaryAnnual: 48000,
      status: "HIRED",
      interviewScore: 92,
      feedback: "Strong architectural thinking.",
      resumeSummary: "BS CS, 65 coding",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Once HIRED (terminal), cannot mutate status back
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").update({
      status: "OFFERED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Public players directory enforces discoverable filter and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("public_players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Zainab Tariq",
      city: "Islamabad",
      country: "Pakistan",
      occupation: "Software Engineer",
      socialStatus: 72,
      discoverable: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matches rule
  await assertSucceeds(bobDb.collection("public_players").where("discoverable", "==", true).get());
  // Unfiltered query must fail
  await assertFails(bobDb.collection("public_players").get());
  // Bob cannot overwrite Alice's public player card
  await assertFails(
    bobDb.collection("public_players").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
