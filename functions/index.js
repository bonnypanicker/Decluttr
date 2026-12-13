const crypto = require("crypto");
const admin = require("firebase-admin");
const {onCall, HttpsError} = require("firebase-functions/v2/https");
const {google} = require("googleapis");

admin.initializeApp();

const PLAY_SCOPE = ["https://www.googleapis.com/auth/androidpublisher"];

// Matches Firebase's own threshold for sensitive operations: the user must
// have proved they hold the credentials within the last five minutes.
const RECENT_LOGIN_WINDOW_SECONDS = 5 * 60;

exports.verifyPremiumPurchase = onCall(
  {
    region: "asia-south1",
    enforceAppCheck: false,
  },
  async (request) => {
    if (!request.auth || !request.auth.uid) {
      throw new HttpsError("unauthenticated", "User must be authenticated.");
    }

    const data = request.data || {};
    const purchaseToken = String(data.purchaseToken || "").trim();
    const productId = String(data.productId || "").trim();
    const packageName = String(data.packageName || "").trim();

    if (!purchaseToken || !productId || !packageName) {
      throw new HttpsError(
          "invalid-argument",
          "purchaseToken, productId, and packageName are required.",
      );
    }

    try {
      const auth = new google.auth.GoogleAuth({scopes: PLAY_SCOPE});
      const androidpublisher = google.androidpublisher({
        version: "v3",
        auth,
      });

      const purchaseResponse = await androidpublisher.purchases.products.get({
        packageName,
        productId,
        token: purchaseToken,
      });

      const purchaseData = purchaseResponse.data || {};
      const purchaseState = Number(purchaseData.purchaseState ?? -1);
      if (purchaseState !== 0) {
        const now = Date.now();
        const purchaseTokenHash = crypto
            .createHash("sha256")
            .update(purchaseToken)
            .digest("hex");

        await admin
            .firestore()
            .collection("users")
            .doc(request.auth.uid)
            .collection("entitlements")
            .doc("archive")
            .set(
                {
                  isPremium: false,
                  productId,
                  source: "PLAY_BILLING",
                  purchaseTokenHash,
                  verifiedAt: now,
                  revokedAt: now,
                  revocationReason: `purchaseState=${purchaseState}`,
                  updatedAt: admin.firestore.FieldValue.serverTimestamp(),
                },
                {merge: true},
            );

        return {
          verified: false,
          isPremium: false,
          message: `Invalid purchase state: ${purchaseState}`,
          verifiedAt: now,
          productId,
        };
      }

      const acknowledgementState = Number(purchaseData.acknowledgementState ?? 0);
      if (acknowledgementState !== 1) {
        await androidpublisher.purchases.products.acknowledge({
          packageName,
          productId,
          token: purchaseToken,
          requestBody: {
            developerPayload: "decluttr_verify_premium",
          },
        });
      }

      const now = Date.now();
      const purchaseTokenHash = crypto
          .createHash("sha256")
          .update(purchaseToken)
          .digest("hex");

      await admin
          .firestore()
          .collection("users")
          .doc(request.auth.uid)
          .collection("entitlements")
          .doc("archive")
          .set(
              {
                isPremium: true,
                planType: "ONE_TIME",
                productId,
                source: "PLAY_BILLING",
                purchaseTokenHash,
                verifiedAt: now,
                updatedAt: admin.firestore.FieldValue.serverTimestamp(),
              },
              {merge: true},
          );

      return {
        verified: true,
        isPremium: true,
        message: "Purchase verified.",
        verifiedAt: now,
        productId,
      };
    } catch (error) {
      console.error("verifyPremiumPurchase failed", error);
      throw new HttpsError(
          "internal",
          "Purchase verification failed. Please retry in a moment.",
      );
    }
  },
);

exports.revokePremiumEntitlement = onCall(
  {
    region: "asia-south1",
    enforceAppCheck: false,
  },
  async (request) => {
    if (!request.auth || !request.auth.uid) {
      throw new HttpsError("unauthenticated", "User must be authenticated.");
    }

    const now = Date.now();
    await admin
        .firestore()
        .collection("users")
        .doc(request.auth.uid)
        .collection("entitlements")
        .doc("archive")
        .set(
            {
              isPremium: false,
              revokedAt: now,
              revocationReason: "client_restore_no_owned_purchase",
              updatedAt: admin.firestore.FieldValue.serverTimestamp(),
            },
            {merge: true},
        );

    return {ok: true, revokedAt: now};
  },
);

exports.deleteAccount = onCall(
  {
    region: "asia-south1",
    enforceAppCheck: false,
  },
  async (request) => {
    if (!request.auth || !request.auth.uid) {
      throw new HttpsError("unauthenticated", "User must be authenticated.");
    }

    const authTimeSeconds = Number(request.auth.token.auth_time);
    const ageSeconds = Math.floor(Date.now() / 1000) - authTimeSeconds;
    if (!Number.isFinite(authTimeSeconds) || ageSeconds > RECENT_LOGIN_WINDOW_SECONDS) {
      throw new HttpsError(
          "failed-precondition",
          "Please verify it is you again before deleting your account.",
      );
    }

    const uid = request.auth.uid;
    const userDoc = admin.firestore().collection("users").doc(uid);

    try {
      // Deleting a document leaves its subcollections behind, and
      // users/{uid}/entitlements is not client-writable, so erase the whole
      // tree with the Admin SDK before removing the account.
      await admin.firestore().recursiveDelete(userDoc);
      await admin.auth().deleteUser(uid);
      return {ok: true, uid};
    } catch (error) {
      // The account is already gone; a retry only has to finish the data wipe,
      // which the recursive delete above has already done.
      if (error.code === "auth/user-not-found") {
        return {ok: true, uid};
      }
      console.error("deleteAccount failed", error);
      throw new HttpsError(
          "internal",
          "Account deletion failed. Please retry in a moment.",
      );
    }
  },
);
