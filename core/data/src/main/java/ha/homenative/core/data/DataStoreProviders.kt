package ha.homenative.core.data

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore

val Context.sessionDataStore by preferencesDataStore(name = "session")
val Context.favoriteDataStore by preferencesDataStore(name = "favorites")
