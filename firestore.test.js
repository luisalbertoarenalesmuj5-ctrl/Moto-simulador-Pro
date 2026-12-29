const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_gt_01";
const BOB_UID = "bob_gt_02";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Piloto Antigua",
    quetzales: 12500,
    totalKm: 12.5,
    xp: 250,
    missionsCompleted: 1,
    selectedBikeId: "calle_quetzal_400",
    selectedOutfitId: "cuero_pro",
    selectedDeptId: "sacatepequez",
    ownedBikeIds: ["calle_quetzal_400", "cross_fuego_250"],
    lodQuality: "MEDIUM",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBike(uid, bikeId, ts) {
  return {
    userId: uid,
    bikeId,
    paintHex: "#1CD9C8",
    wheelHex: "#243138",
    exhaustStyle: "STOCK",
    conditionPct: 100,
    fuelPct: 100,
    engineLvl: 1,
    brakesLvl: 1,
    suspensionLvl: 1,
    tiresLvl: 1,
    updatedAt: ts,
  };
}

function validRoom(hostUid, ts) {
  return {
    hostUserId: hostUid,
    hostName: "Piloto Antigua",
    roomName: "Rodada Volcan de Fuego",
    departmentId: "sacatepequez",
    gameMode: "OPEN_WORLD",
    weather: "CLEAR",
    status: "OPEN",
    maxPlayers: 8,
    playerCount: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRider(roomId, uid, ts) {
  return {
    roomId,
    userId: uid,
    displayName: "Piloto Antigua",
    bikeId: "calle_quetzal_400",
    paintHex: "#1CD9C8",
    departmentId: "sacatepequez",
    speedKmh: 94.5,
    posX: 2.2,
    posZ: -120.0,
    headingDeg: 1.5,
    mounted: true,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied all profile, garage, and room access", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past)));
  await assertFails(unauth.collection("multiplayer_rooms").where("status", "in", ["OPEN", "RACING"]).get());
});

test("User owns profile and bike customization subcollection; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      quetzales: 14900,
      selectedDeptId: "peten",
      updatedAt: later,
    })
  );
  // Immutable createdAt cannot be altered
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: later,
      updatedAt: later,
    })
  );
  // Shadow field injection rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: later,
    })
  );
  // Cross-user read & write rejected
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ quetzales: 999999, updatedAt: later }));

  // Bike state subcollection
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("bikes").doc("calle_quetzal_400").set(validBike(ALICE_UID, "calle_quetzal_400", later))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("bikes").doc("calle_quetzal_400").update({
      paintHex: "#FF7A2F",
      engineLvl: 2,
      updatedAt: later,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("bikes").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("bikes").get());
  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("bikes").doc("calle_quetzal_400").update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Multiplayer room queries match security rules and enforce rider ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);
  const roomId = "room_gt_001";

  await assertSucceeds(alice.collection("multiplayer_rooms").doc(roomId).set(validRoom(ALICE_UID, ts)));
  // Aligned client query succeeds
  await assertSucceeds(alice.collection("multiplayer_rooms").where("status", "in", ["OPEN", "RACING"]).get());
  // Unfiltered list query denied
  await assertFails(alice.collection("multiplayer_rooms").get());

  // Bob can join and bump playerCount, cannot change host settings
  await assertSucceeds(
    bob.collection("multiplayer_rooms").doc(roomId).update({
      playerCount: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bob.collection("multiplayer_rooms").doc(roomId).update({
      roomName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Rider telemetry: each user writes only their own doc
  await assertSucceeds(
    alice.collection("multiplayer_rooms").doc(roomId).collection("riders").doc(ALICE_UID).set(validRider(roomId, ALICE_UID, ts))
  );
  await assertFails(
    bob.collection("multiplayer_rooms").doc(roomId).collection("riders").doc(ALICE_UID).update({
      speedKmh: 300,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Aligned rider query succeeds; unfiltered denied
  await assertSucceeds(
    bob.collection("multiplayer_rooms").doc(roomId).collection("riders").where("roomId", "==", roomId).get()
  );
  await assertFails(
    bob.collection("multiplayer_rooms").doc(roomId).collection("riders").get()
  );
});
