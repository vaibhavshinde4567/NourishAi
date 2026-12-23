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

function isoDaysAgo(daysAgo) {
  const d = new Date(Date.now() - daysAgo * 86400000);
  return d.toISOString().slice(0, 10);
}

const TODAY_ISO = isoDaysAgo(0);
const PAST_LOCKED_ISO = isoDaysAgo(5);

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

// --- UNAUTHENTICATED TESTS ---
test("Unauthenticated user: cannot read user profile", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Unauthenticated user: cannot write meal log", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("meal_logs").doc("meal1").set({
      userId: ALICE_UID,
      mealType: "Breakfast",
      name: "Oats",
      calories: 300,
      proteinGrams: 10,
      carbsGrams: 45,
      fatGrams: 5,
      date: TODAY_ISO,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
});

// --- MULTI-USER ISOLATION TESTS ---
test("Alice cannot read Bob's meal logs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).collection("meal_logs").doc("bob_meal").set({
      userId: BOB_UID,
      mealType: "Lunch",
      name: "Salad",
      calories: 250,
      proteinGrams: 15,
      carbsGrams: 20,
      fatGrams: 10,
      date: TODAY_ISO,
      createdAt: new Date(),
      updatedAt: new Date(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("meal_logs").doc("bob_meal").get());
});

test("Alice cannot read Bob's scanned plates", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).collection("scanned_plates").doc("scan1").set({
      userId: BOB_UID,
      foodName: "Steak and Rice",
      estimatedCalories: 600,
      proteinGrams: 45,
      carbsGrams: 50,
      fatGrams: 20,
      date: TODAY_ISO,
      createdAt: new Date(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("scanned_plates").doc("scan1").get());
});

test("Alice cannot read Bob's chat history", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).collection("chat_history").doc("msg1").set({
      userId: BOB_UID,
      role: "user",
      content: "Hello Nutri AI",
      createdAt: new Date(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("chat_history").doc("msg1").get());
});

// --- OWNER SUCCESS TESTS (CURRENT DAY) ---
test("Alice can create and read her own meal log for today", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const mealRef = aliceDb.collection("users").doc(ALICE_UID).collection("meal_logs").doc("alice_meal");

  await assertSucceeds(
    mealRef.set({
      userId: ALICE_UID,
      mealType: "Breakfast",
      name: "Avocado Sourdough Toast",
      calories: 380,
      proteinGrams: 14,
      carbsGrams: 42,
      fatGrams: 18,
      date: TODAY_ISO,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(mealRef.get());
});

test("Alice can create and read her own scanned plate for today", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scanRef = aliceDb.collection("users").doc(ALICE_UID).collection("scanned_plates").doc("alice_scan");

  await assertSucceeds(
    scanRef.set({
      userId: ALICE_UID,
      foodName: "Mediterranean Quinoa Bowl",
      estimatedCalories: 450,
      proteinGrams: 18,
      carbsGrams: 58,
      fatGrams: 14,
      date: TODAY_ISO,
      healthScore: 92,
      analysisNotes: "Rich in fiber and plant protein",
      mealType: "Lunch",
      createdAt: new Date(),
    })
  );

  await assertSucceeds(scanRef.get());
});

test("Alice can append chat history and grounding sources within bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("chat_history").doc("msg_1");

  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      role: "user",
      content: "What is the glycemic load of steel-cut oats?",
      createdAt: new Date(),
    })
  );

  await assertSucceeds(chatRef.get());

  const chatSourcesRef = aliceDb.collection("users").doc(ALICE_UID).collection("chat_history").doc("msg_sources");
  await assertSucceeds(
    chatSourcesRef.set({
      userId: ALICE_UID,
      role: "model",
      content: "Steel-cut oats have a glycemic load around 11-13 per serving.",
      sources: [
        {
          title: "Glycemic Index Guide - Harvard Health",
          url: "https://www.health.harvard.edu/diseases-and-conditions/glycemic-index-and-glycemic-load-for-100-foods",
          domain: "health.harvard.edu",
          type: "health",
        },
      ],
      createdAt: new Date(),
    })
  );

  const tooManySources = Array.from({ length: 16 }, (_, i) => ({
    title: `Source ${i}`,
    url: `https://example.org/${i}`,
    domain: "example.org",
    type: "health",
  }));

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chat_history").doc("msg_too_many").set({
      userId: ALICE_UID,
      role: "model",
      content: "Response with too many sources",
      sources: tooManySources,
      createdAt: new Date(),
    })
  );
});

// --- DAILY LOGS, IMMUTABLE HISTORY & BOUNDS ---
test("Alice can create and update today daily_log while preserving createdAt, and bounds reject extremes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logRef = aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc(TODAY_ISO);
  const initialCreatedAt = new Date(Date.now() - 60000);

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      waterMl: 500,
      steps: 4200,
      sleepHours: 7.5,
      mood: "Balanced",
      createdAt: initialCreatedAt,
      updatedAt: initialCreatedAt,
    })
  );

  await assertSucceeds(
    logRef.set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      waterMl: 750,
      steps: 8500,
      activeMinutes: 42,
      distanceMeters: 6250.5,
      activeCaloriesBurned: 340,
      cadenceSpm: 112,
      respiratoryRateBpm: 16,
      sleepHours: 7.5,
      mood: "Great",
      pulseBpm: 68,
      createdAt: initialCreatedAt,
      updatedAt: new Date(),
    })
  );

  await assertFails(
    logRef.set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      waterMl: 750,
      steps: 200000, // exceeds 100000 max bound
      createdAt: initialCreatedAt,
      updatedAt: new Date(),
    })
  );

  await assertFails(
    logRef.set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      waterMl: 750,
      steps: 8500,
      respiratoryRateBpm: 95, // exceeds 60 br/min max bound
      createdAt: initialCreatedAt,
      updatedAt: new Date(),
    })
  );

  // Daily logs cannot be deleted even by owner
  await assertFails(logRef.delete());
});

test("Historical immutability: past-date daily_logs and meal_logs cannot be modified or deleted", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("daily_logs").doc(PAST_LOCKED_ISO).set({
      userId: ALICE_UID,
      date: PAST_LOCKED_ISO,
      waterMl: 1500,
      steps: 7200,
      sleepHours: 7.0,
      mood: "Good",
      createdAt: new Date(Date.now() - 5 * 86400000),
      updatedAt: new Date(Date.now() - 5 * 86400000),
    });
    await context.firestore().collection("users").doc(ALICE_UID).collection("meal_logs").doc("old_meal").set({
      userId: ALICE_UID,
      mealType: "Lunch",
      name: "Dal Rice",
      calories: 480,
      proteinGrams: 16,
      carbsGrams: 72,
      fatGrams: 12,
      date: PAST_LOCKED_ISO,
      createdAt: new Date(Date.now() - 5 * 86400000),
      updatedAt: new Date(Date.now() - 5 * 86400000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const pastLogRef = aliceDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc(PAST_LOCKED_ISO);
  const pastMealRef = aliceDb.collection("users").doc(ALICE_UID).collection("meal_logs").doc("old_meal");

  // Past daily_log reads succeed, edits and deletes fail
  await assertSucceeds(pastLogRef.get());
  await assertFails(
    pastLogRef.set({
      userId: ALICE_UID,
      date: PAST_LOCKED_ISO,
      waterMl: 2000,
      steps: 9999,
      createdAt: new Date(Date.now() - 5 * 86400000),
      updatedAt: new Date(),
    })
  );
  await assertFails(pastLogRef.delete());

  // Past meal reads succeed, edits and deletes fail
  await assertSucceeds(pastMealRef.get());
  await assertFails(pastMealRef.delete());
  await assertFails(
    pastMealRef.set({
      userId: ALICE_UID,
      mealType: "Lunch",
      name: "Altered Meal",
      calories: 100,
      proteinGrams: 5,
      carbsGrams: 10,
      fatGrams: 2,
      date: PAST_LOCKED_ISO,
      createdAt: new Date(Date.now() - 5 * 86400000),
      updatedAt: new Date(),
    })
  );
});

test("Bob cannot read or write Alice's daily_logs or medications", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("daily_logs").doc(TODAY_ISO).set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      waterMl: 250,
      steps: 1000,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("medications").doc("med1").get()
  );
});

test("Alice can record workout_sessions, trusted_contacts, and append-only telemetry_audit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const workoutRef = aliceDb.collection("users").doc(ALICE_UID).collection("workout_sessions").doc("ws_1");
  await assertSucceeds(
    workoutRef.set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      title: "Morning Yoga Flow",
      category: "Yoga",
      difficulty: "Beginner",
      durationSeconds: 600,
      completedExercises: 5,
      totalExercises: 5,
      estimatedCaloriesKcal: 85,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
  // Workout sessions cannot be altered after completion
  await assertFails(
    workoutRef.set({
      userId: ALICE_UID,
      date: TODAY_ISO,
      title: "Altered Workout",
      category: "Yoga",
      durationSeconds: 1200,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  const contactRef = aliceDb.collection("users").doc(ALICE_UID).collection("trusted_contacts").doc("tc_1");
  await assertSucceeds(
    contactRef.set({
      userId: ALICE_UID,
      name: "Priya Sharma",
      phoneNumber: "+919876543210",
      relationship: "Family",
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  const auditRef = aliceDb.collection("users").doc(ALICE_UID).collection("telemetry_audit").doc("aud_1");
  await assertSucceeds(
    auditRef.set({
      userId: ALICE_UID,
      date: PAST_LOCKED_ISO,
      source: "HEALTH_CONNECT_DIFF_SYNC",
      steps: 150,
      note: "Late watch sync",
      createdAt: new Date(),
    })
  );
  await assertFails(auditRef.delete());
});

test("Alice can create medication with isActive bool and valid user profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const medRef = aliceDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_1");
  await assertSucceeds(
    medRef.set({
      userId: ALICE_UID,
      name: "Vitamin D3",
      dosage: "2000 IU",
      schedule: "Morning",
      isActive: true,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );

  const profileRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(
    profileRef.set({
      userId: ALICE_UID,
      displayName: "Alice",
      primaryGoal: "Feel healthier",
      dietaryPreference: "Balanced",
      dailyCalorieTarget: 2000,
      dailyWaterTargetMl: 2500,
      createdAt: new Date(),
      updatedAt: new Date(),
    })
  );
});
