package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GharConstants
import com.example.data.model.UserSettings
import com.example.ui.components.GharCard
import com.example.ui.components.SectionTitle
import com.example.ui.theme.LocalGharColors
import com.example.ui.theme.QuicksandFontFamily

@Composable
fun SettingsScreen(
    settings: UserSettings,
    userEmail: String?,
    onToggleDarkMode: () -> Unit,
    onSelectCurrency: (String) -> Unit,
    onOpenFamilySyncSetup: () -> Unit,
    onLeaveFamilySync: () -> Unit,
    onCopiedCode: () -> Unit,
    onBackup: () -> Unit,
    onRestore: () -> Unit,
    onOpenExportExcel: () -> Unit,
    onExportPdf: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenHelp: () -> Unit,
    onSignOut: () -> Unit
) {
    val colors = LocalGharColors.current
    val clipboard = LocalClipboardManager.current
    var currencyExpanded by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }
    var selectedLanguage by remember { mutableStateOf("English") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                SectionTitle(text = "Family Sync")
                Spacer(Modifier.height(12.dp))

                GharCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        val code = settings.familyCode
                        if (code.isNullOrBlank()) {
                            Text(
                                text = "Not connected to a family",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.text
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Create or join a Family Code so everyone's entries sync.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSoft
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = onOpenFamilySyncSetup,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("setup_family_sync_btn"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Set Up Family Sync", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Text(
                                text = "Connected ✅",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.text
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Share this code with family members so their app syncs with yours.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSoft
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceAlt)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = code,
                                    fontFamily = QuicksandFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    letterSpacing = 3.sp,
                                    color = colors.text
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            clipboard.setText(AnnotatedString(code))
                                            onCopiedCode()
                                        }
                                        .testTag("copy_family_code_btn")
                                ) {
                                    Text(
                                        text = "Copy",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.text,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onLeaveFamilySync,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("leave_family_sync_btn"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text(
                                    text = "Turn Off Sync On This Device",
                                    color = colors.primary,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                SectionTitle(text = "Preferences")
                Spacer(Modifier.height(12.dp))

                GharCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Dark mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Dark Mode",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.text
                                )
                                Text(
                                    text = "Easier on the eyes at night",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSoft
                                )
                            }
                            Switch(
                                checked = settings.darkMode,
                                onCheckedChange = { onToggleDarkMode() },
                                modifier = Modifier.testTag("settings_dark_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = colors.primary
                                )
                            )
                        }

                        DividerLine()

                        // Currency
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Currency",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.text
                                )
                                Text(
                                    text = "Used across the whole app",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSoft
                                )
                            }
                            Box {
                                val currentLabel = GharConstants.CURRENCIES
                                    .firstOrNull { it.first == settings.currency }?.second ?: "₹ INR"
                                SettingsSelectChip(
                                    text = currentLabel,
                                    onClick = { currencyExpanded = true },
                                    testTag = "settings_currency_select"
                                )
                                DropdownMenu(
                                    expanded = currencyExpanded,
                                    onDismissRequest = { currencyExpanded = false }
                                ) {
                                    GharConstants.CURRENCIES.forEach { (sym, label) ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                onSelectCurrency(sym)
                                                currencyExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        DividerLine()

                        // Language
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Language",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.text
                                )
                                Text(
                                    text = "App display language",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSoft
                                )
                            }
                            Box {
                                SettingsSelectChip(
                                    text = selectedLanguage,
                                    onClick = { languageExpanded = true },
                                    testTag = "settings_language_select"
                                )
                                DropdownMenu(
                                    expanded = languageExpanded,
                                    onDismissRequest = { languageExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("English") },
                                        onClick = {
                                            selectedLanguage = "English"
                                            languageExpanded = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("हिन्दी (coming soon)") },
                                        onClick = { languageExpanded = false }
                                    )
                                }
                            }
                        }

                        DividerLine()

                        // Signed in Google account + Sign out
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Account",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.text
                                )
                                Text(
                                    text = userEmail ?: "Signed in with Google",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSoft
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_btn"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Sign out", color = colors.danger)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                SectionTitle(text = "Data")
                Spacer(Modifier.height(12.dp))

                GharCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow("Backup", "Save a copy of all your data", "⬇️", onBackup, "settings_backup_row")
                        DividerLine()
                        SettingsActionRow("Restore", "Load data from a backup file", "⬆️", onRestore, "settings_restore_row")
                        DividerLine()
                        SettingsActionRow("Export to Excel", "Choose a member or export everyone", "📊", onOpenExportExcel, "settings_export_excel_row")
                        DividerLine()
                        SettingsActionRow("Export to PDF", "Print or save a summary report", "📄", onExportPdf, "settings_export_pdf_row")
                    }
                }

                Spacer(Modifier.height(22.dp))
                SectionTitle(text = "About")
                Spacer(Modifier.height(12.dp))

                GharCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingsActionRow("About Ghar Khata", "Version 1.0", "ℹ️", onOpenAbout, "settings_about_row")
                        DividerLine()
                        SettingsActionRow("Help", "How to use the app", "❓", onOpenHelp, "settings_help_row")
                    }
                }
            }
        }
    }
}

@Composable
private fun DividerLine() {
    val colors = LocalGharColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(colors.border)
    )
}

@Composable
private fun SettingsSelectChip(
    text: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalGharColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.5.dp, colors.border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.text
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = colors.textSoft
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    trailingEmoji: String,
    onClick: () -> Unit,
    testTag: String
) {
    val colors = LocalGharColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.text
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSoft
            )
        }
        Text(text = trailingEmoji, fontSize = 18.sp)
    }
}
