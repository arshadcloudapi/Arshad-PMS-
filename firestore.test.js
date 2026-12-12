const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const MASTER_UID = "master_arshad_uid";
const MANAGER_UID = "manager_uid_2";
const USER_UID = "regular_user_uid";
const OTHER_UID = "other_user_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function masterDb() {
  return testEnv
    .authenticatedContext(MASTER_UID, {
      email: "arshadalibaker@gmail.com",
      email_verified: true,
    })
    .firestore();
}

function unverifiedSpoofDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: "arshadalibaker@gmail.com",
      email_verified: false,
    })
    .firestore();
}

function userDb(uid = USER_UID, email = "user@example.com") {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: true,
    })
    .firestore();
}

function sampleConfig(ownerUid) {
  const now = new Date(Date.now() - 2000);
  return {
    aiChatEnabled: true,
    voiceAssistantEnabled: true,
    aiGirlInterfaceEnabled: true,
    aiRobotInterfaceEnabled: true,
    preferredInterfaceMode: "DUAL",
    whatsappIntegrationEnabled: true,
    whatsappSupportNumber: "+15550199",
    geminiModel: "gemini-4-hydrogen",
    geminiThinkingLevel: "LOW",
    geminiMaxTokens: 4096,
    geminiSystemPrompt: "You are SANAM AI, a helpful intelligent assistant.",
    announcementActive: true,
    announcementTitle: "SANAM AI 2.5",
    announcementBody: "Enhanced voice and AI Girl/Robot dual interface.",
    currentBaselineVersionName: "2.4.0",
    currentBaselineVersionCode: 24,
    totalDownloads: 1200,
    ownerUid,
    updatedByUid: ownerUid,
    createdAt: now,
    updatedAt: now,
  };
}

function sampleRelease(ownerUid, status = "PUBLISHED", versionCode = 25) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerUid,
    applicationId: "com.aistudio.sanamai.app",
    versionName: "2.5.0",
    versionCode,
    updateTitle: "SANAM AI 2.5 Core Update",
    releaseNotes: "Improved Gemini latency and Samsung One UI compatibility.",
    updateType: "OPTIONAL",
    status,
    apkFileName: "sanam-ai-v2.5.0.apk",
    apkSizeBytes: 24500120,
    sha256Checksum: "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
    downloadUrl: "https://updates.sanamai.example.com/sanam-ai-v2.5.0.apk",
    downloadCount: 0,
    rollbackReason: "",
    rollbackTargetVersion: "",
    publishedByLabel: "Master Admin",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleSanamUser(ownerUid, userId, email = "client@example.com") {
  const now = new Date(Date.now() - 2000);
  return {
    ownerUid,
    userId,
    displayName: "Zayd Khan",
    email,
    status: "ACTIVE",
    appVersionName: "2.4.0",
    appVersionCode: 24,
    deviceModel: "Samsung Galaxy S24 Ultra",
    activeNow: true,
    lastActiveAt: now,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("config").doc("sanam_features").get());
  await assertFails(unauth.collection("releases").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("sanamUsers").get());
  await assertFails(unauth.collection("adminLogs").get());
  await assertFails(
    unauth.collection("releases").doc("rel_1").set(sampleRelease(MASTER_UID))
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoof = unverifiedSpoofDb();
  await assertFails(
    spoof.collection("config").doc("sanam_features").set(sampleConfig("spoof_uid"))
  );
  await assertFails(
    spoof.collection("releases").doc("rel_1").set(sampleRelease("spoof_uid"))
  );
  await assertFails(spoof.collection("sanamUsers").get());
});

test("Master Admin: full lifecycle for config, releases, rollback, users, and audit logs", async () => {
  const db = masterDb();
  const now = new Date(Date.now() - 2000);

  // Admin doc
  await assertSucceeds(
    db.collection("admins").doc(MASTER_UID).set({
      uid: MASTER_UID,
      email: "arshadalibaker@gmail.com",
      displayName: "Arshad Ali",
      role: "MASTER_ADMIN",
      active: true,
      addedByUid: MASTER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Config create & partial update
  await assertSucceeds(
    db.collection("config").doc("sanam_features").set(sampleConfig(MASTER_UID))
  );
  await assertSucceeds(
    db.collection("config").doc("sanam_features").update({
      aiChatEnabled: false,
      whatsappIntegrationEnabled: false,
      updatedByUid: MASTER_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Release create, list, publish/rollback partial update
  await assertSucceeds(
    db.collection("releases").doc("rel_25").set(sampleRelease(MASTER_UID, "DRAFT", 25))
  );
  await assertSucceeds(db.collection("releases").get());
  await assertSucceeds(
    db.collection("releases").doc("rel_25").update({
      status: "PUBLISHED",
      updateType: "MANDATORY",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    db.collection("releases").doc("rel_25").update({
      status: "ROLLED_BACK",
      rollbackReason: "Hotfix scheduled",
      rollbackTargetVersion: "2.4.0",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    db.collection("releases").doc("rel_25").update({
      ghostFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    db.collection("releases").doc("rel_25").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' inside write payload
  await assertFails(
    db.collection("releases").doc("rel_26").set({
      id: "rel_26",
      ...sampleRelease(MASTER_UID, "DRAFT", 26),
    })
  );

  // SanamUsers create, list, and status management
  await assertSucceeds(
    db.collection("sanamUsers").doc("u_zayd").set(sampleSanamUser(MASTER_UID, "u_zayd"))
  );
  await assertSucceeds(db.collection("sanamUsers").get());
  await assertSucceeds(
    db.collection("sanamUsers").doc("u_zayd").update({
      status: "SUSPENDED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // AdminLogs create & immutable enforcement
  await assertSucceeds(
    db.collection("adminLogs").doc("log_1").set({
      actorUid: MASTER_UID,
      actorEmail: "arshadalibaker@gmail.com",
      action: "PUBLISH_UPDATE",
      target: "v2.5.0",
      details: "Published mandatory update",
      severity: "INFO",
      createdAt: now,
    })
  );
  await assertFails(
    db.collection("adminLogs").doc("log_1").update({ details: "tampered" })
  );
  await assertFails(db.collection("adminLogs").doc("log_1").delete());
});

test("Regular SANAM AI user: can read config & published releases and increment downloads, but blocked from PII and admin writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminCtx = ctx.firestore();
    await adminCtx.collection("config").doc("sanam_features").set(sampleConfig(MASTER_UID));
    await adminCtx.collection("releases").doc("rel_pub").set(sampleRelease(MASTER_UID, "PUBLISHED", 25));
    await adminCtx.collection("releases").doc("rel_draft").set(sampleRelease(MASTER_UID, "DRAFT", 26));
    await adminCtx.collection("sanamUsers").doc("other_user").set(sampleSanamUser(MASTER_UID, OTHER_UID, "private@example.com"));
  });

  const uDb = userDb(USER_UID, "regular@example.com");

  // Can read config/sanam_features and list PUBLISHED releases
  await assertSucceeds(uDb.collection("config").doc("sanam_features").get());
  await assertSucceeds(uDb.collection("releases").where("status", "==", "PUBLISHED").get());

  // Unfiltered releases list fails for non-admin
  await assertFails(uDb.collection("releases").get());
  // Draft release get fails for non-admin
  await assertFails(uDb.collection("releases").doc("rel_draft").get());

  // Can increment downloadCount by +1 on PUBLISHED release
  await assertSucceeds(
    uDb.collection("releases").doc("rel_pub").update({
      downloadCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cannot tamper release title or jump downloadCount by +100
  await assertFails(
    uDb.collection("releases").doc("rel_pub").update({
      downloadCount: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    uDb.collection("releases").doc("rel_pub").update({
      updateTitle: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // PII protection: cannot read another user's sanamUsers doc or list all users
  await assertFails(uDb.collection("sanamUsers").doc("other_user").get());
  await assertFails(uDb.collection("sanamUsers").get());
  // Scoped self-query succeeds
  await assertSucceeds(uDb.collection("sanamUsers").where("userId", "==", USER_UID).get());

  // Cannot escalate self to admin or write config
  await assertFails(
    uDb.collection("admins").doc(USER_UID).set({
      uid: USER_UID,
      email: "regular@example.com",
      displayName: "Attacker",
      role: "MASTER_ADMIN",
      active: true,
      addedByUid: USER_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    uDb.collection("config").doc("sanam_features").update({
      aiChatEnabled: false,
      updatedByUid: USER_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("RBAC Release Manager: can manage own releases and config after Master Admin authorization", async () => {
  const mDb = masterDb();
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    mDb.collection("admins").doc(MANAGER_UID).set({
      uid: MANAGER_UID,
      email: "release.mgr@example.com",
      displayName: "Release Mgr",
      role: "RELEASE_MANAGER",
      active: true,
      addedByUid: MASTER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  const mgrDb = userDb(MANAGER_UID, "release.mgr@example.com");
  await assertSucceeds(
    mgrDb.collection("releases").doc("rel_mgr").set(sampleRelease(MANAGER_UID, "DRAFT", 27))
  );
  await assertSucceeds(
    mgrDb.collection("releases").where("ownerUid", "==", MANAGER_UID).get()
  );
  // Release Manager cannot add another admin (only MASTER_ADMIN can)
  await assertFails(
    mgrDb.collection("admins").doc("new_admin").set({
      uid: "new_admin",
      email: "new@example.com",
      displayName: "New",
      role: "MASTER_ADMIN",
      active: true,
      addedByUid: MANAGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});
