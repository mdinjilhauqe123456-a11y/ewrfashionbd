package com.example.ui

import android.webkit.CookieManager
import android.webkit.WebStorage
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppLanguage
import com.example.model.AppPreferences

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsBottomSheet(
  preferences: AppPreferences,
  onDismiss: () -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onToggleAutoLaunch: (Boolean) -> Unit,
  onToggleFullscreen: (Boolean) -> Unit,
  onToggleDesktop: (Boolean) -> Unit,
  onToggleJavaScript: (Boolean) -> Unit,
  onTogglePullToRefresh: (Boolean) -> Unit,
) {
  val context = LocalContext.current
  val cacheClearedMsg = appString(R.string.settings_clear_cache_done)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = appString(R.string.settings_title),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )

      // Language selection
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Translate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = appString(R.string.settings_language_title),
            style = MaterialTheme.typography.titleSmall,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = preferences.language == AppLanguage.BENGALI,
            onClick = { onSelectLanguage(AppLanguage.BENGALI) },
            label = { Text(appString(R.string.settings_language_bn)) },
            modifier = Modifier.testTag("lang_chip_bn"),
          )
          FilterChip(
            selected = preferences.language == AppLanguage.ENGLISH,
            onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
            label = { Text(appString(R.string.settings_language_en)) },
            modifier = Modifier.testTag("lang_chip_en"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      SettingsSwitchRow(
        icon = Icons.Rounded.Home,
        title = appString(R.string.settings_auto_launch_title),
        description = appString(R.string.settings_auto_launch_desc),
        checked = preferences.autoLaunchHome,
        onCheckedChange = onToggleAutoLaunch,
        testTag = "switch_auto_launch",
      )

      SettingsSwitchRow(
        icon = Icons.Rounded.Fullscreen,
        title = appString(R.string.settings_fullscreen_title),
        description = appString(R.string.settings_fullscreen_desc),
        checked = preferences.fullscreenMode,
        onCheckedChange = onToggleFullscreen,
        testTag = "switch_fullscreen",
      )

      SettingsSwitchRow(
        icon = Icons.Rounded.DesktopWindows,
        title = appString(R.string.settings_desktop_title),
        description = appString(R.string.settings_desktop_desc),
        checked = preferences.desktopMode,
        onCheckedChange = onToggleDesktop,
        testTag = "switch_desktop",
      )

      SettingsSwitchRow(
        icon = Icons.Rounded.Code,
        title = appString(R.string.settings_js_title),
        description = appString(R.string.settings_js_desc),
        checked = preferences.javaScriptEnabled,
        onCheckedChange = onToggleJavaScript,
        testTag = "switch_js",
      )

      SettingsSwitchRow(
        icon = Icons.Rounded.Refresh,
        title = appString(R.string.settings_ptr_title),
        description = appString(R.string.settings_ptr_desc),
        checked = preferences.pullToRefreshEnabled,
        onCheckedChange = onTogglePullToRefresh,
        testTag = "switch_ptr",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      OutlinedButton(
        onClick = {
          runCatching {
            WebStorage.getInstance().deleteAllData()
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
          }
          Toast.makeText(context, cacheClearedMsg, Toast.LENGTH_SHORT).show()
        },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("clear_cache_button"),
      ) {
        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(appString(R.string.settings_clear_cache_title))
      }

      Button(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(48.dp).minimumInteractiveComponentSize(),
      ) {
        Text(appString(R.string.settings_close))
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  icon: ImageVector,
  title: String,
  description: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp),
    )
    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Medium,
      )
      Text(
        text = description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
