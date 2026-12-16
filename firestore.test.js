const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "super_admin_1";
const SUPER_ADMIN_EMAIL = "mubachuballa@gmail.com";
const ALICE_UID = "alice_uid";
const BOB_UID = "bob_uid";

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

function buildCompanyPayload(overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    companyCode: "ALNOOR-2026",
    shopName: "Al Noor Abaya",
    shopNameAr: "النور للعبايات",
    trn: "100112233440003",
    phone: "+971500001111",
    address: "Dubai, UAE",
    ownerUid: ALICE_UID,
    ownerEmail: "alice@alnoor.ae",
    memberUids: [ALICE_UID],
    status: "active",
    plan: "monthly",
    expiresAtMillis: Date.now() + 30 * 86400 * 1000,
    webhookUrl: "",
    nextOrderNumber: 1,
    notes: "Active client",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function buildActivationPayload(overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    companyId: "company_alnoor",
    companyCode: "ALNOOR-2026",
    shopName: "Al Noor Abaya",
    status: "active",
    plan: "monthly",
    expiresAtMillis: Date.now() + 30 * 86400 * 1000,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("companies").get());
  await assertFails(unauthDb.collection("companyActivations").doc("ALNOOR-2026").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing test: unverified super admin email cannot write companies", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: SUPER_ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("companies").doc("company_alnoor").set(buildCompanyPayload())
  );
  await assertFails(spoofDb.collection("companies").get());
});

test("Verified Super Admin: creates company, activation code, and updates status", async () => {
  const adminDb = testEnv
    .authenticatedContext(SUPER_ADMIN_UID, {
      email: SUPER_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    adminDb.collection("companies").doc("company_alnoor").set(buildCompanyPayload())
  );
  await assertSucceeds(
    adminDb
      .collection("companyActivations")
      .doc("ALNOOR-2026")
      .set(buildActivationPayload())
  );
  await assertSucceeds(
    adminDb.collection("companies").doc("company_alnoor").update({
      status: "suspended",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(adminDb.collection("companies").get());
});

test("Cross-tenant isolation: Bob cannot read Alice's company or orders; Bob cannot list all codes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("companies").doc("company_alnoor").set(buildCompanyPayload());
    await db
      .collection("companyActivations")
      .doc("ALNOOR-2026")
      .set(buildActivationPayload());
    await db
      .collection("companies")
      .doc("company_alnoor")
      .collection("orders")
      .doc("FF-2026-1")
      .set({
        companyId: "company_alnoor",
        invoiceNo: "FF-2026-1",
        customerName: "Fatima",
        mobile: "+971501234567",
        staff: "Alice",
        deliveryDate: "2026-12-25",
        netTotal: 500.0,
        vat: 25.0,
        grossTotal: 525.0,
        advancePaid: 200.0,
        balanceDue: 325.0,
        status: "In Cutting",
        pieces: 1,
        modelsSummary: "KFF-101",
        dateIso: "2026-12-15T10:00:00Z",
        memberUids: [ALICE_UID],
        updatedByUid: ALICE_UID,
        createdAt: new Date(Date.now() - 5000),
        updatedAt: new Date(Date.now() - 5000),
      });
  });

  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@other.ae", email_verified: true })
    .firestore();

  await assertFails(bobDb.collection("companies").doc("company_alnoor").get());
  await assertFails(bobDb.collection("companies").get());
  await assertFails(bobDb.collection("companyActivations").get());
  await assertFails(
    bobDb
      .collection("companies")
      .doc("company_alnoor")
      .collection("orders")
      .doc("FF-2026-1")
      .get()
  );

  // Alice queries her company and orders using matching rule filters
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@alnoor.ae", email_verified: true })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("companies").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb
      .collection("companies")
      .doc("company_alnoor")
      .collection("orders")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Alice cannot elevate status from suspended or hijack subscription plan
  await assertFails(
    aliceDb.collection("companies").doc("company_alnoor").update({
      plan: "lifetime",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice updates allowed shop settings
  await assertSucceeds(
    aliceDb.collection("companies").doc("company_alnoor").update({
      shopName: "Al Noor Couture",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Shadow update & ghost ID rejection", async () => {
  const adminDb = testEnv
    .authenticatedContext(SUPER_ADMIN_UID, {
      email: SUPER_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(
    adminDb
      .collection("companies")
      .doc("company_ghost")
      .set(buildCompanyPayload({ id: "company_ghost", isVerified: true }))
  );
});
