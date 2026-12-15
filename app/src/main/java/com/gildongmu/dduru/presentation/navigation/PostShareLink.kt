package com.gildongmu.dduru.presentation.navigation

import android.content.Intent
import java.net.URI

private const val SHARE_SCHEME = "https"
private const val SHARE_HOST = "api.dduru.app"
private const val SHARE_PATH_PREFIX = "/share/posts/"
private val SHARED_POST_PATH = Regex("/share/posts/([0-9]+)")

fun postShareUrl(postId: Long): String = "$SHARE_SCHEME://$SHARE_HOST$SHARE_PATH_PREFIX$postId"

fun sharedPostIdFromUrl(url: String?): Long? = runCatching {
    val uri = URI(url ?: return null)
    if (!uri.scheme.equals(SHARE_SCHEME, ignoreCase = true) ||
        !uri.host.equals(SHARE_HOST, ignoreCase = true) ||
        uri.port != -1
    ) {
        return null
    }
    SHARED_POST_PATH.matchEntire(uri.rawPath)?.groupValues?.get(1)
        ?.toLongOrNull()?.takeIf { it > 0L }
}.getOrNull()

fun Intent?.toSharedPostId(): Long? =
    if (this?.action == Intent.ACTION_VIEW) sharedPostIdFromUrl(dataString) else null
