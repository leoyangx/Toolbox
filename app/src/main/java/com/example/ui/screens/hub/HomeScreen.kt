package com.example.ui.screens.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.RssFeed
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ToolCategory
import com.example.model.ToolId
import com.example.model.ToolSpec
import com.example.model.ToolboxCatalog
import androidx.compose.ui.graphics.Color
import com.example.service.BackgroundMediaController
import com.example.ui.components.BentoCategoryTile
import com.example.ui.components.EfficiencyToolRowItem
import com.example.ui.components.FeaturedSpotlightCarousel
import com.example.ui.components.FeaturedSpotlightSlide
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentRose
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.viewmodel.ToolboxUiState
import com.leoyangx.toolbox.R

@Composable
fun HomeScreen(
    uiState: ToolboxUiState,
    onSearchQueryChange: (String) -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleFavorite: (ToolSpec) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaState by BackgroundMediaController.state.collectAsStateWithLifecycle()

    val query = uiState.searchQuery.trim()
    val isFiltering = query.isNotEmpty()

    fun matchesQuery(tool: ToolSpec): Boolean =
        tool.title.contains(query, ignoreCase = true) ||
            tool.subtitle.contains(query, ignoreCase = true)

    val filteredEfficiency = if (isFiltering) ToolboxCatalog.efficiencyTools.filter(::matchesQuery) else emptyList()
    val filteredLife = if (isFiltering) ToolboxCatalog.lifeTools.filter(::matchesQuery) else emptyList()
    val filteredQuick = if (isFiltering) ToolboxCatalog.quickTools.filter(::matchesQuery) else emptyList()
    val filteredGames = if (isFiltering) ToolboxCatalog.gameTools.filter(::matchesQuery) else emptyList()
    val filteredOnline = if (isFiltering) ToolboxCatalog.onlineTools.filter(::matchesQuery) else emptyList()

    val recentHighlights = remember(uiState.recentKeys) {
        uiState.recentTools.take(6)
    }
    val starterTools = remember {
        listOfNotNull(
            ToolboxCatalog.findByKey(ToolId.CALCULATOR.key),
            ToolboxCatalog.findByKey(ToolId.TODO_LIST.key),
            ToolboxCatalog.findByKey(ToolId.POMODORO.key),
            ToolboxCatalog.findByKey(ToolId.DAYS_COUNTER.key)
        )
    }
    val spotlightSlides = remember {
        listOfNotNull(
            ToolboxCatalog.findByKey(ToolId.ONLINE_MUSIC_SEARCH.key)?.let {
                FeaturedSpotlightSlide(
                    tool = it,
                    title = "音乐与全球电台",
                    subtitle = "黑胶沉浸 · 同步歌词 · 均衡器 · 全球频道",
                    badgeLabel = "特色精选",
                    icon = Icons.Rounded.MusicNote,
                    primaryColor = Color(0xFF2B3278),
                    accentColor = Color(0xFF8B5CF6),
                    isLiveAudio = true
                )
            },
            ToolboxCatalog.findByKey(ToolId.ONLINE_DICT_WIKI.key)?.let {
                FeaturedSpotlightSlide(
                    tool = it,
                    title = "词典与百科",
                    subtitle = "多语即时互译 · 维基速查 · 语音朗读",
                    badgeLabel = "高效速查",
                    icon = Icons.Rounded.Translate,
                    primaryColor = Color(0xFF1E3A8A),
                    accentColor = Color(0xFF4F46E5)
                )
            },
            ToolboxCatalog.findByKey(ToolId.DAYS_COUNTER.key)?.let {
                FeaturedSpotlightSlide(
                    tool = it,
                    title = "数日子",
                    subtitle = "纪念日倒数 · 周期提醒 · 桌面微件",
                    badgeLabel = "生活常备",
                    icon = Icons.Rounded.Event,
                    primaryColor = Color(0xFF881337),
                    accentColor = Color(0xFFE11D48)
                )
            },
            ToolboxCatalog.findByKey(ToolId.LED_MARQUEE.key)?.let {
                FeaturedSpotlightSlide(
                    tool = it,
                    title = "手持弹幕",
                    subtitle = "滚动大字应援 · 全屏炫彩 · 离线即用",
                    badgeLabel = "氛围神器",
                    icon = Icons.Rounded.Subtitles,
                    primaryColor = Color(0xFF78350F),
                    accentColor = Color(0xFFF59E0B)
                )
            },
            ToolboxCatalog.findByKey(ToolId.ONLINE_RSS_READER.key)?.let {
                FeaturedSpotlightSlide(
                    tool = it,
                    title = "RSS 订阅",
                    subtitle = "纯净阅读 · 自定义博客源 · 科技资讯",
                    badgeLabel = "深度阅读",
                    icon = Icons.Rounded.RssFeed,
                    primaryColor = Color(0xFF7C2D12),
                    accentColor = Color(0xFFEA580C)
                )
            },
            ToolboxCatalog.findByKey(ToolId.GAME_DINO_RUN.key)?.let {
                FeaturedSpotlightSlide(
                    tool = it,
                    title = "袋鼠酷跑",
                    subtitle = "单手跳跃解压 · 物理手感 · 自动存分",
                    badgeLabel = "离线街机",
                    icon = Icons.Rounded.DirectionsRun,
                    primaryColor = Color(0xFF064E3B),
                    accentColor = Color(0xFF10B981)
                )
            }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            val searchColumns = if (maxWidth >= 700.dp) 3 else 2

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "离线优先 · ${ToolboxCatalog.offlineTools.size - ToolboxCatalog.gameTools.size} 项工具与 ${ToolboxCatalog.gameTools.size} 款小游戏",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = stringResource(R.string.cd_settings),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Quick Search
                item {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.search_placeholder),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onSearchQueryChange("") },
                                    modifier = Modifier.testTag("clear_search_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清除搜索"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_search_input")
                    )
                }

                if (!isFiltering) {
                    // Highlighted Recent Usage strip
                    val stripTools = if (recentHighlights.isNotEmpty()) recentHighlights else starterTools
                    val stripTitle = if (recentHighlights.isNotEmpty()) "最近使用" else "常用推荐"
                    if (stripTools.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_recent_section"),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.History,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(
                                                text = stripTitle,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Text(
                                            text = if (recentHighlights.isNotEmpty()) "一键直达" else "高频离线",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(stripTools, key = { "home_recent_${it.id.key}" }) { tool ->
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { onOpenTool(tool) }
                                                    .testTag("home_recent_${tool.id.key}"),
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .height(48.dp)
                                                        .padding(horizontal = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = tool.icon,
                                                        contentDescription = null,
                                                        tint = tool.tintColor,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = tool.title,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Featured Spotlight Auto-Carousel (compact single wide card to free first-screen space)
                    item {
                        SectionHeader(title = "精选特色", hint = "左右滑动探索")
                    }

                    item {
                        FeaturedSpotlightCarousel(
                            slides = spotlightSlides,
                            mediaState = mediaState,
                            onOpenTool = onOpenTool,
                            onToggleAudioPlayPause = { BackgroundMediaController.togglePlayPause(context) },
                            hapticEnabled = uiState.hapticEnabled
                        )
                    }

                    // 2x2 Expressive Bento Category Grid
                    item {
                        Spacer(modifier = Modifier.height(2.dp))
                        SectionHeader(title = "离线工坊", hint = "零网络 · 随时可用")
                    }

                    item {
                        val playedGamesCount = ToolboxCatalog.gameTools.count { it.id.key in uiState.gameHighScores }
                        val gameSecondBadge = if (playedGamesCount > 0) "已创 $playedGamesCount 纪录" else "离线"

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_efficiency),
                                    subtitle = "计算、专注、待办与文档",
                                    badges = listOf("${ToolboxCatalog.efficiencyTools.size} 项", "离线"),
                                    previewChips = listOf("计算器+", "番茄专注", "待办"),
                                    accentColor = BrandIndigo,
                                    icon = Icons.Rounded.AutoAwesome,
                                    onClick = { onOpenCategory(ToolCategory.EFFICIENCY) },
                                    testTag = "category_card_efficiency",
                                    modifier = Modifier.weight(1f)
                                )
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_life),
                                    subtitle = "纪念日、理财与传感器",
                                    badges = listOf("${ToolboxCatalog.lifeTools.size} 项", "离线"),
                                    previewChips = listOf("数日子", "房贷", "呼吸"),
                                    accentColor = AccentRose,
                                    icon = Icons.Rounded.Weekend,
                                    onClick = { onOpenCategory(ToolCategory.LIFE) },
                                    testTag = "category_card_life",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_tools),
                                    subtitle = "二维码、密码与日期",
                                    badges = listOf("${ToolboxCatalog.quickTools.size} 项", "离线"),
                                    previewChips = listOf("二维码", "计数器", "密码"),
                                    accentColor = AccentViolet,
                                    icon = Icons.Rounded.Build,
                                    onClick = { onOpenCategory(ToolCategory.QUICK_TOOLS) },
                                    testTag = "category_card_tools",
                                    modifier = Modifier.weight(1f)
                                )
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_games),
                                    subtitle = "街机益智 · 自动存分",
                                    badges = listOf("${ToolboxCatalog.gameTools.size} 款", gameSecondBadge),
                                    previewChips = listOf("袋鼠酷跑", "2048", "扫雷"),
                                    accentColor = AccentEmerald,
                                    icon = Icons.Rounded.SportsEsports,
                                    onClick = { onOpenCategory(ToolCategory.GAMES) },
                                    testTag = "category_card_games",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    // Instant cross-category search / filter results
                    if (filteredEfficiency.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_efficiency), hint = "${filteredEfficiency.size} 项") }
                        val rows = filteredEfficiency.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredLife.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_life), hint = "${filteredLife.size} 项") }
                        val rows = filteredLife.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredQuick.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_tools), hint = "${filteredQuick.size} 项") }
                        val rows = filteredQuick.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredGames.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_games), hint = "${filteredGames.size} 项") }
                        val rows = filteredGames.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredOnline.isNotEmpty()) {
                        item { SectionHeader(title = stringResource(R.string.section_online), hint = "${filteredOnline.size} 项") }
                        val rows = filteredOnline.chunked(searchColumns)
                        items(rows.size) { rowIndex ->
                            ToolSearchRow(
                                rowItems = rows[rowIndex],
                                totalCols = searchColumns,
                                uiState = uiState,
                                onOpenTool = onOpenTool,
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }

                    if (filteredEfficiency.isEmpty() && filteredLife.isEmpty() && filteredQuick.isEmpty() && filteredGames.isEmpty() && filteredOnline.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text(
                                        text = "未找到“$query”相关工具或游戏",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "试试搜索“计算”、“音乐”、“词典”或“扫雷”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolSearchRow(
    rowItems: List<ToolSpec>,
    totalCols: Int,
    uiState: ToolboxUiState,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleFavorite: (ToolSpec) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rowItems.forEach { tool ->
            EfficiencyToolRowItem(
                tool = tool,
                isFavorite = tool.id.key in uiState.favoriteKeys,
                hapticEnabled = uiState.hapticEnabled,
                onClick = { onOpenTool(tool) },
                onLongClick = { onToggleFavorite(tool) },
                modifier = Modifier.weight(1f)
            )
        }
        repeat(totalCols - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    hint: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
