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
const ADMIN_EMAIL = "srisaraswathi717@gmail.com";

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

function ts(offsetMs = -1000) {
  return new Date(Date.now() + offsetMs);
}

test("Unauthenticated users are blocked from all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("service_bookings").get());
});

test("User profile enforces ownership and blocks self-assigned ADMIN or DEALER role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const created = ts(-5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "CUSTOMER",
      dealerStatus: "NONE",
      dailyGoalMl: 3000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject self-assigned dealer role on new doc
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "ADMIN",
      dealerStatus: "APPROVED",
      dailyGoalMl: 3000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner can apply for dealer (PENDING)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dealerStatus: "PENDING",
      businessName: "Aqua Mart",
      gstNumber: "27AABCU9603R1ZM",
      phone: "9876543210",
      updatedAt: ts(-1000),
    })
  );

  // Owner cannot self-approve
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dealerStatus: "APPROVED",
      updatedAt: ts(-500),
    })
  );

  // Admin can approve dealer
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "DEALER",
      dealerStatus: "APPROVED",
      updatedAt: ts(-500),
    })
  );

  // Spoofed unverified admin email rejected
  const spoofDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofDb.collection("users").get());
});

test("Purifier, water logs, and cart strictly enforce owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = ts(-5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("purifiers").doc("main_unit").set({
      userId: ALICE_UID,
      modelName: "AquaPure Crest RO+UV",
      locationLabel: "Kitchen",
      tdsIn: 480,
      tdsOut: 42,
      phLevel: 7.4,
      tankLevelPct: 84,
      sedimentPct: 76,
      carbonPct: 68,
      roMembranePct: 82,
      uvLampPct: 91,
      mineralPct: 64,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("purifiers").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("purifiers").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("water_logs").doc("2026-12-26").set({
      userId: ALICE_UID,
      dateKey: "2026-12-26",
      consumedMl: 1750,
      tdsOut: 42,
      tdsIn: 480,
      phLevel: 7.4,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("water_logs").doc("2026-12-27").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      consumedMl: 500,
      tdsOut: 40,
      tdsIn: 480,
      phLevel: 7.3,
      createdAt: ts(60000),
      updatedAt: ts(60000),
    })
  );
});

test("Orders enforce dealer approval for DEALER_BULK and aligned queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const created = ts(-5000);

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerEmail: "alice@example.com",
      orderType: "CUSTOMER",
      itemsSummary: "AquaPure Crest x1",
      itemCount: 1,
      totalInr: 14999,
      shippingAddress: "12 MG Road, Bengaluru",
      paymentMethod: "RAZORPAY_TEST",
      paymentRef: "pay_test_123",
      status: "PLACED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Non-dealer cannot place DEALER_BULK order
  await assertFails(
    aliceDb.collection("orders").doc("ord_bulk_fail").set({
      userId: ALICE_UID,
      customerName: "Alice",
      customerEmail: "alice@example.com",
      orderType: "DEALER_BULK",
      itemsSummary: "AquaPure Crest x10",
      itemCount: 10,
      totalInr: 99000,
      shippingAddress: "12 MG Road, Bengaluru",
      paymentMethod: "RAZORPAY_TEST",
      status: "PLACED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered owner query succeeds; unfiltered query fails for non-admin
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());

  // Admin can list and update status
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_1").update({
      status: "CONFIRMED",
      updatedAt: ts(-1000),
    })
  );
});

test("Service bookings enforce ownership and admin desk updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = ts(-5000);

  await assertSucceeds(
    aliceDb.collection("service_bookings").doc("svc_1").set({
      userId: ALICE_UID,
      customerName: "Alice",
      phone: "9876543210",
      address: "12 MG Road, Bengaluru",
      serviceType: "FILTER_REPLACEMENT",
      purifierModel: "AquaPure Crest RO+UV",
      preferredDate: "2026-12-28",
      preferredSlot: "10:00 AM - 12:00 PM",
      status: "REQUESTED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("service_bookings").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("service_bookings").get());

  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("service_bookings").doc("svc_1").update({
      status: "ASSIGNED",
      technicianNote: "Tech Ravi assigned",
      updatedAt: ts(-1000),
    })
  );
});
