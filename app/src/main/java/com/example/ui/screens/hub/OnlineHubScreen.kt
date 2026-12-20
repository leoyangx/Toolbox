package com.example.ui.screens.hub

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lan
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.service.BackgroundMediaController
import com.example.ui.components.BentoCategoryTile
import com.example.ui.components.BentoFeatureCard
import com.example.ui.components.EfficiencyToolRowItem
import com.example.ui.components.LiveAudioHeroCard
import com.example.ui.theme.AccentAmber
import com.example.ui.theme.AccentCoral
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.AccentOrange
import com.example.ui.theme.AccentViolet
import com.example.ui.theme.BrandIndigo
import com.example.viewmodel.ToolboxUiState
import com.leoyangx.toolbox.R

@Composable
fun OnlineHubScreen(
    uiState: ToolboxUiState,
    isOnline: Boolean,
    hasCachedRates: Boolean,
    onRefreshNetwork: () -> Unit,
    onOpenCategory: (ToolCategory) -> Unit,
    onOpenTool: (ToolSpec) -> Unit,
    onToggleFavorite: (ToolSpec) -> Unit,
    onGoOfflineHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaState by BackgroundMediaController.state.collectAsStateWithLifecycle()
    var onlineQuery by rememberSaveable { mutableStateOf("") }
    var showSourceInfo by rememberSaveable { mutableStateOf(false) }
    val musicTool = remember { ToolboxCatalog.findByKey(ToolId.ONLINE_MUSIC_SEARCH.key) }
    val hnTool = remember { ToolboxCatalog.findByKey(ToolId.ONLINE_HACKER_NEWS.key) }
    val currencyTool = remember { ToolboxCatalog.findByKey(ToolId.ONLINE_CURRENCY.key) }

    if (showSourceInfo) {
        OnlineSourcesInfoScreen(
            isOnline = isOnline,
            hasCachedRates = hasCachedRates,
            onBack = { showSourceInfo = false },
            onRetryNetwork = onRefreshNetwork,
            onGoOfflineHome = {
                showSourceInfo = false
                onGoOfflineHome()
            },
            modifier = modifier
        )
        return
    }

    val query = onlineQuery.trim()
    val onlineTools = ToolboxCatalog.onlineTools
    val onlineCategories = listOf(
        ToolCategory.ONLINE_NET,
        ToolCategory.ONLINE_FINANCE_LIFE,
        ToolCategory.ONLINE_KNOWLEDGE,
        ToolCategory.ONLINE_EXPLORE
    )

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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.section_online),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${onlineTools.size} 项免密钥公共接口 · 不影响单机离线使用",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { showSourceInfo = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("online_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "数据源与联网说明",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = onRefreshNetwork,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("online_refresh_status")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "刷新网络状态",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Compact Status Strip
                item {
                    val statusText = when {
                        isOnline -> "可用 · 已连接网络"
                        hasCachedRates -> "暂时不可用 · 汇率可用缓存"
                        else -> "需要联网 · 单机工具不受影响"
                    }
                    val statusColor = when {
                        isOnline -> AccentEmerald
                        hasCachedRates -> AccentAmber
                        else -> AccentCoral
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_status_strip"),
                        shape = RoundedCornerShape(14.dp),
                        color = statusColor.copy(alpha = 0.11f),
                        border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = statusColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!isOnline) {
                                    TextButton(
                                        onClick = onRefreshNetwork,
                                        modifier = Modifier.testTag("online_retry_button")
                                    ) {
                                        Text("重试")
                                    }
                                    TextButton(
                                        onClick = onGoOfflineHome,
                                        modifier = Modifier.testTag("online_go_offline_button")
                                    ) {
                                        Text("去单机")
                                    }
                                } else {
                                    TextButton(
                                        onClick = { showSourceInfo = true },
                                        modifier = Modifier.testTag("online_view_sources_button")
                                    ) {
                                        Text("数据源说明")
                                    }
                                }
                            }
                        }
                    }
                }

                // Online Search Bar
                item {
                    OutlinedTextField(
                        value = onlineQuery,
                        onValueChange = { onlineQuery = it },
                        placeholder = {
                            Text(
                                text = "搜索联网工具",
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
                            if (onlineQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { onlineQuery = "" },
                                    modifier = Modifier.testTag("online_clear_search")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "清除搜索"
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("online_search_input")
                    )
                }

                if (query.isEmpty()) {
                    item {
                        val lifeBadge = when {
                            isOnline -> "可用"
                            hasCachedRates -> "缓存"
                            else -> "联网"
                        }
                        val netBadge = if (isOnline) "可用" else "联网"

                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            // Live Bento Feature Showcase
                            if (musicTool != null) {
                                LiveAudioHeroCard(
                                    mediaState = mediaState,
                                    onOpenPlayer = { onOpenTool(musicTool) },
                                    onTogglePlayPause = { BackgroundMediaController.togglePlayPause(context) },
                                    hapticEnabled = uiState.hapticEnabled
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (hnTool != null) {
                                    BentoFeatureCard(
                                        title = "科技热榜",
                                        subtitle = "Hacker News · 精选",
                                        badgeLabel = if (isOnline) "LIVE" else "联网",
                                        accentColor = AccentOrange,
                                        icon = Icons.Rounded.Newspaper,
                                        onClick = { onOpenTool(hnTool) },
                                        hapticEnabled = uiState.hapticEnabled,
                                        testTag = "online_bento_hn",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (currencyTool != null) {
                                    BentoFeatureCard(
                                        title = "实时汇率",
                                        subtitle = "走势换算 · 多币种",
                                        badgeLabel = when {
                                            isOnline -> "实时"
                                            hasCachedRates -> "已缓存"
                                            else -> "联网"
                                        },
                                        accentColor = AccentEmerald,
                                        icon = Icons.Rounded.CurrencyExchange,
                                        onClick = { onOpenTool(currencyTool) },
                                        hapticEnabled = uiState.hapticEnabled,
                                        testTag = "online_bento_currency",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            OnlineSearchSectionHeader(title = "分类浏览", hint = "免密钥开放接口")

                            // 2x2 Expressive Bento Category Grid
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_online_net),
                                    subtitle = "测速、DoH/WHOIS、SSL",
                                    badges = listOf("${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_NET).size} 项", netBadge),
                                    previewChips = listOf("测速", "HTTP", "SSL"),
                                    accentColor = BrandIndigo,
                                    icon = Icons.Rounded.Lan,
                                    onClick = { onOpenCategory(ToolCategory.ONLINE_NET) },
                                    testTag = "category_card_online_net",
                                    modifier = Modifier.weight(1f)
                                )
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_online_life),
                                    subtitle = "汇率、天气、食品条码",
                                    badges = listOf("${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_FINANCE_LIFE).size} 项", lifeBadge),
                                    previewChips = listOf("汇率", "天气", "条码"),
                                    accentColor = AccentEmerald,
                                    icon = Icons.Rounded.WbSunny,
                                    onClick = { onOpenCategory(ToolCategory.ONLINE_FINANCE_LIFE) },
                                    testTag = "category_card_online_life",
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_online_knowledge),
                                    subtitle = "翻译百科、RSS 与音乐",
                                    badges = listOf("${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_KNOWLEDGE).size} 项", netBadge),
                                    previewChips = listOf("翻译", "RSS", "音乐"),
                                    accentColor = AccentViolet,
                                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                                    onClick = { onOpenCategory(ToolCategory.ONLINE_KNOWLEDGE) },
                                    testTag = "category_card_online_knowledge",
                                    modifier = Modifier.weight(1f)
                                )
                                BentoCategoryTile(
                                    title = stringResource(R.string.section_online_explore),
                                    subtitle = "GitHub、漏洞与热榜",
                                    badges = listOf("${ToolboxCatalog.toolsForCategory(ToolCategory.ONLINE_EXPLORE).size} 项", netBadge),
                                    previewChips = listOf("HN热榜", "GitHub", "地震"),
                                    accentColor = AccentOrange,
                                    icon = Icons.Rounded.Explore,
                                    onClick = { onOpenCategory(ToolCategory.ONLINE_EXPLORE) },
                                    testTag = "category_card_online_explore",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else {
                    var anyMatch = false
                    onlineCategories.forEach { category ->
                        val matches = ToolboxCatalog.toolsForCategory(category).filter {
                            it.title.contains(query, ignoreCase = true) ||
                                it.subtitle.contains(query, ignoreCase = true)
                        }
                        if (matches.isNotEmpty()) {
                            anyMatch = true
                            item(key = "header_${category.key}") {
                                OnlineSearchSectionHeader(
                                    title = category.title,
                                    hint = "${matches.size} 项"
                                )
                            }
                            val rows = matches.chunked(searchColumns)
                            items(rows.size, key = { idx -> "row_${category.key}_$idx" }) { rowIdx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rows[rowIdx].forEach { tool ->
                                        val toolStatus = when {
                                            isOnline -> "可用" to AccentEmerald
                                            tool.id == ToolId.ONLINE_CURRENCY && hasCachedRates -> "有缓存" to AccentAmber
                                            else -> "需要联网" to AccentCoral
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            EfficiencyToolRowItem(
                                                tool = tool,
                                                isFavorite = tool.id.key in uiState.favoriteKeys,
                                                hapticEnabled = uiState.hapticEnabled,
                                                onClick = { onOpenTool(tool) },
                                                onLongClick = { onToggleFavorite(tool) }
                                            )
                                            Text(
                                                text = toolStatus.first,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = toolStatus.second,
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                    repeat(searchColumns - rows[rowIdx].size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    if (!anyMatch) {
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
                                        text = "未找到“$query”相关联网工具",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = "试试搜索“汇率”、“天气”、“RSS”或“热榜”",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OnlineSourcesInfoScreen(
    isOnline: Boolean,
    hasCachedRates: Boolean,
    onBack: () -> Unit,
    onRetryNetwork: () -> Unit,
    onGoOfflineHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val sources = listOf(
        "网络与极客" to "ipwho.is · api.ip.sb · Cloudflare / Google DoH · RDAP",
        "天气与生活" to "Open ER · Frankfurter · Open-Meteo · Nager.Date · Open Food Facts · REST Countries",
        "阅读与百科" to "MyMemory / LibreTranslate · Wikipedia · Hitokoto · OpenLibrary · Crossref · arXiv · Radio Browser · iTunes",
        "开源与探索" to "GitHub Public API · npm / PyPI / Maven · OSV.dev · USGS GeoJSON · Hacker News · WhereTheISSAt · SpaceDevs"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        CenterAlignedTopAppBar(
            title = { Text("数据源与联网说明") },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("online_info_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = AccentCyan
                                )
                                Text(
                                    text = "离线隔离与隐私原则",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                text = "「单机」页全部 46 项工具与小游戏全程零网络依赖；「联网」页仅在您主动点击查询时请求公开免密钥接口，不内置广告或统计追踪 SDK。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (isOnline) "当前状态：已联网，所有免密钥接口可用。"
                                else if (hasCachedRates) "当前状态：离线，实时汇率可查看上次缓存牌价，其余联网工具需恢复网络后重试。"
                                else "当前状态：离线，联网工具暂时不可用，您可以随时切回「单机」继续使用。",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isOnline) AccentEmerald else AccentAmber
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onRetryNetwork) {
                                    Text("重新检测网络")
                                }
                                TextButton(onClick = onGoOfflineHome) {
                                    Text("返回单机模块")
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "免密钥开放数据源",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            sources.forEach { (group, list) ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = group,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = list,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "状态标识说明",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "• 可用：当前网络就绪，可直接发起查询。\n• 需要联网：当前无可用网络，单机工具仍可照常使用。\n• 暂时不可用 / 部分缓存：接口超时或限流时可点击重试，汇率等支持离线缓存查看。",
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

@Composable
private fun OnlineSearchSectionHeader(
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
