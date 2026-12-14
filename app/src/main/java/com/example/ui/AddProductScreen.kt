package com.example.ui

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import coil.compose.AsyncImage
import com.example.R
import com.example.data.BloggerBlog
import com.example.data.BloggerRepository
import com.example.data.PublishedPostResult
import com.example.ui.theme.SecureGreen
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SCOPE_BLOGGER = "https://www.googleapis.com/auth/blogger"
private const val SCOPE_DRIVE_FILE = "https://www.googleapis.com/auth/drive.file"

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddProductScreen(
  connectedEmail: String?,
  accessToken: String?,
  blogs: List<BloggerBlog>,
  selectedBlog: BloggerBlog?,
  storeCategories: List<String>,
  isLoadingCategories: Boolean,
  onRefreshCategories: () -> Unit,
  onAddCustomCategories: (String) -> List<String>,
  onAuthSuccess: (email: String?, token: String, blogs: List<BloggerBlog>) -> Unit,
  onSelectBlog: (BloggerBlog) -> Unit,
  onDisconnectAuth: () -> Unit,
  onBack: () -> Unit,
  onProductPublished: (PublishedPostResult) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val bloggerRepo = remember { BloggerRepository() }

  var isAuthorizing by remember { mutableStateOf(false) }
  var isSubmitting by remember { mutableStateOf(false) }
  var statusMessage by remember { mutableStateOf<String?>(null) }
  var authError by remember { mutableStateOf<String?>(null) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
  var imageUrlInput by remember { mutableStateOf("") }
  var titleInput by remember { mutableStateOf("") }
  var priceInput by remember { mutableStateOf("") }
  var oldPriceInput by remember { mutableStateOf("") }
  var skuInput by remember { mutableStateOf("") }
  var customLabelInput by remember { mutableStateOf("") }
  var descriptionInput by remember { mutableStateOf("") }
  var isDraft by remember { mutableStateOf(false) }
  var showBlogPicker by remember { mutableStateOf(false) }
  val selectedCategories = remember { mutableStateListOf<String>() }

  val webClientId = remember(context) {
    val generatedId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    if (generatedId != 0) {
      runCatching { context.getString(generatedId) }.getOrNull().orEmpty()
    } else {
      runCatching { context.getString(R.string.google_web_client_id) }.getOrNull().orEmpty()
    }
  }
  val uploadingPhotoMsg = appString(R.string.product_uploading_photo)
  val publishingPostMsg = appString(R.string.product_publishing_post)
  val publishSuccessMsg = appString(R.string.product_publish_success)
  val draftSuccessMsg = appString(R.string.product_draft_success)
  val titleRequiredMsg = appString(R.string.product_error_title_required)
  val connectFirstMsg = appString(R.string.product_error_connect_first)
  val noBlogFoundMsg = appString(R.string.product_no_blog_found)
  val authCancelledMsg = appString(R.string.product_auth_cancelled)
  val authFailedTemplate = appString(R.string.product_auth_failed, "%1\$s")
  val copiedToastMsg = appString(R.string.product_copied_toast)

  BackHandler(enabled = !isSubmitting) {
    onBack()
  }

  fun formatAuthFailure(detail: String): String =
    String.format(authFailedTemplate, detail.ifBlank { "Error" })

  fun completeWithToken(email: String?, token: String) {
    scope.launch {
      isAuthorizing = true
      authError = null
      errorMessage = null
      val result = bloggerRepo.fetchUserBlogs(token)
      isAuthorizing = false
      result.fold(
        onSuccess = { fetchedBlogs ->
          if (fetchedBlogs.isEmpty()) {
            authError = noBlogFoundMsg
          }
          onAuthSuccess(email, token, fetchedBlogs)
        },
        onFailure = { err ->
          authError = formatAuthFailure(err.localizedMessage ?: "Blogger error")
        },
      )
    }
  }

  var pendingEmail by remember { mutableStateOf(connectedEmail) }

  val authResolutionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
      val resultData = activityResult.data
      if (activityResult.resultCode != Activity.RESULT_OK && resultData == null) {
        Log.w("Auth", "Authorization consent cancelled (resultCode=${activityResult.resultCode})")
        isAuthorizing = false
        authError = authCancelledMsg
        return@rememberLauncherForActivityResult
      }
      try {
        val result =
          Identity.getAuthorizationClient(context)
            .getAuthorizationResultFromIntent(resultData)
        val token = result.accessToken
        if (!token.isNullOrBlank()) {
          completeWithToken(pendingEmail, token)
        } else {
          isAuthorizing = false
          authError = formatAuthFailure("No access token")
        }
      } catch (e: ApiException) {
        Log.w("Auth", "Authorization intent failed: status=${e.statusCode}", e)
        isAuthorizing = false
        authError =
          if (e.statusCode == 16) authCancelledMsg
          else formatAuthFailure("Code ${e.statusCode}")
      } catch (e: Exception) {
        Log.w("Auth", "Authorization resolution failed", e)
        isAuthorizing = false
        authError = formatAuthFailure(e.localizedMessage ?: "Unknown")
      }
    }

  fun launchAuthorizationClient(activity: Activity) {
    val authRequest =
      AuthorizationRequest.builder()
        .setRequestedScopes(listOf(Scope(SCOPE_BLOGGER), Scope(SCOPE_DRIVE_FILE)))
        .build()

    Identity.getAuthorizationClient(activity)
      .authorize(authRequest)
      .addOnSuccessListener { authResult ->
        if (authResult.hasResolution()) {
          val intentSender = authResult.pendingIntent?.intentSender
          if (intentSender != null) {
            authResolutionLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
          } else {
            isAuthorizing = false
            authError = formatAuthFailure("Missing authorization prompt")
          }
        } else {
          val token = authResult.accessToken
          if (!token.isNullOrBlank()) {
            completeWithToken(pendingEmail, token)
          } else {
            isAuthorizing = false
            authError = formatAuthFailure("No access token")
          }
        }
      }
      .addOnFailureListener { err ->
        val codeInfo =
          if (err is ApiException) "Code ${err.statusCode}"
          else err.localizedMessage ?: "Unavailable"
        Log.w("Auth", "AuthorizationClient.authorize failed: $codeInfo", err)
        isAuthorizing = false
        authError = formatAuthFailure(codeInfo)
      }
  }

  fun startGoogleBloggerAuth() {
    val activity = context.findActivity() ?: run {
      authError = formatAuthFailure("No Activity")
      return
    }
    if (webClientId.isBlank()) {
      authError = formatAuthFailure("Missing OAuth Client ID")
      return
    }
    isAuthorizing = true
    authError = null
    errorMessage = null

    scope.launch {
      var shouldContinueToAuthClient = true
      try {
        val credentialManager = CredentialManager.create(context)
        val googleIdOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val response = credentialManager.getCredential(activity, request)
        val cred = response.credential
        if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
          val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
          pendingEmail = googleCred.id
        }
      } catch (e: GetCredentialCancellationException) {
        Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
        isAuthorizing = false
        authError = authCancelledMsg
        shouldContinueToAuthClient = false
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.w("Auth", "CredentialManager step skipped, falling back to AuthorizationClient: ${e.message}", e)
      }

      if (shouldContinueToAuthClient) {
        launchAuthorizationClient(activity)
      }
    }
  }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null) {
        selectedImageUri = uri
      }
    }

  fun openBloggerWebEditor() {
    val targetUrl =
      selectedBlog?.id?.takeIf { it.isNotBlank() }?.let { "https://www.blogger.com/blog/posts/$it" }
        ?: "https://www.blogger.com"
    runCatching {
      context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
    }
  }

  fun copyFormattedAndOpenBlogger() {
    val htmlContent =
      bloggerRepo.buildProductHtml(
        title = titleInput,
        price = priceInput,
        oldPrice = oldPriceInput,
        sku = skuInput,
        description = descriptionInput,
        imageUrl = imageUrlInput.trim(),
      )
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(
      ClipData.newPlainText(titleInput.ifBlank { "EWR Product" }, htmlContent)
    )
    Toast.makeText(context, copiedToastMsg, Toast.LENGTH_LONG).show()
    openBloggerWebEditor()
  }

  fun submitProduct() {
    errorMessage = null
    if (titleInput.isBlank()) {
      errorMessage = titleRequiredMsg
      return
    }
    val token = accessToken
    val blog = selectedBlog
    if (token.isNullOrBlank() || blog == null) {
      errorMessage = connectFirstMsg
      return
    }

    scope.launch {
      isSubmitting = true
      var resolvedImageUrl = imageUrlInput.trim()

      val localUri = selectedImageUri
      if (localUri != null) {
        statusMessage = uploadingPhotoMsg
        val uploadResult = bloggerRepo.uploadImageToDrive(context, localUri, token)
        if (uploadResult.isFailure) {
          isSubmitting = false
          statusMessage = null
          errorMessage = uploadResult.exceptionOrNull()?.localizedMessage ?: "Photo upload failed"
          return@launch
        }
        resolvedImageUrl = uploadResult.getOrDefault("")
      }

      statusMessage = publishingPostMsg
      val labels =
        buildList {
          addAll(selectedCategories)
          customLabelInput
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .forEach { add(it) }
        }.distinct()

      val publishResult =
        bloggerRepo.publishProductPost(
          blogId = blog.id,
          accessToken = token,
          title = titleInput,
          price = priceInput,
          oldPrice = oldPriceInput,
          sku = skuInput,
          description = descriptionInput,
          imageUrl = resolvedImageUrl,
          labels = labels,
          isDraft = isDraft,
        )

      isSubmitting = false
      statusMessage = null

      publishResult.fold(
        onSuccess = { post ->
          Toast.makeText(
            context,
            if (post.isDraft) draftSuccessMsg else publishSuccessMsg,
            Toast.LENGTH_LONG,
          ).show()
          onProductPublished(post)
        },
        onFailure = { err ->
          errorMessage = err.localizedMessage ?: "Failed to publish post"
        },
      )
    }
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
          IconButton(
            onClick = onBack,
            enabled = !isSubmitting,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("product_studio_back"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = appString(R.string.runner_back),
            )
          }
        },
        title = {
          Text(
            text = appString(R.string.product_studio_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        actions = {
          IconButton(
            onClick = ::openBloggerWebEditor,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("open_blogger_web_action"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
              contentDescription = appString(R.string.product_open_blogger_web),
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
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // 1. Google & Blogger Connection Card
        BloggerConnectionCard(
          connectedEmail = connectedEmail,
          isConnected = !accessToken.isNullOrBlank(),
          isAuthorizing = isAuthorizing,
          authError = authError,
          blogs = blogs,
          selectedBlog = selectedBlog,
          showBlogPicker = showBlogPicker,
          onToggleBlogPicker = { showBlogPicker = it },
          onSelectBlog = onSelectBlog,
          onConnect = ::startGoogleBloggerAuth,
          onCopyAndOpenBlogger = ::copyFormattedAndOpenBlogger,
          onDisconnect = {
            scope.launch {
              withContext(NonCancellable) {
                runCatching {
                  CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
              }
              pendingEmail = null
              authError = null
              onDisconnectAuth()
            }
          },
        )

        // 2. Product Image Card
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            val previewModel: Any? =
              selectedImageUri ?: imageUrlInput.trim().takeIf { it.startsWith("http") }

            if (previewModel != null) {
              Box(
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
              ) {
                AsyncImage(
                  model = previewModel,
                  contentDescription = titleInput.ifBlank { appString(R.string.product_pick_photo) },
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                  onClick = {
                    selectedImageUri = null
                    imageUrlInput = ""
                  },
                  modifier =
                    Modifier
                      .align(Alignment.TopEnd)
                      .padding(8.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                      .minimumInteractiveComponentSize(),
                ) {
                  Icon(Icons.Rounded.Clear, contentDescription = appString(R.string.hub_cancel))
                }
              }
            }

            FilledTonalButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              shape = RoundedCornerShape(14.dp),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .minimumInteractiveComponentSize()
                  .testTag("pick_product_photo_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AddPhotoAlternate,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                if (selectedImageUri != null) appString(R.string.product_change_photo)
                else appString(R.string.product_pick_photo)
              )
            }

            OutlinedTextField(
              value = imageUrlInput,
              onValueChange = {
                imageUrlInput = it
                if (it.isNotBlank()) selectedImageUri = null
              },
              label = { Text(appString(R.string.product_photo_url_label)) },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("product_photo_url_input"),
            )
          }
        }

        // 3. Product Details Card
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedTextField(
              value = titleInput,
              onValueChange = {
                titleInput = it
                errorMessage = null
              },
              label = { Text(appString(R.string.product_title_label)) },
              placeholder = { Text(appString(R.string.product_title_placeholder)) },
              leadingIcon = {
                Icon(Icons.Rounded.Storefront, contentDescription = null)
              },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("product_title_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              OutlinedTextField(
                value = priceInput,
                onValueChange = { priceInput = it },
                label = { Text(appString(R.string.product_price_label)) },
                keyboardOptions =
                  KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                  ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_price_input"),
              )
              OutlinedTextField(
                value = oldPriceInput,
                onValueChange = { oldPriceInput = it },
                label = { Text(appString(R.string.product_old_price_label)) },
                keyboardOptions =
                  KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                  ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_old_price_input"),
              )
            }

            val discount = remember(priceInput, oldPriceInput) {
              val s = priceInput.toDoubleOrNull()
              val o = oldPriceInput.toDoubleOrNull()
              if (s != null && o != null && o > 0 && s < o) {
                (((o - s) / o) * 100.0).roundToInt()
              } else null
            }
            if (discount != null && discount > 0) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Sell,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(14.dp),
                  )
                  Text(
                    text = "-$discount% OFF",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            OutlinedTextField(
              value = skuInput,
              onValueChange = { skuInput = it },
              label = { Text(appString(R.string.product_sku_label)) },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("product_sku_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = appString(R.string.product_category_label),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
              )
              if (isLoadingCategories) {
                CircularProgressIndicator(
                  modifier = Modifier.size(18.dp),
                  strokeWidth = 2.dp,
                )
              } else {
                IconButton(
                  onClick = onRefreshCategories,
                  modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_categories_button"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = appString(R.string.product_refresh_categories),
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }

            Text(
              text = appString(R.string.product_home_categories_label),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
            )

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SiteRunnerUiState.HOME_CATEGORIES.forEach { category ->
                val selected = category in selectedCategories
                FilterChip(
                  selected = selected,
                  onClick = {
                    if (selected) selectedCategories.remove(category)
                    else selectedCategories.add(category)
                  },
                  label = { Text(category) },
                )
              }
            }

            Text(
              text = appString(R.string.product_slide_categories_label),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(top = 4.dp),
            )

            FlowRow(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SiteRunnerUiState.SLIDE_CATEGORIES.forEach { category ->
                val selected = category in selectedCategories
                FilterChip(
                  selected = selected,
                  onClick = {
                    if (selected) selectedCategories.remove(category)
                    else selectedCategories.add(category)
                  },
                  label = { Text(category) },
                )
              }
            }

            if (storeCategories.isNotEmpty()) {
              Text(
                text = appString(R.string.product_other_categories_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp),
              )

              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                storeCategories.forEach { category ->
                  val selected = category in selectedCategories
                  FilterChip(
                    selected = selected,
                    onClick = {
                      if (selected) selectedCategories.remove(category)
                      else selectedCategories.add(category)
                    },
                    label = { Text(category) },
                  )
                }
              }
            }

            val typedExtra =
              remember(customLabelInput) {
                customLabelInput
                  .split(",", "،")
                  .map { it.trim() }
                  .filter { it.isNotBlank() }
              }
            val effectivePreviewLabels =
              remember(selectedCategories.toList(), typedExtra) {
                (selectedCategories + typedExtra).distinct()
              }

            if (effectivePreviewLabels.isNotEmpty()) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text =
                    appString(
                      R.string.product_selected_labels_preview,
                      effectivePreviewLabels.joinToString(", "),
                    ),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSecondaryContainer,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }

            fun commitCustomTags() {
              val added = onAddCustomCategories(customLabelInput)
              added.forEach { tag ->
                if (tag !in selectedCategories) {
                  selectedCategories.add(tag)
                }
              }
              if (added.isNotEmpty()) {
                customLabelInput = ""
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = customLabelInput,
                onValueChange = { customLabelInput = it },
                label = { Text(appString(R.string.product_custom_label_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { commitCustomTags() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("custom_category_input"),
              )
              FilledTonalButton(
                onClick = ::commitCustomTags,
                enabled = customLabelInput.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp).minimumInteractiveComponentSize().testTag("add_category_chip_button"),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(appString(R.string.product_add_tag_button))
              }
            }

            OutlinedTextField(
              value = descriptionInput,
              onValueChange = { descriptionInput = it },
              label = { Text(appString(R.string.product_desc_label)) },
              placeholder = { Text(appString(R.string.product_desc_placeholder)) },
              minLines = 3,
              maxLines = 6,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("product_desc_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = appString(R.string.product_draft_toggle),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
              )
              Switch(
                checked = isDraft,
                onCheckedChange = { isDraft = it },
                modifier = Modifier.testTag("product_draft_switch"),
              )
            }
          }
        }

        if (errorMessage != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              if (accessToken.isNullOrBlank()) {
                Button(
                  onClick = ::startGoogleBloggerAuth,
                  enabled = !isAuthorizing,
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                ) {
                  Text(appString(R.string.product_connect_button))
                }
              }
              OutlinedButton(
                onClick = ::copyFormattedAndOpenBlogger,
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ContentCopy,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(appString(R.string.product_copy_open_blogger))
              }
            }
          }
        }

        if (statusMessage != null) {
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.5.dp,
              )
              Text(
                text = statusMessage.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }

        Button(
          onClick = ::submitProduct,
          enabled = !isSubmitting && !isAuthorizing,
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .height(54.dp)
              .minimumInteractiveComponentSize()
              .testTag("publish_product_button"),
        ) {
          if (isSubmitting) {
            CircularProgressIndicator(
              modifier = Modifier.size(20.dp),
              strokeWidth = 2.5.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = Icons.Rounded.CloudUpload,
              contentDescription = null,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text =
                if (isDraft) appString(R.string.product_save_draft_button)
                else appString(R.string.product_publish_button),
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }

        OutlinedButton(
          onClick = ::copyFormattedAndOpenBlogger,
          enabled = !isSubmitting,
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .height(50.dp)
              .minimumInteractiveComponentSize()
              .testTag("copy_open_blogger_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(appString(R.string.product_copy_open_blogger))
        }

        Spacer(Modifier.height(20.dp))
      }
    }
  }
}

@Composable
private fun BloggerConnectionCard(
  connectedEmail: String?,
  isConnected: Boolean,
  isAuthorizing: Boolean,
  authError: String?,
  blogs: List<BloggerBlog>,
  selectedBlog: BloggerBlog?,
  showBlogPicker: Boolean,
  onToggleBlogPicker: (Boolean) -> Unit,
  onSelectBlog: (BloggerBlog) -> Unit,
  onConnect: () -> Unit,
  onCopyAndOpenBlogger: () -> Unit,
  onDisconnect: () -> Unit,
) {
  ElevatedCard(
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor =
          if (isConnected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.surface
      ),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.AccountCircle,
            contentDescription = null,
            tint = if (isConnected) SecureGreen else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
          Column {
            Text(
              text =
                if (isConnected) appString(R.string.product_connected_badge)
                else appString(R.string.product_connect_title),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            if (!connectedEmail.isNullOrBlank()) {
              Text(
                text = connectedEmail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (isConnected) {
          TextButton(
            onClick = onDisconnect,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(appString(R.string.product_disconnect_button))
          }
        }
      }

      if (!isConnected) {
        Text(
          text = appString(R.string.product_connect_subtitle),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(
          onClick = onConnect,
          enabled = !isAuthorizing,
          shape = RoundedCornerShape(14.dp),
          modifier =
            Modifier
              .fillMaxWidth()
              .height(48.dp)
              .minimumInteractiveComponentSize()
              .testTag("connect_blogger_button"),
        ) {
          if (isAuthorizing) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Text(appString(R.string.product_connect_button))
          }
        }
      } else if (selectedBlog != null) {
        Box {
          Surface(
            onClick = { if (blogs.size > 1) onToggleBlogPicker(true) },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
          ) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
              Text(
                text = appString(R.string.product_blog_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = "${selectedBlog.name} (${selectedBlog.url})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }

          DropdownMenu(
            expanded = showBlogPicker,
            onDismissRequest = { onToggleBlogPicker(false) },
          ) {
            blogs.forEach { blog ->
              DropdownMenuItem(
                text = { Text("${blog.name} (${blog.url})") },
                onClick = {
                  onToggleBlogPicker(false)
                  onSelectBlog(blog)
                },
              )
            }
          }
        }
      }

      if (!authError.isNullOrBlank()) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = authError,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
            OutlinedButton(
              onClick = onCopyAndOpenBlogger,
              modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.ContentCopy,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(appString(R.string.product_copy_open_blogger))
            }
          }
        }
      }
    }
  }
}

private tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
