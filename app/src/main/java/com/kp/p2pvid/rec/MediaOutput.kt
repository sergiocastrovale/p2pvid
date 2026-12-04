package com.kp.p2pvid.rec

import android.content.ContentValues
import android.content.Context
import android.media.MediaMuxer
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** An MP4 destination in DCIM/P2Pvid that shows up in the gallery once finished. */
class MediaOutput private constructor(
    private val context: Context,
    val displayName: String,
    private val uri: Uri?,
    private val pfd: ParcelFileDescriptor?,
    private val file: File?,
) {
    fun createMuxer(): MediaMuxer =
        if (pfd != null) MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        else MediaMuxer(file!!.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

    /** When recording began, wall clock. Used as "date taken". */
    val startedAtMs: Long = System.currentTimeMillis()

    /**
     * Makes the finished file visible and fills in its gallery metadata. The system scan
     * reads duration and size from the file; afterwards we write our own values on top,
     * since some devices' scanners leave "date taken" empty for muxed MP4s.
     */
    fun publish(durationMs: Long, width: Int, height: Int) {
        runCatching { pfd?.close() }
        val meta = ContentValues().apply {
            put(MediaStore.Video.Media.TITLE, displayName.removeSuffix(".mp4"))
            put(MediaStore.Video.Media.DATE_TAKEN, startedAtMs)
            put(MediaStore.Video.Media.DURATION, durationMs)
            put(MediaStore.Video.Media.WIDTH, width)
            put(MediaStore.Video.Media.HEIGHT, height)
            put(MediaStore.Video.Media.RESOLUTION, "${width}x$height")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        }
        val uri = uri
        val path: String? = if (uri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                context.contentResolver.update(uri, ContentValues(meta).apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
            }
            @Suppress("DEPRECATION")
            runCatching {
                context.contentResolver.query(uri, arrayOf(MediaStore.Video.Media.DATA), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()
        } else file?.absolutePath
        if (path == null) return
        MediaScannerConnection.scanFile(context, arrayOf(path), arrayOf("video/mp4")) { _, scanned ->
            val target = uri ?: scanned ?: return@scanFile
            runCatching { context.contentResolver.update(target, meta, null, null) }
        }
    }

    fun discard() {
        runCatching { pfd?.close() }
        uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
        file?.delete()
    }

    companion object {
        const val FOLDER = "P2Pvid"

        fun create(context: Context): MediaOutput {
            val name = "P2Pvid_" + SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date()) + ".mp4"
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, name)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/$FOLDER")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                    // MediaMuxer writes no creation time; without this, gallery apps may file the clip under 1970.
                    put(MediaStore.Video.Media.DATE_TAKEN, System.currentTimeMillis())
                }
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = context.contentResolver.insert(collection, values) ?: error("MediaStore insert failed")
                val pfd = context.contentResolver.openFileDescriptor(uri, "rw") ?: error("cannot open output")
                MediaOutput(context, name, uri, pfd, null)
            } else {
                @Suppress("DEPRECATION")
                val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), FOLDER)
                dir.mkdirs()
                MediaOutput(context, name, null, null, File(dir, name))
            }
        }
    }
}
