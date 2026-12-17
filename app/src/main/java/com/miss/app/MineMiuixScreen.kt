package com.miss.app

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.slapps.cupertino.AlertActionStyle
import com.slapps.cupertino.CupertinoAlertDialog
import com.slapps.cupertino.CupertinoDropdownMenu
import com.slapps.cupertino.CupertinoIcon
import com.slapps.cupertino.CupertinoSegmentedControl
import com.slapps.cupertino.CupertinoSegmentedControlTab
import com.slapps.cupertino.CupertinoSurface
import com.slapps.cupertino.CupertinoSwitch
import com.slapps.cupertino.CupertinoText
import com.slapps.cupertino.CupertinoTextField
import com.slapps.cupertino.ExperimentalCupertinoApi
import com.slapps.cupertino.MenuPickerAction
import com.slapps.cupertino.icons.CupertinoIcons
import com.slapps.cupertino.icons.filled.Bookmark
import com.slapps.cupertino.icons.filled.CheckmarkShield
import com.slapps.cupertino.icons.filled.Clock
import com.slapps.cupertino.icons.filled.Gearshape
import com.slapps.cupertino.icons.filled.Paintpalette
import com.slapps.cupertino.icons.filled.Person
import com.slapps.cupertino.icons.filled.Play
import com.slapps.cupertino.icons.filled.SquareStack
import com.slapps.cupertino.icons.filled.Star
import com.slapps.cupertino.icons.filled.TextBubble
import com.slapps.cupertino.icons.filled.Trash
import com.slapps.cupertino.icons.outlined.ChevronForward
import com.slapps.cupertino.icons.outlined.Plus
import com.slapps.cupertino.icons.outlined.Wifi
import com.slapps.cupertino.section.CupertinoLinkIcon
import com.slapps.cupertino.section.CupertinoSection
import com.slapps.cupertino.section.SectionDropdownMenu
import com.slapps.cupertino.section.SectionItem
import com.slapps.cupertino.section.SectionLink
import com.slapps.cupertino.section.SectionStyle
import com.slapps.cupertino.theme.CupertinoColors
import com.slapps.cupertino.theme.CupertinoTheme
import com.slapps.cupertino.theme.darkColorScheme
import com.slapps.cupertino.theme.systemBlue
import com.slapps.cupertino.theme.systemGreen
import com.slapps.cupertino.theme.systemIndigo
import com.slapps.cupertino.theme.systemOrange
import com.slapps.cupertino.theme.systemPink
import com.slapps.cupertino.theme.systemPurple
import com.slapps.cupertino.theme.systemRed
import com.slapps.cupertino.theme.systemTeal
import kotlin.math.absoluteValue

data class MineMenuItem(
    val title: String,
    val url: String,
)

data class MineMenuSection(
    val key: String,
    val title: String,
    val items: List<MineMenuItem>,
)

data class MineAccountState(
    val isLoggedIn: Boolean = false,
    val displayName: String = "",
)

data class MinePreferencesState(
    val adBlockEnabled: Boolean = true,
    val forceChineseEnabled: Boolean = true,
    val dedupeVideosEnabled: Boolean = true,
    val accentThemeIndex: Int = 0,
    val activeSourceHost: String = "missav.ws",
    val availableSources: List<String> = DEFAULT_SOURCE_HOSTS,
    val customSources: List<String> = emptyList(),
)

val DEFAULT_SOURCE_HOSTS = listOf(
    "missav.ws",
    "missav.ai",
    "missav.live",
    "missav.com",
    "missav123.com",
)

private data class HeroBannerItem(
    val indexLabel: String,
    val kicker: String,
    val title: String,
    val subtitle: String,
    val path: String,
    val colors: List<Color>,
    val borderColor: Color,
)

private data class AccentPalette(
    val name: String,
    val accent: Color,
)

private val ACCENT_PALETTES = listOf(
    AccentPalette("iOS 蓝", Color(0xFF0A84FF)),
    AccentPalette("绯红", Color(0xFFFF375F)),
    AccentPalette("翡翠绿", Color(0xFF30D158)),
    AccentPalette("琥珀橙", Color(0xFFFF9F0A)),
)

private val HERO_BANNER_ITEMS = listOf(
    HeroBannerItem(
        indexLabel = "01",
        kicker = "HOT TODAY",
        title = "今日热门",
        subtitle = "全站实时人气榜单",
        path = "/cn/today-hot",
        colors = listOf(Color(0xFF521628), Color(0xFF2A1118), Color(0xFF120B0F)),
        borderColor = Color(0x30FF5580),
    ),
    HeroBannerItem(
        indexLabel = "02",
        kicker = "CHINESE SUB",
        title = "中文字幕",
        subtitle = "精校双语中文片源",
        path = "/cn/chinese-subtitle",
        colors = listOf(Color(0xFF24334F), Color(0xFF141C2B), Color(0xFF0C0F16)),
        borderColor = Color(0x2E7AA8FF),
    ),
    HeroBannerItem(
        indexLabel = "03",
        kicker = "UNCENSORED",
        title = "无码流出",
        subtitle = "高清原画直出专区",
        path = "/cn/uncensored-leak",
        colors = listOf(Color(0xFF47331E), Color(0xFF261D14), Color(0xFF100D0B)),
        borderColor = Color(0x2EFFB86C),
    ),
    HeroBannerItem(
        indexLabel = "04",
        kicker = "NEW RELEASE",
        title = "新作上市",
        subtitle = "每日最新发售同步",
        path = "/cn/release",
        colors = listOf(Color(0xFF372152), Color(0xFF1E142A), Color(0xFF0E0B14)),
        borderColor = Color(0x2EB48CFF),
    ),
    HeroBannerItem(
        indexLabel = "05",
        kicker = "RANKING",
        title = "女优排行",
        subtitle = "人气演员热度榜",
        path = "/cn/actresses/ranking",
        colors = listOf(Color(0xFF1E403C), Color(0xFF132422), Color(0xFF0A1110)),
        borderColor = Color(0x2E5CE0C8),
    ),
)

@Composable
fun MineMiuixScreen(
    sections: List<MineMenuSection>,
    account: MineAccountState,
    prefs: MinePreferencesState,
    showAccountSettings: Boolean,
    onOpenAccountSettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onSelectSource: (String) -> Unit,
    onAddCustomSource: (String) -> Unit,
    onRemoveCustomSource: (String) -> Unit,
    onAdBlockChange: (Boolean) -> Unit,
    onForceChineseChange: (Boolean) -> Unit,
    onDedupeVideosChange: (Boolean) -> Unit,
    onAccentThemeChange: (Int) -> Unit,
    onClearCache: () -> Unit,
) {
    val palette = ACCENT_PALETTES.getOrElse(prefs.accentThemeIndex) { ACCENT_PALETTES[0] }
    val colorScheme = remember(palette) {
        darkColorScheme(accent = palette.accent)
    }

    CupertinoTheme(colorScheme = colorScheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(CupertinoTheme.colorScheme.systemGroupedBackground),
        ) {
            AnimatedContent(
                targetState = showAccountSettings,
                transitionSpec = {
                    if (targetState) {
                        (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 6 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 6 } + fadeIn()) togetherWith
                            (slideOutHorizontally { it / 3 } + fadeOut())
                    }
                },
                label = "mine_or_settings",
            ) { inSettings ->
                if (inSettings) {
                    AccountSettingsSubPage(
                        account = account,
                        prefs = prefs,
                        palette = palette,
                        onOpenLogin = onOpenLogin,
                        onLogout = onLogout,
                        onSelectSource = onSelectSource,
                        onAddCustomSource = onAddCustomSource,
                        onRemoveCustomSource = onRemoveCustomSource,
                        onAdBlockChange = onAdBlockChange,
                        onForceChineseChange = onForceChineseChange,
                        onDedupeVideosChange = onDedupeVideosChange,
                        onAccentThemeChange = onAccentThemeChange,
                        onClearCache = onClearCache,
                    )
                } else {
                    MineDashboardPage(
                        sections = sections,
                        account = account,
                        activeSourceHost = prefs.activeSourceHost,
                        palette = palette,
                        onOpenAccountSettings = onOpenAccountSettings,
                        onOpenUrl = onOpenUrl,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalCupertinoApi::class)
@Composable
private fun MineDashboardPage(
    sections: List<MineMenuSection>,
    account: MineAccountState,
    activeSourceHost: String,
    palette: AccentPalette,
    onOpenAccountSettings: () -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val channelKeys = listOf("jav", "amateur", "uncensored", "madou")
    val channelLabels = listOf("精选", "素人", "无码", "亚洲")
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val pagerState = rememberPagerState { HERO_BANNER_ITEMS.size }

    val cardSurfaceColor = CupertinoTheme.colorScheme.secondarySystemGroupedBackground
    val primaryLabelColor = CupertinoTheme.colorScheme.label
    val secondaryLabelColor = CupertinoTheme.colorScheme.secondaryLabel
    val chevronColor = CupertinoTheme.colorScheme.tertiaryLabel

    fun findSavedUrl(suffix: String, fallbackPath: String): String {
        return sections
            .asSequence()
            .flatMap { (_, _, items) -> items.asSequence() }
            .firstOrNull { (_, url) -> url.endsWith(suffix) }
            ?.url
            ?: "https://$activeSourceHost$fallbackPath"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Clean Full-Width Featured Banner Pager
        item(key = "hero_banner_pager") {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) { page ->
                    val (indexLabel, kicker, title, subtitle, path, colors, borderColor) = HERO_BANNER_ITEMS[page]
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .absoluteValue
                        .coerceIn(0f, 1f)
                    val scale = 1f - (0.04f * pageOffset)
                    val cardShape = RoundedCornerShape(22.dp)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(cardShape)
                            .background(Brush.linearGradient(colors = colors))
                            .border(BorderStroke(1.dp, borderColor), cardShape)
                            .clickable { onOpenUrl("https://$activeSourceHost$path") }
                            .padding(horizontal = 22.dp, vertical = 18.dp),
                    ) {
                        CupertinoText(
                            text = indexLabel,
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 62.sp,
                            color = Color.White.copy(alpha = 0.16f),
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.TopEnd),
                        )

                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            CupertinoText(
                                text = kicker,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.6.sp,
                                color = Color(0xB8FFFFFF),
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            CupertinoText(
                                text = title,
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            CupertinoText(
                                text = subtitle,
                                fontSize = 12.sp,
                                color = Color(0x99FFFFFF),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Minimal iOS page dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(HERO_BANNER_ITEMS.size) { idx ->
                        val active = pagerState.currentPage == idx
                        val dotWidth by animateDpAsState(
                            targetValue = if (active) 16.dp else 5.dp,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "hero_dot",
                        )
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(dotWidth)
                                .clip(CircleShape)
                                .background(
                                    if (active) palette.accent else Color.White.copy(alpha = 0.22f),
                                ),
                        )
                    }
                }
            }
        }

        // 2. Unified "账号与设置" Entry Card
        item(key = "account_settings_entry") {
            val statusText = if (account.isLoggedIn) {
                if (account.displayName.isNotBlank()) {
                    "已登录 · ${account.displayName}"
                } else {
                    "已登录 · $activeSourceHost"
                }
            } else {
                "线路 $activeSourceHost · 账号与偏好"
            }

            CupertinoSurface(
                onClick = onOpenAccountSettings,
                shape = RoundedCornerShape(16.dp),
                color = cardSurfaceColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(62.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        CupertinoIcon(
                            imageVector = CupertinoIcons.Filled.Person,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        CupertinoText(
                            text = "账号与设置",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = primaryLabelColor,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        CupertinoText(
                            text = statusText,
                            fontSize = 12.sp,
                            color = secondaryLabelColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CupertinoIcon(
                        imageVector = CupertinoIcons.Filled.Gearshape,
                        contentDescription = null,
                        tint = chevronColor,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CupertinoIcon(
                        imageVector = CupertinoIcons.Outlined.ChevronForward,
                        contentDescription = null,
                        tint = chevronColor,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }

        // 3. Apple Reminders-Style 2x2 Personal Library Grid
        item(key = "personal_bento_2x2") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RemindersTileCard(
                        modifier = Modifier.weight(1f),
                        title = "影片收藏",
                        icon = CupertinoIcons.Filled.Bookmark,
                        badgeColor = CupertinoColors.systemPink,
                        surfaceColor = cardSurfaceColor,
                        titleColor = primaryLabelColor,
                        chevronColor = chevronColor,
                        onClick = {
                            onOpenUrl(findSavedUrl("/saved", "/cn/saved"))
                        },
                    )
                    RemindersTileCard(
                        modifier = Modifier.weight(1f),
                        title = "观看历史",
                        icon = CupertinoIcons.Filled.Clock,
                        badgeColor = CupertinoColors.systemIndigo,
                        surfaceColor = cardSurfaceColor,
                        titleColor = primaryLabelColor,
                        chevronColor = chevronColor,
                        onClick = {
                            onOpenUrl(findSavedUrl("/history", "/cn/history"))
                        },
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    RemindersTileCard(
                        modifier = Modifier.weight(1f),
                        title = "播放列表",
                        icon = CupertinoIcons.Filled.Play,
                        badgeColor = CupertinoColors.systemPurple,
                        surfaceColor = cardSurfaceColor,
                        titleColor = primaryLabelColor,
                        chevronColor = chevronColor,
                        onClick = {
                            onOpenUrl(findSavedUrl("/playlists", "/cn/playlists"))
                        },
                    )
                    RemindersTileCard(
                        modifier = Modifier.weight(1f),
                        title = "女优收藏",
                        icon = CupertinoIcons.Filled.Star,
                        badgeColor = CupertinoColors.systemOrange,
                        surfaceColor = cardSurfaceColor,
                        titleColor = primaryLabelColor,
                        chevronColor = chevronColor,
                        onClick = {
                            onOpenUrl(findSavedUrl("/saved/actresses", "/cn/saved/actresses"))
                        },
                    )
                }
            }
        }

        // 4. Official Cupertino Segmented Control
        item(key = "channel_segment") {
            CupertinoSegmentedControl(
                selectedTabIndex = selectedTab,
                paddingValues = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                channelLabels.forEachIndexed { index, label ->
                    CupertinoSegmentedControlTab(
                        isSelected = selectedTab == index,
                        onClick = { selectedTab = index },
                    ) {
                        CupertinoText(label)
                    }
                }
            }
        }

        // 5. Compact 2-Column Cupertino Tile Grid for Channels
        item(key = "channel_grid") {
            val activeKey = channelKeys.getOrElse(selectedTab) { "jav" }
            val activeItems = sections.firstOrNull { (key) -> key == activeKey }?.items.orEmpty()

            AnimatedContent(
                targetState = activeItems,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "cupertino_channel_grid",
            ) { items ->
                val rows = items.chunked(2)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { (title, url) ->
                                CupertinoSurface(
                                    onClick = { onOpenUrl(url) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardSurfaceColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoText(
                                            text = title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = primaryLabelColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        CupertinoIcon(
                                            imageVector = CupertinoIcons.Outlined.ChevronForward,
                                            contentDescription = null,
                                            tint = chevronColor,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalCupertinoApi::class)
@Composable
private fun AccountSettingsSubPage(
    account: MineAccountState,
    prefs: MinePreferencesState,
    palette: AccentPalette,
    onOpenLogin: () -> Unit,
    onLogout: () -> Unit,
    onSelectSource: (String) -> Unit,
    onAddCustomSource: (String) -> Unit,
    onRemoveCustomSource: (String) -> Unit,
    onAdBlockChange: (Boolean) -> Unit,
    onForceChineseChange: (Boolean) -> Unit,
    onDedupeVideosChange: (Boolean) -> Unit,
    onAccentThemeChange: (Int) -> Unit,
    onClearCache: () -> Unit,
) {
    var sourceMenuExpanded by remember { mutableStateOf(value = false) }
    var themeMenuExpanded by remember { mutableStateOf(value = false) }
    var showAddSourceDialog by remember { mutableStateOf(value = false) }
    var customSourceInput by remember { mutableStateOf(value = "") }
    var pendingDeleteCustomSource by remember { mutableStateOf<String?>(value = null) }
    var showClearCacheDialog by remember { mutableStateOf(value = false) }
    var showLogoutDialog by remember { mutableStateOf(value = false) }

    val primaryLabelColor = CupertinoTheme.colorScheme.label

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Page Header
            item(key = "settings_title") {
                CupertinoText(
                    text = "账号与设置",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryLabelColor,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
                )
            }

            // Account Actions Section
            item(key = "account_actions") {
                val accountCaption = when {
                    account.isLoggedIn && account.displayName.isNotBlank() -> account.displayName
                    account.isLoggedIn -> "已登录"
                    else -> "未登录"
                }
                CupertinoSection(
                    style = SectionStyle.InsetGrouped,
                    title = { CupertinoText("账号") },
                ) {
                    SectionLink(
                        icon = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Filled.Person,
                                containerColor = palette.accent,
                            )
                        },
                        title = {
                            CupertinoText(if (account.isLoggedIn) "切换 / 重新登录" else "登录或注册账号")
                        },
                        caption = { CupertinoText(accountCaption) },
                        onClick = onOpenLogin,
                    )
                    if (account.isLoggedIn) {
                        SectionLink(
                            icon = {
                                CupertinoLinkIcon(
                                    imageVector = CupertinoIcons.Filled.Trash,
                                    containerColor = CupertinoColors.systemRed,
                                )
                            },
                            title = {
                                CupertinoText(
                                    text = "退出当前账号",
                                    color = CupertinoColors.systemRed,
                                )
                            },
                            onClick = { showLogoutDialog = true },
                        )
                    }
                }
            }

            // Multi-Source / Custom Mirror Section
            item(key = "source_section") {
                CupertinoSection(
                    style = SectionStyle.InsetGrouped,
                    title = { CupertinoText("访问线路") },
                ) {
                    SectionDropdownMenu(
                        onClick = { sourceMenuExpanded = true },
                        icon = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Outlined.Wifi,
                                containerColor = CupertinoColors.systemBlue,
                            )
                        },
                        title = { CupertinoText("当前镜像源") },
                        selectedLabel = { CupertinoText(prefs.activeSourceHost) },
                        menu = { padding ->
                            CupertinoDropdownMenu(
                                expanded = sourceMenuExpanded,
                                onDismissRequest = { sourceMenuExpanded = false },
                                paddingValues = padding,
                            ) {
                                prefs.availableSources.forEach { host ->
                                    MenuPickerAction(
                                        isSelected = host.equals(prefs.activeSourceHost, ignoreCase = true),
                                        onClick = {
                                            sourceMenuExpanded = false
                                            onSelectSource(host)
                                        },
                                        title = { CupertinoText(host) },
                                    )
                                }
                            }
                        },
                    )
                    SectionLink(
                        icon = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Outlined.Plus,
                                containerColor = CupertinoColors.systemIndigo,
                            )
                        },
                        title = { CupertinoText("添加自定义源") },
                        onClick = {
                            customSourceInput = ""
                            showAddSourceDialog = true
                        },
                    )
                    prefs.customSources.forEach { customHost ->
                        SectionLink(
                            title = { CupertinoText(customHost) },
                            caption = {
                                CupertinoText(
                                    text = "删除",
                                    color = CupertinoColors.systemRed,
                                )
                            },
                            onClick = { pendingDeleteCustomSource = customHost },
                        )
                    }
                }
            }

            // App Preferences Section
            item(key = "app_preferences") {
                CupertinoSection(
                    style = SectionStyle.InsetGrouped,
                    title = { CupertinoText("偏好设置") },
                ) {
                    SectionDropdownMenu(
                        onClick = { themeMenuExpanded = true },
                        icon = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Filled.Paintpalette,
                                containerColor = palette.accent,
                            )
                        },
                        title = { CupertinoText("主题强调色") },
                        selectedLabel = { CupertinoText(palette.name) },
                        menu = { padding ->
                            CupertinoDropdownMenu(
                                expanded = themeMenuExpanded,
                                onDismissRequest = { themeMenuExpanded = false },
                                paddingValues = padding,
                            ) {
                                ACCENT_PALETTES.forEachIndexed { idx, item ->
                                    MenuPickerAction(
                                        isSelected = idx == prefs.accentThemeIndex,
                                        onClick = {
                                            themeMenuExpanded = false
                                            onAccentThemeChange(idx)
                                        },
                                        title = { CupertinoText(item.name) },
                                    )
                                }
                            }
                        },
                    )

                    SectionItem(
                        leadingContent = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Filled.CheckmarkShield,
                                containerColor = CupertinoColors.systemGreen,
                            )
                        },
                        title = { CupertinoText("强力去广告") },
                        trailingContent = {
                            CupertinoSwitch(
                                checked = prefs.adBlockEnabled,
                                onCheckedChange = onAdBlockChange,
                            )
                        },
                    )

                    SectionItem(
                        leadingContent = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Filled.TextBubble,
                                containerColor = CupertinoColors.systemTeal,
                            )
                        },
                        title = { CupertinoText("自动锁定中文") },
                        trailingContent = {
                            CupertinoSwitch(
                                checked = prefs.forceChineseEnabled,
                                onCheckedChange = onForceChineseChange,
                            )
                        },
                    )

                    SectionItem(
                        leadingContent = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Filled.SquareStack,
                                containerColor = CupertinoColors.systemIndigo,
                            )
                        },
                        title = { CupertinoText("自动去重影片") },
                        trailingContent = {
                            CupertinoSwitch(
                                checked = prefs.dedupeVideosEnabled,
                                onCheckedChange = onDedupeVideosChange,
                            )
                        },
                    )
                }
            }

            // Storage & About Section
            item(key = "storage_and_about") {
                CupertinoSection(
                    style = SectionStyle.InsetGrouped,
                    title = { CupertinoText("存储与关于") },
                ) {
                    SectionLink(
                        icon = {
                            CupertinoLinkIcon(
                                imageVector = CupertinoIcons.Filled.Trash,
                                containerColor = CupertinoColors.systemOrange,
                            )
                        },
                        title = { CupertinoText("清理页面缓存") },
                        caption = { CupertinoText("保留登录") },
                        onClick = { showClearCacheDialog = true },
                    )
                    val context = LocalContext.current
                    val versionLabel = remember(context) {
                        runCatching {
                            @Suppress("DEPRECATION")
                            val info = context.packageManager.getPackageInfo(context.packageName, 0)
                            "v${info.versionName.orEmpty().ifBlank { "1.0.1" }}"
                        }.getOrDefault("v1.0.1")
                    }
                    SectionItem(
                        title = { CupertinoText("当前版本") },
                        trailingContent = { CupertinoText(versionLabel) },
                    )
                }
            }
        }

        if (showAddSourceDialog) {
            CupertinoAlertDialog(
                onDismissRequest = { showAddSourceDialog = false },
                title = { CupertinoText("添加自定义源") },
                message = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        CupertinoText("输入可用镜像域名（如 missav.xyz 或完整网址）")
                        Spacer(modifier = Modifier.height(10.dp))
                        CupertinoTextField(
                            value = customSourceInput,
                            onValueChange = { customSourceInput = it },
                            placeholder = { CupertinoText("例如 missav.ai") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(CupertinoTheme.colorScheme.tertiarySystemGroupedBackground)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        )
                    }
                },
            ) {
                action(
                    onClick = { showAddSourceDialog = false },
                    style = AlertActionStyle.Cancel,
                ) {
                    CupertinoText("取消")
                }
                action(
                    onClick = {
                        val trimmed = customSourceInput.trim()
                        if (trimmed.isNotEmpty()) {
                            showAddSourceDialog = false
                            onAddCustomSource(trimmed)
                        }
                    },
                    style = AlertActionStyle.Default,
                ) {
                    CupertinoText("添加并切换")
                }
            }
        }

        pendingDeleteCustomSource?.let { hostToDelete ->
            CupertinoAlertDialog(
                onDismissRequest = { pendingDeleteCustomSource = null },
                title = { CupertinoText("删除自定义源") },
                message = { CupertinoText("确定删除自定义线路 $hostToDelete 吗？") },
            ) {
                action(
                    onClick = { pendingDeleteCustomSource = null },
                    style = AlertActionStyle.Cancel,
                ) {
                    CupertinoText("取消")
                }
                action(
                    onClick = {
                        pendingDeleteCustomSource = null
                        onRemoveCustomSource(hostToDelete)
                    },
                    style = AlertActionStyle.Destructive,
                ) {
                    CupertinoText("删除")
                }
            }
        }

        if (showClearCacheDialog) {
            CupertinoAlertDialog(
                onDismissRequest = { showClearCacheDialog = false },
                title = { CupertinoText("清理页面缓存") },
                message = { CupertinoText("将清理页面与图片缓存，不会退出你的登录账号。") },
            ) {
                action(
                    onClick = { showClearCacheDialog = false },
                    style = AlertActionStyle.Cancel,
                ) {
                    CupertinoText("取消")
                }
                action(
                    onClick = {
                        showClearCacheDialog = false
                        onClearCache()
                    },
                    style = AlertActionStyle.Destructive,
                ) {
                    CupertinoText("清理")
                }
            }
        }

        if (showLogoutDialog) {
            CupertinoAlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                title = { CupertinoText("退出当前账号") },
                message = { CupertinoText("将清除本地登录凭证，退出后需重新登录。") },
            ) {
                action(
                    onClick = { showLogoutDialog = false },
                    style = AlertActionStyle.Cancel,
                ) {
                    CupertinoText("取消")
                }
                action(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    style = AlertActionStyle.Destructive,
                ) {
                    CupertinoText("退出")
                }
            }
        }
    }
}

@Composable
private fun RemindersTileCard(
    modifier: Modifier,
    title: String,
    icon: ImageVector,
    badgeColor: Color,
    surfaceColor: Color,
    titleColor: Color,
    chevronColor: Color,
    onClick: () -> Unit,
) {
    CupertinoSurface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = surfaceColor,
        modifier = modifier.height(90.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    CupertinoIcon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
                CupertinoIcon(
                    imageVector = CupertinoIcons.Outlined.ChevronForward,
                    contentDescription = null,
                    tint = chevronColor,
                    modifier = Modifier.size(12.dp),
                )
            }
            CupertinoText(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
