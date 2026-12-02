package com.nusaka.app.data.local

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

internal val Context.nusakaDataStore by preferencesDataStore(name = "nusaka_prefs")
