package com.example.config

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.ConfigUpdateListenerRegistration
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings

data class RemoteAnnouncement(
    val enabled: Boolean,
    val title: String,
    val message: String
)

/**
 * Loads safe, data-only settings from Firebase Remote Config.
 *
 * Remote Config must never be used to download or execute arbitrary code.
 */
object PartyVerseRemoteConfig {
    private const val TAG = "PartyVerseRemoteConfig"

    private val defaults = mapOf(
        "announcement_enabled" to false,
        "announcement_title" to "Novidades no PartyVerse",
        "announcement_message" to ""
    )

    fun initialize(onConfigChanged: () -> Unit): ConfigUpdateListenerRegistration {
        val config = Firebase.remoteConfig

        config.setDefaultsAsync(defaults)
        config.setConfigSettingsAsync(
            remoteConfigSettings {
                minimumFetchIntervalInSeconds = 60 * 60
            }
        )

        val registration = config.addOnConfigUpdateListener(
            object : ConfigUpdateListener {
                override fun onUpdate(configUpdate: ConfigUpdate) {
                    config.activate().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            onConfigChanged()
                        } else {
                            Log.w(TAG, "Could not activate live configuration", task.exception)
                        }
                    }
                }

                override fun onError(error: FirebaseRemoteConfigException) {
                    Log.w(TAG, "Remote configuration listener error", error)
                }
            }
        )

        config.fetchAndActivate().addOnCompleteListener { task ->
            if (task.isSuccessful) {
                onConfigChanged()
            } else {
                Log.w(TAG, "Initial remote configuration fetch failed", task.exception)
            }
        }

        return registration
    }

    fun announcement(): RemoteAnnouncement {
        val config = Firebase.remoteConfig
        return RemoteAnnouncement(
            enabled = config.getBoolean("announcement_enabled"),
            title = config.getString("announcement_title").trim(),
            message = config.getString("announcement_message").trim()
        )
    }
}
