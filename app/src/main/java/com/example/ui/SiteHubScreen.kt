package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SavedSite
import com.example.model.UrlUtils
import com.example.ui.theme.SecureGreen
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiteHubScreen(
  uiState: SiteRunnerUiState,
  onUrlChange: (String) -> Unit,
  onSiteNameChange: (String) -> Unit,
  onAppendSnippet: (String) -> Unit,
  onLaunchInput: () -> Unit,
  onLaunchSavedSite: (SavedSite) -> Unit,
  onToggleHomeSite: (String) -> Unit,
  onEditSite: (SavedSite) -> Unit,
  onDismissEdit: () -> Unit,
  onConfirmEdit: (id: String, name: String, url: String) -> Boolean,
  onDeleteSite: (String) -> Unit,
  onOpenSettings: () -> Unit,
  onOpenAddProduct: () -> Unit,
  onReturnToActiveSite: (() -> Unit)?,
) {
  val clipboardManager = LocalClipboardManager.current
  val keyboardController = LocalSoftwareKeyboardController.current

  if (onReturnToActiveSite != null) {
    BackHandler { onReturnToActiveSite() }
  }

  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      CenterAlignedTopAppBar(
        colors =
          TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background
          ),
        navigationIcon = {
          if (onReturnToActiveSite != null) {
            IconButton(
              onClick = onReturnToActiveSite,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("hub_back_to_site_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = appString(R.string.runner_back),
              )
            }
          }
        },
        title = {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.ic_ewr_user_logo),
              contentDescription = null,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(30.dp).clip(CircleShape),
            )
            Text(
              text = appString(R.string.app_name),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        },
        actions = {
          IconButton(
            onClick = onOpenAddProduct,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("hub_add_product_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.AddBox,
              contentDescription = appString(R.string.product_add_action),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("hub_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = appString(R.string.hub_settings_button),
            )
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
          HeroBannerCard()
        }

        item {
          LaunchWebsiteCard(
            urlInput = uiState.urlInput,
            siteNameInput = uiState.siteNameInput,
            urlErrorResId = uiState.urlErrorResId,
            onUrlChange = onUrlChange,
            onSiteNameChange = onSiteNameChange,
            onAppendSnippet = onAppendSnippet,
            onPaste = {
              val text = clipboardManager.getText()?.text?.trim().orEmpty()
              if (text.isNotEmpty()) {
                onUrlChange(text)
              }
            },
            onLaunch = {
              keyboardController?.hide()
              onLaunchInput()
            },
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = appString(R.string.hub_saved_sites_title),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            if (uiState.savedSites.isNotEmpty()) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
              ) {
                Text(
                  text = uiState.savedSites.size.toString(),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }
          }
        }

        if (uiState.savedSites.isEmpty()) {
          item {
            EmptySavedSitesCard()
          }
        } else {
          items(uiState.savedSites, key = { it.id }) { site ->
            SavedSiteRowCard(
              site = site,
              isActive = site.url.equals(uiState.activeUrl, ignoreCase = true),
              onClick = { onLaunchSavedSite(site) },
              onToggleHome = { onToggleHomeSite(site.id) },
              onEdit = { onEditSite(site) },
              onDelete = { onDeleteSite(site.id) },
            )
          }
        }

        item {
          Spacer(modifier = Modifier.height(16.dp))
        }
      }
    }
  }

  uiState.editingSite?.let { site ->
    EditSiteDialog(
      site = site,
      onDismiss = onDismissEdit,
      onConfirm = { name, url -> onConfirmEdit(site.id, name, url) },
    )
  }
}

@Composable
private fun HeroBannerCard() {
  ElevatedCard(
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
      Image(
        painter = painterResource(id = R.drawable.img_web_portal_hero_1797211789633),
        contentDescription = appString(R.string.cd_hero_banner),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors =
                  listOf(
                    Color(0x660A1529),
                    Color(0xD90A1529),
                  )
              )
            )
      )
      Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = CircleShape,
          color = Color(0x332DD4BF),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Language,
              contentDescription = null,
              tint = Color(0xFF5EEAD4),
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = appString(R.string.hub_hero_badge),
              style = MaterialTheme.typography.labelSmall,
              color = Color(0xFFCCFBF1),
              fontWeight = FontWeight.SemiBold,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = appString(R.string.hub_hero_title),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = appString(R.string.hub_hero_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFE2E8F0),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun LaunchWebsiteCard(
  urlInput: String,
  siteNameInput: String,
  urlErrorResId: Int?,
  onUrlChange: (String) -> Unit,
  onSiteNameChange: (String) -> Unit,
  onAppendSnippet: (String) -> Unit,
  onPaste: () -> Unit,
  onLaunch: () -> Unit,
) {
  ElevatedCard(
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      OutlinedTextField(
        value = urlInput,
        onValueChange = onUrlChange,
        label = { Text(appString(R.string.hub_url_label)) },
        placeholder = { Text(appString(R.string.hub_url_placeholder)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        trailingIcon = {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (urlInput.isNotEmpty()) {
              IconButton(
                onClick = { onUrlChange("") },
                modifier = Modifier.minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Clear,
                  contentDescription = appString(R.string.hub_cancel),
                )
              }
            } else {
              TextButton(
                onClick = onPaste,
                modifier = Modifier.minimumInteractiveComponentSize().testTag("paste_url_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentPaste,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(appString(R.string.hub_paste_button))
              }
            }
          }
        },
        isError = urlErrorResId != null,
        supportingText = urlErrorResId?.let { errId -> { Text(appString(errId)) } },
        singleLine = true,
        keyboardOptions =
          KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Go,
          ),
        keyboardActions = KeyboardActions(onGo = { onLaunch() }),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("url_input_field"),
      )

      Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf("https://", ".com", ".com.bd", ".org", ".net").forEach { chip ->
          AssistChip(
            onClick = { onAppendSnippet(chip) },
            label = { Text(chip, style = MaterialTheme.typography.labelMedium) },
          )
        }
      }

      OutlinedTextField(
        value = siteNameInput,
        onValueChange = onSiteNameChange,
        label = { Text(appString(R.string.hub_site_name_label)) },
        placeholder = { Text(appString(R.string.hub_site_name_placeholder)) },
        leadingIcon = {
          Icon(
            imageVector = Icons.Rounded.Bookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onLaunch() }),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("site_name_input_field"),
      )

      Button(
        onClick = onLaunch,
        shape = RoundedCornerShape(14.dp),
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .minimumInteractiveComponentSize()
            .testTag("launch_website_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.RocketLaunch,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = appString(R.string.hub_save_and_launch),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun SavedSiteRowCard(
  site: SavedSite,
  isActive: Boolean,
  onClick: () -> Unit,
  onToggleHome: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  var showMenu by remember { mutableStateOf(false) }
  val isHttps = UrlUtils.isSecureHttps(site.url)
  val initial = site.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "W"

  ElevatedCard(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor =
          if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface
      ),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("saved_site_card_${site.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color =
          if (site.isHome) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.size(46.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color =
              if (site.isHome) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = site.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (site.isHome) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Home,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimaryContainer,
                  modifier = Modifier.size(12.dp),
                )
                Text(
                  text = appString(R.string.hub_home_badge),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
              }
            }
          }
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (isHttps) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            contentDescription = null,
            tint = if (isHttps) SecureGreen else WarningAmber,
            modifier = Modifier.size(12.dp),
          )
          Text(
            text = site.url,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Box {
        IconButton(
          onClick = { showMenu = true },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("site_menu_${site.id}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MoreVert,
            contentDescription = appString(R.string.runner_more_options),
          )
        }

        DropdownMenu(
          expanded = showMenu,
          onDismissRequest = { showMenu = false },
        ) {
          DropdownMenuItem(
            text = {
              Text(
                if (site.isHome) appString(R.string.hub_unset_home_action)
                else appString(R.string.hub_set_home_action)
              )
            },
            leadingIcon = {
              Icon(
                imageVector = if (site.isHome) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                contentDescription = null,
              )
            },
            onClick = {
              showMenu = false
              onToggleHome()
            },
          )
          DropdownMenuItem(
            text = { Text(appString(R.string.hub_edit_site_action)) },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = {
              showMenu = false
              onEdit()
            },
          )
          DropdownMenuItem(
            text = { Text(appString(R.string.hub_delete_site_action)) },
            leadingIcon = {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
              )
            },
            onClick = {
              showMenu = false
              onDelete()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun EmptySavedSitesCard() {
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(52.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = appString(R.string.cd_site_icon),
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(26.dp),
          )
        }
      }
      Text(
        text = appString(R.string.hub_saved_sites_empty_title),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = appString(R.string.hub_saved_sites_empty_subtitle),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Composable
private fun EditSiteDialog(
  site: SavedSite,
  onDismiss: () -> Unit,
  onConfirm: (name: String, url: String) -> Boolean,
) {
  var name by remember(site.id) { mutableStateOf(site.name) }
  var url by remember(site.id) { mutableStateOf(site.url) }
  var showError by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(appString(R.string.hub_edit_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text(appString(R.string.hub_site_name_label)) },
          singleLine = true,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = url,
          onValueChange = {
            url = it
            showError = false
          },
          label = { Text(appString(R.string.hub_url_label)) },
          isError = showError,
          supportingText = if (showError) ({ Text(appString(R.string.hub_error_invalid_url)) }) else null,
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          if (!onConfirm(name, url)) {
            showError = true
          }
        },
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(appString(R.string.hub_save_changes))
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(appString(R.string.hub_cancel))
      }
    },
  )
}
