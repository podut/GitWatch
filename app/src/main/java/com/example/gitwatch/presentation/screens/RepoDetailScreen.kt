package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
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

private data class MenuItem(
    val label: String,
    val route: String,
    val icon: GwIconType,
    val color: Color,
)

private val menuItems = listOf(
    MenuItem("Commits", "commits", GwIconType.Commit, GwColors.Primary),
    MenuItem("Branches", "branches", GwIconType.Branch, GwColors.Secondary),
    MenuItem("Issues", "issues", GwIconType.Issue, GwColors.Tertiary),
    MenuItem("Pull Requests", "pulls", GwIconType.PullRequest, GwColors.Success),
    MenuItem("Actions", "actions", GwIconType.Actions, GwColors.Warning),
    MenuItem("Contributors", "contributors", GwIconType.Contributors, GwColors.Accent),
)

@Composable
fun RepoDetailScreen(
    owner: String,
    repo: String,
    viewModel: GitWatchViewModel,
    onNavigate: (String) -> Unit,
) {
    val state by viewModel.repoDetailState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(owner, repo) {
        viewModel.loadRepoDetail(owner, repo)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                val r = s.data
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
                            Text(r.name, color = GwColors.OnSurface)
                        }
                    }

                    // Description
                    if (!r.description.isNullOrBlank()) {
                        item {
                            Text(
                                text = r.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = GwColors.OnSurfaceDim,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                            )
                        }
                    }

                    // Stats
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            StatBadge(GwIconType.Star, "${r.stars}", "Stars", GwColors.Tertiary)
                            StatBadge(GwIconType.Fork, "${r.forks}", "Forks", GwColors.Secondary)
                            StatBadge(
                                GwIconType.PullRequest, "${r.openIssues}", "Open", GwColors.Success,
                                modifier = Modifier.clickable { onNavigate("pulls") },
                            )
                        }
                    }

                    // Navigation menu
                    menuItems.forEach { item ->
                        item {
                            Card(
                                onClick = { onNavigate(item.route) },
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
                                    GwIconCircle(item.icon, item.color)
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = GwColors.OnSurface,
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
