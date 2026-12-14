package com.example.model

enum class AppLanguage(val code: String) {
  BENGALI("bn"),
  ENGLISH("en");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: BENGALI
  }
}

data class SavedSite(
  val id: String,
  val name: String,
  val url: String,
  val isHome: Boolean = false,
  val lastOpenedEpochMs: Long = System.currentTimeMillis(),
)

data class AppPreferences(
  val autoLaunchHome: Boolean = true,
  val fullscreenMode: Boolean = false,
  val desktopMode: Boolean = false,
  val javaScriptEnabled: Boolean = true,
  val pullToRefreshEnabled: Boolean = true,
  val language: AppLanguage = AppLanguage.BENGALI,
)
