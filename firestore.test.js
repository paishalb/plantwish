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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    plantName: "Tomat (Solanum lycopersicum)",
    diseaseName: "Bercak Daun Awal (Early Blight)",
    scientificName: "Alternaria solani",
    healthStatus: "DISEASED",
    severity: "MODERATE",
    confidencePercent: 92,
    summary: "Terdeteksi bercak konsentris berwarna coklat tua pada helai daun tua.",
    symptoms: ["Bercak coklat berbentuk cincin konsentris", "Halo kuning di sekitar bercak"],
    treatments: ["Pangkas daun yang terinfeksi", "Semprotkan fungisida berbahan aktif mankozeb"],
    preventions: ["Jaga jarak tanam untuk sirkulasi udara", "Hindari penyiraman dari atas daun"],
    localPhotoName: "scan_001.jpg",
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user: cannot read, list, or write diagnoses", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("diagnoses").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("diagnoses")
      .doc("diag_1")
      .set(validCreatePayload(ALICE_UID))
  );
});

test("Authenticated owner: valid Kotlin create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("diagnoses");

  // Create without optional userNotes (filtered nulls)
  await assertSucceeds(colRef.doc("diag_1").set(validCreatePayload(ALICE_UID)));

  // List subcollection (mirrors observeDiagnoses query)
  await assertSucceeds(colRef.orderBy("createdAt", "desc").get());

  // Partial update of userNotes + updatedAt only
  await assertSucceeds(
    colRef.doc("diag_1").update({
      userNotes: "Sudah diberi fungisida pagi ini.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete own diagnosis
  await assertSucceeds(colRef.doc("diag_1").delete());
});

test("Authenticated owner: rejects shadow fields, @DocumentId id field, invalid enums, future timestamps, and immutable field tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("diagnoses");

  // Reject @DocumentId 'id' inside document body
  await assertFails(
    colRef.doc("diag_bad_id").set(validCreatePayload(ALICE_UID, { id: "diag_bad_id" }))
  );

  // Reject ghost field
  await assertFails(
    colRef.doc("diag_ghost").set(validCreatePayload(ALICE_UID, { isAdmin: true }))
  );

  // Reject invalid healthStatus enum
  await assertFails(
    colRef.doc("diag_enum").set(validCreatePayload(ALICE_UID, { healthStatus: "INFECTED" }))
  );

  // Reject out-of-range confidencePercent
  await assertFails(
    colRef.doc("diag_conf").set(validCreatePayload(ALICE_UID, { confidencePercent: 105 }))
  );

  // Reject tampered future timestamp
  await assertFails(
    colRef
      .doc("diag_future")
      .set(validCreatePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Create valid doc, then attempt immutable field mutation & non-allowlisted update
  await assertSucceeds(colRef.doc("diag_valid").set(validCreatePayload(ALICE_UID)));
  await assertFails(
    colRef.doc("diag_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    colRef.doc("diag_valid").update({
      plantName: "Cabai",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's diagnoses", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("diagnoses")
      .doc("alice_diag")
      .set(validCreatePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceCol = bobDb.collection("users").doc(ALICE_UID).collection("diagnoses");

  await assertFails(aliceCol.get());
  await assertFails(aliceCol.doc("alice_diag").get());
  await assertFails(aliceCol.doc("bob_inject").set(validCreatePayload(BOB_UID)));
  await assertFails(
    aliceCol.doc("alice_diag").update({
      userNotes: "Hijacked note",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceCol.doc("alice_diag").delete());
});
