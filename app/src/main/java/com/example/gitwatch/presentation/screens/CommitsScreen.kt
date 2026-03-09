package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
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
fun CommitsScreen(
    owner: String,
    repo: String,
    branch: String,
    viewModel: GitWatchViewModel,
    onCommitClick: (String) -> Unit,
) {
    val state by viewModel.commitsState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(owner, repo, branch) {
        viewModel.loadCommits(owner, repo, branch)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    EmptyScreen("No commits")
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
                                SectionHeader(branch, GwIconType.Commit, GwColors.Primary)
                            }
                        }
                        items(s.data, key = { it.sha }) { commit ->
                            Card(
                                onClick = { onCommitClick(commit.sha) },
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
                                    // Timeline dot
                                    Canvas(modifier = Modifier.size(12.dp)) {
                                        val cx = size.width / 2f
                                        val cy = size.height / 2f
                                        drawCircle(GwColors.Primary, size.minDimension * 0.35f, Offset(cx, cy))
                                        drawCircle(GwColors.PrimaryDim.copy(alpha = 0.3f), size.minDimension * 0.5f, Offset(cx, cy))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = commit.message.lines().first(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GwColors.OnSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${commit.sha} \u2022 ${commit.author} \u2022 ${formatTimeAgo(commit.date)}",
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
fun CommitDetailScreen(
    owner: String,
    repo: String,
    sha: String,
    viewModel: GitWatchViewModel,
) {
    val state by viewModel.commitDetailState.collectAsState()
    val listState = rememberTransformingLazyColumnState()

    LaunchedEffect(owner, repo, sha) {
        viewModel.loadCommitDetail(owner, repo, sha)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                val c = s.data
                TransformingLazyColumn(
                    contentPadding = contentPadding,
                    state = listState,
                ) {
                    // Message
                    item {
                        Text(
                            text = c.message,
                            style = MaterialTheme.typography.titleSmall,
                            color = GwColors.OnSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    // Stats
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = c.sha,
                                fontSize = 9.sp,
                                color = GwColors.OnSurfaceDim,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("+${c.additions}", fontSize = 10.sp, color = GwColors.DiffAddText)
                            Text("-${c.deletions}", fontSize = 10.sp, color = GwColors.DiffRemoveText)
                            Text("${c.files.size} files", fontSize = 10.sp, color = GwColors.OnSurfaceDim)
                        }
                    }
                    // Files
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 2.dp),
                        ) {
                            c.files.take(8).forEach { file ->
                                Text(
                                    text = file,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = GwColors.Secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    // Diff
                    if (c.diffSummary.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            DiffBlock(c.diffSummary, maxLines = 12)
                        }
                    }
                }
            }
        }
    }
}
