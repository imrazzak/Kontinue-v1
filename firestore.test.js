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

function validUserPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    activeStartMillis: Date.now() - 5000,
    lastCheckInMillis: Date.now() - 1000,
    lastCheckInDayKey: 20424,
    rewardDays: 1,
    checkInMissed: false,
    themeMode: "system",
    protectEnabled: false,
    protectSteps: [false, false, false],
    chatName: "Rafi",
    chatAge: 24,
    chatGender: "m",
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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("chat_queue").where("status", "==", "waiting").get());
  await assertFails(unauth.collection("chat_rooms").doc("room_1").get());
});

test("UserState: owner create, partial update, cross-user denial, and ghost field denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  // Partial update on mutable fields succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      themeMode: "dark",
      protectEnabled: true,
      protectSteps: [true, false, false],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      themeMode: "light",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/write rejected
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ themeMode: "light" }));
});

test("Sessions subcollection: owner create/list/delete succeed, update & cross-user fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const start = Date.now() - 120000;
  const end = Date.now() - 1000;

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      startMillis: start,
      endMillis: end,
      reason: "Strong urge",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // List subcollection succeeds for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("sessions").get());

  // Too-short reason rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_2").set({
      startMillis: start,
      endMillis: end,
      reason: "ab",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Sessions are immutable
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({ reason: "Edited" })
  );

  // Cross-user list & get denied
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").get());

  // Owner delete succeeds
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").delete());
});

test("Reward claims subcollection: strict validation & PII isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").set({
      kind: "cash",
      amount: 250,
      method: "bKash",
      fullName: "",
      mobileNumber: "01712345678",
      status: "Pending",
      testClaim: true,
      claimedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid phone rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("claims").doc("claim_2").set({
      kind: "cash",
      amount: 250,
      method: "bKash",
      fullName: "",
      mobileNumber: "12345",
      status: "Pending",
      testClaim: false,
      claimedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read rejected
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("claims").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").get());
});

test("Stranger chat queue, room, and messages: matching, messaging, and non-member isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice joins queue
  await assertSucceeds(
    alice.collection("chat_queue").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      age: 23,
      gender: "f",
      status: "waiting",
      roomId: "",
      partnerName: "",
      partnerAge: 0,
      partnerGender: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob queries waiting queue (unfiltered list fails!)
  await assertSucceeds(bob.collection("chat_queue").where("status", "==", "waiting").get());
  await assertFails(bob.collection("chat_queue").get());

  // Bob creates room with Alice & Bob
  const roomId = "room_alice_bob";
  await assertSucceeds(
    bob.collection("chat_rooms").doc(roomId).set({
      memberUids: [ALICE_UID, BOB_UID],
      status: "active",
      endedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob updates Alice's queue doc to matched
  await assertSucceeds(
    bob.collection("chat_queue").doc(ALICE_UID).update({
      status: "matched",
      roomId,
      partnerName: "Bob",
      partnerAge: 25,
      partnerGender: "m",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot read room or run unfiltered/spoofed queries on messages
  await assertFails(charlie.collection("chat_rooms").doc(roomId).get());
  await assertFails(
    charlie.collection("chat_rooms").doc(roomId).collection("messages").get()
  );
  await assertFails(
    charlie.collection("chat_rooms").doc(roomId).collection("messages").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Alice sends a message
  await assertSucceeds(
    alice.collection("chat_rooms").doc(roomId).collection("messages").doc("msg_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      body: "Hey there!",
      clientSeq: 1,
      createdAt: new Date(Date.now() - 400),
    })
  );

  // Charlie cannot read Alice's message directly
  await assertFails(
    charlie.collection("chat_rooms").doc(roomId).collection("messages").doc("msg_1").get()
  );

  // Bob queries messages with memberUids filter
  await assertSucceeds(
    bob.collection("chat_rooms").doc(roomId).collection("messages").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Bob ends room (terminal state locking)
  await assertSucceeds(
    bob.collection("chat_rooms").doc(roomId).update({
      status: "ended",
      endedBy: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Subsequent message after ended room fails
  await assertFails(
    alice.collection("chat_rooms").doc(roomId).collection("messages").doc("msg_2").set({
      memberUids: [ALICE_UID, BOB_UID],
      senderId: ALICE_UID,
      body: "Still there?",
      clientSeq: 2,
      createdAt: new Date(Date.now() - 100),
    })
  );
});

test("Admin Panel: verified admin can list users/sessions/claims and update status; spoofed or regular users fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv
    .authenticatedContext("admin_uid", {
      email: "imrazzakmahmud@gmail.com",
      email_verified: true,
    })
    .firestore();
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_uid", {
      email: "imrazzakmahmud@gmail.com",
      email_verified: false,
    })
    .firestore();

  // Alice creates user state, a session, and a pending claim
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      ...validUserPayload(ALICE_UID),
      userEmail: "alice@gmail.com",
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set({
      startMillis: Date.now() - 100000,
      endMillis: Date.now() - 1000,
      reason: "Triggered by content",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").set({
      kind: "cash",
      amount: 250,
      method: "bKash",
      fullName: "",
      mobileNumber: "01712345678",
      status: "Pending",
      testClaim: false,
      claimedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Regular user cannot self-create a Paid claim or self-approve
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("claims").doc("claim_bad").set({
      kind: "cash",
      amount: 250,
      method: "bKash",
      fullName: "",
      mobileNumber: "01712345678",
      status: "Paid",
      testClaim: false,
      claimedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").update({ status: "Paid" })
  );

  // Spoofed unverified email admin is rejected everywhere
  await assertFails(spoofedAdmin.collection("users").get());
  await assertFails(spoofedAdmin.collectionGroup("claims").get());
  await assertFails(
    spoofedAdmin.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").update({ status: "Paid" })
  );

  // Non-admin user cannot list users or collectionGroup claims
  await assertFails(bob.collection("users").get());
  await assertFails(bob.collectionGroup("claims").get());

  // Verified admin can list all users, sessions, and collectionGroup claims
  const usersSnap = await assertSucceeds(admin.collection("users").get());
  if (usersSnap.size !== 1) throw new Error("Expected 1 user doc");
  const sessSnap = await assertSucceeds(admin.collection("users").doc(ALICE_UID).collection("sessions").get());
  if (sessSnap.size !== 1) throw new Error("Expected 1 session doc");
  const claimsSnap = await assertSucceeds(admin.collectionGroup("claims").get());
  if (claimsSnap.size !== 1) throw new Error("Expected 1 claim doc");

  // Verified admin can mark claim as Paid, Rejected, or Pending
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").update({ status: "Paid" })
  );
  await assertSucceeds(
    admin.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").update({ status: "Rejected" })
  );

  // Admin cannot alter immutable claim fields or pass invalid status
  await assertFails(
    admin.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").update({
      status: "Paid",
      amount: 9999,
    })
  );
  await assertFails(
    admin.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").update({
      status: "Hacked",
    })
  );
});

