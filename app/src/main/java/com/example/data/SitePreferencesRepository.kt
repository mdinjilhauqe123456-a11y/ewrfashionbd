package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.SavedSite
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.siteRunnerDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "siterunner_preferences"
)

class SitePreferencesRepository(private val context: Context) {

  private object Keys {
    val SAVED_SITES_JSON = stringPreferencesKey("saved_sites_json")
    val AUTO_LAUNCH_HOME = booleanPreferencesKey("auto_launch_home")
    val FULLSCREEN_MODE = booleanPreferencesKey("fullscreen_mode")
    val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
    val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
    val PULL_TO_REFRESH = booleanPreferencesKey("pull_to_refresh")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val DEFAULT_SITE_SEEDED = booleanPreferencesKey("default_site_seeded")
    val CUSTOM_CATEGORIES_JSON = stringPreferencesKey("custom_categories_json")
  }

  val savedSitesFlow: Flow<List<SavedSite>> =
    context.siteRunnerDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs -> decodeSites(prefs[Keys.SAVED_SITES_JSON]) }

  val preferencesFlow: Flow<AppPreferences> =
    context.siteRunnerDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs ->
        AppPreferences(
          autoLaunchHome = prefs[Keys.AUTO_LAUNCH_HOME] ?: true,
          fullscreenMode = prefs[Keys.FULLSCREEN_MODE] ?: false,
          desktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
          javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
          pullToRefreshEnabled = prefs[Keys.PULL_TO_REFRESH] ?: true,
          language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
        )
      }

  val customCategoriesFlow: Flow<List<String>> =
    context.siteRunnerDataStore.data
      .catch { exception ->
        if (exception is IOException) emit(emptyPreferences()) else throw exception
      }
      .map { prefs -> decodeStringList(prefs[Keys.CUSTOM_CATEGORIES_JSON]) }

  suspend fun addCustomCategories(newCategories: List<String>) {
    if (newCategories.isEmpty()) return
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeStringList(prefs[Keys.CUSTOM_CATEGORIES_JSON]).toMutableList()
      newCategories.forEach { cat ->
        val trimmed = cat.trim()
        if (trimmed.isNotEmpty() && current.none { it.equals(trimmed, ignoreCase = true) }) {
          current.add(trimmed)
        }
      }
      prefs[Keys.CUSTOM_CATEGORIES_JSON] = JSONArray(current).toString()
    }
  }

  suspend fun ensureDefaultSiteSeeded(defaultName: String, defaultUrl: String): List<SavedSite> {
    var result: List<SavedSite> = emptyList()
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeSites(prefs[Keys.SAVED_SITES_JSON]).toMutableList()
      val alreadySeeded = prefs[Keys.DEFAULT_SITE_SEEDED] ?: false
      if (!alreadySeeded && current.isEmpty()) {
        current.add(
          SavedSite(
            id = UUID.randomUUID().toString(),
            name = defaultName,
            url = defaultUrl,
            isHome = true,
            lastOpenedEpochMs = System.currentTimeMillis(),
          )
        )
        prefs[Keys.SAVED_SITES_JSON] = encodeSites(current)
      }
      prefs[Keys.DEFAULT_SITE_SEEDED] = true
      result = current
    }
    return result
  }

  suspend fun upsertSite(
    name: String,
    url: String,
    makeHomeIfFirst: Boolean = true,
  ): SavedSite {
    var resultSite: SavedSite? = null
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeSites(prefs[Keys.SAVED_SITES_JSON]).toMutableList()
      val existingIndex = current.indexOfFirst { it.url.equals(url, ignoreCase = true) }
      val now = System.currentTimeMillis()
      val site =
        if (existingIndex >= 0) {
          val existing = current[existingIndex]
          existing.copy(
            name = name.ifBlank { existing.name },
            url = url,
            lastOpenedEpochMs = now,
          ).also { current[existingIndex] = it }
        } else {
          val shouldBeHome = makeHomeIfFirst && current.none { it.isHome }
          SavedSite(
            id = UUID.randomUUID().toString(),
            name = name,
            url = url,
            isHome = shouldBeHome,
            lastOpenedEpochMs = now,
          ).also { current.add(0, it) }
        }
      resultSite = site
      prefs[Keys.SAVED_SITES_JSON] = encodeSites(current)
    }
    return resultSite!!
  }

  suspend fun updateSite(id: String, name: String, url: String) {
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeSites(prefs[Keys.SAVED_SITES_JSON]).map { site ->
        if (site.id == id) site.copy(name = name, url = url) else site
      }
      prefs[Keys.SAVED_SITES_JSON] = encodeSites(current)
    }
  }

  suspend fun deleteSite(id: String) {
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeSites(prefs[Keys.SAVED_SITES_JSON]).filterNot { it.id == id }
      prefs[Keys.SAVED_SITES_JSON] = encodeSites(current)
    }
  }

  suspend fun toggleHomeSite(id: String) {
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeSites(prefs[Keys.SAVED_SITES_JSON])
      val targetWasHome = current.firstOrNull { it.id == id }?.isHome == true
      val updated = current.map { site ->
        if (targetWasHome) {
          site.copy(isHome = false)
        } else {
          site.copy(isHome = site.id == id)
        }
      }
      prefs[Keys.SAVED_SITES_JSON] = encodeSites(updated)
    }
  }

  suspend fun markSiteOpened(url: String) {
    context.siteRunnerDataStore.edit { prefs ->
      val current = decodeSites(prefs[Keys.SAVED_SITES_JSON])
      val updated = current.map { site ->
        if (site.url.equals(url, ignoreCase = true)) {
          site.copy(lastOpenedEpochMs = System.currentTimeMillis())
        } else {
          site
        }
      }
      prefs[Keys.SAVED_SITES_JSON] = encodeSites(updated)
    }
  }

  suspend fun updatePreferences(transform: (AppPreferences) -> AppPreferences) {
    context.siteRunnerDataStore.edit { prefs ->
      val current =
        AppPreferences(
          autoLaunchHome = prefs[Keys.AUTO_LAUNCH_HOME] ?: true,
          fullscreenMode = prefs[Keys.FULLSCREEN_MODE] ?: false,
          desktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
          javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
          pullToRefreshEnabled = prefs[Keys.PULL_TO_REFRESH] ?: true,
          language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
        )
      val next = transform(current)
      prefs[Keys.AUTO_LAUNCH_HOME] = next.autoLaunchHome
      prefs[Keys.FULLSCREEN_MODE] = next.fullscreenMode
      prefs[Keys.DESKTOP_MODE] = next.desktopMode
      prefs[Keys.JAVASCRIPT_ENABLED] = next.javaScriptEnabled
      prefs[Keys.PULL_TO_REFRESH] = next.pullToRefreshEnabled
      prefs[Keys.APP_LANGUAGE] = next.language.code
    }
  }

  private fun decodeSites(json: String?): List<SavedSite> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      buildList {
        for (i in 0 until array.length()) {
          val obj = array.getJSONObject(i)
          add(
            SavedSite(
              id = obj.optString("id", UUID.randomUUID().toString()),
              name = obj.optString("name", ""),
              url = obj.optString("url", ""),
              isHome = obj.optBoolean("isHome", false),
              lastOpenedEpochMs = obj.optLong("lastOpenedEpochMs", 0L),
            )
          )
        }
      }.filter { it.url.isNotBlank() }
    }.getOrDefault(emptyList())
  }

  private fun encodeSites(sites: List<SavedSite>): String {
    val array = JSONArray()
    sites.forEach { site ->
      array.put(
        JSONObject().apply {
          put("id", site.id)
          put("name", site.name)
          put("url", site.url)
          put("isHome", site.isHome)
          put("lastOpenedEpochMs", site.lastOpenedEpochMs)
        }
      )
    }
    return array.toString()
  }

  private fun decodeStringList(json: String?): List<String> {
    if (json.isNullOrBlank()) return emptyList()
    return runCatching {
      val array = JSONArray(json)
      buildList {
        for (i in 0 until array.length()) {
          val item = array.optString(i).trim()
          if (item.isNotEmpty()) add(item)
        }
      }
    }.getOrDefault(emptyList())
  }
}
