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
    seatUids: [hostId, "", "", "", "", "", "", ""],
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
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can reserve an empty seat after joining.
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      seatUids: [ALICE_UID, BOB_UID, "", "", "", "", "", ""],
      activeSeats: 2,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Alice cannot take Bob's seat or duplicate her own identity.
  await assertFails(
    aliceDb.collection("rooms").doc("room_1").update({
      seatUids: ["", ALICE_UID, "", "", "", "", "", ""],
      activeSeats: 1,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Bob can release his seat.
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1").update({
      seatUids: [ALICE_UID, "", "", "", "", "", "", ""],
      activeSeats: 1,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Alice creates the WebRTC offer document for the Alice/Bob peer pair.
  const callRef = aliceDb.collection("rooms").doc("room_1")
    .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`);
  const sessionId = "session_12345678901234567890";
  await assertSucceeds(
    callRef.set({
      callerId: ALICE_UID,
      calleeId: BOB_UID,
      sessionId,
      offer: null,
      answer: null,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    callRef.update({
      offer: { type: "offer", sdp: "v=0\\r\\no=partyverse" },
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).get()
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).update({
        answer: { type: "answer", sdp: "v=0\\r\\no=partyverse-answer" },
        updatedAt: new Date(Date.now() - 800),
      })
  );

  // ICE candidates are published only by the matching caller/callee.
  await assertSucceeds(
    callRef.collection("callerCandidates").add({
      senderId: ALICE_UID,
      sessionId,
      candidate: "candidate:1 1 UDP 2122260223 192.0.2.1 54400 typ host",
      sdpMid: "0",
      sdpMLineIndex: 0,
      createdAt: new Date(Date.now() - 700),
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
        createdAt: new Date(Date.now() - 600),
      })
  );

  // Secure WebRTC signaling is visible only to the two room participants.
  const callRef = aliceDb.collection("rooms").doc("room_1")
    .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`);
  const sessionId = "session_12345678901234567890";
  await assertSucceeds(
    callRef.set({
      callerId: ALICE_UID,
      calleeId: BOB_UID,
      sessionId,
      offer: null,
      answer: null,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    callRef.update({
      offer: { type: "offer", sdp: "v=0\\r\\no=partyverse" },
      updatedAt: new Date(Date.now() - 900),
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).get()
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("room_1")
      .collection("voiceCalls").doc(`${ALICE_UID}__${BOB_UID}`).update({
        answer: { type: "answer", sdp: "v=0\\r\\no=partyverse-answer" },
        updatedAt: new Date(Date.now() - 800),
      })
  );

  await assertSucceeds(
    callRef.collection("callerCandidates").add({
      senderId: ALICE_UID,
      sessionId,
      candidate: "candidate:1 1 UDP 2122260223 192.0.2.1 54400 typ host",
      sdpMid: "0",
      sdpMLineIndex: 0,
      createdAt: new Date(Date.now() - 700),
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
        createdAt: new Date(Date.now() - 600),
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

