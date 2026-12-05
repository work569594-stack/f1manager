package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.export.ExportHelper
import com.example.data.model.GharConstants
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.formatCurrency
import com.example.ui.theme.GoldTextDark
import com.example.ui.theme.LocalGharColors
import com.example.ui.theme.QuicksandFontFamily

enum class MainTab(
    val route: String,
    val title: String,
    val subtitle: String,
    val navLabel: String,
    val emoji: String
) {
    HOME("home", "Ghar Khata", "Every rupee, tracked together", "Home", "🏠"),
    TRANSACTIONS("transactions", "Transactions", "All your family activity", "Transactions", "📜"),
    DASHBOARD("dashboard", "Dashboard", "See where the money goes", "Dashboard", "📊"),
    FAMILY("family", "Family", "Everyone, one view", "Family", "👪"),
    SETTINGS("settings", "Settings", "Make it yours", "Settings", "⚙️")
}

@Composable
fun GharTopBar(
    title: String,
    subtitle: String,
    darkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.primary, colors.primary2, colors.primaryDark)
                )
            )
            .statusBarsPadding()
    ) {
        // Decorative translucent circles + warm gold glow matching CSS topbar
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x59F0A93A), Color.Transparent),
                    center = Offset(size.width * 0.92f, 0f),
                    radius = size.width * 0.45f
                ),
                center = Offset(size.width * 0.92f, 0f),
                radius = size.width * 0.45f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = 105.dp.toPx(),
                center = Offset(size.width - 15.dp.toPx(), (-40).dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = 65.dp.toPx(),
                center = Offset(size.width * 0.25f, size.height + 25.dp.toPx())
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .shadow(4.dp, RoundedCornerShape(13.dp))
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(listOf(colors.gold, colors.goldDark))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "₹",
                        fontFamily = QuicksandFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = GoldTextDark
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleDarkMode)
                    .testTag("dark_mode_toggle")
                    .semantics {
                        contentDescription = if (darkMode) "Switch to light mode" else "Switch to dark mode"
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (darkMode) "☀️" else "🌙",
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
fun GharBottomNav(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            shadowElevation = 10.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.15f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "navScale"
                    )
                    val iconOffsetY by animateDpAsState(
                        targetValue = if (selected) (-2).dp else 0.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "navOffset"
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .then(
                                if (selected) {
                                    Modifier.background(
                                        Brush.linearGradient(
                                            listOf(colors.primarySoft, colors.surfaceAlt)
                                        )
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 8.dp)
                            .testTag("nav_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tab.emoji,
                            fontSize = 18.sp,
                            modifier = Modifier
                                .offset(y = iconOffsetY)
                                .scale(iconScale)
                        )
                        Text(
                            text = tab.navLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                if (colors.isDark) colors.primary else colors.primaryDark
                            } else {
                                colors.textSoft
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    Row(
        modifier = modifier.padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Brush.verticalGradient(listOf(colors.primary, colors.gold)))
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.titleSmall,
            color = colors.textSoft
        )
    }
}

@Composable
fun AnimatedCurrencyText(
    amount: Double,
    currencySymbol: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    startFromZero: Boolean = false,
    reducedMotion: Boolean = false
) {
    val anim = remember { Animatable(if (startFromZero && !reducedMotion) 0f else amount.toFloat()) }
    LaunchedEffect(amount, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(amount.toFloat())
        } else {
            anim.animateTo(
                targetValue = amount.toFloat(),
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
    }
    Text(
        text = formatCurrency(anim.value.toDouble(), currencySymbol),
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@Composable
fun GharCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = LocalGharColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
        ) {
            content()
        }
    }
}

@Composable
fun TransactionRow(
    txn: LedgerTransaction,
    currencySymbol: String,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalGharColors.current
    val tint = GharConstants.categoryTint(txn.category)
    val isIncome = txn.type == "Income"
    val meta = if (!txn.transferId.isNullOrBlank()) {
        val dir = if (txn.type == "Expense") "To ${txn.transferPeer ?: ""}" else "From ${txn.transferPeer ?: ""}"
        "$dir · ${txn.date}"
    } else {
        "${txn.member} · ${txn.mode.ifBlank { "Cash" }} · ${txn.date}"
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp)
                .testTag("txn_row_${txn.id}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(tint.copy(alpha = 0.16f), tint.copy(alpha = 0.28f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = GharConstants.categoryIcon(txn.category),
                    fontSize = 20.sp
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = txn.category,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSoft,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${if (isIncome) "+" else "-"}${formatCurrency(txn.amount, currencySymbol)}",
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isIncome) colors.income else colors.expense
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.border)
            )
        }
    }
}

@Composable
fun MemberAvatar(
    member: LedgerMember?,
    size: Dp = 48.dp,
    fontSizeSp: Int = 18
) {
    val colors = LocalGharColors.current
    val name = member?.name.orEmpty()
    val bitmap = remember(member?.avatarData) { ExportHelper.decodeAvatarBitmap(member?.avatarData) }

    Box(
        modifier = Modifier
            .size(size)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .border(2.5.dp, colors.surface, CircleShape)
            .background(
                if (bitmap != null) colors.primarySoft else GharConstants.colorForName(name)
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "$name avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = if (name.isBlank()) "👤" else GharConstants.initialsForName(name),
                color = Color.White,
                fontFamily = QuicksandFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = fontSizeSp.sp
            )
        }
    }
}

@Composable
fun FilterChipDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    testTag: String
) {
    val colors = LocalGharColors.current
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selectedValue }?.second ?: label

    Box {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.surface,
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .border(1.dp, colors.border, RoundedCornerShape(999.dp))
                .clickable { expanded = true }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = selectedLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.text,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = "Select $label",
                    tint = colors.textSoft,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { (value, display) ->
                DropdownMenuItem(
                    text = { Text(display) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun GharToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    val colors = LocalGharColors.current
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            shadowElevation = 10.dp,
            color = Color.Transparent,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(
                    Brush.linearGradient(listOf(colors.primaryDark, colors.primary2))
                )
        ) {
            Text(
                text = message.orEmpty(),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
