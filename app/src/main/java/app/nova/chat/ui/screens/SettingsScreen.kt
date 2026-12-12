package app.nova.chat.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import app.nova.chat.ChatViewModel
import app.nova.chat.data.AppSettings
import app.nova.chat.data.Provider
import app.nova.chat.ui.components.ProviderBadge
import app.nova.chat.ui.components.StatusDot
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    onAddProvider: () -> Unit,
    onEditProvider: (Provider) -> Unit
) {
    val context = LocalContext.current
    var confirmClearChats by remember { mutableStateOf(false) }
    val storage = remember(viewModel.chats, viewModel.providers, viewModel.settings) { viewModel.storageBytes() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("الإعدادات") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Outlined.KeyboardArrowRight, contentDescription = "رجوع")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 40.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingsSectionHeader(
                    title = "المزوّدون",
                    subtitle = "أضف مفاتيحك مرة واحدة، ثم بدّل بين الموديلات في أي وقت."
                )
            }

            if (viewModel.providers.isEmpty()) {
                item {
                    SettingsCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("لا يوجد مزوّد بعد", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "أضف OpenAI أو OpenRouter أو NVIDIA أو Grok أو DeepSeek أو Gemini.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(14.dp))
                            Button(onClick = onAddProvider) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(7.dp))
                                Text("إضافة مزوّد")
                            }
                        }
                    }
                }
            } else {
                items(viewModel.providers.size) { index ->
                    val provider = viewModel.providers[index]
                    ProviderSettingRow(
                        provider = provider,
                        onClick = { onEditProvider(provider) }
                    )
                }
            }

            item {
                OutlinedButton(
                    onClick = onAddProvider,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("إضافة مزوّد جديد")
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                SettingsSectionHeader(
                    title = "سلوك الدردشة",
                    subtitle = "تحكّم في التعليمات وطول السياق وطريقة عرض الردود."
                )
            }

            item {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("تعليمات النظام", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "تُرسل مع كل محادثة لتوجيه أسلوب المساعد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = viewModel.settings.systemPrompt,
                            onValueChange = {
                                viewModel.updateSettings(viewModel.settings.copy(systemPrompt = it))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("مثال: أجب بالعربية وبأسلوب مختصر وواضح.") },
                            minLines = 3,
                            maxLines = 7,
                            shape = RoundedCornerShape(14.dp)
                        )
                    }
                }
            }

            item {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "درجة الإبداع",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                String.format(Locale.US, "%.1f", viewModel.settings.temperature),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "قيمة أقل = ردود أكثر دقة، وقيمة أعلى = تنويع أكبر.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = viewModel.settings.temperature,
                            onValueChange = {
                                viewModel.updateSettings(viewModel.settings.copy(temperature = it))
                            },
                            valueRange = 0f..2f,
                            steps = 19
                        )
                    }
                }
            }

            item {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "طول السياق",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "${viewModel.settings.contextLimit} رسالة",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "عدد الرسائل السابقة التي تُرسل مع الطلب الجديد.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = viewModel.settings.contextLimit.toFloat(),
                            onValueChange = {
                                val value = (it / 4f).roundToInt().coerceIn(1, 25) * 4
                                viewModel.updateSettings(viewModel.settings.copy(contextLimit = value))
                            },
                            valueRange = 4f..100f,
                            steps = 23
                        )
                    }
                }
            }

            item {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.updateSettings(
                                    viewModel.settings.copy(showReasoning = !viewModel.settings.showReasoning)
                                )
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("إظهار سلسلة التفكير", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "اعرض التفكير المدمج من موديلات مثل DeepSeek Reasoner.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = viewModel.settings.showReasoning,
                            onCheckedChange = {
                                viewModel.updateSettings(viewModel.settings.copy(showReasoning = it))
                            }
                        )
                    }
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                SettingsSectionHeader(
                    title = "المظهر",
                    subtitle = "اختر المظهر المناسب لك."
                )
            }

            item {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeChip(
                            label = "داكن",
                            selected = viewModel.settings.themeMode == "dark",
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.updateSettings(viewModel.settings.copy(themeMode = "dark"))
                        }
                        ThemeChip(
                            label = "فاتح",
                            selected = viewModel.settings.themeMode == "light",
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.updateSettings(viewModel.settings.copy(themeMode = "light"))
                        }
                        ThemeChip(
                            label = "النظام",
                            selected = viewModel.settings.themeMode == "system",
                            modifier = Modifier.weight(1f)
                        ) {
                            viewModel.updateSettings(viewModel.settings.copy(themeMode = "system"))
                        }
                    }
                }
            }

            item {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            item {
                SettingsSectionHeader(
                    title = "البيانات",
                    subtitle = "محادثاتك ومفاتيحك تبقى داخل تخزين التطبيق على هذا الجهاز."
                )
            }

            item {
                SettingsCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Share,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("نسخة احتياطية", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${viewModel.chats.size} محادثة · ${formatBytes(storage)} · بدون مفاتيح",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = { shareBackup(context, viewModel.exportJson()) },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("تصدير")
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("حذف المحادثات", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "يحذف المحادثات فقط، ويُبقي المزوّدين والمفاتيح.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { confirmClearChats = true }) {
                                Text("حذف", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Outlined.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Nova AI 1.0.0", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "تطبيق دردشة مستقل يعمل بمفاتيحك الخاصة. لا يوجد خادم وسيط.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (confirmClearChats) {
        AlertDialog(
            onDismissRequest = { confirmClearChats = false },
            title = { Text("حذف كل المحادثات؟") },
            text = { Text("لا يمكن التراجع عن هذه الخطوة. المزوّدون والمفاتيح ستبقى محفوظة.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearChats()
                    confirmClearChats = false
                }) {
                    Text("حذف الكل", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearChats = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String, subtitle: String) {
    Column(modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(3.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        content()
    }
}

@Composable
private fun ProviderSettingRow(provider: Provider, onClick: () -> Unit) {
    SettingsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ProviderBadge(provider, size = 42.dp)
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(provider.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(7.dp))
                    StatusDot(provider.isConfigured)
                }
                Text(
                    provider.baseUrl.ifBlank { "لم يُضف رابط" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    provider.model.ifBlank { "لم يُحدد موديل" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Outlined.Edit,
                contentDescription = "تعديل",
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}

@Composable
private fun ThemeChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                label,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        },
        modifier = modifier
    )
}

private fun shareBackup(context: Context, json: String) {
    runCatching {
        val folder = File(context.cacheDir, "backups").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
        val file = File(folder, "nova-ai-backup-$stamp.json")
        file.writeText(json)
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية من Nova AI")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "مشاركة النسخة الاحتياطية"))
    }
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes بايت"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f كيلوبايت", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f ميجابايت", bytes / (1024.0 * 1024.0))
}
