package com.korkoor.pardos.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.korkoor.pardos.data.local.SettingsManager
import java.util.Calendar
import java.util.concurrent.TimeUnit

/** Un solo aviso al dar las doce del 31 de diciembre (hora del teléfono). Fuera de esos días no programa nada. */
object NewYearMidnight {
    fun schedule(context: Context) {
        if (!SettingsManager(context).notificationsEnabled.value) return
        val now = Calendar.getInstance()
        if (now.get(Calendar.MONTH) != Calendar.DECEMBER || now.get(Calendar.DAY_OF_MONTH) < 20) return
        val year = now.get(Calendar.YEAR) + 1
        val midnight = Calendar.getInstance().apply { clear(); set(year, Calendar.JANUARY, 1, 0, 0) }
        val request = OneTimeWorkRequestBuilder<ZenNotificationWorker>()
            .setInitialDelay(midnight.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
            .setInputData(
                workDataOf(
                    "title" to "¡Feliz $year!",
                    "message" to "Tu regalo y las 12 campanadas te esperan en ParDos.",
                    "id" to 2027,
                    "key" to "newyear"
                )
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("newyear_midnight", ExistingWorkPolicy.REPLACE, request)
    }
}
