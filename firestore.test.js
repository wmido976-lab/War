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

function sampleNation(userId, ts) {
  return {
    userId,
    nationId: "egypt",
    countryNameAr: "مصر",
    countryNameEn: "Egypt",
    leaderName: "القائد",
    leaderTitle: "رئيس الجمهورية",
    day: 1,
    treasury: 185.0,
    gdpGrowth: 4.2,
    populationMillions: 109.0,
    happiness: 72,
    educationIndex: 68,
    stability: 78,
    infrastructure: 70,
    techLevel: 3,
    universities: 28,
    soldiers: 450000,
    militaryPower: 8400,
    weaponsStock: 1200,
    missilesStock: 140,
    nuclearWarheads: 0,
    carsStock: 3500,
    factoriesCars: 3,
    factoriesWeapons: 4,
    factoriesMissiles: 2,
    factoriesNuclear: 0,
    taxRate: 22,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user denied on all user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").set(sampleNation(ALICE_UID, ts))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("world_events").get()
  );
});

test("Owner can create/update profile, nation state, message, event, and treaty", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const ts2 = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Leader Alice",
      language: "ar",
      darkTheme: true,
      largeText: false,
      activeNationId: "egypt",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      darkTheme: false,
      updatedAt: ts2,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").set(sampleNation(ALICE_UID, ts))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").update({
      day: 2,
      treasury: 195.5,
      updatedAt: ts2,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("diplomacy_messages").doc("msg_1").set({
      userId: ALICE_UID,
      contactId: "prime_minister",
      contactRole: "PRIME_MINISTER",
      sender: "USER",
      text: "ما وضع الاقتصاد؟",
      day: 1,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("world_events").doc("evt_1").set({
      userId: ALICE_UID,
      title: "قمة الأمم المتحدة",
      summary: "دعوة عاجلة للحوار الإقليمي",
      category: "UN",
      severity: "HIGH",
      targetNationId: "france",
      day: 1,
      readFlag: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("world_events").doc("evt_1").update({
      readFlag: true,
      deepAnalysis: "تحليل معمق للأزمة",
      updatedAt: ts2,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("treaties").doc("tr_1").set({
      userId: ALICE_UID,
      nationId: "saudi",
      nationName: "السعودية",
      treatyType: "ALLIANCE",
      terms: "اتفاقية دفاع مشترك وتبادل تجاري",
      status: "ACTIVE",
      valueAmount: 50,
      day: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List queries allowed for owner
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("diplomacy_messages").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("world_events").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("treaties").get());
});

test("Cross-user isolation and tampered payloads rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").set(sampleNation(ALICE_UID, ts))
  );

  // Bob cannot read or write Alice's data
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").update({ day: 99 }));

  // Shadow field / @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("treaties").doc("tr_bad").set({
      id: "tr_bad",
      userId: ALICE_UID,
      nationId: "saudi",
      nationName: "السعودية",
      treatyType: "TRADE",
      terms: "Invalid id field",
      status: "ACTIVE",
      valueAmount: 10,
      day: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("world_events").doc("evt_future").set({
      userId: ALICE_UID,
      title: "Future",
      summary: "Bad timestamp",
      category: "UN",
      severity: "LOW",
      day: 1,
      readFlag: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("nation_states").doc("active").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
