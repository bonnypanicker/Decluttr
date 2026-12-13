# Decluttr Firebase Functions

## verifyPremiumPurchase

Callable function used by the Android app to verify one-time Google Play purchases and grant premium entitlement.

### Inputs
- `purchaseToken` (string)
- `productId` (string)
- `packageName` (string)

### Output
- `verified` (boolean)
- `isPremium` (boolean)
- `message` (string)
- `verifiedAt` (number, epoch millis)
- `productId` (string)

### Firestore write
`users/{uid}/entitlements/archive`

### Prerequisites
- Android Publisher API enabled.
- Service account has Play Developer API access.

## deleteAccount

Callable function for the server-side account deletion path. **Not deployed:**
`decluttr-3c299` is on the Spark plan with no open billing account, so nothing in
this directory can be deployed, and this function is not on the live path. The
app currently erases the account on the device
(`AuthRepositoryImpl.deleteAccount`) and this callable is kept for whenever the
project moves to Blaze.

### Requirements
- `request.auth.token.auth_time` must be within **five minutes**. The app
  reauthenticates with Google before calling, so a stolen session cannot delete
  an account.
- `users/{uid}` is deleted recursively with the Admin SDK, which covers `apps`,
  `app_deletes`, `wishlist` and `entitlements`. The client cannot delete
  `entitlements` itself (`firestore.rules` restricts it to the backend), which is
  why this runs here rather than in the app.
- `admin.auth().deleteUser(uid)` runs after the data wipe. A retry after the
  account is already gone returns success so the client can finish cleanup.

### Output
- `ok` (boolean)
- `uid` (string)

### Deploy
```sh
firebase deploy --only functions:deleteAccount
```

