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
  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("polls").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice",
      content: "Hello",
      mediaType: "TEXT",
      commentsCount: 0,
      trendingScore: 0,
      visibility: "public",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile create, owner edit, follower toggle, and private isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_vibe",
      displayName: "Alice",
      bio: "Sharing vibes",
      avatarKey: "purple_spark",
      visibility: "public",
      allowMessages: true,
      followersCount: 0,
      followingCount: 0,
      followerIds: [],
      followingIds: [],
      blockedIds: [],
      joinedCommunityIds: [],
      interests: ["Music"],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot overwrite Alice's bio
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      bio: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CAN toggle followerIds / followersCount on Alice
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE_UID).update({
      followerIds: [BOB_UID],
      followersCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice switches account to private -> Bob cannot read it
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      visibility: "private",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
});

test("Posts create, edit, like/save, comment, delete, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // @DocumentId `id` field must be rejected if written
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set({
      id: "post_bad",
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_vibe",
      content: "Bad post",
      mediaType: "TEXT",
      commentsCount: 0,
      trendingScore: 0,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_vibe",
      authorAvatarKey: "purple_spark",
      content: "Golden hour vibes #sunset",
      mediaType: "IMAGE",
      mediaKey: "sunset",
      hashtags: ["sunset"],
      likedBy: [],
      savedBy: [],
      commentsCount: 0,
      trendingScore: 10,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(aliceDb.collection("posts").get());

  // Bob cannot edit Alice's content or delete Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Edited by Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Bob CAN like and comment
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").update({
      likedBy: [BOB_UID],
      trendingScore: 11,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      parentId: "post_1",
      authorId: BOB_UID,
      authorName: "Bob",
      authorAvatarKey: "blue_nova",
      text: "Love this!",
      visibility: "public",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Polls prevent duplicate voting by the same user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("polls").doc("poll_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_vibe",
      authorAvatarKey: "purple_spark",
      question: "Best weekend vibe?",
      category: "Lifestyle",
      optionLabels: ["Rooftop Sunset", "Cozy Lo-fi"],
      optionVotes: [0, 0],
      votedBy: {},
      totalVotes: 0,
      trendingScore: 0,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // First vote succeeds
  await assertSucceeds(
    bobDb.collection("polls").doc("poll_1").update({
      optionVotes: [1, 0],
      votedBy: { [BOB_UID]: 0 },
      totalVotes: 1,
      trendingScore: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Second vote by Bob fails (duplicate vote prevented)
  await assertFails(
    bobDb.collection("polls").doc("poll_1").update({
      optionVotes: [2, 0],
      votedBy: { [BOB_UID]: 0 },
      totalVotes: 2,
      trendingScore: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Chats, notifications, and reports enforce participant and owner boundaries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 5000);
  const chatId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).set({
      participantIds: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      participantAvatars: { [ALICE_UID]: "purple_spark", [BOB_UID]: "blue_nova" },
      lastMessage: "Hey!",
      lastSenderId: ALICE_UID,
      unreadBy: [BOB_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      chatId,
      senderId: ALICE_UID,
      participantIds: [ALICE_UID, BOB_UID],
      text: "Hey!",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Charlie cannot read or message Alice & Bob's chat
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").get());
  await assertFails(charlieDb.collection("chats").doc(chatId).collection("messages").get());
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Bob can read his own notifications; Charlie cannot read Bob's notifications
  await assertSucceeds(
    aliceDb.collection("users").doc(BOB_UID).collection("notifications").doc("n_1").set({
      recipientId: BOB_UID,
      actorId: ALICE_UID,
      actorName: "Alice",
      actorAvatarKey: "purple_spark",
      type: "MESSAGE",
      message: "sent you a message",
      targetId: chatId,
      readFlag: false,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("notifications").get());
  await assertFails(charlieDb.collection("users").doc(BOB_UID).collection("notifications").get());

  // Report creation & owner-only read
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetId: "post_1",
      targetType: "POST",
      reason: "Spam content",
      status: "OPEN",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
});
