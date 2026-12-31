const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const ADMIN_UID = "admin_uid_001";
const ADMIN_EMAIL = "satya.bhubaneswar.msn@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated users are denied across collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").where("banned", "==", false).get());
  await assertFails(unauth.collection("memories").where("status", "==", "ACTIVE").get());
  await assertFails(unauth.collection("chat_messages").where("status", "==", "ACTIVE").get());
  await assertFails(unauth.collection("archive_items").where("status", "==", "ACTIVE").get());
  await assertFails(unauth.collection("announcements").where("status", "==", "ACTIVE").get());
});

test("Player profile create, role escalation block, and PII isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@test.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@test.com", email_verified: true }).firestore();
  const now = pastDate();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      ign: "SniperOG18",
      ffUid: "123456789",
      bio: "Clock Tower legend since 2018",
      eraYear: "2018",
      server: "IND",
      favoriteMap: "Bermuda",
      favoriteWeapon: "MP40",
      rankPeak: "Heroic S1",
      role: "PLAYER",
      verified: false,
      banned: false,
      postsCount: 0,
      likesReceived: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-granted ADMIN role or verified badge
  await assertFails(
    bob.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      ign: "Hacker",
      ffUid: "999999999",
      eraYear: "2018",
      server: "IND",
      favoriteMap: "Bermuda",
      favoriteWeapon: "M1887",
      rankPeak: "Grandmaster",
      role: "ADMIN",
      verified: true,
      banned: false,
      postsCount: 0,
      likesReceived: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject Bob reading Alice's private PII doc
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("info").set({
      userId: ALICE_UID,
      email: "alice@test.com",
      notifyComments: true,
      notifyAnnouncements: true,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("info").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("private").doc("info").get());

  // Filtered search query succeeds; unfiltered query fails
  await assertSucceeds(bob.collection("users").where("banned", "==", false).get());
  await assertFails(bob.collection("users").get());
});

test("Community memory post, like/comment, flag, and query alignment", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    alice.collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      authorName: "SniperOG18",
      authorVerified: false,
      title: "Old Peak Sunset 2019",
      caption: "Remember holding the red house?",
      eraYear: "2019",
      mediaType: "PHOTO",
      tags: ["peak", "2019"],
      status: "ACTIVE",
      featured: false,
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unfiltered query denied; active query allowed
  await assertFails(bob.collection("memories").get());
  await assertSucceeds(bob.collection("memories").where("status", "==", "ACTIVE").get());

  // Reject future timestamp
  await assertFails(
    bob.collection("memories").doc("mem_future").set({
      userId: BOB_UID,
      authorName: "Bob",
      authorVerified: false,
      title: "Future",
      caption: "Bad timestamp",
      eraYear: "2020",
      mediaType: "TEXT",
      status: "ACTIVE",
      featured: false,
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob likes Alice's post and adds a comment
  await assertSucceeds(
    bob.collection("memories").doc("mem_1").collection("likes").doc(BOB_UID).set({
      userId: BOB_UID,
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    bob.collection("memories").doc("mem_1").update({
      likesCount: 1,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    bob.collection("memories").doc("mem_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      authorName: "BobOG",
      authorVerified: false,
      memoryStatus: "ACTIVE",
      text: "Pure nostalgia!",
      createdAt: pastDate(),
    })
  );
  await assertSucceeds(
    alice.collection("memories").doc("mem_1").collection("comments").where("memoryStatus", "==", "ACTIVE").get()
  );

  // Bob cannot edit Alice's caption or delete her memory
  await assertFails(bob.collection("memories").doc("mem_1").update({ caption: "Hacked", updatedAt: pastDate() }));
  await assertFails(bob.collection("memories").doc("mem_1").delete());
});

test("Community chat rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("chat_messages").doc("msg_1").set({
      userId: ALICE_UID,
      authorName: "SniperOG18",
      authorEra: "2018",
      authorVerified: false,
      room: "OLD_ERA",
      text: "Drop Clock Tower?",
      status: "ACTIVE",
      createdAt: pastDate(),
    })
  );

  await assertSucceeds(
    bob.collection("chat_messages").where("room", "==", "OLD_ERA").where("status", "==", "ACTIVE").get()
  );
  await assertFails(bob.collection("chat_messages").get());
  await assertFails(bob.collection("chat_messages").doc("msg_1").delete());
  await assertSucceeds(alice.collection("chat_messages").doc("msg_1").delete());
});

test("Admin-only archive items, announcements, and spoofed email rejection", async () => {
  const fakeAdmin = testEnv.authenticatedContext("fake_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdmin = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const player = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();

  const announcementPayload = {
    authorId: ADMIN_UID,
    title: "2018 Tribute Weekend",
    body: "Share your earliest Bermuda squad screenshot!",
    tag: "EVENT",
    status: "ACTIVE",
    pinned: true,
    createdAt: now,
    updatedAt: now,
  };

  // Unverified spoofed email must be denied
  await assertFails(
    fakeAdmin.collection("announcements").doc("ann_1").set({
      ...announcementPayload,
      authorId: "fake_uid",
    })
  );

  // Regular player denied
  await assertFails(
    player.collection("announcements").doc("ann_1").set({
      ...announcementPayload,
      authorId: ALICE_UID,
    })
  );

  // Verified admin succeeds
  await assertSucceeds(realAdmin.collection("announcements").doc("ann_1").set(announcementPayload));
  await assertSucceeds(player.collection("announcements").where("status", "==", "ACTIVE").get());

  // Archive item create by admin only
  const archivePayload = {
    authorId: ADMIN_UID,
    category: "BUNDLE",
    title: "Sakura Blossom S1",
    subtitle: "Season 1 Elite Pass",
    description: "The original Season 1 iconic bundle.",
    eraYear: "2018",
    rarity: "MYTHIC",
    statPrimary: "Season 1",
    statSecondary: "2018",
    imageKey: "bundles",
    featured: true,
    likesCount: 0,
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(player.collection("archive_items").doc("arc_1").set({ ...archivePayload, authorId: ALICE_UID }));
  await assertSucceeds(realAdmin.collection("archive_items").doc("arc_1").set(archivePayload));
  await assertSucceeds(player.collection("archive_items").where("status", "==", "ACTIVE").get());
});

test("Notifications and reports access isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastDate();

  await assertSucceeds(
    bob.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      actorUid: BOB_UID,
      actorName: "BobOG",
      type: "LIKE",
      title: "New Like",
      body: "BobOG liked your 2019 Peak memory.",
      targetId: "mem_1",
      read: false,
      createdAt: now,
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({ read: true })
  );

  // Reports: player creates and sees own only; admin sees all
  await assertSucceeds(
    alice.collection("reports").doc("r_1").set({
      reporterId: ALICE_UID,
      targetType: "CHAT",
      targetId: "msg_99",
      reason: "Spamming links in chat",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bob.collection("reports").doc("r_1").get());
  await assertSucceeds(admin.collection("reports").get());
  await assertSucceeds(
    admin.collection("reports").doc("r_1").update({ status: "RESOLVED", updatedAt: pastDate() })
  );
});
