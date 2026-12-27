package com.example.core

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import java.io.FileOutputStream

private val Context.studySpaceDataStore by preferencesDataStore(name = "studyspace_prefs")

class LocalPreferences(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private fun avatarKey(userId: String) = stringPreferencesKey("local_avatar_$userId")

    val themeModeFlow: Flow<ThemeMode> = context.studySpaceDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        enumValues<ThemeMode>().firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    suspend fun saveThemeMode(mode: ThemeMode) {
        context.studySpaceDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    fun localAvatarPathFlow(userId: String): Flow<String?> =
        context.studySpaceDataStore.data.map { prefs ->
            prefs[avatarKey(userId)]
        }

    suspend fun saveLocalAvatarFromUri(userId: String, uri: Uri): Result<String> =
        try {
            val dir = File(context.filesDir, "avatars").apply { mkdirs() }
            val dest = File(dir, "avatar_$userId.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Could not read selected image.")
            val path = dest.absolutePath
            context.studySpaceDataStore.edit { prefs ->
                prefs[avatarKey(userId)] = path
            }
            Result.success(path)
        } catch (e: Exception) {
            Result.failure(e)
        }

    suspend fun clearLocalAvatar(userId: String) {
        try {
            File(context.filesDir, "avatars/avatar_$userId.jpg").delete()
        } catch (_: Exception) {
        }
        context.studySpaceDataStore.edit { prefs ->
            prefs.remove(avatarKey(userId))
        }
    }
}
