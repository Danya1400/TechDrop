package com.techdrop.phonedrop

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions

data class PlayerAccount(
    val uid: String,
    val email: String,
    val displayName: String,
    val avatarPhoneId: String
)

data class RemoteProfile(
    val account: PlayerAccount,
    val game: Map<String, Any>
)

data class FriendSummary(
    val uid: String,
    val displayName: String,
    val avatarPhoneId: String
)

data class FriendRequestSummary(
    val uid: String,
    val displayName: String
)

data class TradeOfferSummary(
    val id: String,
    val fromUid: String,
    val fromName: String,
    val offeredPhones: Map<String, Int>,
    val requestedPhones: Map<String, Int>,
    val requestedCoins: Int
)

class AccountRepository(context: Context) {
    private val app: FirebaseApp?
    private val auth: FirebaseAuth?
    private val firestore: FirebaseFirestore?
    private val functions: FirebaseFunctions?

    val configurationError: String?
    val currentUid: String?
        get() = auth?.currentUser?.uid

    init {
        val appId = context.getString(R.string.firebase_app_id)
        val apiKey = context.getString(R.string.firebase_api_key)
        val projectId = context.getString(R.string.firebase_project_id)
        val senderId = context.getString(R.string.firebase_sender_id)
        val configured = listOf(appId, apiKey, projectId, senderId).all {
            it.isNotBlank() && !it.startsWith("YOUR_")
        }
        if (!configured) {
            app = null
            auth = null
            firestore = null
            functions = null
            configurationError = "Сначала укажи параметры Firebase в app/src/main/res/values/firebase.xml."
        } else {
            val options = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
                .setProjectId(projectId)
                .setGcmSenderId(senderId)
                .build()
            app = try {
                FirebaseApp.getApps(context).firstOrNull()
                    ?: FirebaseApp.initializeApp(context, options)
            } catch (error: IllegalArgumentException) {
                null
            } catch (error: IllegalStateException) {
                null
            }
            if (app == null) {
                auth = null
                firestore = null
                functions = null
                configurationError = "Не удалось инициализировать Firebase. Проверь параметры проекта."
            } else {
                auth = FirebaseAuth.getInstance(app!!)
                firestore = FirebaseFirestore.getInstance(app!!)
                functions = FirebaseFunctions.getInstance(app!!, "us-central1")
                configurationError = null
            }
        }
    }

    fun signUp(
        email: String,
        password: String,
        displayName: String,
        initialGame: Map<String, Any>,
        callback: (Result<RemoteProfile>) -> Unit
    ) {
        val firebaseAuth = auth ?: return callback(notConfigured())
        val database = firestore ?: return callback(notConfigured())
        firebaseAuth.createUserWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    callback(Result.failure(IllegalStateException("Firebase не вернул созданный аккаунт.")))
                    return@addOnSuccessListener
                }
                val normalizedName = displayName.trim()
                val account = PlayerAccount(user.uid, email.trim(), normalizedName, "")
                val batch = database.batch()
                batch.set(database.collection("users").document(user.uid), profileDocument(account, initialGame))
                batch.commit()
                    .addOnSuccessListener {
                        callFunction("ensurePrivateAccount", emptyMap()) { indexResult ->
                            indexResult.fold(
                                onSuccess = { callback(Result.success(RemoteProfile(account, initialGame))) },
                                onFailure = {
                                    firebaseAuth.signOut()
                                    callback(Result.failure(it))
                                }
                            )
                        }
                    }
                    .addOnFailureListener {
                        firebaseAuth.signOut()
                        callback(Result.failure(it))
                    }
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun signIn(email: String, password: String, callback: (Result<RemoteProfile>) -> Unit) {
        val firebaseAuth = auth ?: return callback(notConfigured())
        firebaseAuth.signInWithEmailAndPassword(email.trim(), password)
            .addOnSuccessListener { result ->
                val user = result.user
                if (user == null) {
                    callback(Result.failure(IllegalStateException("Firebase не вернул аккаунт после входа.")))
                    return@addOnSuccessListener
                }
                fetchProfile(user.uid, user.email.orEmpty(), callback)
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun sendPasswordReset(email: String, callback: (Result<Unit>) -> Unit) {
        val firebaseAuth = auth ?: return callback(notConfigured())
        firebaseAuth.sendPasswordResetEmail(email.trim())
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun signOut() {
        auth?.signOut()
    }

    fun fetchCurrentProfile(callback: (Result<RemoteProfile>) -> Unit) {
        val user = auth?.currentUser
            ?: return callback(Result.failure(IllegalStateException("Нет активного аккаунта.")))
        fetchProfile(user.uid, user.email.orEmpty(), callback)
    }

    fun updateProfile(
        displayName: String,
        avatarPhoneId: String,
        callback: (Result<Unit>) -> Unit
    ) {
        callFunction(
            "updatePublicProfile",
            mapOf("displayName" to displayName.trim(), "avatarPhoneId" to avatarPhoneId),
            callback
        )
    }

    fun syncGame(
        game: Map<String, Any>,
        onFailure: (Throwable) -> Unit,
        onSuccess: () -> Unit
    ) {
        val uid = currentUid ?: return
        val database = firestore ?: return onFailure(IllegalStateException(configurationError))
        database.collection("users").document(uid)
            .update("game", game)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener(onFailure)
    }

    fun sendFriendRequest(email: String, callback: (Result<Unit>) -> Unit) {
        callFunction("sendFriendRequest", mapOf("email" to email.trim()), callback)
    }

    fun respondToFriendRequest(fromUid: String, accept: Boolean, callback: (Result<Unit>) -> Unit) {
        callFunction(
            "respondToFriendRequest",
            mapOf("fromUid" to fromUid, "accept" to accept),
            callback
        )
    }

    fun loadFriends(callback: (Result<List<FriendSummary>>) -> Unit) {
        val uid = currentUid ?: return callback(Result.failure(IllegalStateException("Войди в аккаунт, чтобы открыть друзей.")))
        val database = firestore ?: return callback(notConfigured())
        database.collection("users").document(uid).collection("friends").get()
            .addOnSuccessListener { snapshot ->
                callback(Result.success(snapshot.documents.map { document ->
                    FriendSummary(
                        document.id,
                        document.getString("displayName").orEmpty(),
                        document.getString("avatarPhoneId").orEmpty()
                    )
                }))
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun loadFriendRequests(callback: (Result<List<FriendRequestSummary>>) -> Unit) {
        val uid = currentUid ?: return callback(Result.failure(IllegalStateException("Войди в аккаунт, чтобы открыть запросы.")))
        val database = firestore ?: return callback(notConfigured())
        database.collection("users").document(uid).collection("friendRequests").get()
            .addOnSuccessListener { snapshot ->
                callback(Result.success(snapshot.documents.map { document ->
                    FriendRequestSummary(
                        document.getString("fromUid").orEmpty().ifBlank { document.id },
                        document.getString("displayName").orEmpty()
                    )
                }))
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun createTradeOffer(
        friendUid: String,
        offeredPhones: Map<String, Int>,
        requestedPhones: Map<String, Int>,
        requestedCoins: Int,
        callback: (Result<Unit>) -> Unit
    ) {
        callFunction(
            "createTradeOffer",
            mapOf(
                "friendUid" to friendUid,
                "offeredPhones" to offeredPhones,
                "requestedPhones" to requestedPhones,
                "requestedCoins" to requestedCoins
            ),
            callback
        )
    }

    fun loadIncomingTrades(callback: (Result<List<TradeOfferSummary>>) -> Unit) {
        val uid = currentUid ?: return callback(Result.failure(IllegalStateException("Войди в аккаунт, чтобы открыть обмены.")))
        val database = firestore ?: return callback(notConfigured())
        database.collection("trades").whereEqualTo("toUid", uid).get()
            .addOnSuccessListener { snapshot ->
                val trades = snapshot.documents.mapNotNull { document ->
                    if (document.getString("status") != "open") return@mapNotNull null
                    TradeOfferSummary(
                        document.id,
                        document.getString("fromUid").orEmpty(),
                        document.getString("fromName").orEmpty(),
                        intMap(document.get("offeredPhones")),
                        intMap(document.get("requestedPhones")),
                        document.getLong("requestedCoins")?.toInt() ?: 0
                    )
                }
                callback(Result.success(trades))
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun getFriendGame(friendUid: String, callback: (Result<Map<String, Any>>) -> Unit) {
        val uid = currentUid ?: return callback(Result.failure(IllegalStateException("Войди в аккаунт, чтобы открыть профиль друга.")))
        val database = firestore ?: return callback(notConfigured())
        database.collection("users").document(uid).collection("friends").document(friendUid).get()
            .addOnSuccessListener { friend ->
                if (!friend.exists()) {
                    callback(Result.failure(IllegalStateException("Этого игрока нет в списке друзей.")))
                    return@addOnSuccessListener
                }
                database.collection("users").document(friendUid).get()
                    .addOnSuccessListener { profile ->
                        if (!profile.exists()) {
                            callback(Result.failure(IllegalStateException("Профиль друга не найден.")))
                        } else {
                            @Suppress("UNCHECKED_CAST")
                            callback(Result.success(profile.get("game") as? Map<String, Any> ?: emptyMap()))
                        }
                    }
                    .addOnFailureListener { callback(Result.failure(it)) }
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    fun acceptTrade(tradeId: String, callback: (Result<RemoteProfile>) -> Unit) {
        callFunction("acceptTrade", mapOf("tradeId" to tradeId)) { result ->
            result.fold(
                onSuccess = {
                    val uid = currentUid ?: return@fold callback(
                        Result.failure(IllegalStateException("Сессия аккаунта завершилась."))
                    )
                    val email = auth?.currentUser?.email.orEmpty()
                    fetchProfile(uid, email, callback)
                },
                onFailure = { callback(Result.failure(it)) }
            )
        }
    }

    fun closeTrade(tradeId: String, callback: (Result<Unit>) -> Unit) {
        callFunction("closeTrade", mapOf("tradeId" to tradeId), callback)
    }

    private fun fetchProfile(
        uid: String,
        email: String,
        callback: (Result<RemoteProfile>) -> Unit
    ) {
        val database = firestore ?: return callback(notConfigured())
        database.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                val account = PlayerAccount(
                    uid,
                    document.getString("email").orEmpty().ifBlank { email },
                    document.getString("displayName").orEmpty().ifBlank { email.substringBefore('@') },
                    document.getString("avatarPhoneId").orEmpty()
                )
                @Suppress("UNCHECKED_CAST")
                val game = document.get("game") as? Map<String, Any> ?: emptyMap()
                if (document.exists()) {
                    callFunction("ensurePrivateAccount", emptyMap()) { indexResult ->
                        indexResult.fold(
                            onSuccess = { callback(Result.success(RemoteProfile(account, game))) },
                            onFailure = { callback(Result.failure(it)) }
                        )
                    }
                } else {
                    val batch = database.batch()
                    batch.set(database.collection("users").document(uid), profileDocument(account, emptyMap()))
                    batch.commit()
                        .addOnSuccessListener {
                            callFunction("ensurePrivateAccount", emptyMap()) { indexResult ->
                                indexResult.fold(
                                    onSuccess = {
                                        callback(Result.success(RemoteProfile(account, emptyMap())))
                                    },
                                    onFailure = { callback(Result.failure(it)) }
                                )
                            }
                        }
                        .addOnFailureListener { callback(Result.failure(it)) }
                }
            }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    private fun profileDocument(account: PlayerAccount, game: Map<String, Any>) = mapOf(
        "displayName" to account.displayName,
        "avatarPhoneId" to account.avatarPhoneId,
        "game" to game
    )

    private fun intMap(value: Any?): Map<String, Int> {
        val map = value as? Map<*, *> ?: return emptyMap()
        return map.mapNotNull { (key, count) ->
            val name = key as? String ?: return@mapNotNull null
            val amount = (count as? Number)?.toInt() ?: return@mapNotNull null
            name to amount
        }.toMap()
    }

    private fun callFunction(
        name: String,
        data: Map<String, Any>,
        callback: (Result<Unit>) -> Unit
    ) {
        val callable = functions ?: return callback(notConfigured())
        callable.getHttpsCallable(name).call(data)
            .addOnSuccessListener { callback(Result.success(Unit)) }
            .addOnFailureListener { callback(Result.failure(it)) }
    }

    private fun notConfigured(): Result<Nothing> = Result.failure(
        IllegalStateException(configurationError ?: "Firebase недоступен.")
    )
}
