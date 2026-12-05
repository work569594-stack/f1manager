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
const CHARLIE_UID = "charlie_789";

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
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauth.collection("families").doc("AB12CD").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-20261205-0001").set({
      ownerId: ALICE_UID,
      date: "2026-12-05",
      time: "10:00",
      member: "Father",
      type: "Expense",
      category: "Food",
      mode: "Cash",
      amount: 120.5,
      notes: "Lunch",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Personal user settings, members, and transactions CRUD + cross-user isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice settings create & update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("settings").doc("prefs").set({
      userId: ALICE_UID,
      currency: "₹",
      darkMode: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("settings").doc("prefs").update({
      darkMode: true,
      familyCode: "AB12CD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice member create & update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("members").doc("m1").set({
      ownerId: ALICE_UID,
      name: "Father",
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice transaction create (no @DocumentId `id` field) & update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-20261205-0001").set({
      ownerId: ALICE_UID,
      date: "2026-12-05",
      time: "10:00",
      member: "Father",
      type: "Expense",
      category: "Grocery",
      mode: "UPI",
      amount: 450.0,
      notes: "Vegetables",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-20261205-0001").update({
      amount: 475.0,
      notes: "Vegetables & fruits",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId `id` field / immutable ownerId mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-20261205-0002").set({
      id: "TXN-20261205-0002",
      ownerId: ALICE_UID,
      date: "2026-12-05",
      time: "10:05",
      member: "Father",
      type: "Income",
      category: "Salary",
      mode: "UPI",
      amount: 5000,
      notes: "",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("transactions").doc("TXN-20261205-0001").update({
      ownerId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read or write Alice's personal ledger
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("settings").doc("prefs").get());
});

test("Shared Family Sync: create, join by code, member CRUD, non-member denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice creates family AB12CD
  await assertSucceeds(
    alice.collection("families").doc("AB12CD").set({
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID],
      currency: "₹",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice adds member & transaction in family AB12CD
  await assertSucceeds(
    alice.collection("families").doc("AB12CD").collection("members").doc("m1").set({
      ownerId: ALICE_UID,
      name: "Mother",
      active: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.collection("families").doc("AB12CD").collection("transactions").doc("TXN-20261205-0001").set({
      ownerId: ALICE_UID,
      date: "2026-12-05",
      time: "11:00",
      member: "Mother",
      type: "Expense",
      category: "Food",
      mode: "Cash",
      amount: 200,
      notes: "Snacks",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Charlie (non-member) cannot list families or read/write family subcollections
  await assertFails(charlie.collection("families").get());
  await assertFails(charlie.collection("families").doc("AB12CD").collection("transactions").get());
  await assertFails(charlie.collection("families").doc("AB12CD").collection("members").get());

  // Bob joins AB12CD using the join action
  await assertSucceeds(bob.collection("families").doc("AB12CD").get());
  await assertSucceeds(
    bob.collection("families").doc("AB12CD").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can now list and add transactions in AB12CD
  await assertSucceeds(bob.collection("families").doc("AB12CD").collection("transactions").get());
  await assertSucceeds(
    bob.collection("families").doc("AB12CD").collection("transactions").doc("TXN-20261205-0002").set({
      ownerId: BOB_UID,
      date: "2026-12-05",
      time: "12:00",
      member: "Mother",
      type: "Income",
      category: "Salary",
      mode: "UPI",
      amount: 10000,
      notes: "Monthly",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot list all families unfiltered
  await assertFails(bob.collection("families").get());
  // Bob CAN list families filtered by memberUids
  await assertSucceeds(bob.collection("families").where("memberUids", "array-contains", BOB_UID).get());
});
