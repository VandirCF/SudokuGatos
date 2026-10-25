package com.vandircavalheiro.sudokugatos.stickers

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Assets das figurinhas de coleções cadastradas por configuração (7.2). Se o nome for um drawable do
 * app, o recurso é usado; senão o PNG é baixado **sob demanda** de `assetBaseUrl` (somente https, com
 * limite de tamanho e de tempo) e guardado em `files/stickers`. Falhas de rede nunca derrubam o app:
 * a figurinha só aparece quando o arquivo está disponível.
 */
object StickerAssets {
    private const val MAX_BYTES = 2_000_000
    private const val TIMEOUT_MS = 8_000

    fun drawableId(context: Context, name: String): Int =
        context.resources.getIdentifier(name, "drawable", context.packageName)

    private fun assetName(sticker: StickerDefinition, shiny: Boolean): String =
        if (shiny) sticker.assetShiny else sticker.assetNormal

    private fun file(context: Context, name: String): File =
        File(File(context.filesDir, "stickers"), name.removeSuffix(".png") + ".png")

    /** Arquivo já baixado, se existir (sem rede). */
    fun cachedBitmap(context: Context, sticker: StickerDefinition, shiny: Boolean): Bitmap? =
        file(context, assetName(sticker, shiny)).takeIf { it.exists() }
            ?.let { BitmapFactory.decodeFile(it.absolutePath) }

    /** Carrega o asset, baixando se ainda não estiver no aparelho. Chamar fora da thread principal. */
    fun load(context: Context, sticker: StickerDefinition, shiny: Boolean): Bitmap? {
        cachedBitmap(context, sticker, shiny)?.let { return it }
        val base = sticker.assetBaseUrl?.takeIf { it.startsWith("https://") } ?: return null
        val name = assetName(sticker, shiny).removeSuffix(".png") + ".png"
        val target = file(context, name)
        return runCatching {
            target.parentFile?.mkdirs()
            val connection = URL(base.trimEnd('/') + "/" + name).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val bytes = connection.inputStream.use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8 * 1024)
                    var total = 0
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_BYTES) return@runCatching null
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
                val temp = File(target.parentFile, target.name + ".tmp")
                temp.writeBytes(bytes)
                temp.renameTo(target)
                decoded
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }
}
