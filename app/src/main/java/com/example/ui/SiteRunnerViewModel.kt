package com.example.ui

import android.app.Application
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.BloggerBlog
import com.example.data.BloggerRepository
import com.example.data.PublishedPostResult
import com.example.data.SitePreferencesRepository
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.SavedSite
import com.example.model.UrlUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
  SiteHub,
  WebRunner,
  AddProduct,
}

data class SiteRunnerUiState(
  val isInitialized: Boolean = false,
  val currentScreen: AppScreen = AppScreen.SiteHub,
  val previousScreenBeforeProduct: AppScreen = AppScreen.WebRunner,
  val savedSites: List<SavedSite> = emptyList(),
  val preferences: AppPreferences = AppPreferences(),
  val activeUrl: String = "",
  val activeSiteTitle: String = "",
  val urlInput: String = "",
  val siteNameInput: String = "",
  @StringRes val urlErrorResId: Int? = null,
  val isSettingsOpen: Boolean = false,
  val editingSite: SavedSite? = null,
  val connectedEmail: String? = null,
  val bloggerAccessToken: String? = null,
  val bloggerBlogs: List<BloggerBlog> = emptyList(),
  val selectedBlog: BloggerBlog? = null,
  val reloadTrigger: Int = 0,
  val storeCategories: List<String> = emptyList(),
  val isLoadingCategories: Boolean = false,
) {
  companion object {
    val HOME_CATEGORIES =
      listOf(
        "ছেলেদের ফ্যাশন",
        "মেয়েদের ফ্যাশন",
        "জুতা ও স্যান্ডেল",
        "কিডস কালেকশন",
        "অফার",
      )

    val SLIDE_CATEGORIES =
      listOf(
        "হুডি ও জ্যাকেট",
        "থ্রি-পিস ও কুর্তি",
        "শাড়ি ও বোরকা",
        "শার্ট ও পাঞ্জাবি",
        "গেঞ্জি ও প্যান্ট",
        "জুতা ও স্যান্ডেল",
        "ব্যাগ ও জুয়েলারি",
        "গ্যাজেট ও ইলেকট্রনিক্স",
        "হোম অ্যান্ড কিচেন",
      )
  }
}

class SiteRunnerViewModel(application: Application) : AndroidViewModel(application) {

  private val repository = SitePreferencesRepository(application.applicationContext)
  private val bloggerRepository = BloggerRepository()

  private val _uiState = MutableStateFlow(SiteRunnerUiState())
  val uiState: StateFlow<SiteRunnerUiState> = _uiState.asStateFlow()

  private var latestLiveCategories: List<String> = emptyList()
  private var latestCustomCategories: List<String> = emptyList()

  init {
    viewModelScope.launch {
      val initialSites =
        repository.ensureDefaultSiteSeeded(
          defaultName = "EWR FASHION BD",
          defaultUrl = "https://ewrfashionbd.blogspot.com/?m=1",
        )
      val initialPrefs = repository.preferencesFlow.first()
      val homeSite = initialSites.firstOrNull { it.isHome }
      val shouldAutoLaunch = initialPrefs.autoLaunchHome && homeSite != null

      _uiState.update { state ->
        state.copy(
          isInitialized = true,
          savedSites = initialSites,
          preferences = initialPrefs,
          currentScreen = if (shouldAutoLaunch) AppScreen.WebRunner else AppScreen.SiteHub,
          activeUrl = homeSite?.url ?: "",
          activeSiteTitle = homeSite?.name ?: "",
        )
      }

      combine(
        repository.savedSitesFlow,
        repository.preferencesFlow,
        repository.customCategoriesFlow,
      ) { sites, prefs, customCats ->
        Triple(sites, prefs, customCats)
      }.collect { (sites, prefs, customCats) ->
        latestCustomCategories = customCats
        _uiState.update {
          it.copy(
            savedSites = sites,
            preferences = prefs,
            storeCategories = mergeCategories(latestLiveCategories, customCats),
          )
        }
      }
    }
    refreshStoreCategories()
  }

  fun onUrlInputChange(value: String) {
    _uiState.update { it.copy(urlInput = value, urlErrorResId = null) }
  }

  fun onSiteNameInputChange(value: String) {
    _uiState.update { it.copy(siteNameInput = value) }
  }

  fun appendUrlSnippet(snippet: String) {
    _uiState.update { state ->
      val current = state.urlInput.trim()
      val next =
        when {
          snippet.startsWith("http") && !current.startsWith("http") -> snippet + current
          snippet.startsWith(".") && !current.endsWith(snippet) -> current + snippet
          else -> current + snippet
        }
      state.copy(urlInput = next, urlErrorResId = null)
    }
  }

  fun launchFromInput(saveToBookMarks: Boolean) {
    val rawUrl = _uiState.value.urlInput.trim()
    if (rawUrl.isEmpty()) {
      _uiState.update { it.copy(urlErrorResId = R.string.hub_error_empty_url) }
      return
    }
    if (!UrlUtils.isValidWebUrl(rawUrl)) {
      _uiState.update { it.copy(urlErrorResId = R.string.hub_error_invalid_url) }
      return
    }
    val normalizedUrl = UrlUtils.normalizeUrl(rawUrl)
    val displayName =
      _uiState.value.siteNameInput.trim().ifBlank { UrlUtils.deriveDisplayName(normalizedUrl) }

    viewModelScope.launch {
      if (saveToBookMarks) {
        repository.upsertSite(name = displayName, url = normalizedUrl, makeHomeIfFirst = true)
      }
      _uiState.update {
        it.copy(
          activeUrl = normalizedUrl,
          activeSiteTitle = displayName,
          currentScreen = AppScreen.WebRunner,
          urlInput = "",
          siteNameInput = "",
          urlErrorResId = null,
        )
      }
    }
  }

  fun launchSavedSite(site: SavedSite) {
    viewModelScope.launch {
      repository.markSiteOpened(site.url)
      _uiState.update {
        it.copy(
          activeUrl = site.url,
          activeSiteTitle = site.name,
          currentScreen = AppScreen.WebRunner,
        )
      }
    }
  }

  fun saveCurrentWebUrl(url: String, pageTitle: String?) {
    if (url.isBlank() || !UrlUtils.isValidWebUrl(url)) return
    val normalized = UrlUtils.normalizeUrl(url)
    val name = pageTitle?.trim()?.take(40)?.ifBlank { null } ?: UrlUtils.deriveDisplayName(normalized)
    viewModelScope.launch {
      repository.upsertSite(name = name, url = normalized, makeHomeIfFirst = true)
    }
  }

  fun navigateToHub() {
    _uiState.update { it.copy(currentScreen = AppScreen.SiteHub) }
  }

  fun openEditingDialog(site: SavedSite) {
    _uiState.update { it.copy(editingSite = site) }
  }

  fun dismissEditingDialog() {
    _uiState.update { it.copy(editingSite = null) }
  }

  fun saveEditedSite(id: String, name: String, rawUrl: String): Boolean {
    if (!UrlUtils.isValidWebUrl(rawUrl)) return false
    val normalized = UrlUtils.normalizeUrl(rawUrl)
    val resolvedName = name.trim().ifBlank { UrlUtils.deriveDisplayName(normalized) }
    viewModelScope.launch {
      repository.updateSite(id = id, name = resolvedName, url = normalized)
      _uiState.update { state ->
        val updatedActiveTitle =
          if (state.activeUrl.equals(normalized, ignoreCase = true)) resolvedName else state.activeSiteTitle
        state.copy(editingSite = null, activeSiteTitle = updatedActiveTitle)
      }
    }
    return true
  }

  fun deleteSite(id: String) {
    viewModelScope.launch {
      repository.deleteSite(id)
    }
  }

  fun toggleHomeSite(id: String) {
    viewModelScope.launch {
      repository.toggleHomeSite(id)
    }
  }

  fun openSettings() {
    _uiState.update { it.copy(isSettingsOpen = true) }
  }

  fun closeSettings() {
    _uiState.update { it.copy(isSettingsOpen = false) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(language = language) }
    }
  }

  fun setAutoLaunchHome(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(autoLaunchHome = enabled) }
    }
  }

  fun setFullscreenMode(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(fullscreenMode = enabled) }
    }
  }

  fun setDesktopMode(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(desktopMode = enabled) }
    }
  }

  fun setJavaScriptEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(javaScriptEnabled = enabled) }
    }
  }

  fun setPullToRefreshEnabled(enabled: Boolean) {
    viewModelScope.launch {
      repository.updatePreferences { it.copy(pullToRefreshEnabled = enabled) }
    }
  }

  fun openAddProduct() {
    _uiState.update { state ->
      val origin =
        if (state.currentScreen == AppScreen.AddProduct) state.previousScreenBeforeProduct
        else state.currentScreen
      state.copy(
        currentScreen = AppScreen.AddProduct,
        previousScreenBeforeProduct = origin,
      )
    }
    refreshStoreCategories()
  }

  fun refreshStoreCategories() {
    val targetUrl =
      _uiState.value.selectedBlog?.url?.takeIf { it.isNotBlank() }
        ?: _uiState.value.activeUrl.takeIf { it.contains("blogspot", ignoreCase = true) }
        ?: "https://ewrfashionbd.blogspot.com/"

    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingCategories = true) }
      bloggerRepository.fetchPublicBlogLabels(targetUrl).onSuccess { liveLabels ->
        latestLiveCategories = liveLabels
      }
      _uiState.update {
        it.copy(
          isLoadingCategories = false,
          storeCategories = mergeCategories(latestLiveCategories, latestCustomCategories),
        )
      }
    }
  }

  fun addCustomCategories(rawInput: String): List<String> {
    val parsed =
      rawInput
        .split(",", "،")
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
    if (parsed.isEmpty()) return emptyList()
    viewModelScope.launch {
      repository.addCustomCategories(parsed)
    }
    return parsed
  }

  private fun mergeCategories(live: List<String>, custom: List<String>): List<String> {
    val builtIn = (SiteRunnerUiState.HOME_CATEGORIES + SiteRunnerUiState.SLIDE_CATEGORIES).toSet()
    val extra = linkedSetOf<String>()
    live.filterNot { it in builtIn }.forEach { extra.add(it) }
    custom.filterNot { it in builtIn }.forEach { extra.add(it) }
    return extra.toList()
  }

  fun closeAddProduct() {
    _uiState.update { state ->
      val target =
        if (state.previousScreenBeforeProduct == AppScreen.SiteHub && state.activeUrl.isBlank()) {
          AppScreen.SiteHub
        } else {
          state.previousScreenBeforeProduct
        }
      state.copy(currentScreen = target)
    }
  }

  fun onBloggerAuthSuccess(email: String?, token: String, blogs: List<BloggerBlog>) {
    _uiState.update { state ->
      val preferredBlog =
        blogs.firstOrNull { it.url.contains("ewrfashionbd", ignoreCase = true) }
          ?: blogs.firstOrNull()
      state.copy(
        connectedEmail = email ?: state.connectedEmail,
        bloggerAccessToken = token,
        bloggerBlogs = blogs,
        selectedBlog = preferredBlog,
      )
    }
  }

  fun onSelectBlog(blog: BloggerBlog) {
    _uiState.update { it.copy(selectedBlog = blog) }
  }

  fun disconnectBloggerAuth() {
    _uiState.update {
      it.copy(
        connectedEmail = null,
        bloggerAccessToken = null,
        bloggerBlogs = emptyList(),
        selectedBlog = null,
      )
    }
  }

  fun onProductPublished(result: PublishedPostResult) {
    _uiState.update { state ->
      val targetUrl =
        if (!result.isDraft && result.url.isNotBlank()) result.url else state.activeUrl
      state.copy(
        currentScreen = AppScreen.WebRunner,
        activeUrl = targetUrl,
        reloadTrigger = state.reloadTrigger + 1,
      )
    }
  }
}
