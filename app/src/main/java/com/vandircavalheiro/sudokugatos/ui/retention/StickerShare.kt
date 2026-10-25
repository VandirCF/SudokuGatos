package com.vandircavalheiro.sudokugatos.ui.retention

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.FileProvider
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.stickers.StickerAssets
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import java.io.File

/**
 * Compartilhamento da figurinha (B9.7): gera uma imagem com a figurinha, o nome e o nome do jogo e
 * abre a escolha de aplicativos. A imagem fica no cache do app e é entregue por FileProvider.
 */
object StickerShare {
    private const val SIZE_W = 1080
    private const val SIZE_H = 1350

    fun render(context: Context, sticker: StickerDefinition, shiny: Boolean): Bitmap? {
        val name = if (shiny) sticker.assetShiny else sticker.assetNormal
        val resId = StickerAssets.drawableId(context, name)
        val drawable: android.graphics.drawable.Drawable = if (resId != 0) {
            AppCompatResources.getDrawable(context, resId) ?: return null
        } else {
            // coleção por configuração: usa o PNG já baixado (nunca baixa na thread principal)
            val cached = StickerAssets.cachedBitmap(context, sticker, shiny) ?: return null
            android.graphics.drawable.BitmapDrawable(context.resources, cached)
        }
        val bitmap = Bitmap.createBitmap(SIZE_W, SIZE_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.parseColor("#FFF6EC"))

        val card = RectF(90f, 110f, SIZE_W - 90f, 110f + (SIZE_W - 180f))
        drawable.setBounds(card.left.toInt(), card.top.toInt(), card.right.toInt(), card.bottom.toInt())
        drawable.draw(canvas)

        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4A2C14")
            textSize = 72f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(sticker.name(context), SIZE_W / 2f, card.bottom + 120f, title)
        val footer = Paint(title).apply {
            textSize = 48f
            typeface = Typeface.DEFAULT
            color = Color.parseColor("#B8560B")
        }
        canvas.drawText(context.getString(R.string.app_name), SIZE_W / 2f, card.bottom + 200f, footer)
        return bitmap
    }

    fun share(context: Context, sticker: StickerDefinition, shiny: Boolean) {
        val bitmap = render(context, sticker, shiny) ?: return
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "figurinha_${sticker.id}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.album_share_text, sticker.name(context)))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, context.getString(R.string.album_share)))
    }
}
