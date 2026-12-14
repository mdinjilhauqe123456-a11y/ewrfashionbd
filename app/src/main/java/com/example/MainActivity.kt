package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.SavedSite
import com.example.ui.AddProductScreen
import com.example.ui.AppScreen
import com.example.ui.ProvideLocalizedResources
import com.example.ui.SettingsBottomSheet
import com.example.ui.SiteHubScreen
import com.example.ui.SiteRunnerViewModel
import com.example.ui.WebRunnerScreen
import com.example.ui.theme.SiteRunnerTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      SiteRunnerTheme {
        SiteRunnerApp()
      }
    }
  }
}

@Composable
fun SiteRunnerApp(viewModel: SiteRunnerViewModel = viewModel()) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  ProvideLocalizedResources(language = uiState.preferences.language) {
    if (!uiState.isInitialized) {
      Box(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
      }
      return@ProvideLocalizedResources
    }

    Crossfade(
      targetState = uiState.currentScreen,
      label = "screen_transition",
    ) { screen ->
      when (screen) {
        AppScreen.SiteHub -> {
          SiteHubScreen(
            uiState = uiState,
            onUrlChange = viewModel::onUrlInputChange,
            onSiteNameChange = viewModel::onSiteNameInputChange,
            onAppendSnippet = viewModel::appendUrlSnippet,
            onLaunchInput = { viewModel.launchFromInput(saveToBookMarks = true) },
            onLaunchSavedSite = viewModel::launchSavedSite,
            onToggleHomeSite = viewModel::toggleHomeSite,
            onEditSite = viewModel::openEditingDialog,
            onDismissEdit = viewModel::dismissEditingDialog,
            onConfirmEdit = viewModel::saveEditedSite,
            onDeleteSite = viewModel::deleteSite,
            onOpenSettings = viewModel::openSettings,
            onOpenAddProduct = viewModel::openAddProduct,
            onReturnToActiveSite =
              if (uiState.activeUrl.isNotBlank()) {
                {
                  viewModel.launchSavedSite(
                    SavedSite(
                      id = "",
                      name = uiState.activeSiteTitle,
                      url = uiState.activeUrl,
                    )
                  )
                }
              } else {
                null
              },
          )
        }

        AppScreen.WebRunner -> {
          WebRunnerScreen(
            targetUrl = uiState.activeUrl,
            siteTitleHint = uiState.activeSiteTitle,
            preferences = uiState.preferences,
            reloadTrigger = uiState.reloadTrigger,
            onOpenSiteHub = viewModel::navigateToHub,
            onOpenAddProduct = viewModel::openAddProduct,
            onOpenSettings = viewModel::openSettings,
            onSaveSite = viewModel::saveCurrentWebUrl,
            onToggleDesktopMode = viewModel::setDesktopMode,
            onToggleFullscreenMode = viewModel::setFullscreenMode,
          )
        }

        AppScreen.AddProduct -> {
          AddProductScreen(
            connectedEmail = uiState.connectedEmail,
            accessToken = uiState.bloggerAccessToken,
            blogs = uiState.bloggerBlogs,
            selectedBlog = uiState.selectedBlog,
            storeCategories = uiState.storeCategories,
            isLoadingCategories = uiState.isLoadingCategories,
            onRefreshCategories = viewModel::refreshStoreCategories,
            onAddCustomCategories = viewModel::addCustomCategories,
            onAuthSuccess = viewModel::onBloggerAuthSuccess,
            onSelectBlog = viewModel::onSelectBlog,
            onDisconnectAuth = viewModel::disconnectBloggerAuth,
            onBack = viewModel::closeAddProduct,
            onProductPublished = viewModel::onProductPublished,
          )
        }
      }
    }

    if (uiState.isSettingsOpen) {
      SettingsBottomSheet(
        preferences = uiState.preferences,
        onDismiss = viewModel::closeSettings,
        onSelectLanguage = viewModel::setLanguage,
        onToggleAutoLaunch = viewModel::setAutoLaunchHome,
        onToggleFullscreen = viewModel::setFullscreenMode,
        onToggleDesktop = viewModel::setDesktopMode,
        onToggleJavaScript = viewModel::setJavaScriptEnabled,
        onTogglePullToRefresh = viewModel::setPullToRefreshEnabled,
      )
    }
  }
}
