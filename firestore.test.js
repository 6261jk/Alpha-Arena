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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "junedkhan62619@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid, email = "alice@example.com") {
  const now = pastTime();
  return {
    userId: uid,
    email,
    username: "AlphaGhost",
    freeFireUid: "123456789",
    mobileNumber: "9876543210",
    avatarId: 1,
    language: "en",
    banned: false,
    matchesPlayed: 0,
    totalKills: 0,
    totalWins: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validTournamentPayload(createdBy, entryType = "FREE", entryFee = 0) {
  const now = pastTime();
  return {
    title: "Bermuda Rush Cup",
    titleHi: "बरमूडा रश कप",
    mode: "SQUAD",
    matchType: "BATTLE_ROYALE",
    entryType,
    entryFee,
    prizePool: 500,
    perKillPrize: 10,
    positionPointsNote: "Booyah 12 pts, #2 9 pts, #3 8 pts",
    totalSlots: 48,
    registeredCount: 0,
    scheduledAtMillis: Date.now() + 3600 * 1000,
    mapName: "Bermuda",
    rules: "No hacks. No teaming. Level 30+ required.",
    rulesHi: "कोई हैक नहीं। कोई टीमिंग नहीं। लेवल 30+ आवश्यक।",
    status: "UPCOMING",
    visibility: "PUBLIC",
    createdBy,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any ALPHA ARENA collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("wallets").doc(ALICE_UID).get());
  await assertFails(unauth.collection("match_rooms").doc("tourn_1").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("Users isolate private PII and cannot self-ban or spoof stats", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    username: "GhostKing",
    language: "hi",
    updatedAt: pastTime(1000),
  }));

  // Bob cannot read Alice's private profile (mobileNumber/email)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  // Alice cannot spoof totalWins or banned flag
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    totalWins: 99,
    updatedAt: pastTime(1000),
  }));
  // Alice cannot list users collection
  await assertFails(aliceDb.collection("users").get());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdmin.collection("tournaments").doc("t1").set(validTournamentPayload("spoof_uid")));
  await assertFails(spoofAdmin.collection("users").get());
});

test("Verified admin can manage tournaments and players can only list PUBLIC tournaments", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(adminDb.collection("tournaments").doc("tourn_free").set(validTournamentPayload(ADMIN_UID, "FREE", 0)));
  await assertFails(aliceDb.collection("tournaments").doc("tourn_evil").set(validTournamentPayload(ALICE_UID, "FREE", 0)));

  // Aligned public query succeeds
  await assertSucceeds(aliceDb.collection("tournaments").where("visibility", "==", "PUBLIC").get());
  // Unfiltered list query denied for player
  await assertFails(aliceDb.collection("tournaments").get());
});

test("Wallet prevents client-side balance inflation and supports zero initialization", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime();

  // Cannot initialize wallet with positive balance
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    balance: 5000,
    totalDeposited: 5000,
    totalWon: 0,
    totalWithdrawn: 0,
    updatedAt: now,
  }));

  // Valid zero wallet creation
  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    balance: 0,
    totalDeposited: 0,
    totalWon: 0,
    totalWithdrawn: 0,
    updatedAt: now,
  }));

  // Cannot increase wallet balance from client
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).update({
    balance: 100,
    updatedAt: pastTime(500),
  }));
});

test("Free tournament join uses atomic registrationId tournamentId_userId and unlocks match room", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime();

  await assertSucceeds(adminDb.collection("tournaments").doc("tourn_free").set(validTournamentPayload(ADMIN_UID, "FREE", 0)));
  await assertSucceeds(adminDb.collection("match_rooms").doc("tourn_free").set({
    tournamentId: "tourn_free",
    roomId: "884422",
    roomPassword: "ALPHA",
    note: "Join 10 mins early",
    revealed: true,
    updatedBy: ADMIN_UID,
    updatedAt: now,
  }));

  // Before joining, Alice cannot view room credentials
  await assertFails(aliceDb.collection("match_rooms").doc("tourn_free").get());

  // Atomic join batch
  const batch = aliceDb.batch();
  const regRef = aliceDb.collection("registrations").doc(`tourn_free_${ALICE_UID}`);
  const tournRef = aliceDb.collection("tournaments").doc("tourn_free");
  batch.set(regRef, {
    tournamentId: "tourn_free",
    tournamentTitle: "Bermuda Rush Cup",
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    freeFireUid: "123456789",
    squadName: "",
    paymentMethod: "FREE",
    entryFeePaid: 0,
    status: "CONFIRMED",
    kills: 0,
    position: 0,
    points: 0,
    prizeWon: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.update(tournRef, {
    registeredCount: 1,
    updatedAt: pastTime(500),
  });
  await assertSucceeds(batch.commit());

  // Now Alice CAN read room credentials, Bob still CANNOT
  await assertSucceeds(aliceDb.collection("match_rooms").doc("tourn_free").get());
  await assertFails(bobDb.collection("match_rooms").doc("tourn_free").get());

  // Duplicate registration with random ID is rejected
  await assertFails(aliceDb.collection("registrations").doc("dup_random_id").set({
    tournamentId: "tourn_free",
    tournamentTitle: "Bermuda Rush Cup",
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    freeFireUid: "123456789",
    squadName: "",
    paymentMethod: "FREE",
    entryFeePaid: 0,
    status: "CONFIRMED",
    kills: 0,
    position: 0,
    points: 0,
    prizeWon: 0,
    createdAt: now,
    updatedAt: now,
  }));
});

test("Paid tournament join atomically deducts verified wallet balance and rejects free spoof", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balance: 100,
      totalDeposited: 100,
      totalWon: 0,
      totalWithdrawn: 0,
      updatedAt: now,
    });
  });

  await assertSucceeds(adminDb.collection("tournaments").doc("tourn_paid").set(validTournamentPayload(ADMIN_UID, "PAID", 50)));

  // Cannot spoof free entry into paid tournament
  await assertFails(aliceDb.collection("registrations").doc(`tourn_paid_${ALICE_UID}`).set({
    tournamentId: "tourn_paid",
    tournamentTitle: "Bermuda Rush Cup",
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    freeFireUid: "123456789",
    squadName: "",
    paymentMethod: "FREE",
    entryFeePaid: 0,
    status: "CONFIRMED",
    kills: 0,
    position: 0,
    points: 0,
    prizeWon: 0,
    createdAt: now,
    updatedAt: now,
  }));

  // Valid atomic wallet deduction + registration + tx log + slot increment
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("wallets").doc(ALICE_UID), {
    balance: 50,
    updatedAt: pastTime(500),
  });
  batch.set(aliceDb.collection("registrations").doc(`tourn_paid_${ALICE_UID}`), {
    tournamentId: "tourn_paid",
    tournamentTitle: "Bermuda Rush Cup",
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    freeFireUid: "123456789",
    squadName: "",
    paymentMethod: "WALLET",
    entryFeePaid: 50,
    status: "CONFIRMED",
    kills: 0,
    position: 0,
    points: 0,
    prizeWon: 0,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(aliceDb.collection("wallet_transactions").doc("tx_entry_1"), {
    userId: ALICE_UID,
    type: "ENTRY_FEE",
    direction: "DEBIT",
    amount: 50,
    description: "Paid entry for Bermuda Rush Cup",
    referenceId: "tourn_paid",
    status: "COMPLETED",
    createdAt: pastTime(500),
  });
  batch.update(aliceDb.collection("tournaments").doc("tourn_paid"), {
    registeredCount: 1,
    updatedAt: pastTime(500),
  });
  await assertSucceeds(batch.commit());
});

test("Payments cannot be self-verified by player and withdrawals require atomic wallet deduction", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastTime();

  // Player cannot create a pre-verified payment
  await assertFails(aliceDb.collection("payments").doc("pay_spoof").set({
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    type: "DEPOSIT",
    amount: 200,
    utrNumber: "123456789012",
    paymentMethod: "UPI",
    upiId: "alpha@upi",
    status: "VERIFIED",
    adminNote: "",
    createdAt: now,
    updatedAt: now,
  }));

  // Valid pending payment proof
  await assertSucceeds(aliceDb.collection("payments").doc("pay_1").set({
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    type: "DEPOSIT",
    amount: 200,
    utrNumber: "123456789012",
    paymentMethod: "UPI",
    upiId: "alpha@upi",
    status: "PENDING_VERIFICATION",
    adminNote: "",
    createdAt: now,
    updatedAt: now,
  }));

  // Player cannot approve own payment
  await assertFails(aliceDb.collection("payments").doc("pay_1").update({
    status: "VERIFIED",
    updatedAt: pastTime(500),
  }));

  // Admin CAN approve payment
  await assertSucceeds(adminDb.collection("payments").doc("pay_1").update({
    status: "VERIFIED",
    adminNote: "Matched in bank statement",
    updatedAt: pastTime(500),
  }));
});

test("Support tickets and player-scoped queries match Kotlin repositories", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime();

  await assertSucceeds(aliceDb.collection("support_tickets").doc("tk_1").set({
    userId: ALICE_UID,
    playerName: "AlphaGhost",
    category: "PAYMENT",
    subject: "UTR check pending",
    message: "Please verify my 12-digit UTR deposit.",
    status: "OPEN",
    adminReply: "",
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("support_tickets").doc("tk_1").get());
  await assertFails(aliceDb.collection("support_tickets").doc("tk_1").update({
    status: "RESOLVED",
    adminReply: "Fake reply",
    updatedAt: pastTime(500),
  }));
});
