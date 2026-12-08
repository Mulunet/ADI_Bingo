const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const ADMIN_UID = "admin_uid_0";
const ADMIN_EMAIL = "gmulunet@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDrawSequence() {
  const arr = [];
  for (let i = 1; i <= 75; i++) arr.push(i);
  return arr;
}

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated users cannot read or write users, rounds, or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("rooms").where("publicRoom", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Unauth",
      balance: 50,
      wins: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile creation, PII isolation, balance bounds, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Valid create with starting balance 50, withdrawableBalance 0, and wins 0
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@example.com",
      balance: 50,
      withdrawableBalance: 0,
      wins: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Reject starting withdrawableBalance != 0
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      balance: 50,
      withdrawableBalance: 50,
      wins: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Reject starting balance != 50
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      balance: 9999,
      withdrawableBalance: 0,
      wins: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Reject ghost field on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      balance: 50,
      withdrawableBalance: 0,
      wins: 0,
      isAdmin: true,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      balance: 50,
      withdrawableBalance: 0,
      wins: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user PII read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ name: "Hacked", updatedAt: pastDate() }));

  // Owner valid buy-in spend (spend 10 ETB from bonus balance)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 40,
      withdrawableBalance: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot inflate withdrawableBalance above balance
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 30,
      withdrawableBalance: 50,
      updatedAt: pastDate(800),
    })
  );

  // Owner cannot artificially mint >50000 coins on self-update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 100000,
      withdrawableBalance: 100000,
      wins: 1,
      updatedAt: pastDate(500),
    })
  );

  // Owner cannot mutate createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Alice2",
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );
});

test("Bootstrapped admin email check enforces email_verified == true and allows Back Office management", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@example.com",
      balance: 50,
      withdrawableBalance: 0,
      wins: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Spoofed email without email_verified == true MUST fail
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofedAdminDb.collection("users").get());
  await assertFails(spoofedAdminDb.collection("users").doc(ALICE_UID).delete());

  // Verified admin succeeds
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(verifiedAdminDb.collection("users").get());
  await assertSucceeds(
    verifiedAdminDb.collection("users").doc(ALICE_UID).update({
      balance: 200,
      wins: 3,
      updatedAt: pastDate(1000),
    })
  );
});

test("User round history subcollection enforces owner isolation and immutability", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      balance: 50,
      wins: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rounds").doc("round_1").set({
      userId: ALICE_UID,
      mode: "FAST_BINGO",
      gameType: "HALF_HOUSE",
      cardCount: 10,
      cost: 100,
      prize: 100,
      bingosWon: 1,
      winningPattern: "Half House (12/24)",
      calledBallsCount: 28,
      createdAt: pastDate(1000),
    })
  );

  // Reject round with cost < 10 ETB minimum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rounds").doc("round_cheap").set({
      userId: ALICE_UID,
      mode: "FAST_BINGO",
      gameType: "ONE_LINE",
      cardCount: 1,
      cost: 2,
      prize: 0,
      bingosWon: 0,
      createdAt: pastDate(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("rounds").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rounds").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("rounds").doc("round_1").update({ prize: 999 })
  );
});

test("Multiplayer rooms lifecycle: create, public/private query alignment, join, draw, and terminal winner lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const roomCode = "AB12CD";

  // Reject room with cardPrice < 10 ETB
  await assertFails(
    aliceDb.collection("rooms").doc("BAD001").set({
      roomCode: "BAD001",
      hostId: ALICE_UID,
      hostName: "Alice",
      publicRoom: true,
      status: "waiting",
      gameType: "FULL_HOUSE",
      cardPrice: 2,
      potAmount: 4,
      playerCount: 1,
      memberUids: [ALICE_UID],
      memberRoster: [`${ALICE_UID}|Alice|2`],
      drawSequence: validDrawSequence(),
      drawnCount: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Create public waiting room (10 ETB Full House)
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).set({
      roomCode,
      hostId: ALICE_UID,
      hostName: "Alice",
      publicRoom: true,
      status: "waiting",
      gameType: "FULL_HOUSE",
      cardPrice: 10,
      potAmount: 20,
      playerCount: 1,
      memberUids: [ALICE_UID],
      memberRoster: [`${ALICE_UID}|Alice|2`],
      drawSequence: validDrawSequence(),
      drawnCount: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Create private waiting room (20 ETB Half House)
  const privateCode = "PRV999";
  await assertSucceeds(
    aliceDb.collection("rooms").doc(privateCode).set({
      roomCode: privateCode,
      hostId: ALICE_UID,
      hostName: "Alice",
      publicRoom: false,
      status: "waiting",
      gameType: "HALF_HOUSE",
      cardPrice: 20,
      potAmount: 20,
      playerCount: 1,
      memberUids: [ALICE_UID],
      memberRoster: [`${ALICE_UID}|Alice|1`],
      drawSequence: validDrawSequence(),
      drawnCount: 0,
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );

  // Aligned public query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("rooms").where("publicRoom", "==", true).where("status", "==", "waiting").get()
  );
  await assertFails(bobDb.collection("rooms").get());

  // Direct lookup by private roomCode succeeds
  await assertSucceeds(bobDb.collection("rooms").doc(privateCode).get());

  // Bob joins public room (3 cards * 10 ETB = +30 ETB -> potAmount = 50)
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberRoster: [`${ALICE_UID}|Alice|2`, `${BOB_UID}|Bob|3`],
      playerCount: 2,
      potAmount: 50,
      updatedAt: pastDate(2000),
    })
  );

  // Non-host Bob cannot start room
  await assertFails(
    bobDb.collection("rooms").doc(roomCode).update({
      status: "playing",
      updatedAt: pastDate(1500),
    })
  );

  // Host Alice starts countdown -> playing
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).update({
      status: "countdown",
      updatedAt: pastDate(1400),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).update({
      status: "playing",
      updatedAt: pastDate(1300),
    })
  );

  // Host Alice advances ball draw
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).update({
      drawnCount: 5,
      updatedAt: pastDate(1200),
    })
  );

  // Bob claims Bingo first on card #487 (1..500 range) -> terminal lock to finished
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomCode).update({
      status: "finished",
      winnerId: BOB_UID,
      winnerName: "Bob",
      winningPattern: "Four Corners",
      winningCardId: 487,
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: Alice cannot overwrite finished winner or rewind drawnCount
  await assertFails(
    aliceDb.collection("rooms").doc(roomCode).update({
      status: "finished",
      winnerId: ALICE_UID,
      winnerName: "Alice",
      winningPattern: "Horizontal Line",
      winningCardId: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc(roomCode).update({
      drawnCount: 6,
      updatedAt: pastDate(400),
    })
  );
});

test("Wallet transactions: Telebirr/CBE deposit, withdrawal escrow, query isolation, and admin approval", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      phone: "+251955005400",
      balance: 200,
      wins: 0,
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Owner submits a valid Telebirr deposit request (PENDING)
  await assertSucceeds(
    aliceDb.collection("walletTransactions").doc("dep_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      type: "DEPOSIT",
      method: "TELEBIRR",
      amount: 100,
      accountNumber: "+251955005400",
      accountHolderName: "Alice Tesfaye",
      referenceCode: "BGC992817",
      status: "PENDING",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Cannot self-approve deposit or create pre-approved deposit
  await assertFails(
    aliceDb.collection("walletTransactions").doc("dep_cheat").set({
      userId: ALICE_UID,
      userName: "Alice",
      type: "DEPOSIT",
      method: "CBE",
      amount: 500,
      accountNumber: "1000123456789",
      accountHolderName: "Alice Tesfaye",
      referenceCode: "FT24001",
      status: "APPROVED",
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    aliceDb.collection("walletTransactions").doc("dep_1").update({
      status: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );

  // Deposit without reference code fails
  await assertFails(
    aliceDb.collection("walletTransactions").doc("dep_noref").set({
      userId: ALICE_UID,
      userName: "Alice",
      type: "DEPOSIT",
      method: "CBE",
      amount: 100,
      accountNumber: "1000123456789",
      accountHolderName: "Alice Tesfaye",
      status: "PENDING",
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Owner can deduct withdrawal escrow on user profile & submit CBE withdrawal request
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 150,
      withdrawableBalance: 100,
      updatedAt: pastDate(1200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("walletTransactions").doc("wd_1").set({
      userId: ALICE_UID,
      userName: "Alice",
      type: "WITHDRAW",
      method: "CBE",
      amount: 50,
      accountNumber: "1000123456789",
      accountHolderName: "Alice Tesfaye",
      status: "PENDING",
      createdAt: pastDate(1200),
      updatedAt: pastDate(1200),
    })
  );

  // Query alignment: owner filtered query succeeds; cross-user / unfiltered non-admin fails
  await assertSucceeds(
    aliceDb.collection("walletTransactions").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(bobDb.collection("walletTransactions").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("walletTransactions").get());

  // Verified admin lists all & approves deposit
  await assertSucceeds(adminDb.collection("walletTransactions").get());
  await assertSucceeds(
    adminDb.collection("walletTransactions").doc("dep_1").update({
      status: "APPROVED",
      adminNote: "Verified Telebirr ref",
      updatedAt: pastDate(500),
    })
  );
});

