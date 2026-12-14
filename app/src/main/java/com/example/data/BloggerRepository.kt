package com.example.data

import android.content.Context
import android.net.Uri
import android.text.TextUtils
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

data class BloggerBlog(
  val id: String,
  val name: String,
  val url: String,
)

data class PublishedPostResult(
  val id: String,
  val url: String,
  val title: String,
  val isDraft: Boolean,
)

class BloggerRepository {

  private val httpClient =
    OkHttpClient.Builder()
      .connectTimeout(25, TimeUnit.SECONDS)
      .readTimeout(35, TimeUnit.SECONDS)
      .writeTimeout(45, TimeUnit.SECONDS)
      .build()

  suspend fun fetchUserBlogs(accessToken: String): Result<List<BloggerBlog>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val request =
          Request.Builder()
            .url("https://www.googleapis.com/blogger/v3/users/self/blogs")
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            throw IOException(extractGoogleError(bodyText, "Blogger error (${response.code})"))
          }
          val root = JSONObject(bodyText)
          val items = root.optJSONArray("items") ?: JSONArray()
          buildList {
            for (i in 0 until items.length()) {
              val obj = items.getJSONObject(i)
              add(
                BloggerBlog(
                  id = obj.optString("id"),
                  name = obj.optString("name", "My Blog"),
                  url = obj.optString("url", ""),
                )
              )
            }
          }.sortedByDescending { it.url.contains("ewrfashionbd", ignoreCase = true) }
        }
      }
    }

  suspend fun fetchPublicBlogLabels(blogBaseUrl: String): Result<List<String>> =
    withContext(Dispatchers.IO) {
      runCatching {
        val uri = java.net.URI(blogBaseUrl.trim())
        val origin = "${uri.scheme ?: "https"}://${uri.host}"
        val feedUrl = "$origin/feeds/posts/summary?alt=json&max-results=0"

        val request =
          Request.Builder()
            .url(feedUrl)
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            throw IOException("Could not fetch categories (${response.code})")
          }
          val root = JSONObject(bodyText)
          val feed = root.optJSONObject("feed") ?: return@use emptyList()
          val categories = feed.optJSONArray("category") ?: return@use emptyList()
          buildList {
            for (i in 0 until categories.length()) {
              val term = categories.optJSONObject(i)?.optString("term")?.trim().orEmpty()
              if (term.isNotEmpty()) {
                add(term)
              }
            }
          }.distinct()
        }
      }
    }

  suspend fun uploadImageToDrive(
    context: Context,
    imageUri: Uri,
    accessToken: String,
  ): Result<String> =
    withContext(Dispatchers.IO) {
      runCatching {
        val mimeType = context.contentResolver.getType(imageUri) ?: "image/jpeg"
        val imageBytes =
          context.contentResolver.openInputStream(imageUri)?.use { it.readBytes() }
            ?: throw IOException("Could not read selected image")

        val metadataJson =
          JSONObject().apply {
            put("name", "ewr_product_${System.currentTimeMillis()}.jpg")
            put("mimeType", mimeType)
          }.toString()

        val multipartBody =
          MultipartBody.Builder()
            .setType("multipart/related".toMediaType())
            .addPart(
              metadataJson.toRequestBody("application/json; charset=UTF-8".toMediaType())
            )
            .addPart(imageBytes.toRequestBody(mimeType.toMediaType()))
            .build()

        val uploadRequest =
          Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id")
            .header("Authorization", "Bearer $accessToken")
            .post(multipartBody)
            .build()

        val fileId =
          httpClient.newCall(uploadRequest).execute().use { response ->
            val bodyText = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
              throw IOException(extractGoogleError(bodyText, "Drive upload failed (${response.code})"))
            }
            JSONObject(bodyText).getString("id")
          }

        // Allow store visitors to view the uploaded product photo
        val permissionJson =
          JSONObject().apply {
            put("role", "reader")
            put("type", "anyone")
          }.toString()

        val permissionRequest =
          Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files/$fileId/permissions")
            .header("Authorization", "Bearer $accessToken")
            .post(permissionJson.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        httpClient.newCall(permissionRequest).execute().use { permResponse ->
          val permBody = permResponse.body?.string().orEmpty()
          if (!permResponse.isSuccessful) {
            throw IOException(
              extractGoogleError(permBody, "Could not share Drive photo (${permResponse.code})")
            )
          }
        }

        "https://lh3.googleusercontent.com/d/$fileId"
      }
    }

  suspend fun publishProductPost(
    blogId: String,
    accessToken: String,
    title: String,
    price: String,
    oldPrice: String,
    sku: String,
    description: String,
    imageUrl: String,
    labels: List<String>,
    isDraft: Boolean,
  ): Result<PublishedPostResult> =
    withContext(Dispatchers.IO) {
      runCatching {
        val htmlContent =
          buildProductHtml(
            title = title,
            price = price,
            oldPrice = oldPrice,
            sku = sku,
            description = description,
            imageUrl = imageUrl,
          )

        val payload =
          JSONObject().apply {
            put("kind", "blogger#post")
            put("title", title.trim())
            put("content", htmlContent)
            if (labels.isNotEmpty()) {
              put("labels", JSONArray(labels))
            }
          }.toString()

        val endpoint =
          "https://www.googleapis.com/blogger/v3/blogs/$blogId/posts/?isDraft=$isDraft"

        val request =
          Request.Builder()
            .url(endpoint)
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toRequestBody("application/json; charset=UTF-8".toMediaType()))
            .build()

        httpClient.newCall(request).execute().use { response ->
          val bodyText = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            throw IOException(extractGoogleError(bodyText, "Publish failed (${response.code})"))
          }
          val json = JSONObject(bodyText)
          PublishedPostResult(
            id = json.optString("id"),
            url = json.optString("url"),
            title = json.optString("title", title),
            isDraft = isDraft,
          )
        }
      }
    }

  private fun buildProductHtml(
    title: String,
    price: String,
    oldPrice: String,
    sku: String,
    description: String,
    imageUrl: String,
  ): String {
    val sb = StringBuilder()

    if (imageUrl.isNotBlank()) {
      val safeImg = TextUtils.htmlEncode(imageUrl.trim())
      val safeAlt = TextUtils.htmlEncode(title.trim())
      sb.append(
        """<div class="separator" style="clear: both; text-align: center;">""" +
          """<a href="$safeImg" style="margin-left: 1em; margin-right: 1em;">""" +
          """<img border="0" src="$safeImg" alt="$safeAlt" style="max-width: 100%; height: auto; border-radius: 10px;" />""" +
          """</a></div><br/>"""
      )
    }

    val cleanPrice = price.trim()
    val cleanOldPrice = oldPrice.trim()
    val discountPercent = computeDiscountPercent(cleanPrice, cleanOldPrice)

    if (cleanPrice.isNotBlank() || cleanOldPrice.isNotBlank() || sku.isNotBlank()) {
      sb.append("""<div class="ewr-product-meta" style="margin: 12px 0; padding: 12px; border-radius: 8px; background: #f8fafc;">""")
      if (cleanPrice.isNotBlank()) {
        sb.append(
          """<p style="margin: 4px 0; font-size: 18px; font-weight: 700; color: #0f766e;">""" +
            """Price: ৳${TextUtils.htmlEncode(cleanPrice)}"""
        )
        if (cleanOldPrice.isNotBlank()) {
          sb.append(
            """ <del style="color: #64748b; font-size: 14px; font-weight: 400;">৳${TextUtils.htmlEncode(cleanOldPrice)}</del>"""
          )
        }
        if (discountPercent != null && discountPercent > 0) {
          sb.append(
            """ <span style="color: #dc2626; font-size: 13px; font-weight: 600;">(-$discountPercent% ছাড়)</span>"""
          )
        }
        sb.append("</p>")
      }
      if (sku.isNotBlank()) {
        sb.append(
          """<p style="margin: 4px 0; font-size: 13px; color: #475569;">SKU: <strong>${TextUtils.htmlEncode(sku.trim())}</strong></p>"""
        )
      }
      sb.append("</div>")
    }

    if (description.isNotBlank()) {
      val formattedDesc =
        TextUtils.htmlEncode(description.trim()).replace("\n", "<br/>")
      sb.append("""<div class="ewr-product-description" style="line-height: 1.6;">$formattedDesc</div>""")
    }

    return sb.toString()
  }

  private fun computeDiscountPercent(priceStr: String, oldPriceStr: String): Int? {
    val sale = priceStr.toDoubleOrNull() ?: return null
    val old = oldPriceStr.toDoubleOrNull() ?: return null
    if (old <= 0 || sale >= old) return null
    return (((old - sale) / old) * 100.0).roundToInt()
  }

  private fun extractGoogleError(bodyText: String, fallback: String): String {
    return runCatching {
      val root = JSONObject(bodyText)
      root.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() } ?: fallback
    }.getOrDefault(fallback)
  }
}
