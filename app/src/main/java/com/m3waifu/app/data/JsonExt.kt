package com.m3waifu.app.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

val JsonElement?.obj: JsonObject? get() = this as? JsonObject
val JsonElement?.arr: JsonArray? get() = this as? JsonArray

/** String value only (returns null for numbers/booleans/null). */
fun JsonElement?.asString(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content

/** Content of any primitive as text (numbers, booleans, strings); null for null/objects/arrays. */
fun JsonElement?.asContent(): String? = (this as? JsonPrimitive)?.takeIf { it !== JsonNull }?.contentOrNull

fun JsonElement?.asInt(): Int? = asContent()?.toIntOrNull()
fun JsonElement?.asLong(): Long? = asContent()?.toLongOrNull()
