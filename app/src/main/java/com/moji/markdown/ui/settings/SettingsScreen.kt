package com.moji.markdown.ui.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moji.markdown.settings.ThemeMode
import com.moji.markdown.ui.MainViewModel
import com.moji.markdown.ui.components.MojiBottomBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: MainViewModel, onNavigate: (String) -> Unit) {
    val mode by viewModel.themeMode.collectAsState()
    val documents by viewModel.documents.collectAsState()
    Scaffold(
        topBar = { TopAppBar(title = { Text("设置") }) },
        bottomBar = { MojiBottomBar("settings", onNavigate) },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Text("外观", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Row {
                    ThemeMode.entries.forEach { theme ->
                        FilterChip(
                            selected = mode == theme,
                            onClick = { viewModel.setTheme(theme) },
                            label = {
                                Text(
                                    when (theme) {
                                        ThemeMode.SYSTEM -> "跟随系统"
                                        ThemeMode.LIGHT -> "浅色"
                                        ThemeMode.DARK -> "深色"
                                    },
                                )
                            },
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text("存储与隐私", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp)) {
                        Text("本地优先")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${documents.size} 篇文档已建立索引。内部 Markdown 文件保存在应用文档区，外部文件通过系统 SAF 授权访问。无需账号，不执行高频后台轮询。",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
                Text("关于", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("墨记 1.0 · CommonMark + 约定 GFM", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
