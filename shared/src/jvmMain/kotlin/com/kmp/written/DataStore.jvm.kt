package com.kmp.written

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File

fun getDataStore(): DataStore<Preferences> {
    return PreferenceDataStoreFactory.create(
        produceFile = {
            val dir = File(System.getProperty("user.home"), ".written")
            if (!dir.exists()) dir.mkdirs()
            File(dir, "settings.preferences_pb")
        }
    )
}