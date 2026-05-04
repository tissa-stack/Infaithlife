package com.infaithlife.android.presentation.profile

import android.webkit.WebView
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.infaithlife.android.BuildConfig
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter

@Composable
fun LegalDocumentScreen(
    documentKey: String,
    title: String,
    onBack: () -> Unit,
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
    viewModel: LegalContentViewModel = hiltViewModel(),
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val ui by viewModel.uiState.collectAsStateWithLifecycle()
    val isDark = isSystemInDarkTheme()
    val onBackground = MaterialTheme.colorScheme.onBackground
    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val colorSchemeMeta = if (isDark) "dark" else "light"

    LaunchedEffect(documentKey) {
        viewModel.load(documentKey)
    }

    val formattedHtml = remember(ui.payload, background, onBackground, primary, colorSchemeMeta) {
        ui.payload?.let {
            wrapLegalDocumentForWebView(
                raw = it,
                background = background,
                onBackground = onBackground,
                link = primary,
                colorSchemeMeta = colorSchemeMeta,
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = 24.dp,
                end = 24.dp,
                top = 30.dp + statusBarsTopPadding,
                bottom = 10.dp + contentBottomPadding,
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.profile_edit_back_content_description),
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(18.dp)
                    .clickable(onClick = onBack),
                tint = onBackground
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = title,
                modifier = Modifier.padding(top = 4.dp),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when {
                ui.loading -> LegalDocumentShimmer(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                )

                ui.errorMessage != null -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = ui.errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { viewModel.retry() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.network_connectivity_retry),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        )
                    }
                }

                formattedHtml != null -> {
                    val html = formattedHtml
                    key(html) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { context ->
                                WebView(context).apply {
                                    settings.javaScriptEnabled = false
                                    settings.domStorageEnabled = false
                                }
                            },
                            update = { webView ->
                                webView.loadDataWithBaseURL(
                                    BuildConfig.API_BASE_URL,
                                    html,
                                    "text/html",
                                    "UTF-8",
                                    null,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegalDocumentShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(10) { index ->
            ShimmerBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (index % 3 == 0) 18.dp else 14.dp),
                shape = RoundedCornerShape(8.dp),
            )
        }
    }
}

private fun Color.toCssRgb(): String {
    fun c(channel: Float) = (channel * 255f).toInt().coerceIn(0, 255)
    return "rgb(${c(red)},${c(green)},${c(blue)})"
}

private fun escapeHtmlMinimal(text: String): String = buildString(text.length + 8) {
    for (ch in text) {
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(ch)
        }
    }
}

internal fun wrapLegalDocumentForWebView(
    raw: String,
    background: Color,
    onBackground: Color,
    link: Color,
    colorSchemeMeta: String,
): String {
    val inner = raw.trim()
    if (inner.contains("<html", ignoreCase = true)) {
        return inner
    }

    val bg = background.toCssRgb()
    val fg = onBackground.toCssRgb()
    val a = link.toCssRgb()

    val bodyInner = if (inner.startsWith("<")) {
        inner
    } else {
        "<pre style=\"white-space:pre-wrap;word-wrap:break-word;font-family:inherit;margin:0;\">${
            escapeHtmlMinimal(inner)
        }</pre>"
    }

    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8"/>
          <meta name="viewport" content="width=device-width, initial-scale=1"/>
          <meta name="color-scheme" content="$colorSchemeMeta"/>
          <style>
            html,body{margin:0;padding:0;background:$bg;color:$fg;}
            body{padding:16px;font-family:sans-serif;line-height:1.45;}
            a{color:$a;}
            pre{margin:0;}
          </style>
        </head>
        <body>$bodyInner</body>
        </html>
    """.trimIndent()
}
