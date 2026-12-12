package com.tvlock.app

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/** The Ko-fi support pop-up. Many TVs have no browser, so it shows a QR code as well as the link. */
object Support {

    const val KOFI_URL = "https://ko-fi.com/stradiostv"

    fun show(activity: Activity): AlertDialog {
        val density = activity.resources.displayMetrics.density
        val padding = (20 * density).toInt()
        val qrSize = (220 * density).toInt()

        val content = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(padding, padding, padding, 0)
        }
        content.addView(TextView(activity).apply {
            text = activity.getString(R.string.support_message)
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(activity.getColor(R.color.text_primary))
        })
        content.addView(ImageView(activity).apply {
            setImageBitmap(qrBitmap(KOFI_URL, 600))
            layoutParams = LinearLayout.LayoutParams(qrSize, qrSize).apply {
                topMargin = padding / 2
                bottomMargin = padding / 2
            }
        })
        content.addView(TextView(activity).apply {
            text = KOFI_URL
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(activity.getColor(R.color.accent))
        })

        return AlertDialog.Builder(activity)
            .setTitle(R.string.support_title)
            .setView(content)
            .setPositiveButton(R.string.btn_close, null)
            .setNeutralButton(R.string.btn_open_link) { _, _ -> openLink(activity) }
            .show()
    }

    private fun openLink(activity: Activity) {
        try {
            activity.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(KOFI_URL)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Toast.makeText(activity, R.string.no_browser, Toast.LENGTH_LONG).show()
        }
    }

    private fun qrBitmap(text: String, size: Int): Bitmap {
        val matrix = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size)
        val pixels = IntArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                pixels[y * size + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        bitmap.setPixels(pixels, 0, size, 0, 0, size, size)
        return bitmap
    }
}
