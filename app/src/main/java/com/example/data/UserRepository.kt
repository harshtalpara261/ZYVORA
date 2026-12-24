package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.ZyvoraValidators
import com.example.core.handleFirestoreError
import com.example.model.UserAccount
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    /**
     * Real-time observation of the signed-in user's private profile document.
     * Emits null when the document has not yet been created (triggers Phase 1 onboarding).
     */
    fun observeUserAccount(userId: String): Flow<UserAccount?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val docRef = db.collection(USERS_COLLECTION).document(userId)
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            UserAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
                    }
                    throw error
                }
        )
    }

    /**
     * Checks whether a normalized lowercase username is available or already owned by [currentUserId].
     */
    suspend fun isUsernameAvailable(rawUsername: String, currentUserId: String): Result<Boolean> {
        val username = ZyvoraValidators.normalizeUsername(rawUsername)
        val validationError = ZyvoraValidators.validateUsername(username)
        if (validationError != null) return Result.success(false)
        val path = "$USERNAMES_COLLECTION/$username"
        return try {
            requireUserId()
            val snapshot = db.collection(USERNAMES_COLLECTION).document(username).get().await()
            val available = !snapshot.exists() || snapshot.getString("userId") == currentUserId
            Result.success(available)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates `/users/{uid}`, `/publicProfiles/{uid}`, and reserves `/usernames/{username}`.
     */
    suspend fun createInitialProfile(
        fullName: String,
        rawUsername: String,
        email: String?,
        profileImage: String?,
        bio: String,
        gender: String,
        dateOfBirth: String,
        privateAccount: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = fullName.trim()
        val username = ZyvoraValidators.normalizeUsername(rawUsername)
        val cleanBio = bio.trim()
        val cleanDob = dateOfBirth.trim()
        val cleanEmail = email?.trim()?.take(160)
        val cleanImage = profileImage?.trim()?.take(500)

        ZyvoraValidators.validateFullName(cleanName)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateUsername(username)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateBio(cleanBio)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateDateOfBirth(cleanDob)?.let { return Result.failure(IllegalArgumentException(it)) }

        val userDoc = db.collection(USERS_COLLECTION).document(uid)
        val publicDoc = db.collection(PUBLIC_PROFILES_COLLECTION).document(uid)
        val usernameDoc = db.collection(USERNAMES_COLLECTION).document(username)

        return try {
            val existingClaim = usernameDoc.get().await()
            if (existingClaim.exists() && existingClaim.getString("userId") != uid) {
                return Result.failure(IllegalStateException("That username is already taken. Please choose another."))
            }

            val privatePayload = mapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanName,
                "username" to username,
                "email" to cleanEmail?.takeIf { it.isNotEmpty() },
                "profileImage" to cleanImage?.takeIf { it.isNotEmpty() },
                "bio" to cleanBio.takeIf { it.isNotEmpty() },
                "gender" to gender,
                "dateOfBirth" to cleanDob.takeIf { it.isNotEmpty() },
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "privateAccount" to privateAccount,
                "verified" to false,
                "onboardingDone" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val publicPayload = mapOf<String, Any?>(
                "userId" to uid,
                "fullName" to cleanName,
                "username" to username,
                "profileImage" to cleanImage?.takeIf { it.isNotEmpty() },
                "bio" to cleanBio.takeIf { it.isNotEmpty() },
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "privateAccount" to privateAccount,
                "verified" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val claimPayload = mapOf(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.set(userDoc, privatePayload)
                batch.set(publicDoc, publicPayload)
                if (!existingClaim.exists()) {
                    batch.set(usernameDoc, claimPayload)
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, userDoc.path)
            Result.failure(e)
        }
    }

    /**
     * Atomically updates profile fields on `/users/{uid}` and `/publicProfiles/{uid}`,
     * migrating `/usernames/{old}` -> `/usernames/{new}` if the handle changed.
     */
    suspend fun updateProfile(
        previousUsername: String,
        fullName: String,
        rawNewUsername: String,
        bio: String,
        website: String,
        gender: String,
        dateOfBirth: String,
        privateAccount: Boolean
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = fullName.trim()
        val oldUsername = ZyvoraValidators.normalizeUsername(previousUsername)
        val newUsername = ZyvoraValidators.normalizeUsername(rawNewUsername)
        val cleanBio = bio.trim()
        val cleanWebsite = website.trim()
        val cleanDob = dateOfBirth.trim()

        ZyvoraValidators.validateFullName(cleanName)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateUsername(newUsername)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateBio(cleanBio)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateWebsite(cleanWebsite)?.let { return Result.failure(IllegalArgumentException(it)) }
        ZyvoraValidators.validateDateOfBirth(cleanDob)?.let { return Result.failure(IllegalArgumentException(it)) }

        val userDoc = db.collection(USERS_COLLECTION).document(uid)
        val publicDoc = db.collection(PUBLIC_PROFILES_COLLECTION).document(uid)
        val usernameChanged = oldUsername != newUsername

        return try {
            if (usernameChanged) {
                val newClaim = db.collection(USERNAMES_COLLECTION).document(newUsername).get().await()
                if (newClaim.exists() && newClaim.getString("userId") != uid) {
                    return Result.failure(IllegalStateException("That username is already taken. Please choose another."))
                }
            }

            val privateUpdates = mapOf<String, Any>(
                "fullName" to cleanName,
                "username" to newUsername,
                "bio" to cleanBio,
                "website" to cleanWebsite,
                "gender" to gender,
                "dateOfBirth" to cleanDob,
                "privateAccount" to privateAccount,
                "onboardingDone" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val publicUpdates = mapOf<String, Any>(
                "fullName" to cleanName,
                "username" to newUsername,
                "bio" to cleanBio,
                "website" to cleanWebsite,
                "privateAccount" to privateAccount,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runBatch { batch ->
                batch.update(userDoc, privateUpdates)
                batch.update(publicDoc, publicUpdates)
                if (usernameChanged) {
                    if (oldUsername.isNotBlank()) {
                        batch.delete(db.collection(USERNAMES_COLLECTION).document(oldUsername))
                    }
                    batch.set(
                        db.collection(USERNAMES_COLLECTION).document(newUsername),
                        mapOf(
                            "userId" to uid,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDoc.path)
            Result.failure(e)
        }
    }

    /**
     * Quick toggle for account privacy synchronized to both private & public profile docs.
     */
    suspend fun updatePrivateAccount(isPrivate: Boolean): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val userDoc = db.collection(USERS_COLLECTION).document(uid)
        val publicDoc = db.collection(PUBLIC_PROFILES_COLLECTION).document(uid)
        return try {
            val updates = mapOf<String, Any>(
                "privateAccount" to isPrivate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.update(userDoc, updates)
                batch.update(publicDoc, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userDoc.path)
            Result.failure(e)
        }
    }

    companion object {
        const val USERS_COLLECTION = "users"
        const val PUBLIC_PROFILES_COLLECTION = "publicProfiles"
        const val USERNAMES_COLLECTION = "usernames"
    }
}
