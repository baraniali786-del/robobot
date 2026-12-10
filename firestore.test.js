const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dev_123";
const BOB_UID = "bob_dev_456";
const BOT_ID = "bot_main_1";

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

test("Unauthenticated user cannot read or write bots or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bots").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bots").doc(BOT_ID).set({
      userId: ALICE_UID,
      botTitle: "Rabot",
      username: "my_bot",
      rubikaBotId: "b0123",
      description: "Desc",
      tokenPreview: "ABCD...1234",
      connectionStatus: "CONNECTED",
      activeMode: "VISUAL",
      active: true,
      usersCount: 0,
      messagesCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated owner can create, read, list, update bots, flows, scripts, automations, members, logs, and AI settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const botRef = aliceDb.collection("users").doc(ALICE_UID).collection("bots").doc(BOT_ID);

  await assertSucceeds(
    botRef.set({
      userId: ALICE_UID,
      botTitle: "ربات فروشگاه",
      username: "shop_bot",
      rubikaBotId: "b09876",
      description: "پاسخگوی فروشگاه",
      tokenPreview: "TOKE...9988",
      connectionStatus: "CONNECTED",
      activeMode: "VISUAL",
      active: true,
      usersCount: 0,
      messagesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bots").get());
  await assertSucceeds(
    botRef.update({
      active: false,
      activeMode: "PAUSED",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    botRef.collection("flows").doc("flow_default").set({
      userId: ALICE_UID,
      botId: BOT_ID,
      title: "جریان اصلی",
      nodes: [{ id: "n1", type: "START", title: "شروع" }],
      edges: [{ id: "e1", fromId: "n1", toId: "n2" }],
      published: true,
      version: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    botRef.collection("scripts").doc("main_script").set({
      userId: ALICE_UID,
      botId: BOT_ID,
      fileName: "main.rbs",
      code: "bot.onCommand('start') { bot.sendMessage('سلام') }",
      version: 1,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    botRef.collection("automations").doc("rule_1").set({
      userId: ALICE_UID,
      botId: BOT_ID,
      title: "خوشامد",
      triggerType: "KEYWORD",
      triggerValue: "سلام",
      actionType: "SEND_TEXT",
      actionPayload: "خوش آمدید",
      rateLimitPerMin: 20,
      enabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    botRef.collection("bot_users").doc("u0_member").set({
      userId: ALICE_UID,
      botId: BOT_ID,
      chatId: "u0123",
      senderId: "u0123",
      displayName: "علی رضایی",
      username: "ali_r",
      roleLabel: "USER",
      tags: ["مشتری"],
      note: "",
      banned: false,
      interactionCount: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    botRef.collection("logs").doc("log_1").set({
      userId: ALICE_UID,
      botId: BOT_ID,
      level: "SUCCESS",
      method: "getMe",
      summary: "اتصال موفق",
      chatId: "",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_settings").doc(BOT_ID).set({
      userId: ALICE_UID,
      botId: BOT_ID,
      enabled: true,
      modelName: "gemini-4-hydrogen",
      creativity: 0.7,
      maxLengthLabel: "MEDIUM",
      personaName: "دستیار هوشمند",
      tone: "FRIENDLY",
      systemInstruction: "پاسخ فارسی بده",
      knowledgeBase: "ساعات کاری ۹ تا ۱۷",
      requestsUsed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Rejects cross-user reads/writes, ghost fields, immutable createdAt mutation, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bots").doc(BOT_ID).set({
      userId: ALICE_UID,
      botTitle: "ربات امن",
      username: "safe_bot",
      rubikaBotId: "b0111",
      description: "",
      tokenPreview: "SAFE...0001",
      connectionStatus: "CONNECTED",
      activeMode: "VISUAL",
      active: true,
      usersCount: 0,
      messagesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bots").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bots").doc(BOT_ID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bots").doc(BOT_ID).update({
      botTitle: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bots").doc("bot_ghost").set({
      id: "bot_ghost",
      userId: ALICE_UID,
      botTitle: "Ghost",
      username: "g",
      rubikaBotId: "b0",
      description: "",
      tokenPreview: "G...1",
      connectionStatus: "CONNECTED",
      activeMode: "VISUAL",
      active: true,
      usersCount: 0,
      messagesCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bots").doc(BOT_ID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bots").doc("bot_future").set({
      userId: ALICE_UID,
      botTitle: "Future",
      username: "f",
      rubikaBotId: "b0",
      description: "",
      tokenPreview: "F...1",
      connectionStatus: "CONNECTED",
      activeMode: "VISUAL",
      active: true,
      usersCount: 0,
      messagesCount: 0,
      createdAt: future,
      updatedAt: future,
    })
  );
});
