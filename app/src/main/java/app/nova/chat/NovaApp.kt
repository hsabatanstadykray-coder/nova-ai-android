package app.nova.chat

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import app.nova.chat.ui.components.BrandMark
import app.nova.chat.ui.screens.ChatScreen
import app.nova.chat.ui.screens.ProviderEditorScreen
import app.nova.chat.ui.screens.SettingsScreen
import app.nova.chat.ui.theme.NovaBg
import app.nova.chat.ui.theme.NovaMint
import app.nova.chat.ui.theme.NovaTheme
import app.nova.chat.ui.theme.NovaViolet
import kotlinx.coroutines.delay

@Composable
fun NovaApp(viewModel: ChatViewModel = viewModel()) {
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var addingProvider by rememberSaveable { mutableStateOf(false) }
    var editingProviderId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(1400)
        showSplash = false
    }

    val darkTheme = when (viewModel.settings.themeMode) {
        "light" -> false
        "system" -> androidx.compose.foundation.isSystemInDarkTheme()
        else -> true
    }
    ApplySystemBars(dark = darkTheme || showSplash)

    NovaTheme(themeMode = viewModel.settings.themeMode) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Crossfade(targetState = showSplash, animationSpec = tween(380), label = "splash") { splash ->
                if (splash) {
                    NovaSplash()
                } else {
                    val editorOpen = addingProvider || editingProviderId != null
                    val editingProvider = viewModel.providers.firstOrNull { it.id == editingProviderId }

                    BackHandler(enabled = editorOpen) {
                        addingProvider = false
                        editingProviderId = null
                    }
                    BackHandler(enabled = showSettings && !editorOpen) {
                        showSettings = false
                    }

                    when {
                        editorOpen -> ProviderEditorScreen(
                            provider = editingProvider,
                            onBack = {
                                addingProvider = false
                                editingProviderId = null
                            },
                            onSave = { provider ->
                                viewModel.addOrUpdateProvider(provider)
                                addingProvider = false
                                editingProviderId = null
                                showSettings = true
                            },
                            onDelete = { provider ->
                                viewModel.deleteProvider(provider.id)
                                editingProviderId = null
                                showSettings = true
                            },
                            onFetchModels = { provider, callback ->
                                viewModel.fetchModels(provider, callback)
                            }
                        )
                        showSettings -> SettingsScreen(
                            viewModel = viewModel,
                            onBack = { showSettings = false },
                            onAddProvider = {
                                addingProvider = true
                                editingProviderId = null
                            },
                            onEditProvider = { provider ->
                                editingProviderId = provider.id
                                addingProvider = false
                            }
                        )
                        else -> ChatScreen(
                            viewModel = viewModel,
                            onOpenSettings = { showSettings = true }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaSplash() {
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        logoAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        logoScale.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        progress.animateTo(1f, tween(1150, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0B0D17), NovaBg, Color(0xFF071512))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGlow(Offset(size.width * 0.5f, size.height * 0.39f), size.minDimension * 0.58f, NovaViolet)
            drawGlow(Offset(size.width * 0.84f, size.height * 0.78f), size.minDimension * 0.35f, NovaMint)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(modifier = Modifier.size(124.dp), contentAlignment = Alignment.Center) {
                BrandMark(
                    size = 104.dp,
                    corner = 32.dp,
                    modifier = Modifier
                        .padding(4.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                )
            }
            Spacer(Modifier.height(26.dp))
            Text(
                text = "Nova AI",
                color = Color(0xFFF7F8FC),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.2.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "مساعدك الذكي، بمزوّدك الخاص",
                color = Color(0xFFA8AFC2),
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(42.dp))
            LinearProgressIndicator(
                progress = { progress.value.coerceIn(0f, 1f) },
                modifier = Modifier.size(width = 128.dp, height = 3.dp),
                color = NovaMint,
                trackColor = Color.White.copy(alpha = 0.08f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "OpenAI · OpenRouter · NVIDIA · Grok · DeepSeek · Gemini",
                color = Color(0xFF6E7487),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp)
            )
        }
    }
}

private fun DrawScope.drawGlow(center: Offset, radius: Float, color: Color) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.22f), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

@Composable
private fun ApplySystemBars(dark: Boolean) {
    val view = LocalView.current
    SideEffect {
        val activity = view.context as? Activity ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(activity.window, view)
        controller.isAppearanceLightStatusBars = !dark
        controller.isAppearanceLightNavigationBars = !dark
    }
}
