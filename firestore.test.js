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
const ADMIN_EMAIL = "mahirgamesacc@gmail.com";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function past(ms = 5000) {
  return new Date(Date.now() - ms);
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validUser(uid) {
  return {
    userId: uid,
    customerCode: "VTX-AB12CD",
    displayName: "Alice Sharma",
    phoneNumber: "9876543210",
    countryCode: "+91",
    email: "alice@example.com",
    accountStatus: "ACTIVE",
    soundAlerts: true,
    darkTheme: true,
    createdAt: past(10000),
    updatedAt: past(5000),
  };
}

function validOrder(uid, serviceId = "svc_telegram") {
  return {
    orderCode: "ORD-261218-A1B2",
    userId: uid,
    customerName: "Alice Sharma",
    customerPhone: "+919876543210",
    customerEmail: "alice@example.com",
    serviceId,
    serviceName: "Telegram Bot Development",
    serviceCategory: "Bots & Automation",
    title: "Automated Subscription Bot",
    requirements: "Build a Telegram bot with Razorpay webhook verification and admin panel.",
    instructions: "Use clean webhook mode and include deployment guide.",
    referenceLinks: ["https://core.telegram.org/bots/api"],
    attachments: [],
    status: "PENDING",
    timeline: ["SUBMITTED|Order submitted by customer|Dec 18, 2026"],
    createdAt: past(10000),
    updatedAt: past(5000),
  };
}

test("Unauthenticated users cannot read or write collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("services").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUser(ALICE_UID)));
});

test("User profile isolation and privilege escalation prevention", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUser(ALICE_UID)));
  // Cannot spoof disabled status or ghost role field on create
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({ ...validUser(BOB_UID), accountStatus: "DISABLED" })
  );
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({ ...validUser(BOB_UID), isAdmin: true })
  );
  // Owner can update allowed profile fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Alice S.",
      updatedAt: past(1000),
    })
  );
  // Cross-user get and unfiltered list denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(alice.collection("users").get());
  // Owner cannot self-mutate accountStatus or createdAt
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      accountStatus: "DISABLED",
      updatedAt: past(1000),
    })
  );
});

test("Admin RBAC requires verified email or admins doc", async () => {
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdmin = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const serviceData = {
    name: "Telegram Bot Development",
    category: "Bots & Automation",
    description: "Custom high-throughput Telegram bots with webhooks and dashboards.",
    features: ["Inline keyboards", "Admin controls"],
    requirements: ["Bot token", "Feature workflow"],
    priceLabel: "From ₹4,999",
    deliveryTime: "3–7 days",
    iconKey: "telegram",
    accentHex: "#38BDF8",
    active: true,
    featured: true,
    sortOrder: 1,
    createdAt: past(10000),
    updatedAt: past(5000),
  };

  await assertFails(spoofedAdmin.collection("services").doc("svc_1").set(serviceData));
  await assertSucceeds(realAdmin.collection("services").doc("svc_1").set(serviceData));

  // Regular user can list services, cannot write or delete
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(alice.collection("services").get());
  await assertFails(alice.collection("services").doc("svc_1").delete());
});

test("Orders: owner create, filtered query, admin transition, and terminal state lock", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Valid order create
  await assertSucceeds(alice.collection("orders").doc("ord_1").set(validOrder(ALICE_UID)));

  // Reject empty requirements, forged status, or future timestamp
  await assertFails(
    alice.collection("orders").doc("ord_bad1").set({ ...validOrder(ALICE_UID), requirements: "short" })
  );
  await assertFails(
    alice.collection("orders").doc("ord_bad2").set({ ...validOrder(ALICE_UID), status: "CONFIRMED" })
  );
  await assertFails(
    alice
      .collection("orders")
      .doc("ord_bad3")
      .set({ ...validOrder(ALICE_UID), createdAt: new Date(Date.now() + 60000) })
  );
  await assertFails(
    alice
      .collection("orders")
      .doc("ord_bad4")
      .set({ ...validOrder(ALICE_UID), id: "ord_bad4" })
  );

  // Filtered list query succeeds; unfiltered denied for customers
  await assertSucceeds(alice.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(alice.collection("orders").get());
  await assertFails(bob.collection("orders").doc("ord_1").get());

  // Admin can read all and confirm/complete order
  await assertSucceeds(admin.collection("orders").get());
  await assertSucceeds(
    admin.collection("orders").doc("ord_1").update({
      status: "COMPLETED",
      expectedDelivery: "Dec 24, 2026",
      adminMessage: "Delivered source code and deployment checklist.",
      updatedAt: past(1000),
    })
  );

  // Customer can rate a COMPLETED order, cannot change status
  await assertSucceeds(
    alice.collection("orders").doc("ord_1").update({
      rating: 5,
      feedback: "Outstanding engineering and fast delivery!",
      updatedAt: past(500),
    })
  );
  await assertFails(
    alice.collection("orders").doc("ord_1").update({
      status: "PENDING",
      updatedAt: past(500),
    })
  );
});

test("In-order messages and private admin notes isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(alice.collection("orders").doc("ord_msg").set(validOrder(ALICE_UID)));

  // Customer message succeeds
  await assertSucceeds(
    alice.collection("orders").doc("ord_msg").collection("messages").doc("m1").set({
      orderOwnerId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Alice Sharma",
      senderRole: "CUSTOMER",
      text: "Here is the API webhook doc link.",
      readByAdmin: false,
      readByCustomer: true,
      createdAt: past(2000),
    })
  );
  // Customer cannot spoof ADMIN senderRole
  await assertFails(
    alice.collection("orders").doc("ord_msg").collection("messages").doc("m2").set({
      orderOwnerId: ALICE_UID,
      senderId: ALICE_UID,
      senderName: "Fake Admin",
      senderRole: "ADMIN",
      text: "Free refund approved",
      readByAdmin: true,
      readByCustomer: true,
      createdAt: past(1000),
    })
  );
  // Third-party user blocked
  await assertFails(
    bob.collection("orders").doc("ord_msg").collection("messages").where("orderOwnerId", "==", ALICE_UID).get()
  );
  // Admin private notes blocked for customer
  await assertSucceeds(
    admin.collection("admin_order_notes").doc("ord_msg").set({
      note: "Priority enterprise client. Assign senior backend dev.",
      updatedBy: ADMIN_UID,
      updatedAt: past(1000),
    })
  );
  await assertFails(alice.collection("admin_order_notes").doc("ord_msg").get());
});

test("Notifications scoping and broadcast permissions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Customer can notify ADMINS about a new order, not broadcast to ALL
  await assertSucceeds(
    alice.collection("notifications").doc("n1").set({
      recipientId: "ADMINS",
      title: "New Order Received",
      body: "ORD-261218-A1B2 submitted.",
      type: "NEW_ORDER",
      orderId: "ord_1",
      soundKey: "new_order",
      read: false,
      createdAt: past(1000),
    })
  );
  await assertFails(
    alice.collection("notifications").doc("n2").set({
      recipientId: "ALL",
      title: "Fake Broadcast",
      body: "Spam message",
      type: "BROADCAST",
      soundKey: "broadcast",
      read: false,
      createdAt: past(1000),
    })
  );

  // Admin broadcast succeeds; customer query with whereIn succeeds
  await assertSucceeds(
    admin.collection("notifications").doc("n_b").set({
      recipientId: "ALL",
      title: "Holiday Offer",
      body: "15% off automation builds this week.",
      type: "BROADCAST",
      soundKey: "broadcast",
      read: false,
      createdAt: past(1000),
    })
  );
  await assertSucceeds(
    alice.collection("notifications").where("recipientId", "in", [ALICE_UID, "ALL"]).get()
  );
});
