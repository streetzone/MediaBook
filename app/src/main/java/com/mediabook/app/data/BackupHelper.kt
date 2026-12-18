package com.mediabook.app.data

import android.content.Context
import android.net.Uri
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object BackupHelper {
    private val gson = Gson()

    suspend fun exportToUri(context: Context, uri: Uri, items: List<MediaLinkEntity>): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val json = gson.toJson(items)
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
        }

    suspend fun importFromUri(context: Context, uri: Uri): List<MediaLinkEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: return@runCatching emptyList()
                val type = object : TypeToken<List<MediaLinkEntity>>() {}.type
                val parsed: List<MediaLinkEntity> = gson.fromJson(text, type) ?: emptyList()
                parsed.map { it.copy(id = 0) }
            }.getOrDefault(emptyList())
        }
}
