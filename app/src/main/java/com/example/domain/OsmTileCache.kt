package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Lightweight optional OpenStreetMap tile loader with memory + disk cache.
 * Falls back cleanly when offline so the interactive coordinate canvas always works.
 */
class OsmTileCache(context: Context) {

    private val cacheDir = File(context.cacheDir, "osm_tiles").apply { mkdirs() }
    private val memoryCache = object : LruCache<String, Bitmap>(64) {}

    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    fun getMemoryCached(z: Int, x: Int, y: Int): Bitmap? {
        return memoryCache.get("$z/$x/$y")
    }

    suspend fun loadTile(z: Int, x: Int, y: Int, allowNetwork: Boolean): Bitmap? = withContext(Dispatchers.IO) {
        val key = "$z/$x/$y"
        memoryCache.get(key)?.let { return@withContext it }

        val maxTile = 1 shl z
        val wrappedX = ((x % maxTile) + maxTile) % maxTile
        if (y < 0 || y >= maxTile) return@withContext null

        val diskFile = File(cacheDir, "${z}_${wrappedX}_${y}.png")
        if (diskFile.exists() && diskFile.length() > 0L) {
            val bmp = BitmapFactory.decodeFile(diskFile.absolutePath)
            if (bmp != null) {
                memoryCache.put(key, bmp)
                return@withContext bmp
            }
        }

        if (!allowNetwork) return@withContext null

        return@withContext try {
            val url = "https://tile.openstreetmap.org/$z/$wrappedX/$y.png"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "GPSFreezePro/1.0 (Android Location Privacy & Test Utility)")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val bytes = resp.body?.bytes() ?: return@withContext null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                try {
                    diskFile.writeBytes(bytes)
                } catch (_: Exception) {
                }
                memoryCache.put(key, bmp)
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }

    fun clearCache() {
        memoryCache.evictAll()
        try {
            cacheDir.listFiles()?.forEach { it.delete() }
        } catch (_: Exception) {
        }
    }
}
