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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function buildUserAccountPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    fullName: "Alice Rivera",
    username: "alice.rivera",
    email: "alice@example.com",
    profileImage: "https://example.com/alice.png",
    bio: "Creator on ZYVORA",
    gender: "prefer_not_to_say",
    dateOfBirth: "1998-04-12",
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    privateAccount: false,
    verified: false,
    onboardingDone: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildPublicProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    fullName: "Alice Rivera",
    username: "alice.rivera",
    profileImage: "https://example.com/alice.png",
    bio: "Creator on ZYVORA",
    followersCount: 0,
    followingCount: 0,
    postsCount: 0,
    privateAccount: false,
    verified: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("publicProfiles").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("usernames").doc("alice.rivera").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildUserAccountPayload(ALICE_UID))
  );
});

test("Owner can atomically create profile, publicProfile, and username claim", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("users").doc(ALICE_UID),
    buildUserAccountPayload(ALICE_UID)
  );
  batch.set(
    aliceDb.collection("publicProfiles").doc(ALICE_UID),
    buildPublicProfilePayload(ALICE_UID)
  );
  batch.set(aliceDb.collection("usernames").doc("alice.rivera"), {
    userId: ALICE_UID,
    createdAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch.commit());
});

test("Owner can partially update allowed fields and privacy without touching immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildUserAccountPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set(buildPublicProfilePayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice R.",
      bio: "Updated bio",
      website: "https://zyvora.example.com",
      privateAccount: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).update({
      privateAccount: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Blocks self-verification, counter tampering, extra @DocumentId field, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(buildUserAccountPayload(ALICE_UID, { verified: true }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(buildUserAccountPayload(ALICE_UID, { followersCount: 999 }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(buildUserAccountPayload(ALICE_UID, { id: ALICE_UID }))
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(
        buildUserAccountPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );
});

test("Blocks cross-user PII read, cross-user write, and listing private users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(buildUserAccountPayload(BOB_UID, { username: "bob_dev" }));
    await db.collection("publicProfiles").doc(BOB_UID).set(buildPublicProfilePayload(BOB_UID, { username: "bob_dev" }));
    await db.collection("usernames").doc("bob_dev").set({
      userId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ bio: "hacked" }));
  await assertFails(aliceDb.collection("usernames").doc("bob_dev").delete());
  await assertFails(aliceDb.collection("publicProfiles").get());

  // Public PII-free single-doc get and username availability check succeed for signed-in users
  await assertSucceeds(aliceDb.collection("publicProfiles").doc(BOB_UID).get());
  await assertSucceeds(aliceDb.collection("usernames").doc("bob_dev").get());
});
