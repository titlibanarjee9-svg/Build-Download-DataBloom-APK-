const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_sart_01";
const ADMIN_EMAIL = "titlibanarjee9@gmail.com";
const ALICE_UID = "enum_alice_01";
const BOB_UID = "enum_bob_02";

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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validBeneficiaryPayload(uid, code = "DB-SART-2026-0001") {
  const ts = pastDate();
  return {
    userId: uid,
    beneficiaryCode: code,
    headName: "Bimala Devi",
    gender: "F",
    age: 42,
    socialCategory: "OBC",
    village: "Hajo",
    block: "Hajo",
    district: "Kamrup",
    phone: "9876543210",
    surveyStatus: "PENDING",
    latestSurveyId: "",
    enumeratorName: "Alice",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSurveyPayload(uid, beneficiaryId, status = "DRAFT") {
  const ts = pastDate();
  return {
    userId: uid,
    beneficiaryId,
    beneficiaryCode: "DB-SART-2026-0001",
    surveyCode: "SUR-2026-0001",
    questionnaireVersion: 1,
    status,
    consentObtained: true,
    village: "Hajo",
    district: "Kamrup",
    headName: "Bimala Devi",
    respondentName: "Bimala Devi",
    enumeratorName: "Alice",
    section1: { headName: "Bimala Devi", gender: "F", ageOfHead: 42, totalFamilyMembers: 5 },
    section2: { primaryIncome: "Farming", annualIncomeInr: 85000 },
    section3: { electricitySource: "Grid", averagePondDepthFt: 6.5 },
    section4: [
      { key: "floating_solar", title: "Floating Solar PV (Aquavoltaics) on Pond", aware: "Yes", currentlyUsing: "No", interested: "Yes", purposeBenefit: "Lower diesel pump costs", nonAdoptionReason: "" }
    ],
    section6: { enumeratorNotes: "Active pond", supportingPhotoUri: "", supportingDocName: "" },
    section7: { respondentName: "Bimala Devi", enumeratorName: "Alice", respondentSignature: "", enumeratorSignature: "" },
    customResponses: {},
    editCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMusselPayload(uid, beneficiaryId) {
  const ts = pastDate();
  return {
    userId: uid,
    beneficiaryId,
    surveyId: "survey_1",
    beneficiaryName: "Bimala Devi",
    village: "Hajo",
    stage: "JUVENILE",
    cultureActivity: "Collection and identification",
    observationDate: "2026-11-28",
    cultureCycle: "Cycle 1",
    year: 2026,
    stockingDensity: 12.5,
    numberAvailable: 240,
    initialCohortCount: 250,
    averageLengthMm: 45.2,
    averageWeightG: 22.8,
    mortalityCount: 10,
    healthStatus: "Healthy",
    remarks: "Good shell sheen",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("beneficiaries").get());
  await assertFails(unauthDb.collection("surveys").get());
  await assertFails(unauthDb.collection("mussel_observations").get());
  await assertFails(unauthDb.collection("questionnaire_versions").get());
  await assertFails(unauthDb.collection("audit_logs").get());
  await assertFails(unauthDb.collection("beneficiaries").doc("ben_1").set(validBeneficiaryPayload(ALICE_UID)));
});

test("User profiles: role escalation blocked, email spoofing blocked, bootstrapped admin allowed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@iitg.ac.in", email_verified: true }).firestore();
  const ts = pastDate();

  // Regular user cannot self-assign ADMINISTRATOR
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@iitg.ac.in",
      role: "ADMINISTRATOR",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user can create FIELD_ENUMERATOR profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Enumerator",
      email: "alice@iitg.ac.in",
      role: "FIELD_ENUMERATOR",
      designation: "SART Field Team",
      languagePreference: "en",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular user cannot elevate own role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMINISTRATOR",
      updatedAt: pastDate(1000),
    })
  );

  // Email spoofing test: matching admin email with email_verified = false MUST FAIL
  const spoofDb = testEnv.authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(
    spoofDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      displayName: "Spoofer",
      email: ADMIN_EMAIL,
      role: "ADMINISTRATOR",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bootstrapped admin with verified email succeeds & can promote Alice
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      displayName: "SART Admin",
      email: ADMIN_EMAIL,
      role: "ADMINISTRATOR",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      role: "TECHNICAL_EXPERT",
      updatedAt: pastDate(500),
    })
  );
});

test("Beneficiaries & Surveys: Kotlin create/update parity, parent check, shadow-field & cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@iitg.ac.in", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@iitg.ac.in", email_verified: true }).firestore();

  // Shadow field / @DocumentId 'id' rejected on create
  await assertFails(
    aliceDb.collection("beneficiaries").doc("ben_bad").set({
      ...validBeneficiaryPayload(ALICE_UID),
      id: "ben_bad",
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("beneficiaries").doc("ben_future").set({
      ...validBeneficiaryPayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Orphan survey (non-existent beneficiaryId) rejected
  await assertFails(
    aliceDb.collection("surveys").doc("sur_orphan").set(validSurveyPayload(ALICE_UID, "nonexistent_ben"))
  );

  // Valid beneficiary create
  await assertSucceeds(
    aliceDb.collection("beneficiaries").doc("ben_1").set(validBeneficiaryPayload(ALICE_UID))
  );

  // Valid draft survey create & transition to SUBMITTED
  await assertSucceeds(
    aliceDb.collection("surveys").doc("sur_1").set(validSurveyPayload(ALICE_UID, "ben_1", "DRAFT"))
  );
  await assertSucceeds(
    aliceDb.collection("surveys").doc("sur_1").update({
      status: "SUBMITTED",
      submittedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Post-submission edit MUST increment editCount (terminal-state guard)
  await assertFails(
    aliceDb.collection("surveys").doc("sur_1").update({
      village: "Sualkuchi",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("surveys").doc("sur_1").update({
      village: "Sualkuchi",
      editCount: 1,
      updatedAt: pastDate(500),
    })
  );

  // Cross-user access denied for Bob
  await assertFails(bobDb.collection("beneficiaries").doc("ben_1").get());
  await assertFails(bobDb.collection("surveys").doc("sur_1").get());
  await assertFails(bobDb.collection("surveys").doc("sur_1").update({ village: "Hacked", editCount: 2, updatedAt: pastDate(200) }));

  // Filtered query matches Kotlin repository; unfiltered query rejected for non-admin
  await assertSucceeds(aliceDb.collection("beneficiaries").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("surveys").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("beneficiaries").get());
  await assertFails(aliceDb.collection("surveys").get());

  // Bootstrapped admin can list project-wide
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(adminDb.collection("beneficiaries").get());
  await assertSucceeds(adminDb.collection("surveys").get());
});

test("Mussel observations, Questionnaire versions & Immutable Audit Logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@iitg.ac.in", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(
    aliceDb.collection("beneficiaries").doc("ben_1").set(validBeneficiaryPayload(ALICE_UID))
  );

  // Valid mussel observation succeeds; negative mortality fails
  await assertSucceeds(
    aliceDb.collection("mussel_observations").doc("obs_1").set(validMusselPayload(ALICE_UID, "ben_1"))
  );
  await assertFails(
    aliceDb.collection("mussel_observations").doc("obs_neg").set({
      ...validMusselPayload(ALICE_UID, "ben_1"),
      mortalityCount: -2,
    })
  );
  await assertSucceeds(aliceDb.collection("mussel_observations").where("userId", "==", ALICE_UID).get());

  // Only Admin can create questionnaire versions
  const qvPayload = {
    userId: ALICE_UID,
    versionNumber: 2,
    title: "Baseline v2",
    active: true,
    customQuestions: [],
    disabledFieldIds: [],
    requiredFieldOverrides: {},
    notes: "Added pond salinity question",
    createdAt: pastDate(),
    updatedAt: pastDate(),
  };
  await assertFails(aliceDb.collection("questionnaire_versions").doc("qv_2").set(qvPayload));
  await assertSucceeds(
    adminDb.collection("questionnaire_versions").doc("qv_2").set({ ...qvPayload, userId: ADMIN_UID })
  );

  // Audit logs are create-only & immutable
  const logPayload = {
    userId: ALICE_UID,
    actorEmail: "alice@iitg.ac.in",
    actorRole: "FIELD_ENUMERATOR",
    action: "SURVEY_SUBMITTED",
    targetType: "SURVEY",
    targetId: "sur_1",
    summary: "Submitted baseline survey SUR-2026-0001",
    createdAt: pastDate(),
  };
  await assertSucceeds(aliceDb.collection("audit_logs").doc("log_1").set(logPayload));
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").update({ summary: "Tampered" }));
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").delete());
});
