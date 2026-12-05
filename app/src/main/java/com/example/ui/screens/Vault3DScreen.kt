package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Color as AndroidColor
import android.webkit.JavascriptInterface
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.LedgerMember
import com.example.data.model.LedgerTransaction
import com.example.data.model.computeTotals
import com.example.data.model.formatCurrency
import com.example.ui.components.FinancialMood
import com.example.ui.theme.LocalGharColors
import com.example.ui.theme.OutfitFontFamily
import org.json.JSONArray
import org.json.JSONObject

private enum class VaultCameraPreset(val key: String, val label: String) {
    OVERVIEW("OVERVIEW", "Overview"),
    VAULT("VAULT", "Vault"),
    MEMBERS("MEMBERS", "Family")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun Vault3DOverlay(
    netBalance: Double,
    periodIncome: Double,
    periodExpense: Double,
    mood: FinancialMood,
    members: List<LedgerMember>,
    periodTransactions: List<LedgerTransaction>,
    currencySymbol: String,
    darkMode: Boolean,
    onClose: () -> Unit
) {
    val colors = LocalGharColors.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    BackHandler(onBack = onClose)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var isSceneReady by remember { mutableStateOf(false) }
    var activePreset by remember { mutableStateOf(VaultCameraPreset.OVERVIEW) }
    var autoOrbit by remember { mutableStateOf(true) }
    var dockCollapsed by remember { mutableStateOf(false) }
    var selectedMemberName by remember { mutableStateOf<String?>(null) }

    val vaultHtml = remember(context) {
        context.assets.open("vault3d.html").bufferedReader().use { it.readText() }
    }

    val payloadJson = remember(
        netBalance,
        periodIncome,
        periodExpense,
        mood,
        members,
        periodTransactions,
        darkMode
    ) {
        val memberArr = JSONArray()
        members.forEach { m ->
            val mTotals = computeTotals(periodTransactions.filter { it.member == m.name })
            memberArr.put(
                JSONObject().apply {
                    put("name", m.name)
                    put("income", mTotals.income)
                    put("expense", mTotals.expense)
                    put("net", mTotals.balance)
                }
            )
        }
        JSONObject().apply {
            put("balance", netBalance)
            put("income", periodIncome)
            put("expense", periodExpense)
            put("mood", mood.tier.name)
            put("darkMode", darkMode)
            put("members", memberArr)
        }.toString()
    }

    LaunchedEffect(isSceneReady, payloadJson) {
        if (isSceneReady) {
            webViewRef?.evaluateJavascript("window.updateVaultData($payloadJson);", null)
        }
    }

    LaunchedEffect(isSceneReady, activePreset) {
        if (isSceneReady) {
            webViewRef?.evaluateJavascript("window.setCameraPreset('${activePreset.key}');", null)
        }
    }

    LaunchedEffect(isSceneReady, autoOrbit) {
        if (isSceneReady) {
            webViewRef?.evaluateJavascript("window.setAutoOrbit($autoOrbit);", null)
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> webViewRef?.evaluateJavascript("window.setScenePaused(true);", null)
                Lifecycle.Event.ON_RESUME -> webViewRef?.evaluateJavascript("window.setScenePaused(false);", null)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef?.apply {
                evaluateJavascript("window.setScenePaused(true);", null)
                destroy()
            }
        }
    }

    val selectedMemberStats = remember(selectedMemberName, periodTransactions) {
        val name = selectedMemberName ?: return@remember null
        val totals = computeTotals(periodTransactions.filter { it.member == name })
        name to totals
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (darkMode) Color(0xFF081410) else Color(0xFFE9F6EE))
    ) {
        // Stable full-bleed Three.js WebGL WebView
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("vault_3d_webview"),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(
                        if (darkMode) AndroidColor.parseColor("#081410")
                        else AndroidColor.parseColor("#E9F6EE")
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                        mediaPlaybackRequiresUserGesture = false
                    }
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onSceneReady() {
                                post {
                                    isSceneReady = true
                                }
                            }

                            @JavascriptInterface
                            fun onMemberSelected(name: String) {
                                post {
                                    selectedMemberName = name
                                }
                            }
                        },
                        "AndroidBridge"
                    )
                    webViewClient = WebViewClient()
                    loadDataWithBaseURL(
                        "https://gharkhata.local/",
                        vaultHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef = this
                }
            }
        )

        if (!isSceneReady) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = colors.primary)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Building 3D Ghar Vault…",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSoft
                    )
                }
            }
        }

        // Top HUD: compact balance pill + close button (no backdrop blur over WebGL)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                modifier = Modifier.border(1.dp, colors.border, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(mood.accentColor)
                    )
                    Column {
                        Text(
                            text = "3D GHAR VAULT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = colors.textSoft
                        )
                        Text(
                            text = formatCurrency(netBalance, currencySymbol),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = colors.text
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = colors.surface.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                modifier = Modifier.border(1.dp, colors.border, CircleShape)
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("close_3d_vault_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close 3D Vault",
                        tint = colors.text
                    )
                }
            }
        }

        // Selected 3D member pillar pill
        AnimatedVisibility(
            visible = selectedMemberStats != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (dockCollapsed) 76.dp else 118.dp, start = 16.dp, end = 16.dp)
        ) {
            selectedMemberStats?.let { (name, totals) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface.copy(alpha = 0.95f),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .border(1.dp, colors.gold.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .clickable { selectedMemberName = null }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "+${formatCurrency(totals.income, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.income
                        )
                        Text(
                            text = "-${formatCurrency(totals.expense, currencySymbol)}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.expense
                        )
                    }
                }
            }
        }

        // Compact, collapsible floating control dock (<= 15% viewport height, solid/rgba surface)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.surface.copy(alpha = 0.94f),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 420.dp)
                .border(1.dp, colors.border, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (dockCollapsed) "3D Controls" else "Drag to orbit · Pinch to zoom · Tap pillar",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = colors.textSoft
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { autoOrbit = !autoOrbit },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (autoOrbit) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (autoOrbit) "Pause auto-orbit" else "Play auto-orbit",
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { dockCollapsed = !dockCollapsed },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (dockCollapsed) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (dockCollapsed) "Expand 3D controls" else "Collapse 3D controls",
                                tint = colors.textSoft,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = !dockCollapsed) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultCameraPreset.entries.forEach { preset ->
                            val selected = preset == activePreset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) colors.primary
                                        else colors.surfaceAlt
                                    )
                                    .clickable { activePreset = preset },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) Color.White else colors.text
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
