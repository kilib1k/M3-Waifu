package com.m3waifu.app.ui.components

import android.content.Context
import android.net.Uri

/** Reads the bytes and MIME type of an image picked through the system photo picker. */
fun readImageBytes(context: Context, uri: Uri): Pair<ByteArray, String>? = runCatching {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "image/jpeg"
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
    if (bytes.isEmpty()) return null
    bytes to mime
}.getOrNull()
