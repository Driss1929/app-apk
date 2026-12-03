const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const IDRISS_UID = "idriss_uid_1";
const IMANE_UID = "imane_uid_2";
const STRANGER_UID = "stranger_uid_999";
const WORKSPACE_ID = "ws_idriss_imane";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(IDRISS_UID).get());
  await assertFails(unauth.collection("workspaces").doc(WORKSPACE_ID).get());
  await assertFails(
    unauth.collection("workspaces").where("memberUids", "array-contains", IDRISS_UID).get()
  );
  await assertFails(
    unauth.collection("users").doc(IDRISS_UID).set({
      userId: IDRISS_UID,
      displayName: "Hacker",
      partnerRole: "idriss",
      workspaceId: WORKSPACE_ID,
      wakeStreakCurrent: 0,
      wakeStreakBest: 0,
      aiConsentEnabled: false,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User profile isolation and strict schema enforcement", async () => {
  const idrissDb = testEnv.authenticatedContext(IDRISS_UID).firestore();
  const imaneDb = testEnv.authenticatedContext(IMANE_UID).firestore();
  const ts = pastTime(5000);

  // Create succeeds for owner without @DocumentId `id`
  await assertSucceeds(
    idrissDb.collection("users").doc(IDRISS_UID).set({
      userId: IDRISS_UID,
      displayName: "Idriss",
      email: "idriss@example.com",
      partnerRole: "idriss",
      workspaceId: WORKSPACE_ID,
      wakeStreakCurrent: 3,
      wakeStreakBest: 5,
      lastWakeDateKey: "2026-12-02",
      aiConsentEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost field / @DocumentId 'id' leak
  await assertFails(
    imaneDb.collection("users").doc(IMANE_UID).set({
      id: IMANE_UID,
      userId: IMANE_UID,
      displayName: "Imane",
      partnerRole: "imane",
      workspaceId: WORKSPACE_ID,
      wakeStreakCurrent: 0,
      wakeStreakBest: 0,
      aiConsentEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write fail
  await assertFails(imaneDb.collection("users").doc(IDRISS_UID).get());
  await assertFails(
    imaneDb.collection("users").doc(IDRISS_UID).update({ displayName: "Spoofed" })
  );
  await assertFails(idrissDb.collection("users").get());

  // Partial update preserves immutable createdAt & userId
  await assertSucceeds(
    idrissDb.collection("users").doc(IDRISS_UID).update({
      wakeStreakCurrent: 4,
      aiConsentEnabled: true,
      updatedAt: pastTime(1000),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    idrissDb.collection("users").doc(IDRISS_UID).update({
      wakeStreakCurrent: 5,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Couple workspace creation, invite join, filtered query, and stranger denial", async () => {
  const idrissDb = testEnv.authenticatedContext(IDRISS_UID).firestore();
  const imaneDb = testEnv.authenticatedContext(IMANE_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    idrissDb.collection("workspaces").doc(WORKSPACE_ID).set({
      ownerId: IDRISS_UID,
      memberUids: [IDRISS_UID],
      inviteCode: "I2LOVE26",
      coupleNickname: "Idriss & Imane",
      idrissWakeStreak: 1,
      imaneWakeStreak: 0,
      mutualWakeStreak: 0,
      bestMutualWakeStreak: 0,
      coins: 50,
      xp: 10,
      syncRevision: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Wrong invite code cannot join
  await assertFails(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).update({
      memberUids: [IDRISS_UID, IMANE_UID],
      inviteCode: "WRONGCODE",
      updatedAt: pastTime(1000),
    })
  );

  // Valid second partner join via matching inviteCode succeeds
  await assertSucceeds(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).update({
      memberUids: [IDRISS_UID, IMANE_UID],
      inviteCode: "I2LOVE26",
      updatedAt: pastTime(1000),
    })
  );

  // Third stranger cannot squeeze into memberUids (bounded max 2)
  await assertFails(
    strangerDb.collection("workspaces").doc(WORKSPACE_ID).update({
      memberUids: [IDRISS_UID, IMANE_UID, STRANGER_UID],
      inviteCode: "I2LOVE26",
      updatedAt: pastTime(500),
    })
  );

  // Stranger cannot read or query workspaces
  await assertFails(strangerDb.collection("workspaces").doc(WORKSPACE_ID).get());
  await assertFails(
    strangerDb.collection("workspaces").where("memberUids", "array-contains", IDRISS_UID).get()
  );

  // Unfiltered workspace query fails; filtered memberUids query succeeds
  await assertFails(idrissDb.collection("workspaces").get());
  await assertSucceeds(
    imaneDb.collection("workspaces").where("memberUids", "array-contains", IMANE_UID).get()
  );
});

test("Wake events & Emergency alarms: lifecycle, snooze, terminal state lock, and membership enforcement", async () => {
  const idrissDb = testEnv.authenticatedContext(IDRISS_UID).firestore();
  const imaneDb = testEnv.authenticatedContext(IMANE_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();
  const ts = pastTime(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("workspaces").doc(WORKSPACE_ID).set({
      ownerId: IDRISS_UID,
      memberUids: [IDRISS_UID, IMANE_UID],
      inviteCode: "I2LOVE26",
      coupleNickname: "Idriss & Imane",
      idrissWakeStreak: 2,
      imaneWakeStreak: 2,
      mutualWakeStreak: 2,
      bestMutualWakeStreak: 4,
      coins: 50,
      xp: 20,
      syncRevision: 2,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const wakeRef = idrissDb.collection("workspaces").doc(WORKSPACE_ID).collection("wakeEvents").doc("wake_1");

  // Stranger forging memberUids must fail parent workspace verification
  await assertFails(
    strangerDb.collection("workspaces").doc(WORKSPACE_ID).collection("wakeEvents").doc("evil_1").set({
      workspaceId: WORKSPACE_ID,
      senderUid: STRANGER_UID,
      memberUids: [STRANGER_UID],
      senderPartner: "idriss",
      targetPartner: "imane",
      eventType: "emergency_alarm",
      targetTime: "07:00",
      ringToneLabel: "Urgent Ring",
      note: "Spoofed",
      status: "pending",
      snoozeCount: 0,
      partnerAcknowledged: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Idriss creates wake request
  await assertSucceeds(
    wakeRef.set({
      workspaceId: WORKSPACE_ID,
      senderUid: IDRISS_UID,
      memberUids: [IDRISS_UID, IMANE_UID],
      senderPartner: "idriss",
      targetPartner: "imane",
      eventType: "wake_request",
      targetTime: "07:15",
      ringToneLabel: "Warm Sunrise",
      note: "Sabah el kheir habibti!",
      status: "pending",
      snoozeCount: 0,
      partnerAcknowledged: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Member query matching Kotlin repository filter succeeds; unfiltered fails
  await assertFails(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).collection("wakeEvents").get()
  );
  await assertSucceeds(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).collection("wakeEvents")
      .where("memberUids", "array-contains", IMANE_UID).get()
  );

  // Imane snoozes & Idriss escalates to emergency_alarm
  const imaneWakeRef = imaneDb.collection("workspaces").doc(WORKSPACE_ID).collection("wakeEvents").doc("wake_1");
  await assertSucceeds(
    imaneWakeRef.update({
      status: "snoozed",
      snoozeCount: 1,
      updatedAt: pastTime(2000),
    })
  );

  await assertSucceeds(
    wakeRef.update({
      eventType: "emergency_alarm",
      note: "Urgent wake up, flight check-in!",
      updatedAt: pastTime(1500),
    })
  );

  // Imane acknowledges -> terminal state locked
  await assertSucceeds(
    imaneWakeRef.update({
      status: "acknowledged",
      partnerAcknowledged: true,
      updatedAt: pastTime(1000),
    })
  );

  // Terminal state lock rejects further modification
  await assertFails(
    wakeRef.update({
      status: "pending",
      updatedAt: pastTime(500),
    })
  );
});

test("Live synced messages honor membership & disallow spoofing senderUid", async () => {
  const idrissDb = testEnv.authenticatedContext(IDRISS_UID).firestore();
  const imaneDb = testEnv.authenticatedContext(IMANE_UID).firestore();
  const ts = pastTime(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("workspaces").doc(WORKSPACE_ID).set({
      ownerId: IDRISS_UID,
      memberUids: [IDRISS_UID, IMANE_UID],
      inviteCode: "I2LOVE26",
      coupleNickname: "Idriss & Imane",
      idrissWakeStreak: 0,
      imaneWakeStreak: 0,
      mutualWakeStreak: 0,
      bestMutualWakeStreak: 0,
      coins: 50,
      xp: 0,
      syncRevision: 1,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  await assertFails(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).collection("liveMessages").doc("m1").set({
      workspaceId: WORKSPACE_ID,
      senderUid: IDRISS_UID, // Spoofed!
      memberUids: [IDRISS_UID, IMANE_UID],
      senderPartner: "idriss",
      kind: "text",
      body: "Fake message",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    idrissDb.collection("workspaces").doc(WORKSPACE_ID).collection("liveMessages").doc("m1").set({
      workspaceId: WORKSPACE_ID,
      senderUid: IDRISS_UID,
      memberUids: [IDRISS_UID, IMANE_UID],
      senderPartner: "idriss",
      kind: "text",
      body: "Twahachtek bzaf",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).collection("liveMessages").doc("m1").update({
      translatedBody: "I miss you so much",
      updatedAt: pastTime(1000),
    })
  );

  await assertSucceeds(
    imaneDb.collection("workspaces").doc(WORKSPACE_ID).collection("liveMessages")
      .where("memberUids", "array-contains", IMANE_UID).get()
  );
});
