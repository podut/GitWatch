package com.example.gitwatch.presentation.screens

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Card
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import com.example.gitwatch.presentation.viewmodel.ActionState
import com.example.gitwatch.presentation.viewmodel.GitWatchViewModel
import com.example.gitwatch.presentation.viewmodel.UiState
import kotlinx.coroutines.delay

@Composable
fun PrListScreen(
    owner: String,
    repo: String,
    viewModel: GitWatchViewModel,
    onPrClick: (Int) -> Unit,
) {
    val state by viewModel.pullsState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(owner, repo) {
        viewModel.loadPulls(owner, repo)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    EmptyScreen("No open PRs")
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
                                SectionHeader("Pull Requests", GwIconType.PullRequest, GwColors.Success)
                            }
                        }
                        items(s.data, key = { it.number }) { pr ->
                            Card(
                                onClick = { onPrClick(pr.number) },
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
                                    GwIconCircle(GwIconType.PullRequest, GwColors.Success)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pr.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GwColors.OnSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${pr.headBranch} \u2192 ${pr.baseBranch}",
                                            fontSize = 9.sp,
                                            color = GwColors.Secondary,
                                        )
                                        Text(
                                            text = pr.user,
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
fun PrDetailScreen(
    owner: String,
    repo: String,
    prNumber: Int,
    viewModel: GitWatchViewModel,
    onBack: () -> Unit,
) {
    val detailState by viewModel.prDetailState.collectAsState()
    val actionState by viewModel.actionState.collectAsState()
    val context = LocalContext.current

    // Track which action was performed
    val lastAction = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("merge") }

    LaunchedEffect(owner, repo, prNumber) {
        viewModel.loadPrDetail(owner, repo, prNumber)
    }

    LaunchedEffect(actionState) {
        if (actionState is ActionState.Done && (actionState as ActionState.Done).success) {
            vibrate(context)
            delay(1500)
            viewModel.resetAction()
            onBack()
        }
    }

    // Action overlays
    when (val action = actionState) {
        is ActionState.Done -> {
            if (action.success) {
                val isMerge = lastAction.value == "merge"
                val overlayColor = if (isMerge) GwColors.Success else GwColors.Warning
                val overlayIcon = if (isMerge) GwIconType.Check else GwIconType.Cross
                val overlayText = if (isMerge) "Merged!" else "Closed"
                // Success overlay
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    overlayColor.copy(alpha = 0.3f),
                                    GwColors.Background,
                                ),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GwIcon(overlayIcon, tint = overlayColor, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text(overlayText, style = MaterialTheme.typography.titleMedium, color = overlayColor)
                    }
                }
            } else {
                // Error overlay
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    GwColors.Error.copy(alpha = 0.3f),
                                    GwColors.Background,
                                ),
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        GwIcon(GwIconType.Cross, tint = GwColors.Error, modifier = Modifier.size(32.dp))
                        Text(
                            action.message.take(60),
                            fontSize = 11.sp,
                            color = GwColors.Error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                        Button(onClick = { viewModel.resetAction() }) { Text("Back") }
                    }
                }
            }
            return
        }
        is ActionState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
            return
        }
        else -> {}
    }

    // PR Detail content
    when (val s = detailState) {
        is UiState.Loading -> LoadingScreen()
        is UiState.Error -> ErrorScreen(s.message)
        is UiState.Success -> {
            val pr = s.data
            val listState = rememberTransformingLazyColumnState()

            ScreenScaffold(scrollState = listState) { contentPadding ->
                TransformingLazyColumn(
                    contentPadding = contentPadding,
                    state = listState,
                ) {
                    item {
                        Text(
                            text = pr.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = GwColors.OnSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    item {
                        Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "${pr.headBranch} \u2192 ${pr.baseBranch}",
                                fontSize = 10.sp,
                                color = GwColors.Secondary,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(top = 2.dp),
                            ) {
                                Text("+${pr.additions}", fontSize = 10.sp, color = GwColors.DiffAddText)
                                Text("-${pr.deletions}", fontSize = 10.sp, color = GwColors.DiffRemoveText)
                                Text("${pr.changedFiles} files", fontSize = 10.sp, color = GwColors.OnSurfaceDim)
                            }
                        }
                    }
                    if (pr.body.isNotBlank()) {
                        item {
                            Text(
                                text = pr.body.take(120),
                                style = MaterialTheme.typography.bodySmall,
                                color = GwColors.OnSurfaceDim,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (pr.diffSummary.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            DiffBlock(pr.diffSummary, maxLines = 8)
                        }
                    }
                    // Action buttons
                    item {
                        Spacer(Modifier.height(8.dp))
                        if (!pr.mergeable) {
                            Text(
                                "Cannot merge: Conflicts or pending checks",
                                color = GwColors.Error,
                                fontSize = 9.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                enabled = pr.mergeable,
                                onClick = {
                                    lastAction.value = "merge"
                                    viewModel.mergePull(owner, repo, pr.number)
                                },
                                modifier = Modifier.weight(1f),
                                colors = if (pr.mergeable) {
                                    ButtonDefaults.buttonColors(containerColor = GwColors.Success)
                                } else {
                                    ButtonDefaults.buttonColors(containerColor = GwColors.BackgroundDim)
                                },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    GwIcon(GwIconType.Check, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text("MERGE", fontSize = 10.sp, color = Color.White)
                                }
                            }
                            Button(
                                onClick = {
                                    lastAction.value = "reject"
                                    viewModel.rejectPull(owner, repo, pr.number)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = GwColors.Error),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    GwIcon(GwIconType.Cross, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Text("DECLINE", fontSize = 10.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun vibrate(context: Context) {
    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    vibrator?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
}
