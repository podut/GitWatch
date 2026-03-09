package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import java.net.URLEncoder

@Composable
fun BranchesScreen(
    owner: String,
    repo: String,
    viewModel: GitWatchViewModel,
    onBranchClick: (String) -> Unit,
) {
    val state by viewModel.branchesState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(owner, repo) {
        viewModel.loadBranches(owner, repo)
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    EmptyScreen("No branches")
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
                                SectionHeader("Branches", GwIconType.Branch, GwColors.Secondary)
                            }
                        }
                        items(s.data, key = { it.name }) { branch ->
                            Card(
                                onClick = { onBranchClick(URLEncoder.encode(branch.name, "UTF-8")) },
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
                                    GwIconCircle(GwIconType.Branch, GwColors.Secondary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = branch.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = GwColors.Secondary,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = branch.sha,
                                                fontSize = 9.sp,
                                                color = GwColors.OnSurfaceDim,
                                            )
                                            if (branch.protected) {
                                                Text(
                                                    text = "protected",
                                                    fontSize = 8.sp,
                                                    color = GwColors.Warning,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(GwColors.Warning.copy(alpha = 0.15f))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp),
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
