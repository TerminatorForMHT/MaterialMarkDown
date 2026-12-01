package com.moji.markdown.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.moji.markdown.MojiApplication
import com.moji.markdown.R
import com.moji.markdown.data.DocumentEntity
import kotlinx.coroutines.CancellationException

private val COMPACT_SIZE = DpSize(110.dp, 110.dp)
private val CONTINUE_SIZE = DpSize(250.dp, 110.dp)
private val RECENT_SIZE = DpSize(250.dp, 250.dp)

class MojiWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, CONTINUE_SIZE, RECENT_SIZE),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = (context.applicationContext as MojiApplication).container.repository
        val documents = try {
            repository.recentDocuments(limit = 3)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyList()
        }

        provideContent {
            GlanceTheme {
                val size = LocalSize.current
                when {
                    size.width < 250.dp -> QuickCapture(context)
                    size.height < 250.dp -> ContinueEditing(context, documents.firstOrNull())
                    else -> RecentDocuments(context, documents)
                }
            }
        }
    }
}

@Composable
private fun QuickCapture(context: Context) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(launchActivity(context, WidgetIntents.ACTION_NEW)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_flower),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.primaryContainer),
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "+",
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = "快速记录",
                maxLines = 2,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimaryContainer,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
            )
        }
    }
}

@Composable
private fun ContinueEditing(context: Context, document: DocumentEntity?) {
    val destination = if (document == null) {
        launchActivity(context, WidgetIntents.ACTION_NEW)
    } else {
        launchActivity(context, WidgetIntents.ACTION_EDIT, document.id)
    }
    val title = document?.title?.takeIf { it.isNotBlank() }
        ?: document?.fileName
        ?: "新建第一篇文档"
    val details = document?.let { "${it.wordCount} 字 · ${it.fileName}" }
        ?: "轻点创建 Markdown 文档"

    Box(
        modifier = GlanceModifier.fillMaxSize().clickable(destination),
        contentAlignment = Alignment.CenterStart,
    ) {
        Image(
            provider = ImageProvider(R.drawable.widget_capsule),
            contentDescription = null,
            modifier = GlanceModifier.size(width = 200.dp, height = 110.dp),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.secondaryContainer),
        )
        Box(
            modifier = GlanceModifier.fillMaxSize(),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                modifier = GlanceModifier.size(110.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.widget_flower),
                    contentDescription = null,
                    modifier = GlanceModifier.fillMaxSize(),
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primaryContainer),
                )
                Text(
                    text = "→",
                    style = TextStyle(
                        color = GlanceTheme.colors.onPrimaryContainer,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 82.dp),
        ) {
            Text(
                text = if (document == null) "快速记录" else "继续编辑",
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 12.sp,
                ),
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = title,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.height(3.dp))
            Text(
                text = details,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 11.sp,
                ),
            )
        }
    }
}

@Composable
private fun RecentDocuments(context: Context, documents: List<DocumentEntity>) {
    Box(modifier = GlanceModifier.fillMaxSize()) {
        Image(
            provider = ImageProvider(R.drawable.widget_freeform_background),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(GlanceTheme.colors.surfaceVariant),
        )
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "最近文档",
                    modifier = GlanceModifier.defaultWeight(),
                    maxLines = 1,
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Box(
                    modifier = GlanceModifier
                        .size(48.dp)
                        .background(GlanceTheme.colors.primary)
                        .cornerRadius(24.dp)
                        .clickable(launchActivity(context, WidgetIntents.ACTION_NEW)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "+",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimary,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        ),
                    )
                }
            }

            Column(modifier = GlanceModifier.fillMaxWidth().defaultWeight()) {
                if (documents.isEmpty()) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .clickable(launchActivity(context, WidgetIntents.ACTION_NEW)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "还没有最近文档",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = GlanceModifier.height(4.dp))
                        Text(
                            text = "轻点新建",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 12.sp,
                            ),
                        )
                    }
                } else {
                    documents.forEach { document ->
                        DocumentRow(context, document)
                    }
                }
            }

            Box(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clickable(launchActivity(context, WidgetIntents.ACTION_LIBRARY)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "查看全部  →",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                )
            }
        }
    }
}

@Composable
private fun DocumentRow(context: Context, document: DocumentEntity) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(48.dp)
            .background(GlanceTheme.colors.surface)
            .cornerRadius(16.dp)
            .clickable(launchActivity(context, WidgetIntents.ACTION_READ, document.id))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = document.title.ifBlank { document.fileName },
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = "${document.wordCount} 字",
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 11.sp,
                ),
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Text(
            text = "›",
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}

private fun launchActivity(
    context: Context,
    action: String,
    documentId: Long? = null,
) = actionStartActivity(
    intent = WidgetIntents.activityIntent(context, action, documentId),
)
