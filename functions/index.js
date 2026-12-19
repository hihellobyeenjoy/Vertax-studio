const { onDocumentCreated, onDocumentUpdated } = require("firebase-functions/v2/firestore");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

admin.initializeApp();
const db = admin.firestore();
const messaging = admin.messaging();

// Map notification types to Android FCM notification sound channels
const SOUND_MAP = {
  NEW_ORDER: "new_order",
  ORDER_CONFIRMED: "order_confirmed",
  ORDER_REJECTED: "order_rejected",
  ORDER_PROGRESS: "order_progress",
  ORDER_COMPLETED: "order_completed",
  SUPPORT_MESSAGE: "support_message",
  CANCEL_REQUEST: "order_rejected",
  BROADCAST: "default",
};

/**
 * Trigger real FCM push notifications when a new document is created in /notifications.
 * Expects fcmToken to be stored on /users/{uid}.fcmToken and admins to subscribe to topic "admins".
 */
exports.dispatchNotificationPush = onDocumentCreated(
  "notifications/{notificationId}",
  async (event) => {
    const data = event.data?.data();
    if (!data) return;

    const soundChannel = SOUND_MAP[data.type] || data.soundKey || "default";
    const basePayload = {
      notification: {
        title: data.title || "Vortex Studio",
        body: data.body || "",
      },
      data: {
        type: data.type || "BROADCAST",
        orderId: data.orderId || "",
        soundKey: soundChannel,
      },
      android: {
        priority: "high",
        notification: {
          channelId: `vortex_${soundChannel}`,
          sound: soundChannel,
        },
      },
    };

    if (data.recipientId === "ALL") {
      await messaging.send({ ...basePayload, topic: "all_users" });
      return;
    }

    if (data.recipientId === "ADMINS") {
      await messaging.send({ ...basePayload, topic: "admins" });
      return;
    }

    const userSnap = await db.collection("users").doc(data.recipientId).get();
    const token = userSnap.data()?.fcmToken;
    if (token) {
      await messaging.send({ ...basePayload, token });
    }
  }
);

/**
 * Audit trail: record server-side timestamp whenever order status changes.
 */
exports.onOrderStatusUpdated = onDocumentUpdated("orders/{orderId}", async (event) => {
  const before = event.data?.before.data();
  const after = event.data?.after.data();
  if (!before || !after || before.status === after.status) return;

  await db.collection("order_audit_logs").add({
    orderId: event.params.orderId,
    orderCode: after.orderCode || "",
    previousStatus: before.status,
    newStatus: after.status,
    updatedAt: admin.firestore.FieldValue.serverTimestamp(),
  });
});

/**
 * Securely grant an admin role by UID (callable ONLY by an existing SUPER_ADMIN).
 */
exports.grantAdminRole = onCall(async (request) => {
  if (!request.auth) throw new HttpsError("unauthenticated", "Sign in required.");
  const callerDoc = await db.collection("admins").doc(request.auth.uid).get();
  if (!callerDoc.exists || callerDoc.data()?.role !== "SUPER_ADMIN") {
    throw new HttpsError("permission-denied", "Only SUPER_ADMIN can grant admin roles.");
  }
  const { targetUid, email, role = "ADMIN", displayName = "Admin" } = request.data || {};
  if (!targetUid || !email) throw new HttpsError("invalid-argument", "targetUid and email required.");
  await db.collection("admins").doc(targetUid).set({
    email,
    role,
    displayName,
    createdAt: admin.firestore.FieldValue.serverTimestamp(),
  });
  return { ok: true };
});
