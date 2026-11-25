package com.akiskounellis.dailytasks.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Material 3 12-sided "cookie" shape (320 × 320 artwork), the approved welcome stage. */
private const val COOKIE = "M 136.697 9.846 C 137.238 9.316 137.508 9.051 137.743 8.83 C 150.246 -2.943 169.754 -2.943 182.257 8.83 C 182.492 9.051 182.762 9.316 183.303 9.846 C 183.628 10.164 183.79 10.323 183.945 10.47 C 191.945 18.106 203.282 21.143 214.028 18.531 C 214.235 18.481 214.456 18.424 214.896 18.311 C 215.63 18.122 215.996 18.028 216.31 17.954 C 233.024 14.01 249.919 23.764 254.86 40.211 C 254.953 40.52 255.055 40.885 255.258 41.614 C 255.38 42.052 255.442 42.271 255.502 42.476 C 258.613 53.088 266.912 61.388 277.524 64.498 C 277.729 64.558 277.948 64.62 278.386 64.742 C 279.115 64.945 279.48 65.047 279.789 65.14 C 296.236 70.081 305.99 86.976 302.046 103.69 C 301.972 104.004 301.878 104.371 301.689 105.104 C 301.576 105.544 301.519 105.765 301.469 105.972 C 298.857 116.718 301.894 128.055 309.53 136.055 C 309.677 136.21 309.836 136.372 310.154 136.697 C 310.684 137.238 310.949 137.508 311.17 137.743 C 322.943 150.246 322.943 169.754 311.17 182.257 C 310.949 182.492 310.684 182.762 310.154 183.303 C 309.836 183.628 309.677 183.79 309.53 183.945 C 301.894 191.945 298.857 203.282 301.469 214.028 C 301.519 214.235 301.576 214.456 301.689 214.896 C 301.878 215.629 301.972 215.996 302.046 216.31 C 305.99 233.024 296.236 249.919 279.789 254.86 C 279.48 254.953 279.115 255.055 278.386 255.258 C 277.948 255.381 277.729 255.442 277.524 255.502 C 266.912 258.613 258.613 266.912 255.502 277.524 C 255.442 277.729 255.381 277.948 255.258 278.386 C 255.055 279.115 254.953 279.48 254.86 279.789 C 249.919 296.236 233.024 305.99 216.31 302.046 C 215.996 301.972 215.629 301.878 214.896 301.689 C 214.456 301.576 214.235 301.519 214.028 301.469 C 203.282 298.857 191.945 301.894 183.945 309.53 C 183.79 309.677 183.628 309.836 183.303 310.154 C 182.762 310.684 182.492 310.949 182.257 311.17 C 169.754 322.943 150.246 322.943 137.743 311.17 C 137.508 310.949 137.238 310.684 136.697 310.154 C 136.372 309.836 136.21 309.677 136.055 309.53 C 128.055 301.894 116.718 298.857 105.972 301.469 C 105.765 301.519 105.544 301.576 105.104 301.689 C 104.371 301.878 104.004 301.972 103.69 302.046 C 86.976 305.99 70.081 296.236 65.14 279.789 C 65.047 279.48 64.945 279.115 64.742 278.386 C 64.62 277.948 64.558 277.729 64.498 277.524 C 61.388 266.912 53.088 258.613 42.476 255.502 C 42.271 255.442 42.052 255.38 41.614 255.258 C 40.885 255.055 40.52 254.953 40.211 254.86 C 23.764 249.919 14.01 233.024 17.954 216.31 C 18.028 215.996 18.122 215.63 18.311 214.896 C 18.424 214.456 18.481 214.235 18.531 214.028 C 21.143 203.282 18.106 191.945 10.47 183.945 C 10.323 183.79 10.164 183.628 9.846 183.303 C 9.316 182.762 9.051 182.492 8.83 182.257 C -2.943 169.754 -2.943 150.246 8.83 137.743 C 9.051 137.508 9.316 137.238 9.846 136.697 C 10.164 136.372 10.323 136.21 10.47 136.055 C 18.106 128.055 21.143 116.718 18.531 105.972 C 18.481 105.765 18.424 105.544 18.311 105.104 C 18.122 104.371 18.028 104.004 17.954 103.69 C 14.01 86.976 23.764 70.081 40.211 65.14 C 40.52 65.047 40.885 64.945 41.614 64.742 C 42.052 64.62 42.271 64.558 42.476 64.498 C 53.088 61.388 61.388 53.088 64.498 42.476 C 64.558 42.271 64.62 42.052 64.742 41.614 C 64.945 40.885 65.047 40.52 65.14 40.211 C 70.081 23.764 86.976 14.01 103.69 17.954 C 104.004 18.028 104.371 18.122 105.104 18.311 C 105.544 18.424 105.765 18.481 105.972 18.531 C 116.718 21.143 128.055 18.106 136.055 10.47 C 136.21 10.323 136.372 10.164 136.697 9.846 Z"

/**
 * Welcome, as approved on 24 Nov: Tally on the cookie stage, then the "Daily Tasks" label, headline and body,
 * centred, with Get started at the bottom (same hierarchy as iOS, in M3 type).
 */
@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val cookie = remember { PathParser().parsePathString(COOKIE).toPath() }
    val cs = MaterialTheme.colorScheme
    // Approved stage: light, Tally on a secondary-container cookie; dark (2d "paper card on a quiet stage"),
    // a surface-container-high cookie with a soft primary glow behind the card.
    val dark = cs.surface.luminance() < 0.5f
    val stage = if (dark) cs.surfaceContainerHigh else cs.secondaryContainer
    val glow = cs.primary.copy(alpha = 0.16f)
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val minHeight = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = minHeight),
            // Top space, stage, then text and button: the stage sits centred in the space between.
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(64.dp))
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .widthIn(max = 264.dp)
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .semantics { contentDescription = "Tally, a smiling notecard, waving hello" },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        scale(size.width / 320f, pivot = androidx.compose.ui.geometry.Offset.Zero) {
                            drawPath(cookie, stage)
                        }
                        if (dark) {
                            // Inset 13.6% on each side, fading from 16% primary at the centre to transparent.
                            val radius = size.minDimension * (1f - 2 * 0.136f) / 2f
                            drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center = center, radius = radius), radius = radius)
                        }
                    }
                    Tally(mood = TallyMood.WELCOME, size = 184.dp, celebrate = 1)
                }
            }
            Column(
                Modifier.widthIn(max = MaxContentWidth).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "Daily Tasks",
                        // title-small emphasised
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Text(
                        "Make room for what matters.",
                        // display-small emphasised
                        // Balanced lines, like text-wrap: balance on the web.
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Medium, lineBreak = LineBreak.Heading),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
                    )
                    Text(
                        "A little more clarity, one task at a time.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Button(
                    onClick = onStart,
                    modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 32.dp).heightIn(min = 56.dp),
                ) {
                    Text("Get started")
                }
            }
        }
    }
}
