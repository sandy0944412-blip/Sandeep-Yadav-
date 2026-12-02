const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_01";
const BOB_UID = "bob_user_02";
const ADMIN_UID = "pharmacy_admin_01";
const ADMIN_EMAIL = "sy1272963@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function futureTime(msAhead = 60000) {
  return new Date(Date.now() + msAhead);
}

function aliceContext() {
  return testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  });
}

function bobContext() {
  return testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  });
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("medicines").get());
  await assertFails(unauthDb.collection("offers").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("complaints").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("prescriptions").where("userId", "==", ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice",
      email: "alice@example.com",
      savedAddresses: [],
      wishlistIds: [],
      accountStatus: "ACTIVE",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("medicines").doc("med_1").set({
      name: "Dolo 650",
      brandName: "Dolo",
      manufacturer: "Micro Labs",
      composition: "Paracetamol 650mg",
      category: "Tablets",
      strength: "650mg",
      packSize: "15 Tablets",
      mrp: 35.0,
      sellingPrice: 30.0,
      discountPercent: 14,
      stockQuantity: 100,
      prescriptionRequired: false,
      featured: true,
      popular: true,
      bestSeller: true,
      recentlyAdded: false,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("Customer profile PII isolation, role escalation prevention, and ghost field rejection", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const t = pastTime(10000);

  // Alice creates own profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Alice Sharma",
      phone: "9876543210",
      email: "alice@example.com",
      defaultAddress: "12 MG Road, Lucknow",
      savedAddresses: ["12 MG Road, Lucknow"],
      wishlistIds: [],
      accountStatus: "ACTIVE",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Alice updates phone and wishlist
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "9123456789",
      wishlistIds: ["med_1"],
      updatedAt: pastTime(1000),
    })
  );

  // Alice cannot escalate/modify accountStatus
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "BLOCKED",
      updatedAt: pastTime(1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(1000),
    })
  );

  // Bob cannot read or list users
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(aliceDb.collection("users").get());

  // Admin can list and update user accountStatus
  const adminDb = adminContext().firestore();
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "BLOCKED",
      updatedAt: pastTime(500),
    })
  );
});

test("Medicine catalog: admin CRUD succeeds, customer read succeeds, customer write fails", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = aliceContext().firestore();
  const t = pastTime(10000);

  await assertSucceeds(
    adminDb.collection("medicines").doc("med_dolo").set({
      name: "Dolo 650 Tablet",
      brandName: "Dolo",
      manufacturer: "Micro Labs Ltd",
      composition: "Paracetamol IP 650mg",
      description: "Fever and mild pain relief",
      category: "Tablets",
      strength: "650mg",
      packSize: "Strip of 15 Tablets",
      mrp: 34.5,
      sellingPrice: 29.0,
      discountPercent: 16,
      stockQuantity: 120,
      prescriptionRequired: false,
      featured: false,
      popular: true,
      bestSeller: true,
      recentlyAdded: false,
      imageData: "res:tablets",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Customer cannot write or include @DocumentId `id`
  await assertFails(
    aliceDb.collection("medicines").doc("med_hack").set({
      name: "Fake Med",
      brandName: "Fake",
      manufacturer: "Fake",
      composition: "None",
      category: "Tablets",
      strength: "100mg",
      packSize: "10 Tabs",
      mrp: 10.0,
      sellingPrice: 8.0,
      discountPercent: 20,
      stockQuantity: 5,
      prescriptionRequired: false,
      featured: false,
      popular: false,
      bestSeller: false,
      recentlyAdded: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Admin rejects @DocumentId `id` field in payload
  await assertFails(
    adminDb.collection("medicines").doc("med_with_id").set({
      id: "med_with_id",
      name: "Bad Payload",
      brandName: "Bad",
      manufacturer: "Bad",
      composition: "None",
      category: "Tablets",
      strength: "100mg",
      packSize: "10 Tabs",
      mrp: 10.0,
      sellingPrice: 8.0,
      discountPercent: 20,
      stockQuantity: 5,
      prescriptionRequired: false,
      featured: false,
      popular: false,
      bestSeller: false,
      recentlyAdded: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Future timestamp rejected
  await assertFails(
    adminDb.collection("medicines").doc("med_future").set({
      name: "Future Med",
      brandName: "Test",
      manufacturer: "Test",
      composition: "Paracetamol",
      category: "Tablets",
      strength: "500mg",
      packSize: "10 Tabs",
      mrp: 10.0,
      sellingPrice: 8.0,
      discountPercent: 20,
      stockQuantity: 5,
      prescriptionRequired: false,
      featured: false,
      popular: false,
      bestSeller: false,
      recentlyAdded: false,
      createdAt: futureTime(),
      updatedAt: futureTime(),
    })
  );

  // Customer can read catalog
  await assertSucceeds(aliceDb.collection("medicines").get());
  await assertSucceeds(aliceDb.collection("medicines").doc("med_dolo").get());
});

test("Cart subcollection strictly isolated to owner", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const t = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("med_dolo").set({
      userId: ALICE_UID,
      medicineId: "med_dolo",
      medicineName: "Dolo 650 Tablet",
      brandName: "Dolo",
      strength: "650mg",
      packSize: "15 Tablets",
      mrp: 34.5,
      sellingPrice: 29.0,
      quantity: 2,
      prescriptionRequired: false,
      imageData: "res:tablets",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cart").doc("med_dolo").delete());
});

test("Prescriptions and Orders enforce Rx verification and status transitions", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const adminDb = adminContext().firestore();
  const t = pastTime(10000);

  // OTC Order succeeds without prescriptionId
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_otc").set({
      userId: ALICE_UID,
      customerName: "Alice Sharma",
      customerPhone: "9876543210",
      deliveryAddress: "12 MG Road, Lucknow",
      items: [{ medicineId: "med_dolo", name: "Dolo 650", quantity: 1, unitPrice: 29.0, prescriptionRequired: false }],
      subtotal: 29.0,
      discountAmount: 0.0,
      deliveryFee: 25.0,
      totalAmount: 54.0,
      paymentMethod: "COD",
      paymentStatus: "PENDING",
      orderStatus: "PLACED",
      hasRxItems: false,
      prescriptionVerified: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Rx Order WITHOUT prescriptionId fails (Indian Drugs & Cosmetics compliance)
  await assertFails(
    aliceDb.collection("orders").doc("ord_rx_no_doc").set({
      userId: ALICE_UID,
      customerName: "Alice Sharma",
      customerPhone: "9876543210",
      deliveryAddress: "12 MG Road, Lucknow",
      items: [{ medicineId: "med_aug", name: "Augmentin 625", quantity: 1, unitPrice: 185.0, prescriptionRequired: true }],
      subtotal: 185.0,
      discountAmount: 0.0,
      deliveryFee: 25.0,
      totalAmount: 210.0,
      paymentMethod: "UPI",
      paymentStatus: "PAID",
      orderStatus: "PLACED",
      hasRxItems: true,
      prescriptionVerified: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Alice uploads prescription (must start as PENDING_VERIFICATION)
  await assertSucceeds(
    aliceDb.collection("prescriptions").doc("rx_1").set({
      userId: ALICE_UID,
      patientName: "Alice Sharma",
      doctorName: "Dr. R. Verma",
      notes: "Twice daily after meals",
      imageData: "data:image/jpeg;base64,/9j/4AAQ",
      status: "PENDING_VERIFICATION",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Customer cannot self-verify prescription
  await assertFails(
    aliceDb.collection("prescriptions").doc("rx_1").update({
      status: "VERIFIED",
      updatedAt: pastTime(1000),
    })
  );

  // Rx Order WITH Alice's prescription succeeds
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_rx_valid").set({
      userId: ALICE_UID,
      customerName: "Alice Sharma",
      customerPhone: "9876543210",
      deliveryAddress: "12 MG Road, Lucknow",
      items: [{ medicineId: "med_aug", name: "Augmentin 625", quantity: 1, unitPrice: 185.0, prescriptionRequired: true }],
      subtotal: 185.0,
      discountAmount: 0.0,
      deliveryFee: 25.0,
      totalAmount: 210.0,
      paymentMethod: "UPI",
      paymentStatus: "PAID",
      orderStatus: "PLACED",
      hasRxItems: true,
      prescriptionId: "rx_1",
      prescriptionVerified: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Filtered query succeeds, unfiltered query fails for customer
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_otc").get());

  // Customer can cancel PLACED order, cannot mark DELIVERED
  await assertFails(
    aliceDb.collection("orders").doc("ord_otc").update({
      orderStatus: "DELIVERED",
      updatedAt: pastTime(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_otc").update({
      orderStatus: "CANCELLED",
      updatedAt: pastTime(1000),
    })
  );

  // Admin can verify prescription & progress Rx order
  await assertSucceeds(
    adminDb.collection("prescriptions").doc("rx_1").update({
      status: "VERIFIED",
      pharmacistNotes: "Verified by Chief Pharmacist",
      updatedAt: pastTime(500),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_rx_valid").update({
      orderStatus: "CONFIRMED",
      prescriptionVerified: true,
      updatedAt: pastTime(500),
    })
  );
});

test("Complaints, Live Chat, Offers, Coupons, Banners, and Notifications rules", async () => {
  const aliceDb = aliceContext().firestore();
  const bobDb = bobContext().firestore();
  const adminDb = adminContext().firestore();
  const t = pastTime(10000);

  // Complaint creation & admin resolution
  await assertSucceeds(
    aliceDb.collection("complaints").doc("comp_1").set({
      userId: ALICE_UID,
      customerName: "Alice Sharma",
      mobileNumber: "9876543210",
      orderId: "ord_otc",
      category: "Delivery Delay",
      description: "Order arrived 20 minutes late.",
      suggestion: "Please share rider number.",
      rating: 4,
      status: "PENDING",
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(aliceDb.collection("complaints").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("complaints").get());
  await assertFails(bobDb.collection("complaints").doc("comp_1").get());
  await assertSucceeds(
    adminDb.collection("complaints").doc("comp_1").update({
      status: "RESOLVED",
      adminResponse: "Added rider live contact for future orders.",
      updatedAt: pastTime(500),
    })
  );

  // Chat thread and messages
  await assertSucceeds(
    aliceDb.collection("chats").doc(ALICE_UID).set({
      userId: ALICE_UID,
      customerName: "Alice Sharma",
      customerPhone: "9876543210",
      lastMessage: "Is Dolo 650 in stock?",
      unreadByAdmin: 1,
      unreadByUser: 0,
      supportOnline: true,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      chatUserId: ALICE_UID,
      senderId: ALICE_UID,
      senderRole: "customer",
      senderName: "Alice Sharma",
      text: "Is Dolo 650 in stock?",
      messageType: "TEXT",
      createdAt: t,
    })
  );
  await assertFails(
    aliceDb.collection("chats").doc(ALICE_UID).collection("messages").doc("msg_spoof").set({
      chatUserId: ALICE_UID,
      senderId: ALICE_UID,
      senderRole: "admin",
      senderName: "Fake Pharmacist",
      text: "Spoof",
      messageType: "TEXT",
      createdAt: t,
    })
  );
  await assertFails(bobDb.collection("chats").doc(ALICE_UID).collection("messages").get());
  await assertSucceeds(adminDb.collection("chats").get());
  await assertSucceeds(
    adminDb.collection("chats").doc(ALICE_UID).collection("messages").doc("msg_2").set({
      chatUserId: ALICE_UID,
      senderId: ADMIN_UID,
      senderRole: "admin",
      senderName: "Manas Vihar Pharmacist",
      text: "Yes, ready for same-day delivery!",
      messageType: "TEXT",
      createdAt: pastTime(1000),
    })
  );

  // Notifications whereIn query
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_all").set({
      targetUserId: "ALL",
      title: "Weekend Health Camp",
      message: "Flat 15% off on Vitamins with code HEALTH15",
      type: "OFFER",
      createdAt: t,
    })
  );
  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_bob").set({
      targetUserId: BOB_UID,
      title: "Order Shipped",
      message: "Your order is out for delivery.",
      type: "ORDER",
      createdAt: t,
    })
  );
  await assertSucceeds(
    aliceDb.collection("notifications").where("targetUserId", "in", [ALICE_UID, "ALL"]).get()
  );
  await assertFails(aliceDb.collection("notifications").doc("notif_bob").get());
});
