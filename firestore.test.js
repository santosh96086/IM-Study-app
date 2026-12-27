const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_alice";
const OTHER_STUDENT_UID = "student_bob";
const ADMIN_UID = "admin_user";
const SUPER_ADMIN_UID = "super_admin_owner";
const SUPER_ADMIN_EMAIL = "madhubalachoudhary2@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTime = () => new Date(Date.now() - 5000);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("courses").where("published", "==", true).get());
  await assertFails(db.collection("videos").where("published", "==", true).get());
  await assertFails(db.collection("pdf_materials").where("published", "==", true).get());
  await assertFails(db.collection("google_drive_accounts").get());
  await assertFails(db.collection("users").doc(STUDENT_UID).get());
});

test("Student can create own profile as STUDENT only, cannot escalate role", async () => {
  const db = testEnv.authenticatedContext(STUDENT_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = pastTime();

  // Valid STUDENT profile create
  await assertSucceeds(
    db.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "Alice Kumar",
      email: "alice@example.com",
      mobileNumber: "9876543210",
      role: "STUDENT",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student cannot update own role
  await assertFails(
    db.collection("users").doc(STUDENT_UID).update({
      role: "ADMIN",
      updatedAt: pastTime(),
    })
  );

  // Student CAN update own displayName/mobileNumber
  await assertSucceeds(
    db.collection("users").doc(STUDENT_UID).update({
      displayName: "Alice K.",
      mobileNumber: "9876543211",
      updatedAt: pastTime(),
    })
  );

  // Student cannot create profile with SUPER_ADMIN role
  await assertFails(
    db.collection("users").doc(OTHER_STUDENT_UID).set({
      userId: OTHER_STUDENT_UID,
      displayName: "Evil User",
      email: "evil@example.com",
      role: "SUPER_ADMIN",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Spoofed unverified admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoofer_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const now = pastTime();

  await assertFails(
    spoofDb.collection("courses").doc("course_hack").set({
      title: "Fake Course",
      description: "Desc",
      instructorName: "Hacker",
      published: true,
      createdBy: "spoofer_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Verified Super Admin can bootstrap role, manage courses/videos/PDFs/drive, and write immutable logs", async () => {
  const adminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = pastTime();

  await assertSucceeds(
    adminDb.collection("user_roles").doc(SUPER_ADMIN_UID).set({
      userId: SUPER_ADMIN_UID,
      email: SUPER_ADMIN_EMAIL,
      displayName: "Primary Admin",
      role: "SUPER_ADMIN",
      assignedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Assign an Admin role
  await assertSucceeds(
    adminDb.collection("user_roles").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: "teacher@example.com",
      displayName: "Teacher",
      role: "ADMIN",
      assignedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create Course
  await assertSucceeds(
    adminDb.collection("courses").doc("course_physics").set({
      title: "Class 12 Physics",
      description: "Complete board and JEE prep",
      instructorName: "Mausam Kumari",
      published: true,
      createdBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create Google Drive Account metadata
  await assertSucceeds(
    adminDb.collection("google_drive_accounts").doc("drive_acc_1").set({
      accountEmail: "lectures1@example.com",
      displayLabel: "Physics Drive",
      folderId: "root_folder_1",
      folderName: "IM Study Videos",
      status: "CONNECTED",
      storageUsedLabel: "1.2 GB / 15 GB",
      fileCount: 12,
      oauthBackendConfigured: false,
      addedBy: SUPER_ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Immutable Activity Log
  await assertSucceeds(
    adminDb.collection("activity_logs").doc("log_1").set({
      actorUid: SUPER_ADMIN_UID,
      actorEmail: SUPER_ADMIN_EMAIL,
      actorName: "Primary Admin",
      action: "CREATE_COURSE",
      targetType: "course",
      targetId: "course_physics",
      details: "Created Class 12 Physics course",
      createdAt: now,
    })
  );
  await assertFails(
    adminDb.collection("activity_logs").doc("log_1").update({ details: "tampered" })
  );
  await assertFails(
    adminDb.collection("activity_logs").doc("log_1").delete()
  );
});

test("Students can only list published content and cannot view Drive accounts or other students' PII/progress", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = pastTime();
    await db.collection("courses").doc("c_pub").set({
      title: "Published", description: "d", instructorName: "i",
      published: true, createdBy: SUPER_ADMIN_UID, createdAt: now, updatedAt: now,
    });
    await db.collection("courses").doc("c_draft").set({
      title: "Draft", description: "d", instructorName: "i",
      published: false, createdBy: SUPER_ADMIN_UID, createdAt: now, updatedAt: now,
    });
    await db.collection("google_drive_accounts").doc("d1").set({
      accountEmail: "a@b.com", displayLabel: "Drive", folderId: "f1", folderName: "Root",
      status: "CONNECTED", storageUsedLabel: "0 GB", fileCount: 0,
      oauthBackendConfigured: false, addedBy: SUPER_ADMIN_UID, createdAt: now, updatedAt: now,
    });
    await db.collection("users").doc(OTHER_STUDENT_UID).collection("video_watch_progress").doc("vid_1").set({
      userId: OTHER_STUDENT_UID, videoId: "vid_1", videoTitle: "Intro", courseId: "c_pub",
      positionMs: 10000, durationMs: 60000, progressPercent: 16, completed: false,
      lastWatchedAt: now, createdAt: now, updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(STUDENT_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = pastTime();

  // Filtered published query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("courses").where("published", "==", true).get());
  await assertFails(aliceDb.collection("courses").get());

  // Cannot read draft course or Drive accounts
  await assertFails(aliceDb.collection("courses").doc("c_draft").get());
  await assertFails(aliceDb.collection("google_drive_accounts").get());

  // Cannot read Bob's watch progress
  await assertFails(
    aliceDb.collection("users").doc(OTHER_STUDENT_UID).collection("video_watch_progress").get()
  );

  // Can write & read own video watch progress and PDF reading progress
  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("video_watch_progress").doc("vid_1").set({
      userId: STUDENT_UID,
      videoId: "vid_1",
      videoTitle: "Electrostatics Part 1",
      courseId: "c_pub",
      positionMs: 42000,
      durationMs: 120000,
      progressPercent: 35,
      completed: false,
      lastWatchedAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(STUDENT_UID).collection("pdf_reading_progress").doc("pdf_1").set({
      userId: STUDENT_UID,
      pdfId: "pdf_1",
      pdfTitle: "Electrostatics Notes",
      courseId: "c_pub",
      lastPage: 12,
      totalPages: 250,
      progressPercent: 5,
      lastReadAt: now,
      createdAt: now,
      updatedAt: now,
    })
  );
});
