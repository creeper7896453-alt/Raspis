package com.gorilla.lessons

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId

// ---------- Конфиг ----------
private val SMALL = DpSize(110.dp, 110.dp)
private val MEDIUM = DpSize(250.dp, 110.dp)
private val GOLD = Color(0xFFFFD479)
private val WHITE = Color.White
private val WHITE_DIM = Color(0xBFFFFFFF)
private val GLASS = Color(0x24FFFFFF)
private val GLASS_STRONG = Color(0x33FFFFFF)

private fun ts(size: Int, weight: FontWeight = FontWeight.Medium, color: Color = WHITE) =
    TextStyle(color = ColorProvider(color), fontSize = size.sp, fontWeight = weight)

private fun gradientBitmap(t: Theme, w: Int, h: Int): Bitmap {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), t.c1.toInt(), t.c2.toInt(), Shader.TileMode.CLAMP)
    Canvas(bmp).drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), 56f, 56f, p)
    return bmp
}

// ---------- Виджет ----------
class LessonWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content() }
    }
}

@Composable
private fun Content() {
    val now = LocalDateTime.now()
    val all = buildLessons(now)
    val current = all.firstOrNull { it.start <= now && now < it.end }
    val next = all.firstOrNull { it.start > now }
    val medium = LocalSize.current.width >= 200.dp
    val th = next?.let { theme(it.name) } ?: DEFAULT_THEME

    Box(GlanceModifier.fillMaxSize().clickable(actionRunCallback<RefreshAction>())) {
        Image(
            provider = ImageProvider(gradientBitmap(th, if (medium) 720 else 360, 360)),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds,
        )
        when {
            next == null -> Column(
                GlanceModifier.fillMaxSize().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Уроков больше нет 🎉", style = ts(20, FontWeight.Bold))
                Text("Отдыхай!", style = ts(13, FontWeight.Medium, WHITE_DIM))
            }
            medium -> MediumLayout(next, current, all, now)
            else -> SmallLayout(next, current, all, now)
        }
    }
}

@Composable
private fun Badge(emoji: String, size: Int, font: Int) {
    Box(
        GlanceModifier.size(size.dp).background(ColorProvider(GLASS_STRONG)).cornerRadius((size * 0.3f).dp),
        contentAlignment = Alignment.Center,
    ) { Text(emoji, style = TextStyle(fontSize = font.sp)) }
}

@Composable
private fun Chip(text: String) {
    Box(
        GlanceModifier.background(ColorProvider(Color(0x38000000))).cornerRadius(7.dp)
            .padding(start = 7.dp, top = 2.dp, end = 7.dp, bottom = 2.dp),
    ) { Text(text, style = ts(11, FontWeight.Bold), maxLines = 1) }
}

@Composable
private fun Dots(day: List<Lesson>, now: LocalDateTime, next: Lesson, h: Int) {
    val active = (h * 3.5f)
    Row(verticalAlignment = Alignment.CenterVertically) {
        day.forEach { l ->
            val cur = l.start <= now && now < l.end
            val done = l.end <= now
            if (cur) {
                val frac = Duration.between(l.start, now).toMillis().toFloat() /
                    Duration.between(l.start, l.end).toMillis().toFloat()
                Box(GlanceModifier.size(width = active.dp, height = h.dp)
                    .background(ColorProvider(GLASS_STRONG)).cornerRadius((h / 2f).dp)) {
                    Box(GlanceModifier.size(width = maxOf(h.toFloat(), active * frac).dp, height = h.dp)
                        .background(ColorProvider(GOLD)).cornerRadius((h / 2f).dp)) {}
                }
            } else {
                val isNext = l.start == next.start
                val c = when {
                    done -> Color(0xE6FFFFFF)
                    isNext -> Color(0xA6FFFFFF)
                    else -> Color(0x47FFFFFF)
                }
                Box(GlanceModifier.size(h.dp).background(ColorProvider(c)).cornerRadius((h / 2f).dp)) {}
            }
            Spacer(GlanceModifier.width(4.dp))
        }
    }
}

@Composable
private fun SmallLayout(next: Lesson, current: Lesson?, all: List<Lesson>, now: LocalDateTime) {
    val th = theme(next.name)
    Column(GlanceModifier.fillMaxSize().padding(12.dp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Badge(th.e, 34, 20)
            Spacer(GlanceModifier.defaultWeight())
            Text(whenLabel(next, now), style = ts(11, FontWeight.Medium, GOLD), maxLines = 1)
        }
        Spacer(GlanceModifier.height(8.dp))
        Text(next.name, style = ts(16, FontWeight.Bold), maxLines = 2)
        Text("${fmt(next.start)} – ${fmt(next.end)}", style = ts(15, FontWeight.Bold))
        Spacer(GlanceModifier.height(4.dp))
        Chip(roomLabel(next.room))
        Spacer(GlanceModifier.defaultWeight())
        Dots(all.filter { it.offset == if (current != null) 0 else next.offset }, now, next, 6)
    }
}

@Composable
private fun MediumLayout(next: Lesson, current: Lesson?, all: List<Lesson>, now: LocalDateTime) {
    val th = theme(next.name)
    Row(GlanceModifier.fillMaxSize().padding(start = 16.dp, top = 14.dp, end = 14.dp, bottom = 14.dp)) {
        // левая часть
        Column(GlanceModifier.defaultWeight().fillMaxHeight()) {
            Text("СЛЕДУЮЩИЙ УРОК", style = ts(9, FontWeight.Bold, WHITE_DIM))
            Spacer(GlanceModifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge(th.e, 46, 26)
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    Text(next.name, style = ts(17, FontWeight.Bold), maxLines = 2)
                    Spacer(GlanceModifier.height(3.dp))
                    Chip(roomLabel(next.room))
                }
            }
            Spacer(GlanceModifier.height(8.dp))
            Text("${fmt(next.start)} – ${fmt(next.end)}", style = ts(24, FontWeight.Bold), maxLines = 1)
            Text(whenLabel(next, now), style = ts(12, FontWeight.Medium, GOLD))
            Spacer(GlanceModifier.defaultWeight())
            Dots(all.filter { it.offset == if (current != null) 0 else next.offset }, now, next, 7)
        }
        Spacer(GlanceModifier.width(10.dp))
        // правая панель
        Column(
            GlanceModifier.width(108.dp).fillMaxHeight()
                .background(ColorProvider(GLASS)).cornerRadius(16.dp)
                .padding(start = 10.dp, top = 10.dp, end = 8.dp, bottom = 10.dp),
        ) {
            if (current != null) {
                Text("● СЕЙЧАС", style = ts(9, FontWeight.Bold, GOLD))
                Spacer(GlanceModifier.height(3.dp))
                PanelRow(current, true)
            }
            // показываем все оставшиеся уроки дня; если виджет низкий, лишнее просто обрежется
            val later = all.filter { it.start > next.start && it.offset == next.offset }
                .take(8)
            if (later.isNotEmpty()) {
                Text("ДАЛЬШЕ", style = ts(9, FontWeight.Bold, WHITE_DIM))
                Spacer(GlanceModifier.height(3.dp))
                later.forEach { PanelRow(it, false) }
            } else if (current == null) {
                Text("ПОТОМ", style = ts(9, FontWeight.Bold, WHITE_DIM))
                Spacer(GlanceModifier.height(3.dp))
                Text("Это последний урок на сегодня", style = ts(10, FontWeight.Medium, WHITE_DIM))
            }
        }
    }
}

@Composable
private fun PanelRow(l: Lesson, isCur: Boolean) {
    Column {
        Text("${theme(l.name).e} ${shortName(l.name)}", style = ts(11, FontWeight.Bold), maxLines = 1)
        Text(
            if (isCur) "до ${fmt(l.end)} · ${roomLabel(l.room)}" else "${fmt(l.start)} · ${roomLabel(l.room)}",
            style = ts(10, FontWeight.Medium, if (isCur) GOLD else WHITE_DIM),
            maxLines = 1,
        )
    }
    Spacer(GlanceModifier.height(5.dp))
}

// ---------- Ресивер + будильник на следующий апдейт ----------
class LessonWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LessonWidget()

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TICK) {
            val pending = goAsync()
            CoroutineScope(Dispatchers.Default).launch {
                try { LessonWidget().updateAll(context) } finally { pending.finish() }
            }
        }
        // не перепланируем, если виджетов на экране нет
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(android.content.ComponentName(context, LessonWidgetReceiver::class.java))
        if (ids.isNotEmpty()) {
            scheduleNext(context)
            scheduleBackupRefresh(context)
        }
    }

    private fun scheduleNext(context: Context) {
        val whenMs = nextRefresh(LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(
            context, 0,
            Intent(context, LessonWidgetReceiver::class.java).setAction(ACTION_TICK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenMs, pi)
    }

    companion object { const val ACTION_TICK = "com.gorilla.lessons.TICK" }
}
