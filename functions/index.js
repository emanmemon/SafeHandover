// OPTIONAL (needs Firebase Blaze plan): sends an FCM push whenever an in-app notification is created.
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");
admin.initializeApp();

exports.pushOnNotification = onDocumentCreated("notifications/{id}", async (event) => {
  const n = event.data.data();
  const user = await admin.firestore().collection("users").doc(n.userId).get();
  const token = user.get("fcmToken");
  if (!token) return;
  await admin.messaging().send({
    token,
    notification: { title: n.title, body: n.message },
  });
});
