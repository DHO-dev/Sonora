const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sonora_123";
const BOB_UID = "bob_sonora_456";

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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("liked_tracks").doc("track_1").set({
      userId: ALICE_UID,
      trackId: "track_1",
      title: "Test",
      artistName: "Artist",
      genre: "Electronic",
      durationSec: 180,
      artworkUrl: "",
      streamUrl: "https://api.audius.co/v1/tracks/track_1/stream",
      likedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile: owner create, partial update, cross-user isolation, and ghost field denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      favoriteGenres: ["Electronic", "Chill"],
      recentArtists: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial genre update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      favoriteGenres: ["Electronic", "House", "Lo-Fi"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt tampering fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp fails
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      favoriteGenres: [],
      recentArtists: [],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read & write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      favoriteGenres: ["Rock"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Playlists & playlist tracks: owner CRUD, parent exists gate, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Orphaned track fails when playlist does not exist
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("missing_pl")
      .collection("tracks")
      .doc("tr_1")
      .set({
        userId: ALICE_UID,
        trackId: "tr_1",
        title: "Midnight Pulse",
        artistName: "Neon",
        genre: "Electronic",
        durationSec: 210,
        artworkUrl: "",
        streamUrl: "https://api.audius.co/v1/tracks/tr_1/stream",
        addedAt: now,
      })
  );

  // Create playlist (omitting optional coverArtUrl when null)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set({
      userId: ALICE_UID,
      name: "Nuit Électro",
      description: "Sons nocturnes gratuits",
      trackCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject @DocumentId `id` field inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_2").set({
      id: "pl_2",
      userId: ALICE_UID,
      name: "Bad Playlist",
      description: "",
      trackCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Add track to existing playlist succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .doc("tr_1")
      .set({
        userId: ALICE_UID,
        trackId: "tr_1",
        title: "Midnight Pulse",
        artistName: "Neon",
        genre: "Electronic",
        durationSec: 210,
        artworkUrl: "https://example.com/art.jpg",
        streamUrl: "https://api.audius.co/v1/tracks/tr_1/stream",
        addedAt: new Date(Date.now() - 2000),
      })
  );

  // Update playlist trackCount + coverArtUrl succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").update({
      trackCount: 1,
      coverArtUrl: "https://example.com/art.jpg",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // List playlists & tracks succeeds for owner, fails for other user
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").collection("tracks").get()
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("playlists").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").collection("tracks").get()
  );

  // Delete track & playlist succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_1")
      .collection("tracks")
      .doc("tr_1")
      .delete()
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").delete());
});

test("Liked tracks & listening history: owner operations succeed, cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("liked_tracks").doc("D7Ky5").set({
      userId: ALICE_UID,
      trackId: "D7Ky5",
      title: "Cosmic Drift",
      artistName: "Audio Artist",
      genre: "Electronic",
      durationSec: 214,
      artworkUrl: "https://example.com/cover.jpg",
      streamUrl: "https://api.audius.co/v1/tracks/D7Ky5/stream",
      likedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("listening_history").doc("D7Ky5").set({
      userId: ALICE_UID,
      trackId: "D7Ky5",
      title: "Cosmic Drift",
      artistName: "Audio Artist",
      genre: "Electronic",
      durationSec: 214,
      artworkUrl: "https://example.com/cover.jpg",
      streamUrl: "https://api.audius.co/v1/tracks/D7Ky5/stream",
      playedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("listening_history").doc("D7Ky5").update({
      playedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("liked_tracks").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("listening_history").get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("liked_tracks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("listening_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("liked_tracks").doc("D7Ky5").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("liked_tracks").doc("D7Ky5").delete());
});
