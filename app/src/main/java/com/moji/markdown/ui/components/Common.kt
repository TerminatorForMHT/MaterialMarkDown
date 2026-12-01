package com.moji.markdown.ui.components

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moji.markdown.data.DocumentEntity
import com.moji.markdown.ui.adaptive.LocalWindowLayout

@Composable
fun MojiBottomBar(current: String, onNavigate: (String) -> Unit) {
    // 平板/横屏使用左侧导航栏，底部导航不再渲染
    if (LocalWindowLayout.current.usesNavigationRail) return
    NavigationBar {
        NavigationBarItem(
            selected = current == "library",
            onClick = { onNavigate("library") },
            icon = { Icon(Icons.Outlined.Article, null) },
            label = { Text("文档") },
        )
        NavigationBarItem(
            selected = current == "favorites",
            onClick = { onNavigate("favorites") },
            icon = { Icon(Icons.Outlined.StarBorder, null) },
            label = { Text("收藏") },
        )
        NavigationBarItem(
            selected = current == "settings",
            onClick = { onNavigate("settings") },
            icon = { Icon(Icons.Outlined.Settings, null) },
            label = { Text("设置") },
        )
    }
}

@Composable
fun MojiNavigationRail(current: String, onNavigate: (String) -> Unit) {
    NavigationRail(
        header = {
            Box(
                modifier = Modifier
                    .padding(top = 16.dp, bottom = 12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Description,
                    contentDescription = "墨记",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
    ) {
        RailItem("library", "文档", Icons.Outlined.Article, current, onNavigate)
        RailItem("favorites", "收藏", Icons.Outlined.StarBorder, current, onNavigate)
        Spacer(Modifier.weight(1f))
        RailItem("settings", "设置", Icons.Outlined.Settings, current, onNavigate)
    }
}

@Composable
private fun RailItem(
    route: String,
    label: String,
    icon: ImageVector,
    current: String,
    onNavigate: (String) -> Unit,
) {
    NavigationRailItem(
        selected = current == route,
        onClick = { onNavigate(route) },
        icon = { Icon(icon, contentDescription = null) },
        label = { Text(label) },
    )
}

/** 双栏布局下的详情占位页。 */
@Composable
fun EmptyDetailPane(onCreate: () -> Unit, onSearch: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            Icons.Outlined.AutoStories,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(18.dp))
        Text("选择一篇文档开始阅读", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "左侧是文档库，选中文档后在这里阅读与编辑。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(22.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onCreate) { Text("新建文档") }
            OutlinedButton(onClick = onSearch) {
                Icon(Icons.Outlined.Search, null, Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("搜索")
            }
        }
    }
}

@Composable
fun DocumentCard(
    document: DocumentEntity,
    onClick: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    showMore: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = if (highlighted) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = if (highlighted) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Outlined.Description,
                contentDescription = null,
                tint = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f).padding(horizontal = 13.dp)) {
                Text(
                    document.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "${relativeTime(document.updatedAt)} · ${document.wordCount} 字",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (document.sourceUri != null) {
                    Text(
                        "外部文档 · SAF",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (document.favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (document.favorite) "取消收藏" else "收藏",
                    tint = if (document.favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showMore) {
                Box {
                    IconButton(onClick = { expanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "更多操作")
                    }
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(
                            text = { Text("重命名") },
                            leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) },
                            onClick = { expanded = false; onRename() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (document.sourceUri == null) "删除" else "从列表移除") },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                            onClick = { expanded = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentList(
    documents: List<DocumentEntity>,
    contentPadding: PaddingValues,
    onOpen: (Long) -> Unit,
    onFavorite: (Long) -> Unit,
    onRename: (DocumentEntity) -> Unit,
    onDelete: (DocumentEntity) -> Unit,
    showMore: Boolean = true,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(documents, key = { it.id }) { document ->
            DocumentCard(
                document = document,
                onClick = { onOpen(document.id) },
                onFavorite = { onFavorite(document.id) },
                onRename = { onRename(document) },
                onDelete = { onDelete(document) },
                showMore = showMore,
            )
        }
    }
}

@Composable
fun EmptyDocuments(onCreate: () -> Unit, onOpen: () -> Unit, favoritesOnly: Boolean = false) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.NoteAdd, null, modifier = Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(18.dp))
        Text(if (favoritesOnly) "还没有收藏文档" else "写下第一篇 Markdown", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            if (favoritesOnly) "在文档卡上点亮星标，即可快速找到内容。" else "内容只保存在本机，无需登录，离线也能完整使用。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(22.dp))
        if (!favoritesOnly) {
            Button(onClick = onCreate) { Text("新建文档") }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = onOpen) {
                Icon(Icons.Outlined.UploadFile, null)
                Spacer(Modifier.size(8.dp))
                Text("打开已有文件")
            }
        }
    }
}

fun relativeTime(timestamp: Long): String = DateUtils.getRelativeTimeSpanString(
    timestamp,
    System.currentTimeMillis(),
    DateUtils.MINUTE_IN_MILLIS,
).toString()
