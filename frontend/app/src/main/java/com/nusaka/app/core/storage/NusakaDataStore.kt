package com.nusaka.app.core.storage

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

internal val Context.nusakaDataStore by preferencesDataStore(name = "nusaka_prefs")
