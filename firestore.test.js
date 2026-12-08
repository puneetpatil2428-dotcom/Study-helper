const { test, describe, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

const PROJECT_ID = "gen-lang-client-0887384493";

let testEnv;

function pastTimestamp() {
  return new Date(Date.now() - 2000);
}

function validUserProfile(uid, friendCode = "STUDY123") {
  const ts = pastTimestamp();
  return {
    userId: uid,
    displayName: "Alex Rivera",
    email: `${uid}@example.com`,
    friendCode,
    level: 1,
    xp: 120,
    totalFocusMinutes: 50,
    sessionsCompleted: 2,
    currentStreak: 2,
    nextSessionMinutes: 30,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLeaderboardEntry(uid, friendCode = "STUDY123", visible = true) {
  const ts = pastTimestamp();
  return {
    userId: uid,
    displayName: "Alex Rivera",
    friendCode,
    level: 2,
    xp: 450,
    totalFocusMinutes: 120,
    sessionsCompleted: 4,
    currentStreak: 3,
    nextSessionMinutes: 35,
    visibleOnLeaderboard: visible,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validFriendCodeEntry(uid, friendCode = "STUDY123") {
  const ts = pastTimestamp();
  return {
    userId: uid,
    displayName: "Alex Rivera",
    friendCode,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validFriendship(requesterUid, recipientUid) {
  const ts = pastTimestamp();
  return {
    requesterUid,
    requesterName: "Alex Rivera",
    requesterCode: "ALEX1234",
    recipientUid,
    recipientName: "Sam Chen",
    recipientCode: "SAM56789",
    participantUids: [requesterUid, recipientUid],
    status: "pending",
    createdAt: ts,
    updatedAt: ts,
  };
}

describe("StudySync Firestore Security Rules", () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: "127.0.0.1",
        port: 8085,
        rules: fs.readFileSync("firestore.rules", "utf8"),
      },
    });
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  const dbFor = (uid) =>
    uid
      ? testEnv.authenticatedContext(uid).firestore()
      : testEnv.unauthenticatedContext().firestore();

  test("unauthenticated users are denied everywhere", async () => {
    const anonDb = dbFor(null);
    await assertFails(anonDb.collection("users").doc("alice").set(validUserProfile("alice")));
    await assertFails(anonDb.collection("leaderboard").doc("alice").get());
    await assertFails(anonDb.collection("friendCodes").doc("ALEX1234").get());
    await assertFails(
      anonDb.collection("leaderboard").where("visibleOnLeaderboard", "==", true).get()
    );
  });

  test("owner can CRUD own user profile while others are blocked and list is denied", async () => {
    const aliceDb = dbFor("alice");
    const bobDb = dbFor("bob");

    await assertSucceeds(
      aliceDb.collection("users").doc("alice").set(validUserProfile("alice", "ALEX1234"))
    );
    await assertSucceeds(aliceDb.collection("users").doc("alice").get());
    await assertSucceeds(
      aliceDb.collection("users").doc("alice").update({
        level: 3,
        xp: 600,
        updatedAt: pastTimestamp(),
      })
    );

    // Cross-user read/write blocked
    await assertFails(bobDb.collection("users").doc("alice").get());
    await assertFails(
      bobDb.collection("users").doc("alice").update({ level: 99, updatedAt: pastTimestamp() })
    );
    // Collection list denied even for authenticated users
    await assertFails(aliceDb.collection("users").get());
    // Extra unknown field rejected
    await assertFails(
      aliceDb.collection("users").doc("alice").update({ isAdmin: true, updatedAt: pastTimestamp() })
    );
  });

  test("friendCodes supports exact-ID get only and prevents enumeration or hijacking", async () => {
    const aliceDb = dbFor("alice");
    const bobDb = dbFor("bob");

    await assertSucceeds(
      aliceDb.collection("friendCodes").doc("ALEX1234").set(validFriendCodeEntry("alice", "ALEX1234"))
    );
    // Bob can look up exact code
    await assertSucceeds(bobDb.collection("friendCodes").doc("ALEX1234").get());
    // Bob cannot list all friend codes
    await assertFails(bobDb.collection("friendCodes").get());
    // Bob cannot overwrite Alice's friend code
    await assertFails(
      bobDb.collection("friendCodes").doc("ALEX1234").update({
        displayName: "Hacked",
        updatedAt: pastTimestamp(),
      })
    );
    // Alice can update her display name on her code
    await assertSucceeds(
      aliceDb.collection("friendCodes").doc("ALEX1234").update({
        displayName: "Alex R.",
        updatedAt: pastTimestamp(),
      })
    );
  });

  test("leaderboard enforces visibleOnLeaderboard filter and owner-only writes", async () => {
    const aliceDb = dbFor("alice");
    const bobDb = dbFor("bob");

    await assertSucceeds(
      aliceDb.collection("leaderboard").doc("alice").set(validLeaderboardEntry("alice", "ALEX1234", true))
    );
    await assertSucceeds(
      bobDb.collection("leaderboard").doc("bob").set(validLeaderboardEntry("bob", "BOB12345", false))
    );

    // Filtered query matching rule succeeds
    const snap = await assertSucceeds(
      bobDb.collection("leaderboard").where("visibleOnLeaderboard", "==", true).get()
    );
    assert.equal(snap.size, 1);

    // Unfiltered collection list fails
    await assertFails(bobDb.collection("leaderboard").get());
    // Hidden entry cannot be read by another user
    await assertFails(aliceDb.collection("leaderboard").doc("bob").get());
    // Owner can still read own hidden entry
    await assertSucceeds(bobDb.collection("leaderboard").doc("bob").get());
    // Bob cannot mutate Alice's stats
    await assertFails(
      bobDb.collection("leaderboard").doc("alice").update({ xp: 99999, updatedAt: pastTimestamp() })
    );
  });

  test("friendships enforces participant scoping, recipient acceptance, and terminal state locking", async () => {
    const aliceDb = dbFor("alice");
    const bobDb = dbFor("bob");
    const charlieDb = dbFor("charlie");
    const pairId = "alice_bob";

    // Alice sends friend request to Bob
    await assertSucceeds(
      aliceDb.collection("friendships").doc(pairId).set(validFriendship("alice", "bob"))
    );

    // Self-request rejected
    await assertFails(
      aliceDb.collection("friendships").doc("alice_alice").set(validFriendship("alice", "alice"))
    );

    // Requester cannot self-accept
    await assertFails(
      aliceDb.collection("friendships").doc(pairId).update({
        status: "accepted",
        updatedAt: pastTimestamp(),
      })
    );

    // Non-participant Charlie cannot read or list Alice-Bob friendship
    await assertFails(charlieDb.collection("friendships").doc(pairId).get());
    await assertFails(charlieDb.collection("friendships").get());

    // Participants can list via participantUids array-contains
    const aliceList = await assertSucceeds(
      aliceDb.collection("friendships").where("participantUids", "array-contains", "alice").get()
    );
    assert.equal(aliceList.size, 1);

    // Recipient Bob accepts request
    await assertSucceeds(
      bobDb.collection("friendships").doc(pairId).update({
        status: "accepted",
        updatedAt: pastTimestamp(),
      })
    );

    // Terminal state locking: cannot transition back from accepted to pending or declined
    await assertFails(
      bobDb.collection("friendships").doc(pairId).update({
        status: "declined",
        updatedAt: pastTimestamp(),
      })
    );

    // Either participant can unfriend (delete)
    await assertSucceeds(aliceDb.collection("friendships").doc(pairId).delete());
  });
});
