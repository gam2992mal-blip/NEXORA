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
const OWNER_UID = "owner_gamal";
const OWNER_EMAIL = "gam2992mal@gmail.com";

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

const nowPast = () => new Date(Date.now() - 2000);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("public_profiles").get());
  await assertFails(unauth.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauth.collection("conversations").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
});

test("Split PII: owner creates own public & private profiles; other user cannot read private PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_n",
      bio: "Hello NEXORA",
      avatarColorHex: "#2563EB",
      verified: false,
      founderBadge: false,
      accountType: "FREE",
      privateAccount: false,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user cannot self-grant verified/founderBadge
  await assertFails(
    bobDb.collection("public_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      username: "bob_n",
      avatarColorHex: "#7C3AED",
      verified: true,
      founderBadge: true,
      accountType: "FREE",
      privateAccount: false,
      suspended: false,
      followersCount: 0,
      followingCount: 0,
      postsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      phoneNumber: "+201000000000",
      countryCode: "+20",
      phoneVerified: false,
      twoFactorEnabled: false,
      preferredLanguage: "en",
      darkMode: true,
      notifMessages: true,
      notifLikes: true,
      notifFollows: true,
      notifCalls: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read Alice's private PII or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  // Bob can query non-suspended public profiles
  await assertSucceeds(
    bobDb.collection("public_profiles").where("suspended", "==", false).get()
  );
  // Alice cannot bypass phoneVerified flag on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phoneVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Posts: public feed query aligned, private post isolated, counters updatable, future timestamps rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_pub_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_n",
      authorVerified: false,
      authorFounder: false,
      authorColorHex: "#2563EB",
      content: "Welcome to NEXORA!",
      hashtags: ["nexora", "launch"],
      mediaType: "TEXT",
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_priv_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_n",
      authorVerified: false,
      authorFounder: false,
      authorColorHex: "#2563EB",
      content: "Private note",
      hashtags: [],
      mediaType: "TEXT",
      visibility: "PRIVATE",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      pinned: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_n",
      authorVerified: false,
      authorFounder: false,
      authorColorHex: "#2563EB",
      content: "Future post",
      hashtags: [],
      mediaType: "TEXT",
      visibility: "PUBLIC",
      likesCount: 0,
      commentsCount: 0,
      viewsCount: 0,
      pinned: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob can query PUBLIC posts, cannot read Alice's PRIVATE post or edit her content
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("posts").get());
  await assertFails(bobDb.collection("posts").doc("post_priv_1").get());
  await assertFails(
    bobDb.collection("posts").doc("post_pub_1").update({
      content: "Tampered",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Bob can increment likesCount
  await assertSucceeds(
    bobDb.collection("posts").doc("post_pub_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Private conversations & messages: strictly memberUids isolated (even owner/admin cannot read)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").set({
      conversationType: "DIRECT",
      title: "Alice & Bob",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      createdBy: ALICE_UID,
      lastMessageText: "Hey!",
      lastMessageSenderId: ALICE_UID,
      disappearingEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").set({
      conversationId: "conv_ab",
      senderId: ALICE_UID,
      senderName: "Alice",
      text: "Hey Bob!",
      messageType: "TEXT",
      edited: false,
      deletedForEveryone: false,
      pinned: false,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_ab").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  // Even owner/admin is blocked from reading private conversations
  await assertFails(ownerDb.collection("conversations").doc("conv_ab").get());
  await assertFails(
    ownerDb.collection("conversations").doc("conv_ab").collection("messages").doc("msg_1").get()
  );
});

test("Founder owner email spoofing blocked; verified owner manages announcements, releases, config & audit logs", async () => {
  const spoofedOwner = testEnv
    .authenticatedContext("spoof_1", { email: OWNER_EMAIL, email_verified: false })
    .firestore();
  const realOwner = testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();
  const ts = nowPast();

  // Spoofed email (email_verified: false) must FAIL
  await assertFails(
    spoofedOwner.collection("platform_config").doc("nexora").set({
      founderNameEn: "Fake",
      founderNameAr: "مزيف",
      developerBrandEn: "FAKE",
      developerBrandAr: "مزيف",
      maintenanceMode: true,
      updatedAt: ts,
    })
  );

  // Verified founder succeeds
  await assertSucceeds(
    realOwner.collection("platform_config").doc("nexora").set({
      founderNameEn: "Gamal Moussa",
      founderNameAr: "جمال موسى",
      developerBrandEn: "GENTLE",
      developerBrandAr: "جنتل",
      maintenanceMode: false,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    realOwner.collection("announcements").doc("ann_1").set({
      authorId: OWNER_UID,
      titleEn: "Welcome to NEXORA",
      titleAr: "أهلاً بكم في نِكسورا",
      bodyEn: "Founded & Developed by GENTLE.",
      bodyAr: "تأسيس وتطوير جنتل.",
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    realOwner.collection("app_releases").doc("v1_0_0").set({
      versionName: "1.0.0",
      versionCode: 1,
      fileSizeLabel: "Pending signed build",
      releaseDate: "2026-12-22",
      releaseNotes: "Initial NEXORA Android release",
      apkUrl: "",
      latest: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    realOwner.collection("audit_logs").doc("log_1").set({
      actorUid: OWNER_UID,
      action: "CONFIG_UPDATE",
      targetSummary: "Initialized NEXORA branding",
      createdAt: ts,
    })
  );
  // Audit logs are immutable
  await assertFails(
    realOwner.collection("audit_logs").doc("log_1").update({ action: "TAMPERED" })
  );
  await assertFails(realOwner.collection("audit_logs").doc("log_1").delete());
});
