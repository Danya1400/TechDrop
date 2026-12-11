package com.techdrop.phonedrop

import android.content.Context
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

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
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences("supabase_session", Context.MODE_PRIVATE)
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val projectUrl = appContext.getString(R.string.supabase_url).trimEnd('/')
    private val anonKey = appContext.getString(R.string.supabase_anon_key)

    val configurationError: String? = when {
        !projectUrl.startsWith("https://") || projectUrl.startsWith("YOUR_") ->
            "Укажи Supabase Project URL в app/src/main/res/values/supabase.xml."
        anonKey.isBlank() || anonKey.startsWith("YOUR_") ->
            "Укажи Supabase anon key в app/src/main/res/values/supabase.xml."
        else -> null
    }

    val currentUid: String?
        get() = preferences.getString("uid", null)
            ?.takeIf { !preferences.getString("refresh_token", null).isNullOrBlank() }

    fun signUp(
        email: String,
        password: String,
        displayName: String,
        initialGame: Map<String, Any>,
        callback: (Result<RemoteProfile>) -> Unit
    ) = runAsync(callback) {
        val response = parseObject(
            request(
                "POST",
                "/auth/v1/signup",
                JSONObject()
                    .put("email", email.trim())
                    .put("password", password)
                    .put("data", JSONObject().put("display_name", displayName.trim()))
            )
        )
        if (response.optString("access_token").isBlank()) {
            val user = response.optJSONObject("user") ?: response
            if (user.optString("id").isNotBlank()) {
                preferences.edit()
                    .putString("pending_signup_email", email.trim().lowercase())
                    .putString("pending_signup_game", initialGame.toJsonObject().toString())
                    .apply()
                throw BackendException(
                    "Аккаунт создан. Подтверди email по ссылке из письма, затем войди в аккаунт."
                )
            }
            throw BackendException("Supabase не создал аккаунт и не вернул сессию.")
        }
        val uid = saveSession(response)
        callRpc("ensure_profile", JSONObject())
        updateGame(uid, initialGame)
        fetchProfile(uid, email.trim())
    }

    fun signIn(email: String, password: String, callback: (Result<RemoteProfile>) -> Unit) =
        runAsync(callback) {
            val response = parseObject(
                request(
                    "POST",
                    "/auth/v1/token?grant_type=password",
                    JSONObject().put("email", email.trim()).put("password", password)
                )
            )
            val uid = saveSession(response)
            callRpc("ensure_profile", JSONObject())
            val profile = fetchProfile(uid, email.trim())
            migratePendingSignupGame(profile)
        }

    fun sendPasswordReset(email: String, callback: (Result<Unit>) -> Unit) = runAsync(callback) {
        request("POST", "/auth/v1/recover", JSONObject().put("email", email.trim()))
        Unit
    }

    fun signOut() {
        preferences.edit().clear().apply()
    }

    fun fetchCurrentProfile(callback: (Result<RemoteProfile>) -> Unit) = runAsync(callback) {
        val uid = currentUid ?: throw BackendException("Нет активного аккаунта.")
        val email = preferences.getString("email", "").orEmpty()
        callRpc("ensure_profile", JSONObject())
        fetchProfile(uid, email)
    }

    fun updateProfile(
        displayName: String,
        avatarPhoneId: String,
        callback: (Result<Unit>) -> Unit
    ) = runAsync(callback) {
        callRpc(
            "update_public_profile",
            JSONObject()
                .put("p_display_name", displayName.trim())
                .put("p_avatar_phone_id", avatarPhoneId)
        )
        Unit
    }

    fun syncGame(
        game: Map<String, Any>,
        onFailure: (Throwable) -> Unit,
        onSuccess: () -> Unit
    ) {
        if (currentUid == null) return
        runAsync(
            callback = { result ->
                result.onSuccess { onSuccess() }.onFailure(onFailure)
            }
        ) {
            val uid = currentUid ?: throw BackendException("Нет активного аккаунта.")
            request(
                "PATCH",
                "/rest/v1/profiles?id=eq.$uid",
                JSONObject().put("game", game.toJsonObject()),
                authenticated = true,
                prefer = "return=minimal"
            )
            Unit
        }
    }

    fun sendFriendRequest(email: String, callback: (Result<Unit>) -> Unit) = runAsync(callback) {
        callRpc("send_friend_request", JSONObject().put("p_email", email.trim()))
        Unit
    }

    fun respondToFriendRequest(fromUid: String, accept: Boolean, callback: (Result<Unit>) -> Unit) =
        runAsync(callback) {
            callRpc(
                "respond_to_friend_request",
                JSONObject().put("p_from_uid", fromUid).put("p_accept", accept)
            )
            Unit
        }

    fun loadFriends(callback: (Result<List<FriendSummary>>) -> Unit) = runAsync(callback) {
        val rows = parseArray(callRpc("list_friends", JSONObject()))
        (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            FriendSummary(
                row.optString("uid"),
                row.optString("display_name"),
                row.optString("avatar_phone_id")
            )
        }
    }

    fun loadFriendRequests(callback: (Result<List<FriendRequestSummary>>) -> Unit) = runAsync(callback) {
        val rows = parseArray(callRpc("list_friend_requests", JSONObject()))
        (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            FriendRequestSummary(row.optString("uid"), row.optString("display_name"))
        }
    }

    fun createTradeOffer(
        friendUid: String,
        offeredPhones: Map<String, Int>,
        requestedPhones: Map<String, Int>,
        requestedCoins: Int,
        callback: (Result<Unit>) -> Unit
    ) = runAsync(callback) {
        callRpc(
            "create_trade_offer",
            JSONObject()
                .put("p_friend_uid", friendUid)
                .put("p_offered_phones", offeredPhones.toJsonObject())
                .put("p_requested_phones", requestedPhones.toJsonObject())
                .put("p_requested_coins", requestedCoins)
        )
        Unit
    }

    fun loadIncomingTrades(callback: (Result<List<TradeOfferSummary>>) -> Unit) = runAsync(callback) {
        val rows = parseArray(callRpc("list_incoming_trades", JSONObject()))
        (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            TradeOfferSummary(
                row.optString("id"),
                row.optString("from_uid"),
                row.optString("from_name"),
                row.optJSONObject("offered_phones").toIntMap(),
                row.optJSONObject("requested_phones").toIntMap(),
                row.optInt("requested_coins")
            )
        }
    }

    fun getFriendGame(friendUid: String, callback: (Result<Map<String, Any>>) -> Unit) = runAsync(callback) {
        parseObject(callRpc("get_friend_game", JSONObject().put("p_friend_uid", friendUid))).toValueMap()
    }

    fun acceptTrade(tradeId: String, callback: (Result<RemoteProfile>) -> Unit) = runAsync(callback) {
        callRpc("accept_trade", JSONObject().put("p_trade_id", tradeId))
        val uid = currentUid ?: throw BackendException("Сессия аккаунта завершилась.")
        fetchProfile(uid, preferences.getString("email", "").orEmpty())
    }

    fun closeTrade(tradeId: String, callback: (Result<Unit>) -> Unit) = runAsync(callback) {
        callRpc("close_trade", JSONObject().put("p_trade_id", tradeId))
        Unit
    }

    private fun fetchProfile(uid: String, email: String): RemoteProfile {
        val rows = parseArray(
            request(
                "GET",
                "/rest/v1/profiles?id=eq.$uid&select=id,display_name,avatar_phone_id,game",
                authenticated = true
            )
        )
        if (rows.length() == 0) throw BackendException("Профиль Supabase не найден.")
        val row = rows.getJSONObject(0)
        val account = PlayerAccount(
            uid,
            email,
            row.optString("display_name").ifBlank { email.substringBefore('@') },
            row.optString("avatar_phone_id")
        )
        val game = row.optJSONObject("game")?.toValueMap() ?: emptyMap()
        return RemoteProfile(account, game)
    }

    private fun migratePendingSignupGame(profile: RemoteProfile): RemoteProfile {
        val pendingEmail = preferences.getString("pending_signup_email", null)
        val pendingGameJson = preferences.getString("pending_signup_game", null)
        if (pendingEmail == null || !pendingEmail.equals(profile.account.email, ignoreCase = true)) {
            return profile
        }
        if (profile.game.isNotEmpty() || pendingGameJson.isNullOrBlank()) {
            clearPendingSignup()
            return profile
        }

        val pendingGame = parseObject(pendingGameJson).toValueMap()
        updateGame(profile.account.uid, pendingGame)
        clearPendingSignup()
        return profile.copy(game = pendingGame)
    }

    private fun clearPendingSignup() {
        preferences.edit()
            .remove("pending_signup_email")
            .remove("pending_signup_game")
            .apply()
    }

    private fun updateGame(uid: String, game: Map<String, Any>) {
        request(
            "PATCH",
            "/rest/v1/profiles?id=eq.$uid",
            JSONObject().put("game", game.toJsonObject()),
            authenticated = true,
            prefer = "return=minimal"
        )
    }

    private fun callRpc(name: String, body: JSONObject): String =
        request("POST", "/rest/v1/rpc/$name", body, authenticated = true)

    private fun saveSession(response: JSONObject): String {
        val user = response.optJSONObject("user")
            ?: throw BackendException("Supabase не вернул данные пользователя.")
        val accessToken = response.optString("access_token")
        val refreshToken = response.optString("refresh_token")
        val uid = user.optString("id")
        if (accessToken.isBlank() || refreshToken.isBlank() || uid.isBlank()) {
            throw BackendException("Supabase не вернул полноценную сессию.")
        }
        val expiresIn = response.optLong("expires_in", 3600L)
        preferences.edit()
            .putString("access_token", accessToken)
            .putString("refresh_token", refreshToken)
            .putString("uid", uid)
            .putString("email", user.optString("email"))
            .putLong("expires_at", System.currentTimeMillis() + expiresIn * 1000L)
            .apply()
        return uid
    }

    @Synchronized
    private fun validAccessToken(): String {
        val accessToken = preferences.getString("access_token", null)
        val expiresAt = preferences.getLong("expires_at", 0L)
        if (!accessToken.isNullOrBlank() && expiresAt > System.currentTimeMillis() + 30_000L) {
            return accessToken
        }
        val refreshToken = preferences.getString("refresh_token", null)
            ?.takeIf(String::isNotBlank)
            ?: throw BackendException("Сессия истекла. Войди в аккаунт снова.")
        val refreshed = parseObject(
            performRequest(
                "POST",
                "/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", refreshToken),
                null,
                null
            )
        )
        return saveSession(refreshed).let {
            preferences.getString("access_token", null)
                ?: throw BackendException("Supabase не обновил сессию.")
        }
    }

    private fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        authenticated: Boolean = false,
        prefer: String? = null
    ): String {
        val token = if (authenticated) validAccessToken() else null
        return performRequest(method, path, body, token, prefer)
    }

    private fun performRequest(
        method: String,
        path: String,
        body: JSONObject?,
        bearerToken: String?,
        prefer: String?
    ): String {
        val setupError = configurationError
        if (setupError != null) throw BackendException(setupError)
        val connection = URL("$projectUrl$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("apikey", anonKey)
            connection.setRequestProperty("Accept", "application/json")
            bearerToken?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            prefer?.let { connection.setRequestProperty("Prefer", it) }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.use { output ->
                    output.write(body.toString().toByteArray(StandardCharsets.UTF_8))
                }
            }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader(StandardCharsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (statusCode !in 200..299) throw BackendException(errorMessage(response, statusCode))
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun errorMessage(response: String, statusCode: Int): String {
        if (response.isBlank()) return "Ошибка Supabase ($statusCode)."
        return try {
            val error = JSONObject(response)
            listOf("msg", "message", "error_description", "error")
                .firstNotNullOfOrNull { key ->
                    error.optString(key).takeIf(String::isNotBlank)
                }
                ?: "Ошибка Supabase ($statusCode)."
        } catch (_: JSONException) {
            response.take(300)
        }
    }

    private fun parseObject(value: String): JSONObject = try {
        JSONObject(value)
    } catch (error: JSONException) {
        throw BackendException("Некорректный ответ Supabase: ${error.localizedMessage}")
    }

    private fun parseArray(value: String): JSONArray = try {
        JSONArray(value)
    } catch (error: JSONException) {
        throw BackendException("Некорректный ответ Supabase: ${error.localizedMessage}")
    }

    private fun <T> runAsync(callback: (Result<T>) -> Unit, operation: () -> T) {
        ioExecutor.execute {
            val result = try {
                Result.success(operation())
            } catch (error: IOException) {
                Result.failure(error)
            } catch (error: JSONException) {
                Result.failure(error)
            } catch (error: IllegalArgumentException) {
                Result.failure(error)
            } catch (error: IllegalStateException) {
                Result.failure(error)
            }
            mainHandler.post { callback(result) }
        }
    }

    private fun JSONObject?.toIntMap(): Map<String, Int> {
        if (this == null) return emptyMap()
        return keys().asSequence().mapNotNull { key ->
            val value = opt(key)
            if (value is Number) key to value.toInt() else null
        }.toMap()
    }

    private fun Map<String, Any>.toJsonObject(): JSONObject = JSONObject().apply {
        forEach { (key, value) -> put(key, value.toJsonValue()) }
    }

    private fun Map<String, Int>.toJsonObject(): JSONObject = JSONObject().apply {
        forEach { (key, value) -> put(key, value) }
    }

    private fun Any?.toJsonValue(): Any = when (this) {
        null -> JSONObject.NULL
        is Map<*, *> -> JSONObject().apply {
            this@toJsonValue.forEach { (key, value) ->
                if (key is String) put(key, value.toJsonValue())
            }
        }
        is Iterable<*> -> JSONArray().apply {
            this@toJsonValue.forEach { put(it.toJsonValue()) }
        }
        is Array<*> -> JSONArray().apply {
            this@toJsonValue.forEach { put(it.toJsonValue()) }
        }
        else -> this
    }

    private fun JSONObject.toValueMap(): Map<String, Any> = buildMap {
        val iterator = keys()
        while (iterator.hasNext()) {
            val key = iterator.next()
            val value = opt(key)
            if (value != null && value != JSONObject.NULL) put(key, value.toKotlinValue())
        }
    }

    private fun Any.toKotlinValue(): Any = when (this) {
        is JSONObject -> toValueMap()
        is JSONArray -> (0 until length()).mapNotNull { index ->
            opt(index)?.takeUnless { it == JSONObject.NULL }?.toKotlinValue()
        }
        is Number -> if (toDouble() % 1.0 == 0.0) toLong().let { value ->
            if (value >= Int.MIN_VALUE.toLong() && value <= Int.MAX_VALUE.toLong()) {
                value.toInt()
            } else {
                value
            }
        } else toDouble()
        else -> this
    }

    private class BackendException(message: String) : IOException(message)
}
