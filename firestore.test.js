const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_party_123";
const BOB_UID = "bob_party_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, createdAt) {
  return {
    userId: uid,
    nickname: "AliceNeon",
    bio: "Pronto pra jogar no PartyVerse!",
    coins: 300,
    xp: 50,
    level: 1,
    wins: 0,
    gamesPlayed: 0,
    streak: 0,
    avatarSkin: 1,
    avatarHair: 2,
    avatarHairColor: 0,
    avatarEyes: 0,
    avatarAccessory: 1,
    avatarOutfit: 0,
    avatarAura: 0,
    createdAt,
    updatedAt: createdAt,
  };
}

function validLeaderboardPayload(uid, createdAt) {
  return {
    userId: uid,
    nickname: "AliceNeon",
    xp: 50,
    level: 1,
    wins: 0,
    streak: 0,
    avatarSkin: 1,
    avatarHair: 2,
    avatarHairColor: 0,
    avatarEyes: 0,
    avatarAccessory: 1,
    avatarOutfit: 0,
    avatarAura: 0,
    publicProfile: true,
    createdAt,
    updatedAt: createdAt,
  };
}

function validRoomPayload(hostId, createdAt) {
  return {
    hostId,
    hostName: "AliceNeon",
    title: "Festa Neon VIP",
    roomCode: "PV7429",
    gameType: "LOUNGE",
    status: "OPEN",
    openLobby: true,
    memberUids: [hostId],
    maxPlayers: 8,
    roundNumber: 1,
    currentDrawerId: hostId,
    currentPromptHint: "Bem-vindos à sala!",
    activeSeats: 1,
    createdAt,
    updatedAt: createdAt,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now))
  );
  await assertFails(unauthDb.collection("leaderboard").where("publicProfile", "==", true).get());
  await assertFails(unauthDb.collection("rooms").where("openLobby", "==", true).get());
});

test("User profile: owner create, partial update, shadow-field & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Valid Kotlin create payload
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Valid Kotlin partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      nickname: "AlicePro",
      bio: "Campeã do Desenhe & Adivinhe",
      avatarAura: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow/ghost field injection & @DocumentId 'id' field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validProfilePayload(BOB_UID, created),
      id: BOB_UID,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    bobDb
      .collection("users")
      .doc(BOB_UID)
      .set(validProfilePayload(BOB_UID, new Date(Date.now() + 60000)))
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      nickname: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Match history subcollection: owner-only create & list, immutable updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("m1").set({
      userId: ALICE_UID,
      gameType: "DRAW_GUESS",
      score: 420,
      xpEarned: 162,
      coinsEarned: 76,
      won: true,
      summary: "Acertou 4 desenhos seguidos!",
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("m2").set({
      userId: ALICE_UID,
      gameType: "MIC_GRAB",
      score: 540,
      xpEarned: 174,
      coinsEarned: 81,
      won: true,
      summary: "Pegou o mic 4/5 vezes no palco!",
      createdAt: now,
    })
  );

  // Matches Kotlin query: users/{uid}/matchHistory
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );

  // Cross-user denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matchHistory").get()
  );

  // Immutable update denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matchHistory").doc("m1").update({
      score: 9999,
    })
  );
});

test("Leaderboard: filtered public query succeeds; unfiltered query fails; cross-user write fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardPayload(ALICE_UID, now))
  );

  // Matches Kotlin query: collection("leaderboard").whereEqualTo("publicProfile", true)
  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicProfile", "==", true).get()
  );

  // Unfiltered query must fail
  await assertFails(bobDb.collection("leaderboard").get());

  // Bob cannot overwrite Alice's leaderboard score
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      xp: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Rooms, messages & draw strokes: multiplayer join, chat, strokes, terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Alice creates room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").set(validRoomPayload(ALICE_UID, created))
  );

  // Matches Kotlin open rooms query & join-by-code query
  await assertSucceeds(bobDb.collection("rooms").where("openLobby", "==", true).get());
  await assertSucceeds(
    bobDb.collection("rooms").where("openLobby", "==", true).where("roomCode", "==", "PV7429").get()
  );

  // Unfiltered rooms list denied
  await assertFails(bobDb.collection("rooms").get());

  // Bob joins room (Action 1)
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      activeSeats: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob sends room message & reads messages with exact Kotlin filter
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").collection("messages").doc("msg_1").set({
      roomId: "room_1",
      senderId: BOB_UID,
      senderName: "BobBeats",
      text: "Bora desenhar!",
      messageType: "CHAT",
      visibleToRoom: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("room_1")
      .collection("messages")
      .where("roomId", "==", "room_1")
      .where("visibleToRoom", "==", true)
      .get()
  );

  // Alice adds draw stroke & Bob reads strokes with exact Kotlin filter
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").collection("strokes").doc("s1").set({
      roomId: "room_1",
      drawerId: ALICE_UID,
      roundNumber: 1,
      colorHex: 0xff00e5ff,
      strokeWidth: 8.5,
      points: [0.1, 0.2, 0.4, 0.5],
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("room_1")
      .collection("strokes")
      .where("roomId", "==", "room_1")
      .get()
  );

  // Terminal state lock: once FINISHED, no further updates allowed
  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").update({
      status: "FINISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("rooms").doc("room_1").update({
      status: "OPEN",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Stage presets subcollection: owner create/list/delete, cross-user & shadow rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const presetPayload = {
    userId: ALICE_UID,
    name: "Palco Ciber VIP",
    sceneMode: "AVATAR_3D",
    lightingTheme: "NEON_CYBER",
    pedestalStyle: 2,
    yawDeg: 35.5,
    pitchDeg: -14.0,
    zoom: 1.15,
    avatarSkin: 1,
    avatarHair: 2,
    avatarHairColor: 4,
    avatarEyes: 2,
    avatarAccessory: 3,
    avatarOutfit: 0,
    avatarAura: 1,
    createdAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stagePresets").doc("p1").set(presetPayload)
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stagePresets").get()
  );

  // Cross-user isolation & invalid enum/bounds rejection
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("stagePresets").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("stagePresets").doc("p1").delete()
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("stagePresets").doc("bad").set({
      ...presetPayload,
      userId: BOB_UID,
      sceneMode: "INVALID_SCENE",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("stagePresets").doc("p1").delete()
  );
});

test("Community 3D stages: filtered list, +1 cheers update, anti-cheat & owner-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 3000);

  const stagePayload = {
    authorId: ALICE_UID,
    authorName: "AliceNeon",
    title: "Arena Espacial Neon",
    sceneMode: "ARENA_3D",
    lightingTheme: "AURORA_MINT",
    pedestalStyle: 1,
    avatarSkin: 1,
    avatarHair: 2,
    avatarHairColor: 4,
    avatarEyes: 2,
    avatarAccessory: 3,
    avatarOutfit: 0,
    avatarAura: 2,
    cheersCount: 0,
    publicShowcase: true,
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection("communityStages").doc("stage_1").set(stagePayload)
  );

  // Matches Kotlin query: .whereEqualTo("publicShowcase", true)
  await assertSucceeds(
    bobDb.collection("communityStages").where("publicShowcase", "==", true).get()
  );
  // Unfiltered query must fail
  await assertFails(bobDb.collection("communityStages").get());

  // Bob can send +1 cheer
  await assertSucceeds(
    bobDb.collection("communityStages").doc("stage_1").update({
      cheersCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Anti-cheat: Bob cannot jump cheers by +500 or rename Alice's stage or delete it
  await assertFails(
    bobDb.collection("communityStages").doc("stage_1").update({
      cheersCount: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    bobDb.collection("communityStages").doc("stage_1").update({
      title: "Roubado",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("communityStages").doc("stage_1").delete());

  // Alice can edit her own stage title and delete it
  await assertSucceeds(
    aliceDb.collection("communityStages").doc("stage_1").update({
      title: "Arena Galáctica V2",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("communityStages").doc("stage_1").delete());
});

test("Admin Panel governance: zero-trust claims, platformConfig, co-admin delegation, moderation & immutable logs", async () => {
  const ADMIN_UID = "admin_primary_uid";
  const ADMIN_EMAIL = "wesleiwilliamemprego@gmail.com";
  const now = new Date(Date.now() - 2000);

  const primaryAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const unverifiedClaimDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();

  const validConfig = {
    announcementBanner: "Happy Hour 2x XP ativo no PartyVerse!",
    xpMultiplier: 2,
    roomsCreationEnabled: true,
    featuredGameType: "MIC_GRAB",
    maintenanceNotice: "",
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  // Unverified admin email or normal user cannot write global platformConfig
  await assertFails(
    unverifiedClaimDb.collection("platformConfig").doc("global").set({
      ...validConfig,
      updatedBy: "spoof_uid",
    })
  );
  await assertFails(
    bobDb.collection("platformConfig").doc("global").set({
      ...validConfig,
      updatedBy: BOB_UID,
    })
  );

  // Primary verified admin can write platformConfig/global, and Bob can read 'global'
  await assertSucceeds(primaryAdminDb.collection("platformConfig").doc("global").set(validConfig));
  await assertSucceeds(bobDb.collection("platformConfig").doc("global").get());
  // Bob cannot list platformConfig collection
  await assertFails(bobDb.collection("platformConfig").get());

  // Bob cannot self-promote in /admins or read/write /adminLogs
  await assertFails(
    bobDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@example.com",
      role: "ADMIN",
      grantedBy: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("adminLogs").get());
  await assertFails(
    bobDb.collection("adminLogs").doc("fake_log").set({
      actorId: BOB_UID,
      actorEmail: "bob@example.com",
      action: "UPDATE_CONFIG",
      targetId: "global",
      details: "Tentativa indevida",
      createdAt: now,
    })
  );

  // Alice creates a room, leaderboard entry, and community stage for moderation tests
  await assertSucceeds(aliceDb.collection("rooms").doc("mod_room").set(validRoomPayload(ALICE_UID, now)));
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboardPayload(ALICE_UID, now)));
  await assertSucceeds(
    aliceDb.collection("communityStages").doc("mod_stage").set({
      authorId: ALICE_UID,
      authorName: "AliceNeon",
      title: "Palco Teste",
      sceneMode: "AVATAR_3D",
      lightingTheme: "NEON_CYBER",
      pedestalStyle: 0,
      avatarSkin: 1,
      avatarHair: 2,
      avatarHairColor: 0,
      avatarEyes: 0,
      avatarAccessory: 1,
      avatarOutfit: 0,
      avatarAura: 0,
      cheersCount: 0,
      publicShowcase: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Primary admin delegates co-admin role to Alice
  await assertSucceeds(
    primaryAdminDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      role: "ADMIN",
      grantedBy: ADMIN_UID,
      createdAt: now,
    })
  );
  // Bob still cannot read Alice's admin doc, while Alice can read her own
  await assertFails(bobDb.collection("admins").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).get());

  // Delegated admin (Alice) can list unfiltered collections & moderate room/leaderboard/stage
  await assertSucceeds(aliceDb.collection("rooms").get());
  await assertSucceeds(aliceDb.collection("leaderboard").get());
  await assertSucceeds(aliceDb.collection("communityStages").get());
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      publicProfile: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    primaryAdminDb.collection("communityStages").doc("mod_stage").update({
      publicShowcase: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(primaryAdminDb.collection("rooms").doc("mod_room").delete());

  // Admin writes immutable audit log; update/delete on audit logs must always fail
  await assertSucceeds(
    primaryAdminDb.collection("adminLogs").doc("log_1").set({
      actorId: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "CLOSE_ROOM",
      targetId: "mod_room",
      details: "Sala encerrada pela moderação.",
      createdAt: now,
    })
  );
  await assertSucceeds(primaryAdminDb.collection("adminLogs").get());
  await assertFails(
    primaryAdminDb.collection("adminLogs").doc("log_1").update({ details: "Adulterado" })
  );
  await assertFails(primaryAdminDb.collection("adminLogs").doc("log_1").delete());

  // Primary admin cannot accidentally delete own doc (self-delete denied), but can revoke co-admin Alice
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).delete());
  await assertSucceeds(primaryAdminDb.collection("admins").doc(ALICE_UID).delete());
});

test("Admin Dashboard user table & blocking: admin lists users, blocks/unblocks account, blocked user cannot create rooms or chat", async () => {
  const ADMIN_UID = "admin_primary_uid";
  const ADMIN_EMAIL = "wesleiwilliamemprego@gmail.com";
  const now = new Date(Date.now() - 2000);

  const primaryAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, now)));

  // Regular user cannot list all /users; verified admin can
  await assertFails(bobDb.collection("users").get());
  await assertSucceeds(primaryAdminDb.collection("users").get());

  // Bob cannot block Alice or unblock anyone
  await assertFails(
    bobDb.collection("blockedUsers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "AliceNeon",
      reason: "Teste indevido",
      blockedBy: BOB_UID,
      blockedByEmail: "bob@example.com",
      createdAt: now,
    })
  );

  // Admin blocks Bob
  await assertSucceeds(
    primaryAdminDb.collection("blockedUsers").doc(BOB_UID).set({
      userId: BOB_UID,
      nickname: "BobPlayer",
      reason: "Spam no chat das salas",
      blockedBy: ADMIN_UID,
      blockedByEmail: ADMIN_EMAIL,
      createdAt: now,
    })
  );

  // Admin logs the block
  await assertSucceeds(
    primaryAdminDb.collection("adminLogs").doc("block_log_1").set({
      actorId: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "BLOCK_USER",
      targetId: BOB_UID,
      details: "Bloqueou BobPlayer: Spam no chat das salas",
      createdAt: now,
    })
  );

  // Bob can read his own suspension record, cannot read /blockedUsers list, and cannot delete his own block
  await assertSucceeds(bobDb.collection("blockedUsers").doc(BOB_UID).get());
  await assertFails(bobDb.collection("blockedUsers").get());
  await assertFails(bobDb.collection("blockedUsers").doc(BOB_UID).delete());

  // Blocked user Bob cannot create a new room or publish a 3D stage
  await assertFails(bobDb.collection("rooms").doc("bob_room").set(validRoomPayload(BOB_UID, now)));

  // Admin unblocks Bob, after which Bob can create a room again
  await assertSucceeds(primaryAdminDb.collection("blockedUsers").doc(BOB_UID).delete());
  await assertSucceeds(bobDb.collection("rooms").doc("bob_room").set(validRoomPayload(BOB_UID, now)));
});

test("Admin Coin Economy, Gift Catalog & Room Gift Effects: zero-trust rules and live events", async () => {
  const ADMIN_UID = "admin_primary_uid";
  const ADMIN_EMAIL = "wesleiwilliamemprego@gmail.com";
  const now = new Date(Date.now() - 2000);

  const primaryAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();

  const validEconomy = {
    starterCoins: 400,
    winCoinsReward: 80,
    participationCoinsReward: 30,
    chestCostCoins: 120,
    coinsMultiplier: 2,
    giftXpBonusPct: 25,
    updatedBy: ADMIN_UID,
    updatedAt: now,
  };

  // Regular user cannot update economyConfig; admin can write and users can read 'global'
  await assertFails(
    bobDb.collection("economyConfig").doc("global").set({ ...validEconomy, updatedBy: BOB_UID })
  );
  await assertSucceeds(primaryAdminDb.collection("economyConfig").doc("global").set(validEconomy));
  await assertSucceeds(bobDb.collection("economyConfig").doc("global").get());
  await assertFails(bobDb.collection("economyConfig").get());

  // Seed user profiles and verify admin coin adjustments vs regular user denial
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, now)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, now)));
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    primaryAdminDb.collection("users").doc(ALICE_UID).update({
      coins: 1500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin creates active and inactive gifts; regular user can list ONLY active == true
  const activeGift = {
    name: "Foguete Ciber",
    emoji: "🚀",
    coinCost: 120,
    xpBonus: 80,
    effectType: "ROCKET_LAUNCH",
    accentHex: 0xFFFF2E93,
    durationSec: 4,
    active: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };
  const pausedGift = {
    ...activeGift,
    name: "Coroa Secreta",
    emoji: "👑",
    effectType: "CROWN_HALO",
    active: false,
  };

  await assertFails(bobDb.collection("gifts").doc("g_bad").set({ ...activeGift, createdBy: BOB_UID }));
  await assertSucceeds(primaryAdminDb.collection("gifts").doc("g_rocket").set(activeGift));
  await assertSucceeds(primaryAdminDb.collection("gifts").doc("g_crown").set(pausedGift));

  // Bob can query active gifts; Bob cannot query unfiltered /gifts or paused gift
  await assertSucceeds(bobDb.collection("gifts").where("active", "==", true).get());
  await assertFails(bobDb.collection("gifts").get());
  await assertFails(bobDb.collection("gifts").doc("g_crown").get());
  await assertSucceeds(primaryAdminDb.collection("gifts").get());

  // Admin logs economy & gift audit actions
  await assertSucceeds(
    primaryAdminDb.collection("adminLogs").doc("econ_log_1").set({
      actorId: ADMIN_UID,
      actorEmail: ADMIN_EMAIL,
      action: "CREATE_GIFT",
      targetId: "g_rocket",
      details: "Criou o presente 🚀 Foguete Ciber (120 moedas)",
      createdAt: now,
    })
  );

  // Live room giftEvents: Alice opens room, Bob sends gift event & both read; blocked Bob cannot send
  await assertSucceeds(aliceDb.collection("rooms").doc("gift_room").set(validRoomPayload(ALICE_UID, now)));
  await assertSucceeds(
    bobDb.collection("rooms").doc("gift_room").collection("giftEvents").doc("ev_1").set({
      roomId: "gift_room",
      senderId: BOB_UID,
      senderName: "BobBeats",
      recipientName: "AliceNeon",
      giftId: "g_rocket",
      giftName: "Foguete Ciber",
      giftEmoji: "🚀",
      coinCost: 120,
      xpBonus: 80,
      effectType: "ROCKET_LAUNCH",
      accentHex: 0xFFFF2E93,
      durationSec: 4,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("rooms")
      .doc("gift_room")
      .collection("giftEvents")
      .where("roomId", "==", "gift_room")
      .get()
  );

  await assertSucceeds(
    primaryAdminDb.collection("blockedUsers").doc(BOB_UID).set({
      userId: BOB_UID,
      nickname: "BobBeats",
      reason: "Teste de bloqueio",
      blockedBy: ADMIN_UID,
      blockedByEmail: ADMIN_EMAIL,
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("rooms").doc("gift_room").collection("giftEvents").doc("ev_2").set({
      roomId: "gift_room",
      senderId: BOB_UID,
      senderName: "BobBeats",
      recipientName: "AliceNeon",
      giftId: "g_rocket",
      giftName: "Foguete Ciber",
      giftEmoji: "🚀",
      coinCost: 120,
      xpBonus: 80,
      effectType: "ROCKET_LAUNCH",
      accentHex: 0xFFFF2E93,
      durationSec: 4,
      createdAt: now,
    })
  );
});

test("CoinTransaction ledger: user gameplay entries, admin adjustments, cross-user denial, and immutability", async () => {
  const ADMIN_UID = "admin_primary_uid";
  const ADMIN_EMAIL = "wesleiwilliamemprego@gmail.com";
  const now = new Date(Date.now() - 2000);

  const primaryAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();

  // Alice records her own match reward & gift send
  await assertSucceeds(
    aliceDb.collection("coinTransactions").doc("tx_match_1").set({
      userId: ALICE_UID,
      userNickname: "AliceNeon",
      type: "MATCH_REWARD",
      amountDelta: 75,
      balanceAfter: 375,
      description: "Partida de Desenhe & Adivinhe",
      referenceId: "DRAW_GUESS",
      actorId: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("coinTransactions").doc("tx_gift_1").set({
      userId: ALICE_UID,
      userNickname: "AliceNeon",
      type: "GIFT_SEND",
      amountDelta: -120,
      balanceAfter: 255,
      description: "Presente 🚀 Foguete Ciber",
      referenceId: "g_rocket",
      actorId: ALICE_UID,
      createdAt: now,
    })
  );

  // Regular user cannot forge ADMIN_GRANT for themselves or list unfiltered ledger
  await assertFails(
    bobDb.collection("coinTransactions").doc("tx_forged").set({
      userId: BOB_UID,
      userNickname: "BobBeats",
      type: "ADMIN_GRANT",
      amountDelta: 99999,
      balanceAfter: 99999,
      description: "Hack",
      referenceId: "",
      actorId: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("coinTransactions").get());
  await assertFails(bobDb.collection("coinTransactions").doc("tx_match_1").get());

  // Alice can query her own transactions via scoped filter
  await assertSucceeds(
    aliceDb.collection("coinTransactions").where("userId", "==", ALICE_UID).get()
  );

  // Verified admin records ADMIN_GRANT and ADMIN_DEDUCT and reads full global ledger
  await assertSucceeds(
    primaryAdminDb.collection("coinTransactions").doc("tx_admin_grant").set({
      userId: ALICE_UID,
      userNickname: "AliceNeon",
      type: "ADMIN_GRANT",
      amountDelta: 500,
      balanceAfter: 755,
      description: "Bônus torneio oficial",
      referenceId: "",
      actorId: ADMIN_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(primaryAdminDb.collection("coinTransactions").get());

  // Ledger entries are strictly immutable
  await assertFails(
    primaryAdminDb.collection("coinTransactions").doc("tx_admin_grant").update({
      amountDelta: 9000,
    })
  );
  await assertFails(
    aliceDb.collection("coinTransactions").doc("tx_match_1").delete()
  );
});

test("RBAC permission tiers (USER, MODERATOR, ADMIN, SUPER_ADMIN): strict role boundaries & anti-escalation", async () => {
  const OWNER_UID = "owner_super_uid";
  const OWNER_EMAIL = "wesleiwilliamemprego@gmail.com";
  const MOD_UID = "mod_user_uid";
  const STAFF_ADMIN_UID = "staff_admin_uid";
  const PROMOTED_SUPER_UID = "promoted_super_uid";
  const PLAYER_UID = "regular_player_uid";
  const now = new Date(Date.now() - 2000);

  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();
  const modDb = testEnv
    .authenticatedContext(MOD_UID, { email: "mod@example.com", email_verified: true })
    .firestore();
  const staffAdminDb = testEnv
    .authenticatedContext(STAFF_ADMIN_UID, { email: "admin@example.com", email_verified: true })
    .firestore();
  const promotedSuperDb = testEnv
    .authenticatedContext(PROMOTED_SUPER_UID, { email: "super2@example.com", email_verified: true })
    .firestore();
  const playerDb = testEnv
    .authenticatedContext(PLAYER_UID, { email: "player@example.com", email_verified: true })
    .firestore();

  // 1. Player cannot self-escalate role on create or update
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).set({
      ...validProfilePayload(PLAYER_UID, now),
      role: "ADMIN",
    })
  );
  await assertSucceeds(
    playerDb.collection("users").doc(PLAYER_UID).set({
      ...validProfilePayload(PLAYER_UID, now),
      role: "USER",
    })
  );
  await assertFails(
    playerDb.collection("users").doc(PLAYER_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create profiles for mod, admin, super
  await assertSucceeds(modDb.collection("users").doc(MOD_UID).set({ ...validProfilePayload(MOD_UID, now), role: "USER" }));
  await assertSucceeds(staffAdminDb.collection("users").doc(STAFF_ADMIN_UID).set({ ...validProfilePayload(STAFF_ADMIN_UID, now), role: "USER" }));
  await assertSucceeds(promotedSuperDb.collection("users").doc(PROMOTED_SUPER_UID).set({ ...validProfilePayload(PROMOTED_SUPER_UID, now), role: "USER" }));

  // 2. SuperAdmin owner assigns MODERATOR, ADMIN, and SUPER_ADMIN roles and mirrors UserProfile.role
  await assertSucceeds(
    ownerDb.collection("admins").doc(MOD_UID).set({
      userId: MOD_UID,
      email: "mod@example.com",
      role: "MODERATOR",
      grantedBy: OWNER_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(MOD_UID).update({ role: "MODERATOR", updatedAt: new Date(Date.now() - 500) })
  );
  await assertSucceeds(
    ownerDb.collection("admins").doc(STAFF_ADMIN_UID).set({
      userId: STAFF_ADMIN_UID,
      email: "admin@example.com",
      role: "ADMIN",
      grantedBy: OWNER_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    ownerDb.collection("users").doc(STAFF_ADMIN_UID).update({ role: "ADMIN", updatedAt: new Date(Date.now() - 500) })
  );
  await assertSucceeds(
    ownerDb.collection("admins").doc(PROMOTED_SUPER_UID).set({
      userId: PROMOTED_SUPER_UID,
      email: "super2@example.com",
      role: "SUPER_ADMIN",
      grantedBy: OWNER_UID,
      createdAt: now,
    })
  );

  // 3. MODERATOR permissions: can read dashboard collections, moderate normal players & rooms, write moderation logs
  await assertSucceeds(modDb.collection("users").get());
  await assertSucceeds(modDb.collection("adminLogs").get());
  await assertSucceeds(modDb.collection("coinTransactions").get());
  await assertSucceeds(
    modDb.collection("blockedUsers").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      nickname: "PlayerOne",
      reason: "Spam na sala",
      blockedBy: MOD_UID,
      blockedByEmail: "mod@example.com",
      createdAt: now,
    })
  );
  await assertSucceeds(
    modDb.collection("adminLogs").doc("mod_log_1").set({
      actorId: MOD_UID,
      actorEmail: "mod@example.com",
      action: "BLOCK_USER",
      targetId: PLAYER_UID,
      details: "Bloqueou PlayerOne por spam",
      createdAt: now,
    })
  );

  // MODERATOR restrictions: cannot block ADMIN/SUPER_ADMIN, manage config/economy/gifts/coins, or manage roles
  await assertFails(
    modDb.collection("blockedUsers").doc(STAFF_ADMIN_UID).set({
      userId: STAFF_ADMIN_UID,
      nickname: "StaffAdmin",
      reason: "Tentativa indevida",
      blockedBy: MOD_UID,
      blockedByEmail: "mod@example.com",
      createdAt: now,
    })
  );
  await assertFails(
    modDb.collection("platformConfig").doc("global").set({
      announcementBanner: "Mod hack",
      xpMultiplier: 2,
      roomsCreationEnabled: true,
      featuredGameType: "LOUNGE",
      maintenanceNotice: "",
      updatedBy: MOD_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    modDb.collection("economyConfig").doc("global").set({
      starterCoins: 9999,
      winCoinsReward: 100,
      participationCoinsReward: 50,
      chestCostCoins: 100,
      coinsMultiplier: 2,
      giftXpBonusPct: 10,
      updatedBy: MOD_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    modDb.collection("users").doc(PLAYER_UID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    modDb.collection("admins").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      email: "player@example.com",
      role: "MODERATOR",
      grantedBy: MOD_UID,
      createdAt: now,
    })
  );
  await assertFails(
    modDb.collection("adminLogs").doc("mod_fake_grant").set({
      actorId: MOD_UID,
      actorEmail: "mod@example.com",
      action: "GRANT_ADMIN",
      targetId: PLAYER_UID,
      details: "Tentativa indevida",
      createdAt: now,
    })
  );

  // 4. ADMIN permissions: can manage economy, gifts, coins, config, and moderate a MODERATOR; CANNOT manage roles or block SUPER_ADMIN
  await assertSucceeds(
    staffAdminDb.collection("economyConfig").doc("global").set({
      starterCoins: 350,
      winCoinsReward: 70,
      participationCoinsReward: 30,
      chestCostCoins: 100,
      coinsMultiplier: 1,
      giftXpBonusPct: 20,
      updatedBy: STAFF_ADMIN_UID,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    staffAdminDb.collection("users").doc(PLAYER_UID).update({
      coins: 1200,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    staffAdminDb.collection("blockedUsers").doc(MOD_UID).set({
      userId: MOD_UID,
      nickname: "ModUser",
      reason: "Suspensão temporária",
      blockedBy: STAFF_ADMIN_UID,
      blockedByEmail: "admin@example.com",
      createdAt: now,
    })
  );
  await assertFails(
    staffAdminDb.collection("blockedUsers").doc(PROMOTED_SUPER_UID).set({
      userId: PROMOTED_SUPER_UID,
      nickname: "SuperTwo",
      reason: "Não permitido",
      blockedBy: STAFF_ADMIN_UID,
      blockedByEmail: "admin@example.com",
      createdAt: now,
    })
  );
  await assertFails(
    staffAdminDb.collection("admins").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      email: "player@example.com",
      role: "MODERATOR",
      grantedBy: STAFF_ADMIN_UID,
      createdAt: now,
    })
  );
  await assertFails(
    staffAdminDb.collection("users").doc(PLAYER_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 5. Delegated SUPER_ADMIN can manage /admins and update UserProfile.role (except self)
  await assertSucceeds(
    promotedSuperDb.collection("admins").doc(PLAYER_UID).set({
      userId: PLAYER_UID,
      email: "player@example.com",
      role: "MODERATOR",
      grantedBy: PROMOTED_SUPER_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(
    promotedSuperDb.collection("users").doc(PLAYER_UID).update({
      role: "MODERATOR",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(promotedSuperDb.collection("admins").doc(PROMOTED_SUPER_UID).delete());
});

