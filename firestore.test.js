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

function validTx(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "চাল ৫ কেজি",
    amountPaise: 50000,
    type: "EXPENSE",
    timestampMs: Date.now() - 10000,
    createdAt: past,
    updatedAt: past,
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

test("Unauthenticated user cannot read or write transactions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const col = unauthDb.collection("users").doc(ALICE_UID).collection("transactions");
  await assertFails(col.get());
  await assertFails(col.doc("tx-1").get());
  await assertFails(col.doc("tx-1").set(validTx(ALICE_UID)));
});

test("Owner can list empty collection, create, get, update, and delete valid transaction", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("transactions");

  // Empty subcollection list must succeed
  await assertSucceeds(col.get());

  // Valid create (no 'id' field)
  await assertSucceeds(col.doc("tx-1").set(validTx(ALICE_UID)));

  // Valid get
  await assertSucceeds(col.doc("tx-1").get());

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    col.doc("tx-1").update({
      name: "বেতন",
      amountPaise: 2500000,
      type: "INCOME",
      timestampMs: Date.now() - 2000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid list after create
  await assertSucceeds(col.get());

  // Valid delete
  await assertSucceeds(col.doc("tx-1").delete());
});

test("Cross-user access is denied for get, list, create, update, and delete", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("transactions")
      .doc("bob-tx-1")
      .set(validTx(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCol = aliceDb.collection("users").doc(BOB_UID).collection("transactions");

  await assertFails(bobCol.get());
  await assertFails(bobCol.doc("bob-tx-1").get());
  await assertFails(bobCol.doc("bob-tx-2").set(validTx(BOB_UID)));
  await assertFails(bobCol.doc("bob-tx-1").update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobCol.doc("bob-tx-1").delete());
});

test("Rejects immutable field mutation, extra id field, invalid fields, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("transactions");

  // Create valid doc first
  await assertSucceeds(col.doc("tx-valid").set(validTx(ALICE_UID)));

  // Reject immutable createdAt update
  await assertFails(
    col.doc("tx-valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable userId update
  await assertFails(
    col.doc("tx-valid").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unexpected 'id' field in create payload
  await assertFails(col.doc("tx-extra-id").set(validTx(ALICE_UID, { id: "tx-extra-id" })));

  // Reject mismatched userId
  await assertFails(col.doc("tx-wrong-uid").set(validTx(BOB_UID)));

  // Reject invalid transaction type
  await assertFails(col.doc("tx-bad-type").set(validTx(ALICE_UID, { type: "TRANSFER" })));

  // Reject non-positive amountPaise
  await assertFails(col.doc("tx-zero").set(validTx(ALICE_UID, { amountPaise: 0 })));
  await assertFails(col.doc("tx-neg").set(validTx(ALICE_UID, { amountPaise: -100 })));

  // Reject blank or oversized name
  await assertFails(col.doc("tx-empty-name").set(validTx(ALICE_UID, { name: "" })));
  await assertFails(col.doc("tx-long-name").set(validTx(ALICE_UID, { name: "ক".repeat(201) })));

  // Reject future timestamp
  await assertFails(
    col.doc("tx-future").set(validTx(ALICE_UID, { updatedAt: new Date(Date.now() + 60000) }))
  );
  await assertFails(
    col.doc("tx-future-create").set(validTx(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject invalid document ID characters
  await assertFails(col.doc("bad id!").set(validTx(ALICE_UID)));

  // Reject global unknown path
  await assertFails(aliceDb.collection("public").doc("x").get());
});
