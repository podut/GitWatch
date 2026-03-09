package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.gitwatch.presentation.viewmodel.GitWatchViewModel
import com.example.gitwatch.presentation.viewmodel.UiState

@Composable
fun ActionsScreen(
    owner: String,
    repo: String,
    viewModel: GitWatchViewModel,
) {
    val state by viewModel.actionsState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(owner, repo) {
        viewModel.loadActions(owner, repo)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    EmptyScreen("No workflow runs")
                } else {
                    TransformingLazyColumn(
                        contentPadding = contentPadding,
                        state = listState,
                    ) {
                        item {
                            ListHeader(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec),
                            ) {
                                SectionHeader("Actions", GwIconType.Actions, GwColors.Warning)
                            }
                        }
                        items(s.data, key = { it.id }) { run ->
                            val statusColor = when (run.conclusion) {
                                "success" -> GwColors.Success
                                "failure" -> GwColors.Error
                                "cancelled", "skipped" -> GwColors.OnSurfaceDim
                                else -> GwColors.Warning
                            }
                            Card(
                                onClick = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .transformedHeight(this, transformationSpec),
                                transformation = SurfaceTransformation(transformationSpec),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    // Canvas status indicator
                                    StatusDot(
                                        color = statusColor,
                                        conclusion = run.conclusion,
                                        modifier = Modifier.size(24.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = run.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GwColors.OnSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${run.branch} \u2022 ${run.headSha} \u2022 ${formatTimeAgo(run.createdAt)}",
                                            fontSize = 9.sp,
                                            color = GwColors.OnSurfaceDim,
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
}

@Composable
private fun StatusDot(
    color: Color,
    conclusion: String?,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.38f
        val sw = size.width * 0.1f

        // Background ring
        drawCircle(color.copy(alpha = 0.2f), r, Offset(cx, cy))
        drawCircle(color, r, Offset(cx, cy), style = Stroke(sw))

        when (conclusion) {
            "success" -> {
                // Checkmark
                drawLine(color, Offset(cx - r * 0.35f, cy), Offset(cx - r * 0.05f, cy + r * 0.3f), sw * 1.2f, StrokeCap.Round)
                drawLine(color, Offset(cx - r * 0.05f, cy + r * 0.3f), Offset(cx + r * 0.4f, cy - r * 0.3f), sw * 1.2f, StrokeCap.Round)
            }
            "failure" -> {
                // X mark
                val d = r * 0.28f
                drawLine(color, Offset(cx - d, cy - d), Offset(cx + d, cy + d), sw * 1.2f, StrokeCap.Round)
                drawLine(color, Offset(cx + d, cy - d), Offset(cx - d, cy + d), sw * 1.2f, StrokeCap.Round)
            }
            "cancelled" -> {
                // Dash
                drawLine(color, Offset(cx - r * 0.3f, cy), Offset(cx + r * 0.3f, cy), sw * 1.2f, StrokeCap.Round)
            }
            else -> {
                // Pending dot
                drawCircle(color, r * 0.25f, Offset(cx, cy))
            }
        }
    }
}
