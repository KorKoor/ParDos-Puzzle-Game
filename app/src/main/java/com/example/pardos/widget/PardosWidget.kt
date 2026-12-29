package com.korkoor.pardos.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.widget.RemoteViews
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.korkoor.pardos.MainActivity
import com.korkoor.pardos.R
import com.korkoor.pardos.data.local.ProfileManager
import com.korkoor.pardos.ui.art.ArtLibrary

/** Widget de la pantalla de inicio: la racha a la vista y un toque para jugar. */
class PardosWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val streak = ProfileManager(context).getProfile().currentStreak
        val views = RemoteViews(context.packageName, R.layout.widget_pardos)
        com.korkoor.pardos.i18n.I18n.init(context)
        views.setTextViewText(R.id.widget_streak, com.korkoor.pardos.i18n.tr(if (streak == 1) "1 día de racha" else "$streak días de racha"))
        views.setTextViewText(R.id.widget_hint, com.korkoor.pardos.i18n.tr(if (streak > 0) "Juega hoy para no perderla" else "Empieza tu racha hoy"))
        flame(context)?.let { views.setImageViewBitmap(R.id.widget_icon, it) }
        views.setOnClickPendingIntent(
            R.id.widget_root,
            PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )
        ids.forEach { manager.updateAppWidget(it, views) }
    }

    /** La llama ilustrada del juego, pintada en una imagen (un widget no puede dibujar con Compose). */
    private fun flame(context: Context): Bitmap? = runCatching {
        ArtLibrary.load(context)
        val art = ArtLibrary.get("cozy.flame") ?: return null
        val side = 144
        val image = ImageBitmap(side, side)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side.toFloat(), side.toFloat())) { art.draw(this) }
        image.asAndroidBitmap()
    }.getOrNull()

    companion object {
        /** Pone al día los widgets colocados (al salir de la app, cuando la racha puede haber cambiado). */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, PardosWidget::class.java))
            if (ids.isNotEmpty()) PardosWidget().onUpdate(context, manager, ids)
        }
    }
}
