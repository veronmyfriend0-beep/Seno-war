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

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    callsign: "SEDO_Alpha",
    selectedCharacter: "SEDO",
    selectedOutfit: "sedo_desert_ops",
    selectedWeaponSkin: "desert_gold",
    xp: 0,
    level: 1,
    coins: 250,
    kills: 0,
    deaths: 0,
    wins: 0,
    matchesPlayed: 0,
    dungeonStageUnlocked: 1,
    dailyStreak: 0,
    lastDailyClaimDay: "",
    rankTier: "BRONZE",
    unlockedCosmetics: ["sedo_desert_ops", "mno_shadow_rose", "desert_gold"],
    completedAchievements: [],
    createdAt: now,
    updatedAt: now,
  };
}

function validRoomPayload(hostId, now) {
  return {
    hostId,
    hostName: "SEDO_Alpha",
    roomCode: "SN482K",
    mode: "BATTLE_ROYALE",
    mapId: "desert_battlefield",
    status: "WAITING",
    publicRoom: true,
    maxPlayers: 8,
    memberUids: [hostId],
    safeZoneRadius: 1200,
    winnerId: "",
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

test("Unauthenticated users cannot read or write any SENO collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertFails(unauthDb.collection("rooms").where("status", "==", "WAITING").get());
  await assertFails(unauthDb.collection("leaderboard").where("score", ">=", 0).get());
});

test("User profile create, partial update, cross-user isolation, and ghost field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Valid create
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created)));

  // Reject ghost field / @DocumentId id field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, created),
      id: BOB_UID,
    })
  );

  // Valid partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 500,
      xp: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 9999, updatedAt: new Date(Date.now() - 500) }));
});

test("User subcollections: match_history, transactions, missions, friends", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("match_history").doc("m1").set({
      mode: "DUNGEON_COOP",
      mapId: "ancient_dungeon",
      characterId: "SEDO",
      kills: 14,
      damageDealt: 1850,
      coinsEarned: 140,
      xpEarned: 220,
      outcome: "VICTORY",
      durationSeconds: 185,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx1").set({
      itemId: "sedo_stealth_black",
      itemType: "OUTFIT",
      costCoins: 200,
      balanceAfter: 50,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("daily_kills").set({
      titleKey: "mission_eliminate_15",
      progress: 5,
      target: 15,
      rewardCoins: 100,
      claimed: false,
      resetPeriod: "DAILY",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("missions").doc("daily_kills").update({
      progress: 15,
      claimed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("match_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
});

test("Leaderboard allows filtered non-negative list and owner-only write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "SEDO_Alpha",
      selectedCharacter: "SEDO",
      rankTier: "GOLD",
      level: 5,
      kills: 42,
      wins: 6,
      score: 1450,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("leaderboard").where("score", ">=", 0).get());
  await assertFails(bobDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ score: 99999, updatedAt: now }));
});

test("Multiplayer rooms, join/leave, player sync, room chat, and terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("rooms").doc("room_1").set(validRoomPayload(ALICE_UID, now)));

  // Waiting room query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("rooms").where("status", "==", "WAITING").get());
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob creates his RoomPlayer document
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("players").doc(BOB_UID).set({
      roomId: "room_1",
      playerUid: BOB_UID,
      callsign: "MNO_Rose",
      characterId: "MNO",
      outfitId: "mno_shadow_rose",
      team: "BRAVO",
      ready: true,
      x: 420.0,
      y: 300.0,
      vx: 0.0,
      vy: 0.0,
      aimAngle: 0.0,
      animState: "IDLE",
      facingRight: true,
      hp: 100,
      armor: 50,
      weaponId: "kestrel_ar",
      kills: 0,
      deaths: 0,
      alive: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob queries room players with roomId filter
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("players").where("roomId", "==", "room_1").get()
  );

  // Bob sends room chat message
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("messages").doc("msg1").set({
      roomId: "room_1",
      senderId: BOB_UID,
      senderName: "MNO_Rose",
      channel: "ROOM",
      text: "Ready for battle!",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Alice fires SHOT and registers HIT; Bob broadcasts ELIMINATE
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("events").doc("ev_shot").set({
      roomId: "room_1",
      senderId: ALICE_UID,
      eventType: "SHOT",
      x: 280.0,
      y: 694.0,
      dx: 1200.0,
      dy: 0.0,
      weaponId: "kestrel_ar",
      damage: 0,
      targetUid: "",
      createdAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("events").doc("ev_hit").set({
      roomId: "room_1",
      senderId: ALICE_UID,
      eventType: "HIT",
      x: 0.0,
      y: 0.0,
      dx: 0.0,
      dy: 0.0,
      weaponId: "kestrel_ar",
      damage: 34,
      targetUid: BOB_UID,
      createdAt: new Date(Date.now() - 700),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("events").doc("ev_elim").set({
      roomId: "room_1",
      senderId: BOB_UID,
      eventType: "ELIMINATE",
      x: 0.0,
      y: 0.0,
      dx: 0.0,
      dy: 0.0,
      weaponId: "kestrel_ar",
      damage: 0,
      targetUid: ALICE_UID,
      createdAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("events").where("roomId", "==", "room_1").get()
  );

  // Host starts and finishes room; terminal lock blocks further updates
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").update({
      status: "FINISHED",
      winnerId: ALICE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc("room_1").update({
      status: "WAITING",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
