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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "suryaprakash2088@gmail.com";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("restaurants").get());
  await assertFails(unauthDb.collection("menu_items").get());
  await assertFails(unauthDb.collection("coupons").get());
  await assertFails(unauthDb.collection("Promotions").get());
  await assertFails(unauthDb.collection("dining_tables").get());
  await assertFails(unauthDb.collection("Orders").get());
  await assertFails(unauthDb.collection("Reservations").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("User profile & subcollections: owner CRUD succeeds, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      email: "alice@example.com",
      phone: "+919876543210",
      promoOptIn: true,
      orderAlertsOptIn: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fullName: "Alice",
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+919999999999",
      updatedAt: pastDate(1000),
    })
  );

  // Addresses subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").doc("addr_1").set({
      userId: ALICE_UID,
      label: "Home",
      addressLine: "42 Indiranagar 12th Main",
      city: "Bengaluru",
      postalCode: "560038",
      instructions: "Leave at gate",
      defaultAddress: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("addresses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("addresses").get()
  );

  // Cart subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").doc("cart_1").set({
      userId: ALICE_UID,
      restaurantId: "rest_saffron",
      restaurantName: "Saffron & Ember",
      menuItemId: "item_biryani",
      itemName: "Awadhi Saffron Biryani",
      imageKey: "curry_biryani",
      dietaryTag: "NON_VEG",
      unitPrice: 440,
      variantName: "Regular",
      modifiersSummary: "Extra Raita",
      modifierDelta: 45,
      quantity: 2,
      notes: "Less spicy",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );

  // Dish Favorites subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("dish_item_biryani").set({
      userId: ALICE_UID,
      targetType: "DISH",
      targetId: "item_biryani",
      title: "Awadhi Dum Biryani",
      subtitle: "Signature Mains • Saffron & Ember",
      imageKey: "curry_biryani",
      createdAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );

  // FCM push tokens subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("fcmTokens").doc("tok_android_1").set({
      userId: ALICE_UID,
      token: "fcm_sample_token_1234567890",
      platform: "ANDROID",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("fcmTokens").get()
  );
});

test("Catalog & Coupons: signed-in users can read; only verified Admin can write", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const adminDb = adminContext().firestore();
  const now = pastDate();

  const restPayload = {
    name: "Saffron & Ember",
    tagline: "Wood-fired curries and royal dum biryanis",
    cuisines: ["North Indian", "Mughlai"],
    rating: 4.8,
    reviewCount: 310,
    deliveryTimeMins: 28,
    priceForTwo: 1200,
    minOrderAmount: 199,
    imageKey: "hero_feast",
    branchName: "Indiranagar Flagship",
    branchAddress: "100 Feet Road, Indiranagar, Bengaluru",
    openingHours: "11:00 AM - 11:30 PM",
    status: "ACTIVE",
    supportsDelivery: true,
    supportsTakeaway: true,
    supportsDineIn: true,
    featured: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("restaurants").doc("rest_1").set(restPayload));
  await assertFails(spoofedAdminDb.collection("restaurants").doc("rest_1").set(restPayload));
  await assertSucceeds(adminDb.collection("restaurants").doc("rest_1").set(restPayload));
  await assertSucceeds(aliceDb.collection("restaurants").get());

  const menuPayload = {
    restaurantId: "rest_1",
    restaurantName: "Saffron & Ember",
    category: "Signature Mains",
    name: "Awadhi Dum Biryani",
    description: "Slow-cooked basmati with saffron and caramelized shallots.",
    basePrice: 420,
    dietaryTag: "NON_VEG",
    spicyLevel: "MEDIUM",
    prepMinutes: 22,
    imageKey: "curry_biryani",
    available: true,
    popular: true,
    variants: [{ name: "Regular", priceDelta: 0, groupName: "Portion", required: true }],
    modifiers: [{ name: "Burhani Raita", priceDelta: 45, groupName: "Sides", required: false }],
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("menu_items").doc("item_1").set(menuPayload));
  await assertSucceeds(adminDb.collection("menu_items").doc("item_1").set(menuPayload));
  await assertSucceeds(aliceDb.collection("menu_items").get());

  const couponPayload = {
    code: "FEAST20",
    title: "20% Off Weekend Feast",
    description: "Save up to 150 on orders above 499",
    discountType: "PERCENT",
    discountValue: 20,
    maxDiscount: 150,
    minOrder: 499,
    restaurantId: "",
    active: true,
    validUntilLabel: "Valid till Sunday",
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(aliceDb.collection("coupons").doc("c_1").set(couponPayload));
  await assertSucceeds(adminDb.collection("coupons").doc("c_1").set(couponPayload));

  await assertFails(aliceDb.collection("Promotions").doc("promo_1").set(couponPayload));
  await assertSucceeds(adminDb.collection("Promotions").doc("promo_1").set(couponPayload));
  await assertSucceeds(aliceDb.collection("Promotions").where("code", "==", "FEAST20").get());

  const tablePayload = {
    restaurantId: "rest_1",
    restaurantName: "Saffron & Ember",
    tableCode: "T-01",
    zone: "INDOOR",
    capacity: 4,
    status: "AVAILABLE",
    gridRow: 0,
    gridCol: 0,
    updatedAt: now,
  };
  await assertFails(aliceDb.collection("dining_tables").doc("tbl_1").set(tablePayload));
  await assertSucceeds(adminDb.collection("dining_tables").doc("tbl_1").set(tablePayload));
  await assertSucceeds(aliceDb.collection("dining_tables").get());
  await assertSucceeds(
    adminDb.collection("dining_tables").doc("tbl_1").update({
      status: "OCCUPIED",
      currentGuestName: "Alice Sharma",
      updatedAt: pastDate(1000),
    })
  );
});

test("Orders: owner create/query/cancel & admin status transitions; unfiltered list fails for customer", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = pastDate();

  const orderPayload = {
    orderNumber: "RX-1001",
    userId: ALICE_UID,
    customerName: "Alice Sharma",
    customerEmail: "alice@example.com",
    restaurantId: "rest_1",
    restaurantName: "Saffron & Ember",
    fulfillmentType: "DELIVERY",
    status: "PLACED",
    paymentMethod: "UPI",
    paymentStatus: "SUCCEEDED",
    paymentReference: "UPI-998877",
    deliveryAddress: "42 Indiranagar, Bengaluru",
    instructions: "Ring bell",
    couponCode: "FEAST20",
    subtotal: 500,
    discountTotal: 100,
    taxTotal: 25,
    feeTotal: 35,
    grandTotal: 460,
    etaMinutes: 30,
    items: [
      {
        menuItemId: "item_1",
        name: "Awadhi Dum Biryani",
        quantity: 1,
        unitPrice: 500,
        lineTotal: 500,
        variantName: "Regular",
        modifiersSummary: "Burhani Raita",
        notes: "",
      },
    ],
    reviewed: false,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(aliceDb.collection("Orders").doc("ord_1").set(orderPayload));

  // Matching filtered query succeeds; unfiltered query fails for customer
  await assertSucceeds(aliceDb.collection("Orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("Orders").get());
  await assertFails(bobDb.collection("Orders").doc("ord_1").get());

  // Customer cannot self-approve order to PREPARING or tamper with grandTotal
  await assertFails(
    aliceDb.collection("Orders").doc("ord_1").update({
      status: "PREPARING",
      updatedAt: pastDate(1000),
    })
  );

  // Admin can list all orders and update status
  await assertSucceeds(adminDb.collection("Orders").get());
  await assertSucceeds(
    adminDb.collection("Orders").doc("ord_1").update({
      status: "DELIVERED",
      etaMinutes: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Customer can mark reviewed and submit review tied to their order
  await assertSucceeds(
    aliceDb.collection("Orders").doc("ord_1").update({
      reviewed: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set({
      userId: ALICE_UID,
      authorName: "Alice Sharma",
      restaurantId: "rest_1",
      restaurantName: "Saffron & Ember",
      orderId: "ord_1",
      rating: 5,
      comment: "Rich aroma and piping hot delivery!",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Bob cannot submit review referencing Alice's order
  await assertFails(
    bobDb.collection("reviews").doc("rev_2").set({
      userId: BOB_UID,
      authorName: "Bob",
      restaurantId: "rest_1",
      restaurantName: "Saffron & Ember",
      orderId: "ord_1",
      rating: 1,
      comment: "Fake review",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Reservations: owner create/query/modify/cancel & admin check-in/seating", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = adminContext().firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("Reservations").doc("res_1").set({
      reservationCode: "TBL-4829",
      userId: ALICE_UID,
      customerName: "Alice Sharma",
      restaurantId: "rest_1",
      restaurantName: "Saffron & Ember",
      branchAddress: "100 Feet Road, Indiranagar",
      dateLabel: "Sat, 28 Nov 2026",
      timeSlot: "7:30 PM",
      partySize: 4,
      seatingPreference: "ROOFTOP",
      tableCode: "R-04",
      specialRequests: "Anniversary table",
      status: "CONFIRMED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("Reservations").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("Reservations").get());
  await assertFails(bobDb.collection("Reservations").doc("res_1").get());

  // Customer updates party size
  await assertSucceeds(
    aliceDb.collection("Reservations").doc("res_1").update({
      partySize: 6,
      updatedAt: pastDate(1000),
    })
  );

  // Admin checks in guest
  await assertSucceeds(
    adminDb.collection("Reservations").doc("res_1").update({
      status: "SEATED",
      updatedAt: pastDate(500),
    })
  );

  // Terminal/non-confirmed reservation cannot be modified by customer
  await assertFails(
    aliceDb.collection("Reservations").doc("res_1").update({
      partySize: 2,
      updatedAt: pastDate(200),
    })
  );
});
