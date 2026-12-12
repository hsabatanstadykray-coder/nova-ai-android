package app.nova.chat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.nova.chat.data.ModelFetchResult
import app.nova.chat.data.Provider
import app.nova.chat.data.ProviderPresets
import app.nova.chat.data.ProviderType
import app.nova.chat.ui.components.ProviderBadge
import app.nova.chat.ui.components.StatusDot
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProviderEditorScreen(
    provider: Provider?,
    onBack: () -> Unit,
    onSave: (Provider) -> Unit,
    onDelete: (Provider) -> Unit,
    onFetchModels: (Provider, (ModelFetchResult) -> Unit) -> Unit
) {
    val initial = provider ?: ProviderPresets.providerFromPreset(ProviderPresets.byKey("openai"))
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var type by remember(initial.id) { mutableStateOf(initial.type) }
    var baseUrl by remember(initial.id) { mutableStateOf(initial.baseUrl) }
    var apiKey by remember(initial.id) { mutableStateOf(initial.apiKey) }
    var model by remember(initial.id) { mutableStateOf(initial.model) }
    var models by remember(initial.id) { mutableStateOf(initial.models) }
    var colorHex by remember(initial.id) { mutableStateOf(initial.colorHex) }
    var mark by remember(initial.id) { mutableStateOf(initial.mark) }
    var showKey by remember { mutableStateOf(false) }
    var loadingModels by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun draft(): Provider = Provider(
        id = provider?.id ?: UUID.randomUUID().toString(),
        name = name.trim().ifBlank { "مزوّد جديد" },
        type = type,
        baseUrl = baseUrl.trim(),
        apiKey = apiKey.trim(),
        model = model.trim(),
        models = (listOf(model.trim()) + models).filter { it.isNotBlank() }.distinct(),
        colorHex = colorHex,
        mark = mark.ifBlank { "AI" }
    )

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (provider == null) "إضافة مزوّد" else "تعديل المزوّد") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (provider == null) {
                Text(
                    "قوالب سريعة",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ProviderPresets.all.forEach { preset ->
                        AssistChip(
                            onClick = {
                                name = preset.name
                                type = preset.type
                                baseUrl = preset.baseUrl
                                model = preset.model
                                models = preset.models
                                colorHex = preset.colorHex
                                mark = preset.mark
                                fetchError = null
                                validationError = null
                            },
                            label = { Text(preset.name) }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProviderBadge(
                            provider = draft(),
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                name.ifBlank { "مزوّد جديد" },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusDot(configured = apiKey.isNotBlank() || baseUrl.contains("localhost") || baseUrl.contains("127.0.0.1"))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (apiKey.isNotBlank()) "تمت إضافة المفتاح" else "بانتظار مفتاح API",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("اسم المزوّد") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Text("نوع API", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == ProviderType.OPENAI,
                            onClick = { type = ProviderType.OPENAI },
                            label = { Text("OpenAI متوافق") }
                        )
                        FilterChip(
                            selected = type == ProviderType.GEMINI,
                            onClick = { type = ProviderType.GEMINI },
                            label = { Text("Google Gemini") }
                        )
                    }

                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = {
                            baseUrl = it
                            validationError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("رابط API") },
                        placeholder = { Text("https://api.example.com/v1") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    Text(
                        if (type == ProviderType.OPENAI) {
                            "سيُضاف /chat/completions تلقائيًا، و/models لجلب الموديلات."
                        } else {
                            "استخدم رابط Gemini الأساسي مثل https://generativelanguage.googleapis.com/v1beta"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = {
                            apiKey = it
                            validationError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("API Key") },
                        singleLine = true,
                        visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showKey = !showKey }) {
                                Icon(
                                    if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showKey) "إخفاء المفتاح" else "إظهار المفتاح"
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Text(
                        "يُحفظ المفتاح داخل تخزين التطبيق على جهازك فقط، ويُرسل إلى المزوّد الذي تختاره.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = model,
                        onValueChange = {
                            model = it
                            validationError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("اسم الموديل") },
                        placeholder = { Text("مثال: gpt-4o-mini") },
                        singleLine = true,
                        trailingIcon = {
                            if (loadingModels) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(19.dp),
                                    strokeWidth = 2.dp
                                )
                            } else {
                                IconButton(onClick = {
                                    val currentDraft = draft()
                                    loadingModels = true
                                    fetchError = null
                                    onFetchModels(currentDraft) { result ->
                                        loadingModels = false
                                        if (result.error != null) fetchError = result.error
                                        if (result.models.isNotEmpty()) {
                                            models = result.models
                                            if (model.isBlank()) model = result.models.first()
                                        }
                                    }
                                }) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = "جلب الموديلات")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp)
                    )

                    if (models.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            models.distinct().take(18).forEach { item ->
                                AssistChip(
                                    onClick = { model = item },
                                    label = {
                                        Text(
                                            item,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }

                    fetchError?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    validationError?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.40f)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = null,
                        modifier = Modifier.size(19.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "يمكنك ترك المفتاح فارغًا إذا كان الرابط يشير إلى خادم محلي مثل Ollama أو LM Studio. بالخوادم السحابية يجب إدخال مفتاح صالح.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = {
                    val url = baseUrl.trim()
                    when {
                        name.isBlank() -> validationError = "اكتب اسمًا للمزوّد."
                        !url.startsWith("http://") && !url.startsWith("https://") ->
                            validationError = "رابط API يجب أن يبدأ بـ http:// أو https://"
                        model.isBlank() -> validationError = "اكتب اسم الموديل أو اجلب القائمة."
                        else -> onSave(draft())
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(15.dp)
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
                Text("حفظ المزوّد", style = MaterialTheme.typography.labelLarge)
            }

            if (provider != null) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("حذف المزوّد", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (confirmDelete && provider != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("حذف ${provider.name}؟") },
            text = { Text("سيُحذف المزوّد ومفتاحه من هذا الجهاز.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete(provider)
                }) {
                    Text("حذف", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("إلغاء") }
            }
        )
    }
}
