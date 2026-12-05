# Schedy admin panel (send push notifications)

Browser page where an admin signs in and sends a notification to every Schedy app user
(FCM topic `all_users`, subscribed to by `com.harsha.schedy` only).

## Deploy on Vercel
1. Import this repo in Vercel and set **Root Directory** to `admin`.
2. Add environment variables:
   - `FIREBASE_SERVICE_ACCOUNT` - full contents of the service-account JSON (Firebase Console -> Project settings -> Service accounts). **Never commit it.**
   - `ADMIN_EMAILS` - comma-separated admin emails allowed to send.
3. Firebase Console -> Authentication: enable Email/Password, add the admin user, and add the Vercel domain under Authorized domains.
4. Redeploy after changing environment variables.

`/api/send` returns `{"error":"Method not allowed"}` when opened in a browser if it deployed correctly.
