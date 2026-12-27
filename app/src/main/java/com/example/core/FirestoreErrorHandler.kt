package com.example.core

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

fun userFriendlyFirestoreError(exception: Throwable): String {
    val root = generateSequence(exception) { it.cause }
        .firstOrNull { it is FirebaseFirestoreException } as? FirebaseFirestoreException
    val msg = root?.message.orEmpty()
    return when {
        msg.contains("Quota exceeded", ignoreCase = true) ->
            "Daily Firestore free-tier quota exceeded. Please try again tomorrow."
        root?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Permission denied. Please sign in again or check your access."
        root?.code == FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Unable to reach cloud storage. Check your internet connection."
        root?.code == FirebaseFirestoreException.Code.NOT_FOUND ->
            "Requested item could not be found."
        else -> exception.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Something went wrong syncing your data."
    }
}
