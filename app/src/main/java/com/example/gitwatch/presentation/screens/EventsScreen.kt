package com.example.gitwatch.presentation.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.example.gitwatch.data.model.PushEvent
import com.example.gitwatch.presentation.viewmodel.GitWatchViewModel
import com.example.gitwatch.presentation.viewmodel.UiState

@Composable
fun EventsScreen(
    viewModel: GitWatchViewModel,
    onEventClick: (String) -> Unit,
) {
    val state by viewModel.eventsState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(Unit) {
        viewModel.markEventsSeen()
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        when (val s = state) {
            is UiState.Loading -> LoadingScreen()
            is UiState.Error -> ErrorScreen(s.message)
            is UiState.Success -> {
                if (s.data.isEmpty()) {
                    EmptyScreen("No webhook events yet")
                } else {
                    val (newEvents, historyEvents) = s.data.partition { !it.seen }

                    TransformingLazyColumn(
                        contentPadding = contentPadding,
                        state = listState,
                    ) {
                        if (newEvents.isNotEmpty()) {
                            item {
                                ListHeader(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .transformedHeight(this, transformationSpec),
                                    transformation = SurfaceTransformation(transformationSpec),
                                ) {
                                    SectionHeader("RECENT", GwIconType.Event, GwColors.LiveGreen)
                                }
                            }
                            items(newEvents, key = { it.id }) { event ->
                                EventCard(event, transformationSpec, onEventClick = {
                                    viewModel.markEventAsSeen(event.id)
                                    onEventClick(event.id)
                                })
                            }
                        }

                        if (historyEvents.isNotEmpty()) {
                            item {
                                ListHeader(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .transformedHeight(this, transformationSpec),
                                    transformation = SurfaceTransformation(transformationSpec),
                                ) {
                                    SectionHeader("HISTORY", null, GwColors.OnSurfaceDim)
                                }
                            }
                            items(historyEvents, key = { it.id }) { event ->
                                EventCard(event, transformationSpec, onEventClick = {
                                    onEventClick(event.id)
                                })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnScope.EventCard(
    event: PushEvent,
    transformationSpec: androidx.wear.compose.material3.lazy.TransformationSpec,
    onEventClick: (String) -> Unit,
) {
    Card(
        onClick = { onEventClick(event.id) },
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
            if (!event.seen) {
                PulseIndicator(modifier = Modifier.size(12.dp))
            } else {
                GwIconCircle(GwIconType.Event, GwColors.OnSurfaceDisabled, size = 12.dp, iconSize = 8.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.commitMessage.lines().first(),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (event.seen) GwColors.OnSurfaceDim else GwColors.OnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${event.repo} \u2022 ${event.branch}",
                    fontSize = 9.sp,
                    color = if (event.seen) GwColors.OnSurfaceDisabled else GwColors.Secondary,
                )
                Text(
                    text = "${event.commitSha} \u2022 ${formatTimeAgo(event.timestamp)}",
                    fontSize = 9.sp,
                    color = GwColors.OnSurfaceDim,
                )
            }
        }
    }
}

@Composable
private fun PulseIndicator(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        // Outer glow ring
        drawCircle(
            GwColors.LiveGreen.copy(alpha = 0.25f),
            size.minDimension * 0.48f,
            Offset(cx, cy),
        )
        // Outer ring
        drawCircle(
            GwColors.LiveGreen.copy(alpha = 0.5f),
            size.minDimension * 0.38f,
            Offset(cx, cy),
            style = Stroke(size.width * 0.08f),
        )
        // Inner dot
        drawCircle(GwColors.LiveGreen, size.minDimension * 0.22f, Offset(cx, cy))
    }
}

@Composable
fun EventDetailScreen(
    eventId: String,
    viewModel: GitWatchViewModel,
) {
    val state by viewModel.eventsState.collectAsState()
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val event = (state as? UiState.Success)?.data?.find { it.id == eventId }

    if (event == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GwIcon(GwIconType.Cross, tint = GwColors.Error, modifier = Modifier.size(24.dp))
                Text("Event not found", color = GwColors.Error, fontSize = 11.sp)
            }
        }
        return
    }

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
            state = listState,
        ) {
            // Header with commit icon
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    SectionHeader("Push Event", GwIconType.Commit, GwColors.Primary)
                }
            }

            // Commit message card
            item {
                Card(
                    onClick = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec),
                    transformation = SurfaceTransformation(transformationSpec),
                ) {
                    Column {
                        Text(
                            text = event.commitMessage.lines().first(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = GwColors.OnSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                        // Extra commit lines if multiline
                        val extraLines = event.commitMessage.lines().drop(1)
                            .joinToString("\n").trim()
                        if (extraLines.isNotBlank()) {
                            Text(
                                text = extraLines.take(120),
                                fontSize = 10.sp,
                                color = GwColors.OnSurfaceDim,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                    }
                }
            }

            // Metadata badges
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Branch badge
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(GwColors.Secondary.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    ) {
                        GwIcon(GwIconType.Branch, tint = GwColors.Secondary, modifier = Modifier.size(10.dp))
                        Text(event.branch, fontSize = 9.sp, color = GwColors.Secondary)
                    }
                    // SHA badge
                    Text(
                        text = event.commitSha,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        color = GwColors.Accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(GwColors.Accent.copy(alpha = 0.12f))
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                    )
                }
            }

            // Author + time
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    GwIcon(GwIconType.Contributors, tint = GwColors.OnSurfaceDim, modifier = Modifier.size(10.dp))
                    Text(
                        text = "${event.author} \u2022 ${formatTimeAgo(event.timestamp)}",
                        fontSize = 10.sp,
                        color = GwColors.OnSurfaceDim,
                    )
                }
            }

            // Files changed
            if (event.filesChanged.isNotEmpty()) {
                item {
                    Card(
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec),
                        transformation = SurfaceTransformation(transformationSpec),
                    ) {
                        Column {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                GwIcon(GwIconType.Repo, tint = GwColors.Primary, modifier = Modifier.size(12.dp))
                                Text(
                                    "${event.filesChanged.size} files changed",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GwColors.OnSurface,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            event.filesChanged.take(5).forEach { file ->
                                Text(
                                    text = file,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = GwColors.Secondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(vertical = 1.dp),
                                )
                            }
                            if (event.filesChanged.size > 5) {
                                Text(
                                    text = "+${event.filesChanged.size - 5} more",
                                    fontSize = 9.sp,
                                    color = GwColors.OnSurfaceDim,
                                )
                            }
                        }
                    }
                }
            }

            // Diff preview
            if (event.diffPreview.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    DiffBlock(event.diffPreview, maxLines = 12)
                }
            }
        }
    }
}
