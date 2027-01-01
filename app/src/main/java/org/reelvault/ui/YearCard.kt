package org.reelvault.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.time.ZoneId
import org.reelvault.data.Title
import org.reelvault.data.WatchLog
import org.reelvault.data.YearSummary
import org.reelvault.data.summarizeYear

private const val YEAR = 2026

private fun lines(s: YearSummary): List<String> = buildList {
    add("Titles: ${s.titles}")
    add("Episodes logged: ${s.episodes}")
    add("Movies finished: ${s.movies}")
    add("Games finished: ${s.games}")
    add("Books finished: ${s.books}")
    add("Busiest month: ${s.busiestMonth}")
    if (s.top.isNotEmpty()) add("Top rated:")
    s.top.forEach { add("${it.rating}/10  ${it.name.take(30)}") }
}

// Draws the summary on a picture and opens the system share sheet.
private fun share(context: Context, text: List<String>) {
    val bitmap = Bitmap.createBitmap(1080, 1350, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(0xFF121212.toInt())
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFE8B84B.toInt()
        textSize = 80f
        typeface = Typeface.DEFAULT_BOLD
    }
    canvas.drawText("Your $YEAR", 80f, 160f, paint)
    paint.color = 0xFFFFFFFF.toInt()
    paint.textSize = 46f
    paint.typeface = Typeface.DEFAULT
    text.forEachIndexed { i, line -> canvas.drawText(line, 80f, 300f + i * 88f, paint) }
    paint.color = 0xFF999999.toInt()
    paint.textSize = 36f
    canvas.drawText("Reelvault", 80f, 1290f, paint)

    val dir = File(context.cacheDir, "share").apply { mkdirs() }
    val file = File(dir, "year_$YEAR.png")
    file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri("", uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, null))
}

@Composable
fun YearCard(titles: List<Title>, logs: List<WatchLog>) {
    val context = LocalContext.current
    val summary = remember(titles, logs) { summarizeYear(titles, logs, YEAR, ZoneId.systemDefault()) }
    if (summary.titles == 0) return

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Your $YEAR", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            lines(summary).forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Button(onClick = { share(context, lines(summary)) }) { Text("Share as image") }
        }
    }
}
