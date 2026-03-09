package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.gitwatch.data.model.RepoSummary
import com.example.gitwatch.presentation.viewmodel.GitWatchViewModel
import com.example.gitwatch.presentation.viewmodel.UiState

@Composable
fun HomeScreen(
    viewModel: GitWatchViewModel,
    onRepoClick: (String) -> Unit,
    onEventsClick: () -> Unit,
) {
    val reposState by viewModel.reposState.collectAsState()
    val hasNew by viewModel.hasNewEvents.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = reposState) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                TransformingLazyColumn(
                    contentPadding = contentPadding,
                    state = listState,
                ) {
                    // Header
                    item {
                        ListHeader(
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            SectionHeader("GitWatch", GwIconType.Repo, GwColors.Primary)
                        }
                    }

                    // Events button
                    item {
                        Card(
                            onClick = onEventsClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 4.dp),
                            ) {
                                GwIconCircle(GwIconType.Event, GwColors.Tertiary)
                                Text(
                                    "Events",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GwColors.OnSurface,
                                )
                                Spacer(Modifier.weight(1f))
                                if (hasNew) {
                                    Box(
                                        Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(GwColors.LiveGreen)
                                    )
                                }
                            }
                        }
                    }

                    // Repos
                    items(s.data, key = { it.fullName }) { repo ->
                        RepoCard(
                            repo = repo,
                            onClick = { onRepoClick(repo.fullName) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec),
                            transformation = SurfaceTransformation(transformationSpec),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RepoCard(
    repo: RepoSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation,
) {
    val langColor = repo.language?.let { GwColors.langColors[it] } ?: GwColors.Primary

    Card(
        onClick = onClick,
        modifier = modifier,
        transformation = transformation,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GwIconCircle(
                icon = if (repo.private) GwIconType.Lock else GwIconType.Repo,
                color = langColor,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = repo.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = GwColors.OnSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (repo.language != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(langColor)
                            )
                            Text(repo.language, fontSize = 9.sp, color = GwColors.OnSurfaceDim)
                        }
                    }
                    if (repo.stars > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            GwIcon(GwIconType.Star, tint = GwColors.Tertiary, modifier = Modifier.size(10.dp))
                            Text("${repo.stars}", fontSize = 9.sp, color = GwColors.OnSurfaceDim)
                        }
                    }
                    if (repo.openIssues > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            GwIcon(GwIconType.PullRequest, tint = GwColors.Success, modifier = Modifier.size(10.dp))
                            Text("${repo.openIssues}", fontSize = 9.sp, color = GwColors.OnSurfaceDim)
                        }
                    }
                }
            }
        }
    }
}
