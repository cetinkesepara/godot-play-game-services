package com.jacobibanez.plugin.android.godotplaygameservices.utils

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import com.google.android.gms.common.images.ImageManager
import com.jacobibanez.plugin.android.godotplaygameservices.BuildConfig
import com.jacobibanez.plugin.android.godotplaygameservices.signals.HelperSignals
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin.emitSignal
import java.io.File
import java.util.concurrent.Executors

private val ioExecutor = Executors.newSingleThreadExecutor()

fun savePngToDevice(godot: Godot, uri: Uri, fileName: String) {
    val activity = godot.getActivity() ?: return
    val context = activity.applicationContext

    activity.runOnUiThread {
        ImageManager.create(context).loadImage({ _, drawable, isRequestedDrawable ->
            if (!isRequestedDrawable || drawable !is BitmapDrawable)
                return@loadImage

            val bitmap = drawable.bitmap
            ioExecutor.execute {
                val file = File(context.cacheDir, File(fileName).name)
                file.outputStream().use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                godot.runOnHostThread {
                    emitSignal(
                        godot,
                        BuildConfig.GODOT_PLUGIN_NAME,
                        HelperSignals.imageStored,
                        file.absolutePath
                    )
                }
            }
        }, uri)
    }
}