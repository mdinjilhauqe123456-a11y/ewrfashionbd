package com.example.ui

import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.example.model.AppLanguage
import java.util.Locale

val LocalAppResources = staticCompositionLocalOf<Resources> {
  error("LocalAppResources not provided")
}

@Composable
fun ProvideLocalizedResources(
  language: AppLanguage,
  content: @Composable () -> Unit,
) {
  val context = LocalContext.current
  val localizedResources = remember(language, context) {
    val locale = Locale(language.code)
    val config = Configuration(context.resources.configuration).apply {
      setLocale(locale)
    }
    context.createConfigurationContext(config).resources
  }
  CompositionLocalProvider(LocalAppResources provides localizedResources) {
    content()
  }
}

@Composable
@ReadOnlyComposable
fun appString(@StringRes id: Int): String =
  LocalAppResources.current.getString(id)

@Composable
@ReadOnlyComposable
fun appString(@StringRes id: Int, vararg formatArgs: Any): String =
  LocalAppResources.current.getString(id, *formatArgs)
