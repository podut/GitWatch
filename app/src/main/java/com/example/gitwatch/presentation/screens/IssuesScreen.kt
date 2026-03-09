package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
fun IssuesScreen(
    owner: String,
    repo: String,
    viewModel: GitWatchViewModel,
    onIssueClick: (Int) -> Unit,
) {
    val state by viewModel.issuesState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(owner, repo) {
        viewModel.loadIssues(owner, repo)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    EmptyScreen("No open issues")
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
                                SectionHeader("Issues", GwIconType.Issue, GwColors.Tertiary)
                            }
                        }
                        items(s.data, key = { it.number }) { issue ->
                            Card(
                                onClick = { onIssueClick(issue.number) },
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
                                    GwIconCircle(GwIconType.Issue, GwColors.Tertiary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "#${issue.number} ${issue.title}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GwColors.OnSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "${issue.user} \u2022 ${formatTimeAgo(issue.createdAt)}",
                                                fontSize = 9.sp,
                                                color = GwColors.OnSurfaceDim,
                                            )
                                            if (issue.comments > 0) {
                                                Text(
                                                    text = "${issue.comments} comments",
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IssueDetailScreen(
    owner: String,
    repo: String,
    number: Int,
    viewModel: GitWatchViewModel,
) {
    val state by viewModel.issueDetailState.collectAsState()
    val listState = rememberTransformingLazyColumnState()

    LaunchedEffect(owner, repo, number) {
        viewModel.loadIssueDetail(owner, repo, number)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                val issue = s.data
                TransformingLazyColumn(
                    contentPadding = contentPadding,
                    state = listState,
                ) {
                    item {
                        Text(
                            text = "#${issue.number} ${issue.title}",
                            style = MaterialTheme.typography.titleSmall,
                            color = GwColors.OnSurface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val stateColor = if (issue.state == "open") GwColors.Success else GwColors.Error
                            Text(
                                text = issue.state,
                                fontSize = 9.sp,
                                color = stateColor,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(stateColor.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            Text(
                                text = "${issue.user} \u2022 ${formatTimeAgo(issue.createdAt)}",
                                fontSize = 10.sp,
                                color = GwColors.OnSurfaceDim,
                            )
                        }
                    }
                    if (issue.labels.isNotEmpty()) {
                        item {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                issue.labels.forEach { label ->
                                    Text(
                                        text = label,
                                        fontSize = 8.sp,
                                        color = Color.White,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(GwColors.Primary.copy(alpha = 0.5f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                    if (issue.body.isNotBlank()) {
                        item {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = issue.body.take(300),
                                style = MaterialTheme.typography.bodySmall,
                                color = GwColors.OnSurfaceDim,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                            )
                        }
                    }
                    if (issue.assignees.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GwIcon(GwIconType.Contributors, tint = GwColors.Accent, modifier = Modifier.padding(end = 2.dp))
                                Text(
                                    text = issue.assignees.joinToString(", "),
                                    fontSize = 10.sp,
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
