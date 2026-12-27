package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.urtinDataStore: DataStore<Preferences> by preferencesDataStore(name = "urtin_session")

class SessionStore(private val context: Context) {

    val sessionFlow: Flow<LocalUserSession> = context.urtinDataStore.data.map { prefs ->
        LocalUserSession(
            registered = prefs[KEY_REGISTERED] ?: false,
            urtinNumber = prefs[KEY_URTIN_NUMBER] ?: "",
            nom = prefs[KEY_NOM] ?: "",
            prenom = prefs[KEY_PRENOM] ?: "",
            photoBase64 = prefs[KEY_PHOTO_BASE64] ?: "",
        )
    }

    suspend fun saveSession(
        urtinNumber: String,
        nom: String,
        prenom: String,
        photoBase64: String,
    ) {
        context.urtinDataStore.edit { prefs ->
            prefs[KEY_REGISTERED] = true
            prefs[KEY_URTIN_NUMBER] = urtinNumber
            prefs[KEY_NOM] = nom
            prefs[KEY_PRENOM] = prenom
            prefs[KEY_PHOTO_BASE64] = photoBase64
        }
    }

    suspend fun updateProfilePhoto(photoBase64: String) {
        context.urtinDataStore.edit { prefs ->
            prefs[KEY_PHOTO_BASE64] = photoBase64
        }
    }

    companion object {
        private val KEY_REGISTERED = booleanPreferencesKey("is_registered")
        private val KEY_URTIN_NUMBER = stringPreferencesKey("urtin_number")
        private val KEY_NOM = stringPreferencesKey("nom")
        private val KEY_PRENOM = stringPreferencesKey("prenom")
        private val KEY_PHOTO_BASE64 = stringPreferencesKey("photo_base64")
    }
}
