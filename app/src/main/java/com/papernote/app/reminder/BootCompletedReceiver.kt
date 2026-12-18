package com.papernote.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.papernote.app.data.local.NoteDao
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootEntryPoint {
        fun noteDao(): NoteDao
        fun reminderScheduler(): ReminderScheduler
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            BootEntryPoint::class.java
        )
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                val upcoming = entryPoint.noteDao().getUpcomingReminders(now)
                for (note in upcoming) {
                    val trigger = note.reminderAt ?: continue
                    entryPoint.reminderScheduler().scheduleReminder(
                        noteId = note.id,
                        title = note.title,
                        preview = note.content.take(120),
                        triggerAtMillis = trigger
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
