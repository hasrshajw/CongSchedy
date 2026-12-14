package com.harsha.schedy.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.auth.api.signin.GoogleSignInAccount
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.harsha.schedy.telemetry.CrashReporter

/**
 * Who this phone's user is, as far as the congregation is concerned.
 *
 * The Google sign-in the app already has (Drive backup) is also signed in to Firebase, and the first time that
 * happens a small record is created for the person:
 *
 *   users/{uid}   { email, displayName, createdAt, memberId? }
 *
 * `memberId` is set by the admin (Members > Signed-up users on the admin website), which links the email to a member.
 * From then on the Meetings tab shows that member's parts, and the parts of everyone in the same family.
 * The person can read and create their own record but can never set `memberId` themselves (see firestore.rules).
 *
 * Cost: one read when the app opens while signed in (plus a write only the first time, or if the Google name changed).
 */
object AccountRepository {
    private const val TAG = "Account"
    private const val PREFS = "account_link"
    private const val K_EMAIL = "email"
    private const val K_MEMBER = "member_id"

    private var store: SharedPreferences? = null

    /** The Google email registered with the admin, or null when nobody is signed in. Compose state. */
    var email by mutableStateOf<String?>(null)
        private set

    /** Id of the member the admin linked to [email], or null when not linked (yet). Compose state. */
    var linkedMemberId by mutableStateOf<String?>(null)
        private set

    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        val sp = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        store = sp
        email = sp.getString(K_EMAIL, null)
        linkedMemberId = sp.getString(K_MEMBER, null)
    }

    /** Call after every successful Google sign-in (profile, backup screen, setup). */
    fun onGoogleSignedIn(context: Context, account: GoogleSignInAccount) {
        val token = account.idToken
        if (token == null) { trySilentSignIn(context); return }   // an older session that was made before the app asked for an id token
        firebaseSignIn(token)
    }

    /** App start: if a Google account is already signed in, make sure Firebase is too, then check the link. */
    fun ensureSignedIn(context: Context) {
        if (FirebaseAuth.getInstance().currentUser != null) { refresh(); return }
        if (DriveBackup.lastSignedInAccount(context) == null) return
        trySilentSignIn(context)
    }

    /** Re-reads the link from the server (the admin may have linked this email since). No-op when signed out. */
    fun refresh() {
        val user = FirebaseAuth.getInstance().currentUser ?: return
        val mail = user.email ?: return
        val name = user.displayName ?: ""
        val ref = FirebaseFirestore.getInstance().collection("users").document(user.uid)
        ref.get()
            .addOnSuccessListener { snap ->
                if (!snap.exists()) {
                    ref.set(mapOf("email" to mail, "displayName" to name, "createdAt" to FieldValue.serverTimestamp()))
                        .addOnFailureListener { CrashReporter.record(TAG, it, "Could not register the account") }
                } else if (snap.getString("email") != mail || snap.getString("displayName") != name) {
                    ref.update(mapOf("email" to mail, "displayName" to name))
                        .addOnFailureListener { CrashReporter.record(TAG, it, "Could not update the account") }
                }
                save(mail, snap.getString("memberId")?.takeIf { it.isNotBlank() })
            }
            .addOnFailureListener { CrashReporter.record(TAG, it, "Could not read the account link") }
    }

    /** Google sign-out: forget the link on this phone too. */
    fun onSignedOut() {
        try { FirebaseAuth.getInstance().signOut() } catch (e: Exception) { CrashReporter.record(TAG, e, "Firebase sign-out failed") }
        save(null, null)
    }

    private fun trySilentSignIn(context: Context) {
        DriveBackup.signInClient(context).silentSignIn()
            .addOnSuccessListener { account -> account.idToken?.let(::firebaseSignIn) }
            .addOnFailureListener { /* offline or the session expired: the next app start tries again */ }
    }

    private fun firebaseSignIn(idToken: String) {
        FirebaseAuth.getInstance().signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .addOnSuccessListener { refresh() }
            .addOnFailureListener { CrashReporter.record(TAG, it, "Firebase sign-in failed") }
    }

    private fun save(mail: String?, memberId: String?) {
        email = mail
        linkedMemberId = memberId
        store?.edit()?.putString(K_EMAIL, mail)?.putString(K_MEMBER, memberId)?.apply()
    }
}
