package com.papernote.app.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.papernote.app.data.repository.NoteRepository
import com.papernote.app.domain.model.AttachmentRef
import com.papernote.app.domain.model.AttachmentType
import java.io.File
import java.io.FileOutputStream

object MediaHelper {

    fun attachmentsDir(context: Context): File =
        File(context.filesDir, "attachments").apply { mkdirs() }

    fun createCameraOutputUri(context: Context): Pair<Uri, File> {
        val camDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(camDir, "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return uri to file
    }

    fun importImageFromUri(context: Context, uri: Uri): AttachmentRef? {
        return runCatching {
            val id = NoteRepository.newId("img")
            val fileName = "img_${System.currentTimeMillis()}.jpg"
            val dest = File(attachmentsDir(context), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            AttachmentRef(
                id = id,
                type = AttachmentType.IMAGE,
                localPath = dest.absolutePath,
                fileName = fileName,
                mimeType = "image/jpeg"
            )
        }.getOrNull()
    }

    fun importCameraFile(context: Context, tempFile: File): AttachmentRef? {
        if (!tempFile.exists() || tempFile.length() == 0L) return null
        val id = NoteRepository.newId("cam")
        val fileName = "photo_${System.currentTimeMillis()}.jpg"
        val dest = File(attachmentsDir(context), fileName)
        tempFile.copyTo(dest, overwrite = true)
        tempFile.delete()
        return AttachmentRef(
            id = id,
            type = AttachmentType.IMAGE,
            localPath = dest.absolutePath,
            fileName = fileName,
            mimeType = "image/jpeg"
        )
    }

    fun saveDrawingBitmap(context: Context, bitmap: Bitmap): AttachmentRef {
        val id = NoteRepository.newId("drw")
        val fileName = "drawing_${System.currentTimeMillis()}.png"
        val dest = File(attachmentsDir(context), fileName)
        FileOutputStream(dest).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return AttachmentRef(
            id = id,
            type = AttachmentType.DRAWING,
            localPath = dest.absolutePath,
            fileName = fileName,
            mimeType = "image/png"
        )
    }

    fun createAudioFile(context: Context): File {
        val fileName = "voice_${System.currentTimeMillis()}.m4a"
        return File(attachmentsDir(context), fileName)
    }
}

class VoiceMemoController {
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var activeFile: File? = null
    private var startedAt: Long = 0L

    fun startRecording(context: Context): File? {
        stopRecording()
        val file = MediaHelper.createAudioFile(context)
        return try {
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(96000)
                setAudioSamplingRate(44100)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            activeFile = file
            startedAt = System.currentTimeMillis()
            file
        } catch (_: Exception) {
            runCatching { file.delete() }
            recorder = null
            null
        }
    }

    fun stopRecording(): AttachmentRef? {
        val rec = recorder ?: return null
        val file = activeFile
        val duration = (System.currentTimeMillis() - startedAt).coerceAtLeast(500L)
        return try {
            rec.stop()
            rec.release()
            recorder = null
            activeFile = null
            if (file != null && file.exists() && file.length() > 0L) {
                AttachmentRef(
                    id = NoteRepository.newId("aud"),
                    type = AttachmentType.AUDIO,
                    localPath = file.absolutePath,
                    fileName = file.name,
                    mimeType = "audio/mp4",
                    durationMs = duration
                )
            } else null
        } catch (_: Exception) {
            runCatching { rec.release() }
            recorder = null
            activeFile = null
            null
        }
    }

    fun playAudio(path: String, onComplete: () -> Unit) {
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(path)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                start()
            }
            player = mp
        }
    }

    fun stopPlayback() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
    }

    fun releaseAll() {
        stopRecording()
        stopPlayback()
    }
}
