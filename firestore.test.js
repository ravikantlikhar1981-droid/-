const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "ravikant.likhar1981@gmail.com";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules: fs.readFileSync("./firestore.rules", "utf8"),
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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function adminDb() {
  return testEnv
    .authenticatedContext("admin_uid", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedSpoofAdminDb() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function userDb(uid, email = `${uid}@example.com`) {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: true,
    })
    .firestore();
}

function unauthDb() {
  return testEnv.unauthenticatedContext().firestore();
}

function validPortalConfigPayload(uid) {
  const ts = pastDate(10000);
  return {
    configId: "main",
    officeAddress: "कोस्टा समाज धर्मशाला, बड़ा बाज़ार, झांसी",
    nextMemberSeq: 1004,
    nextMatrimonySeq: 103,
    matrimonyOpen: true,
    membershipOpen: true,
    studentOpen: true,
    studentSession: "2026-27",
    studentDeadline: "2026-12-31",
    studentNote: "वार्षिक प्रतिभा सम्मान पंजीकरण",
    lastOfflineSn: 189,
    allowOldMemberSn: true,
    paymentInfo: {
      accountHolder: "युवा कोष्टा समाज समिति",
      upiId: "nykss.jhansi@sbi",
      bankName: "SBI",
      accountNo: "30987654321",
      ifsc: "SBIN0000660",
      branch: "बड़ा बाज़ार, झांसी",
      qrImage: "",
    },
    openingBalances: {
      "2026-27": { date: "2026-01-01", amount: 25000 },
    },
    updatedBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validNoticePayload(uid) {
  const ts = pastDate(10000);
  return {
    visibility: "community",
    title: "वार्षिक आम सभा सूचना",
    tag: "बैठक",
    date: "2026-12-06",
    venue: "धर्मशाला झांसी",
    body: "समस्त समाज बंधु सादर आमंत्रित हैं।",
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCommitteePayload(uid) {
  const ts = pastDate(10000);
  return {
    visibility: "community",
    name: "श्री राजेश कोस्टा",
    post: "अध्यक्ष",
    mobile: "9999999999",
    area: "बड़ा बाज़ार, झांसी",
    sortOrder: 0,
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCustomTabPayload(uid) {
  const ts = pastDate(10000);
  return {
    visibility: "community",
    title: "धर्मशाला बुकिंग",
    subtitle: "उपलब्ध तिथियाँ",
    color: "purple",
    description: "बुकिंग हेतु संपर्क करें",
    entries: [{ id: "e1", title: "सहयोग शुल्क ₹5,100", date: "2026-11-01" }],
    createdBy: uid,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validStudentPayload(uid) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    regNo: "STU-2026-001",
    session: "2026-27",
    name: "आरव कोस्टा",
    father: "श्री अनिल कोस्टा",
    mother: "श्रीमती मीना कोस्टा",
    dob: "2010-08-12",
    gender: "छात्र",
    studentClass: "कक्षा 10वीं",
    percent: "91.4%",
    school: "केंद्रीय विद्यालय झांसी",
    mobile: "9876543210",
    address: "सीपरी बाज़ार झांसी",
    date: "2026-11-18",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validTransactionPayload(uid, verified = false, type = "income") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    receiptNo: "NYKSS-2026-001",
    type,
    txCategory: type === "expense" ? "expense" : "membership",
    amount: 2100,
    person: "श्री दीपक कोस्टा",
    purpose: "वार्षिक सदस्यता शुल्क",
    mode: "UPI",
    utr: "431987441029",
    verified,
    date: "2026-11-15",
    memberRefId: "u3",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validBiodataPayload(uid, verificationStatus = "pending") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    profileCode: "MAT-101",
    type: "वर",
    maritalStatus: "अविवाहित",
    name: "अभिषेक कोस्टा",
    dob: "1999-05-14",
    age: "27 वर्ष",
    gotra: "कश्यप",
    mamaGotra: "भारद्वाज",
    education: "B.Tech",
    job: "Software Engineer",
    income: "12 LPA",
    city: "झांसी",
    verificationStatus,
    details: { height: "5'9\"", contact: "9876543210" },
    createdAt: ts,
    updatedAt: ts,
  };
}

function validMemberPayload(uid, role = "member") {
  const ts = pastDate(10000);
  return {
    userId: uid,
    loginId: "NYKSS-1005",
    sn: "190",
    name: "श्री सुमित कोस्टा",
    mobile: "9876500000",
    email: "sumit@example.com",
    address: "सीपरी बाज़ार झांसी",
    role,
    joined: "2026-11-29",
    extra: { gotra: "कश्यप" },
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users are denied all reads and writes", async () => {
  const db = unauthDb();
  await assertFails(db.collection("portal_config").doc("main").get());
  await assertFails(db.collection("notices").where("visibility", "==", "community").get());
  await assertFails(db.collection("users").doc("alice").get());
  await assertFails(db.collection("students").doc("s1").set(validStudentPayload("alice")));
  await assertFails(db.collection("transactions").doc("t1").get());
  await assertFails(db.collection("biodata").doc("b1").get());
});

test("Email spoofing without email_verified=true cannot gain bootstrapped admin access", async () => {
  const spoof = unverifiedSpoofAdminDb();
  await assertFails(spoof.collection("portal_config").doc("main").set(validPortalConfigPayload("spoof_uid")));
  await assertFails(spoof.collection("notices").doc("n1").set(validNoticePayload("spoof_uid")));
  await assertFails(
    spoof.collection("admins").doc("spoof_uid").set({
      userId: "spoof_uid",
      email: ADMIN_EMAIL,
      grantedBy: "spoof_uid",
      createdAt: pastDate(),
    })
  );
});

test("User profiles enforce ownership, prevent role escalation, and reject ghost fields", async () => {
  const alice = userDb("alice", "alice@example.com");
  const bob = userDb("bob", "bob@example.com");
  const ts = pastDate(10000);

  await assertSucceeds(
    alice.collection("users").doc("alice").set({
      userId: "alice",
      email: "alice@example.com",
      displayName: "Alice",
      role: "member",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Role escalation on create denied
  await assertFails(
    bob.collection("users").doc("bob").set({
      userId: "bob",
      email: "bob@example.com",
      displayName: "Bob",
      role: "admin",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shadow/ghost field denied
  await assertFails(
    bob.collection("users").doc("bob").set({
      userId: "bob",
      email: "bob@example.com",
      displayName: "Bob",
      role: "member",
      isSuperAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    alice.collection("users").doc("alice").update({
      displayName: "Alice Updated",
      updatedAt: pastDate(1000),
    })
  );

  // Owner role escalation on update denied
  await assertFails(
    alice.collection("users").doc("alice").update({
      role: "admin",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read and unfiltered list denied
  await assertFails(bob.collection("users").doc("alice").get());
  await assertFails(bob.collection("users").get());
});

test("PortalConfig allows admin create/update and signed-in single-doc get, but blocks list & member writes", async () => {
  const admin = adminDb();
  const alice = userDb("alice");

  await assertSucceeds(admin.collection("portal_config").doc("main").set(validPortalConfigPayload("admin_uid")));
  await assertSucceeds(
    admin.collection("portal_config").doc("main").update({
      officeAddress: "नया कार्यालय पता, झांसी",
      updatedBy: "admin_uid",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(alice.collection("portal_config").doc("main").get());
  await assertFails(alice.collection("portal_config").get());
  await assertFails(
    alice.collection("portal_config").doc("main").update({
      officeAddress: "Hacked",
      updatedBy: "alice",
      updatedAt: pastDate(1000),
    })
  );
});

test("Community notices, committee, and custom_tabs enforce filtered list queries and admin-only writes", async () => {
  const admin = adminDb();
  const alice = userDb("alice");

  await assertSucceeds(admin.collection("notices").doc("n1").set(validNoticePayload("admin_uid")));
  await assertSucceeds(admin.collection("committee").doc("cm1").set(validCommitteePayload("admin_uid")));
  await assertSucceeds(admin.collection("custom_tabs").doc("ct1").set(validCustomTabPayload("admin_uid")));

  // Kotlin-aligned filtered queries succeed
  await assertSucceeds(alice.collection("notices").where("visibility", "==", "community").get());
  await assertSucceeds(alice.collection("committee").where("visibility", "==", "community").get());
  await assertSucceeds(alice.collection("custom_tabs").where("visibility", "==", "community").get());

  // Unfiltered list by non-admin fails
  await assertFails(alice.collection("notices").get());

  // Member cannot create or mutate notices
  await assertFails(alice.collection("notices").doc("n2").set(validNoticePayload("alice")));
  await assertFails(alice.collection("notices").doc("n1").update({ title: "Tampered", updatedAt: pastDate(1000) }));

  // Delegated admin registered in /admins/{uid} can create/update notices
  await assertSucceeds(
    admin.collection("admins").doc("delegated_uid").set({
      userId: "delegated_uid",
      email: "delegated@example.com",
      grantedBy: "admin_uid",
      createdAt: pastDate(1000),
    })
  );
  const delegated = userDb("delegated_uid", "delegated@example.com");
  await assertSucceeds(delegated.collection("notices").doc("n2").set(validNoticePayload("delegated_uid")));
  await assertSucceeds(
    delegated.collection("notices").doc("n2").update({
      title: "अपडेटेड सूचना",
      updatedAt: pastDate(500),
    })
  );
});

test("Scoped PII collections isolate users and block privilege escalation", async () => {
  const admin = adminDb();
  const alice = userDb("alice");
  const bob = userDb("bob");

  // Alice creates her own records
  await assertSucceeds(alice.collection("students").doc("s1").set(validStudentPayload("alice")));
  await assertSucceeds(alice.collection("transactions").doc("t1").set(validTransactionPayload("alice", false, "income")));
  await assertSucceeds(alice.collection("biodata").doc("b1").set(validBiodataPayload("alice", "pending")));
  await assertSucceeds(alice.collection("members").doc("m1").set(validMemberPayload("alice", "member")));

  // Privilege escalation & invalid state blocked
  await assertFails(alice.collection("transactions").doc("t2").set(validTransactionPayload("alice", true, "income")));
  await assertFails(alice.collection("transactions").doc("t3").set(validTransactionPayload("alice", false, "expense")));
  await assertFails(alice.collection("biodata").doc("b2").set(validBiodataPayload("alice", "verified")));
  await assertFails(alice.collection("members").doc("m2").set(validMemberPayload("alice", "admin")));

  // Kotlin-aligned owner queries succeed
  await assertSucceeds(alice.collection("students").where("userId", "==", "alice").get());
  await assertSucceeds(alice.collection("transactions").where("userId", "==", "alice").get());
  await assertSucceeds(alice.collection("biodata").where("userId", "==", "alice").get());
  await assertSucceeds(alice.collection("members").where("userId", "==", "alice").get());

  // Owner updates allowed mutable fields
  await assertSucceeds(
    alice.collection("students").doc("s1").update({
      percent: "94.0%",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alice.collection("members").doc("m1").update({
      address: "नया पता झांसी",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt and role escalation rejected
  await assertFails(
    alice.collection("members").doc("m1").update({
      role: "master",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    alice.collection("students").doc("s1").update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Cross-user isolation enforced
  await assertFails(bob.collection("students").doc("s1").get());
  await assertFails(bob.collection("transactions").doc("t1").get());
  await assertFails(bob.collection("biodata").doc("b1").get());
  await assertFails(bob.collection("members").doc("m1").get());
  await assertFails(bob.collection("students").get());
  await assertFails(bob.collection("students").doc("s1").delete());

  // Bootstrapped admin can query all collections & verify transactions/biodata
  await assertSucceeds(admin.collection("students").get());
  await assertSucceeds(admin.collection("transactions").get());
  await assertSucceeds(admin.collection("biodata").get());
  await assertSucceeds(admin.collection("members").get());
  await assertSucceeds(
    admin.collection("transactions").doc("t1").update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    admin.collection("biodata").doc("b1").update({
      verificationStatus: "verified",
      updatedAt: pastDate(1000),
    })
  );
});

test("Future timestamp spoofing is rejected", async () => {
  const alice = userDb("alice");
  const futureTs = new Date(Date.now() + 60000);
  await assertFails(
    alice.collection("students").doc("s_future").set({
      ...validStudentPayload("alice"),
      createdAt: futureTs,
      updatedAt: futureTs,
    })
  );
});

function validPasswordResetRequestPayload(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    targetMemberId: "u_101",
    identifier: "NYKSS-1005",
    name: "श्री सुमित कोस्टा",
    loginId: "NYKSS-1005",
    role: "member",
    mobile: "9876500000",
    email: "sumit@example.com",
    requestedAt: "2026-11-30T10:00:00.000Z",
    status: "pending",
    resolvedBy: "",
    resolvedAt: "",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("PasswordResetRequests enforce pending-only member create, strict isolation, and admin-only resolution", async () => {
  const unauth = unauthDb();
  const alice = userDb("alice");
  const bob = userDb("bob");
  const admin = adminDb();

  // Unauthenticated denied
  await assertFails(unauth.collection("passwordResetRequests").doc("pr1").set(validPasswordResetRequestPayload("alice")));
  await assertFails(unauth.collection("passwordResetRequests").get());

  // Member creates valid pending request
  await assertSucceeds(alice.collection("passwordResetRequests").doc("pr1").set(validPasswordResetRequestPayload("alice")));

  // Member cannot create pre-resolved request or spoof another userId or add ghost fields
  await assertFails(
    alice.collection("passwordResetRequests").doc("pr2").set(
      validPasswordResetRequestPayload("alice", { status: "resolved" })
    )
  );
  await assertFails(
    alice.collection("passwordResetRequests").doc("pr3").set(
      validPasswordResetRequestPayload("bob")
    )
  );
  await assertFails(
    alice.collection("passwordResetRequests").doc("pr4").set(
      validPasswordResetRequestPayload("alice", { extraHack: true })
    )
  );

  // Member can list own requests via Kotlin-aligned query; unfiltered list fails
  await assertSucceeds(alice.collection("passwordResetRequests").where("userId", "==", "alice").get());
  await assertFails(alice.collection("passwordResetRequests").get());

  // Cross-user read and member self-resolve are denied
  await assertFails(bob.collection("passwordResetRequests").doc("pr1").get());
  await assertFails(
    alice.collection("passwordResetRequests").doc("pr1").update({
      status: "resolved",
      resolvedBy: "alice",
      resolvedAt: "2026-11-30T10:05:00.000Z",
      updatedAt: pastDate(1000),
    })
  );

  // Bootstrapped admin can list all requests and resolve status
  await assertSucceeds(admin.collection("passwordResetRequests").get());
  await assertSucceeds(
    admin.collection("passwordResetRequests").doc("pr1").update({
      status: "resolved",
      resolvedBy: "मास्टर एडमिन",
      resolvedAt: "2026-11-30T10:05:00.000Z",
      updatedAt: pastDate(1000),
    })
  );

  // Admin cannot tamper with immutable fields (loginId, userId, createdAt) on resolve
  await assertFails(
    admin.collection("passwordResetRequests").doc("pr1").update({
      loginId: "TAMPERED",
      status: "resolved",
      resolvedBy: "मास्टर एडमिन",
      resolvedAt: "2026-11-30T10:05:00.000Z",
      updatedAt: pastDate(500),
    })
  );
});

function validAuditLogPayload(uid, overrides = {}) {
  return {
    userId: uid,
    actorName: "मास्टर एडमिन (समिति नियंत्रण)",
    actorRole: "master",
    actorRoleLabel: "मास्टर एडमिन",
    actionType: "transaction_add",
    summary: "वार्षिक सदस्यता शुल्क ₹500 दर्ज किया गया",
    timestampIso: "2026-12-01T10:00:00.000Z",
    createdAt: pastDate(5000),
    ...overrides,
  };
}

test("AuditLogs enforce admin-only append, strict immutability (no update/delete), and no ghost fields", async () => {
  const unauth = unauthDb();
  const alice = userDb("alice");
  const admin = adminDb();

  // Unauthenticated denied
  await assertFails(unauth.collection("auditLogs").doc("al1").set(validAuditLogPayload("admin_uid")));
  await assertFails(unauth.collection("auditLogs").get());

  // Regular member cannot create or list all audit logs
  await assertFails(alice.collection("auditLogs").doc("al_member").set(validAuditLogPayload("alice")));
  await assertFails(alice.collection("auditLogs").get());

  // Bootstrapped admin can append valid audit log
  await assertSucceeds(admin.collection("auditLogs").doc("al1").set(validAuditLogPayload("admin_uid")));

  // Ghost field or spoofed userId denied even for admin
  await assertFails(
    admin.collection("auditLogs").doc("al_ghost").set(
      validAuditLogPayload("admin_uid", { tampered: true })
    )
  );
  await assertFails(
    admin.collection("auditLogs").doc("al_spoof").set(
      validAuditLogPayload("other_uid")
    )
  );

  // Bootstrapped admin can list all audit logs; cross-user get denied
  await assertSucceeds(admin.collection("auditLogs").get());
  await assertFails(alice.collection("auditLogs").doc("al1").get());

  // Immutability: NOBODY (not even bootstrapped admin) can update or delete an audit log
  await assertFails(
    admin.collection("auditLogs").doc("al1").update({
      summary: "Edited summary",
    })
  );
  await assertFails(admin.collection("auditLogs").doc("al1").delete());
});

function validGalleryPhotoPayload(uid, overrides = {}) {
  return {
    visibility: "community",
    imageData: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
    caption: "वार्षिक परिचय सम्मेलन एवं सम्मान समारोह",
    date: "2026-12-01",
    uploadedBy: "मास्टर एडमिन",
    createdBy: uid,
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
    ...overrides,
  };
}

test("Gallery photos enforce community read, admin-only write/delete, and strict schema validation", async () => {
  const unauth = unauthDb();
  const alice = userDb("alice");
  const admin = adminDb();

  // Unauthenticated denied
  await assertFails(unauth.collection("gallery").doc("g1").set(validGalleryPhotoPayload("admin_uid")));
  await assertFails(unauth.collection("gallery").where("visibility", "==", "community").get());

  // Member cannot create a gallery photo
  await assertFails(alice.collection("gallery").doc("g_member").set(validGalleryPhotoPayload("alice")));

  // Bootstrapped admin creates valid gallery photo
  await assertSucceeds(admin.collection("gallery").doc("g1").set(validGalleryPhotoPayload("admin_uid")));

  // Reject ghost fields, spoofed createdBy, empty imageData, or oversized imageData
  await assertFails(
    admin.collection("gallery").doc("g_ghost").set(
      validGalleryPhotoPayload("admin_uid", { extraField: "bad" })
    )
  );
  await assertFails(
    admin.collection("gallery").doc("g_spoof").set(
      validGalleryPhotoPayload("other_uid")
    )
  );
  await assertFails(
    admin.collection("gallery").doc("g_empty").set(
      validGalleryPhotoPayload("admin_uid", { imageData: "" })
    )
  );
  await assertFails(
    admin.collection("gallery").doc("g_huge").set(
      validGalleryPhotoPayload("admin_uid", { imageData: "a".repeat(250001) })
    )
  );

  // Member can read single photo and list via visibility filter; unfiltered list fails
  await assertSucceeds(alice.collection("gallery").doc("g1").get());
  await assertSucceeds(alice.collection("gallery").where("visibility", "==", "community").get());
  await assertFails(alice.collection("gallery").get());

  // Member cannot update or delete gallery photo
  await assertFails(
    alice.collection("gallery").doc("g1").update({
      caption: "Hacked caption",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(alice.collection("gallery").doc("g1").delete());

  // Admin can update caption but cannot tamper with immutable createdBy
  await assertSucceeds(
    admin.collection("gallery").doc("g1").update({
      caption: "वार्षिक परिचय सम्मेलन 2026 (अद्यतन)",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    admin.collection("gallery").doc("g1").update({
      createdBy: "tampered_uid",
      updatedAt: pastDate(500),
    })
  );

  // Admin can delete gallery photo
  await assertSucceeds(admin.collection("gallery").doc("g1").delete());
});

function validPendingMemberFeePayload(uid, overrides = {}) {
  return {
    userId: uid,
    memberId: "u3",
    memberSn: "190",
    memberName: "अमित कुमार कोस्टा",
    memberLoginId: "NYKSS-1003",
    feeType: "वार्षिक सदस्यता शुल्क",
    txCategory: "membership",
    amount: 500,
    mode: "UPI",
    utr: "UPI9988776655",
    submittedAt: "2026-12-02T10:00:00.000Z",
    windowOpenedAt: "2026-12-02T09:00:00.000Z",
    status: "pending",
    createdAt: pastDate(5000),
    updatedAt: pastDate(5000),
    ...overrides,
  };
}

test("PortalConfig feeCollectionWindow updates validate strictly and block non-admins", async () => {
  const admin = adminDb();
  const alice = userDb("alice");

  await assertSucceeds(
    admin.collection("portal_config").doc("main").set({
      ...validPortalConfigPayload("admin_uid"),
      feeCollectionWindow: {
        isOpen: true,
        amount: 500,
        message: "वार्षिक सदस्यता शुल्क जमा करें",
        openedAt: "2026-12-02T09:00:00.000Z",
        verifiedMemberIds: ["u3"],
      },
    })
  );

  // Member can read feeCollectionWindow via portal_config/main but cannot update it
  await assertSucceeds(alice.collection("portal_config").doc("main").get());
  await assertFails(
    alice.collection("portal_config").doc("main").update({
      feeCollectionWindow: {
        isOpen: false,
        amount: 0,
        message: "hacked",
        openedAt: "",
        verifiedMemberIds: [],
      },
      updatedBy: "alice",
      updatedAt: pastDate(1000),
    })
  );

  // Admin update with invalid ghost key or negative amount in feeCollectionWindow is denied
  await assertFails(
    admin.collection("portal_config").doc("main").update({
      feeCollectionWindow: {
        isOpen: true,
        amount: -100,
        message: "bad",
        openedAt: "",
        verifiedMemberIds: [],
      },
      updatedBy: "admin_uid",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    admin.collection("portal_config").doc("main").update({
      feeCollectionWindow: {
        isOpen: true,
        amount: 500,
        message: "ok",
        openedAt: "",
        verifiedMemberIds: [],
        hackedKey: true,
      },
      updatedBy: "admin_uid",
      updatedAt: pastDate(1000),
    })
  );
});

test("PendingMemberFees enforce owner create pending-only, cross-user isolation, and admin verify/delete", async () => {
  const unauth = unauthDb();
  const alice = userDb("alice");
  const bob = userDb("bob");
  const admin = adminDb();

  // Unauthenticated denied
  await assertFails(unauth.collection("pendingMemberFees").doc("pf1").set(validPendingMemberFeePayload("alice")));
  await assertFails(unauth.collection("pendingMemberFees").get());

  // Member creates valid pending payment
  await assertSucceeds(alice.collection("pendingMemberFees").doc("pf1").set(validPendingMemberFeePayload("alice")));

  // Member cannot create pre-verified payment, spoof userId, set 0 amount, or add ghost fields
  await assertFails(
    alice.collection("pendingMemberFees").doc("pf2").set(
      validPendingMemberFeePayload("alice", { status: "verified" })
    )
  );
  await assertFails(
    alice.collection("pendingMemberFees").doc("pf3").set(
      validPendingMemberFeePayload("bob")
    )
  );
  await assertFails(
    alice.collection("pendingMemberFees").doc("pf4").set(
      validPendingMemberFeePayload("alice", { amount: 0 })
    )
  );
  await assertFails(
    alice.collection("pendingMemberFees").doc("pf5").set(
      validPendingMemberFeePayload("alice", { ghostField: "x" })
    )
  );

  // Member can list own pending fees via Kotlin-aligned query; unfiltered list fails
  await assertSucceeds(alice.collection("pendingMemberFees").where("userId", "==", "alice").get());
  await assertFails(alice.collection("pendingMemberFees").get());

  // Cross-user read & member self-verify denied
  await assertFails(bob.collection("pendingMemberFees").doc("pf1").get());
  await assertFails(
    alice.collection("pendingMemberFees").doc("pf1").update({
      status: "verified",
      updatedAt: pastDate(1000),
    })
  );

  // Bootstrapped admin can list all, update status, and delete after approval
  await assertSucceeds(admin.collection("pendingMemberFees").get());
  await assertSucceeds(
    admin.collection("pendingMemberFees").doc("pf1").update({
      status: "verified",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    admin.collection("pendingMemberFees").doc("pf1").update({
      memberId: "tampered",
      status: "verified",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(admin.collection("pendingMemberFees").doc("pf1").delete());
});

test("Support helpdesk role and feeCollectionWindow.sentAt satisfy schema and security rules", async () => {
  const admin = adminDb();
  const alice = userDb("alice");

  await assertSucceeds(admin.collection("portal_config").doc("main").set(validPortalConfigPayload("admin_uid")));
  await assertSucceeds(
    admin.collection("portal_config").doc("main").update({
      feeCollectionWindow: {
        isOpen: true,
        amount: 500,
        message: "वार्षिक सदस्यता शुल्क सूचना",
        openedAt: "2026-12-04T10:00:00.000Z",
        sentAt: "2026-12-04T10:15:00.000Z",
        verifiedMemberIds: [],
      },
      updatedBy: "admin_uid",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can create a support helpdesk account; regular member cannot self-escalate to support
  await assertSucceeds(admin.collection("members").doc("sup1").set(validMemberPayload("admin_uid", "support")));
  await assertFails(alice.collection("members").doc("sup2").set(validMemberPayload("alice", "support")));

  // Admin can record audit log with actorRole 'support'
  await assertSucceeds(
    admin.collection("auditLogs").doc("log_sup_1").set({
      userId: "admin_uid",
      actorName: "हेल्पडेस्क एडमिन",
      actorRole: "support",
      actorRoleLabel: "पासवर्ड / हेल्पडेस्क एडमिन",
      actionType: "PASSWORD_RESET",
      summary: "सदस्य का पासवर्ड रीसेट किया गया",
      timestampIso: "2026-12-04T10:20:00.000Z",
      createdAt: pastDate(1000),
    })
  );
});

test("Portal mainState cross-device sync enforces docId, monotonic version, schema bounds, and denies list/delete", async () => {
  const anonWeb = testEnv.unauthenticatedContext().firestore();
  const mainRef = anonWeb.collection("portal").doc("mainState");

  const validPayload = (version = 1, extra = {}) => ({
    stateJson: JSON.stringify({ users: [{ id: "u1", loginId: "NYKSS-ADM-1008" }] }),
    version,
    deviceId: "web_device_1",
    updatedAt: pastDate(2000),
    ...extra,
  });

  // Valid create and get on mainState succeed
  await assertSucceeds(mainRef.set(validPayload(1)));
  await assertSucceeds(mainRef.get());

  // Valid monotonic update succeeds
  await assertSucceeds(mainRef.set(validPayload(2)));

  // Version rollback denied
  await assertFails(mainRef.set(validPayload(1)));

  // Ghost fields, future timestamp, invalid docId, list, and delete are all denied
  await assertFails(mainRef.set(validPayload(3, { ghostField: "nope" })));
  await assertFails(mainRef.set(validPayload(3, { updatedAt: new Date(Date.now() + 600000) })));
  await assertFails(anonWeb.collection("portal").doc("otherDoc").set(validPayload(1)));
  await assertFails(anonWeb.collection("portal").get());
  await assertFails(mainRef.delete());
});


