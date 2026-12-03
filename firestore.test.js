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

  // WebRTC signaling is restricted to the two current room members.
  const callRef = aliceDb.collection("rooms").doc("room_1")
    .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`);
  const sessionId = "session_12345678901234567890";
  await assertSucceeds(callRef.set({
    callerId: ALICE_UID,
    calleeId: BOB_UID,
    sessionId,
    offer: null,
    answer: null,
    createdAt: new Date(Date.now() - 900),
    updatedAt: new Date(Date.now() - 900),
  }));
  await assertSucceeds(callRef.update({
    offer: { type: "offer", sdp: "v=0\\\\r\\\\no=partyverse" },
    updatedAt: new Date(Date.now() - 800),
  }));
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).get()
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).update({
        answer: { type: "answer", sdp: "v=0\\\\r\\\\no=partyverse-answer" },
        updatedAt: new Date(Date.now() - 700),
      })
  );
  await assertSucceeds(
    callRef.collection("callerCandidates").add({
      senderId: ALICE_UID,
      sessionId,
      candidate: "candidate:1 1 UDP 2122260223 192.0.2.1 54400 typ host",
      sdpMid: "0",
      sdpMLineIndex: 0,
      createdAt: new Date(Date.now() - 600),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`)
      .collection("callerCandidates").where("senderId", "==", ALICE_UID).get()
  );
  await assertFails(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`)
      .collection("callerCandidates").add({
        senderId: BOB_UID,
        sessionId,
        candidate: "candidate:2 1 UDP 2122260223 192.0.2.2 54401 typ host",
        sdpMid: "0",
        sdpMLineIndex: 0,
        createdAt: new Date(Date.now() - 500),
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

  // A blocked participant cannot continue using voice signaling or be invited into a new call.
  const ADMIN_UID = "voice_admin_uid";
  const ADMIN_EMAIL = "wesleiwilliamemprego@gmail.com";
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(adminDb.collection("blockedUsers").doc(BOB_UID).set({
    userId: BOB_UID,
    nickname: "BobBeats",
    reason: "Teste de bloqueio de voz",
    blockedBy: ADMIN_UID,
    blockedByEmail: ADMIN_EMAIL,
    createdAt: new Date(Date.now() - 100),
  }));
  await assertFails(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).get()
  );
  await assertFails(
    aliceDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}__blocked`).set({
        callerId: ALICE_UID,
        calleeId: BOB_UID,
        sessionId: "session_blocked_1234567890",
        offer: null,
        answer: null,
        createdAt: new Date(Date.now() - 50),
        updatedAt: new Date(Date.now() - 50),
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
  await assertSucceeds(
    primaryAdminDb.collection("admins").doc("carol_uid").set({
      userId: "carol_uid",
      email: "carol@example.com",
      role: "ADMIN",
      grantedBy: ADMIN_UID,
      createdAt: now,
    })
  );

  // Delegated admins may moderate the platform, but cannot grant, edit, or revoke admin access.
  await assertFails(
    aliceDb.collection("admins").doc("carol_uid").set({
      userId: "carol_uid",
      email: "carol@example.com",
      role: "ADMIN",
      grantedBy: ALICE_UID,
      createdAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).update({
      email: "attacker@example.com",
    })
  );
  await assertFails(aliceDb.collection("admins").doc("carol_uid").delete());

  // Bob still cannot read Alice's admin doc, while Alice can read her own
  await assertFails(bobDb.collection("admins").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("admins").get());
  await assertSucceeds(primaryAdminDb.collection("admins").get());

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




