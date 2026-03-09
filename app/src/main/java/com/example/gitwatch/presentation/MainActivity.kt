package com.example.gitwatch.presentation

import android.content.Context
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.example.gitwatch.presentation.screens.*
import com.example.gitwatch.presentation.theme.GitwatchTheme
import com.example.gitwatch.presentation.viewmodel.GitWatchViewModel
import java.net.URLDecoder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            GitwatchTheme {
                AppScaffold {
                    val navController = rememberSwipeDismissableNavController()
                    val viewModel: GitWatchViewModel = viewModel()

                    // Vibrate on new webhook events
                    val hasNew by viewModel.hasNewEvents.collectAsState()
                    LaunchedEffect(hasNew) {
                        if (hasNew) {
                            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                            vibrator?.vibrate(
                                VibrationEffect.createWaveform(longArrayOf(0, 100, 80, 100), -1)
                            )
                        }
                    }

                    SwipeDismissableNavHost(
                        navController = navController,
                        startDestination = "home",
                    ) {
                        // Home - repo list
                        composable("home") {
                            HomeScreen(
                                viewModel = viewModel,
                                onRepoClick = { fullName ->
                                    navController.navigate("repo/${fullName}")
                                },
                                onEventsClick = {
                                    navController.navigate("events")
                                },
                            )
                        }

                        // Repo detail
                        composable("repo/{owner}/{repo}") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            RepoDetailScreen(
                                owner = owner,
                                repo = repo,
                                viewModel = viewModel,
                                onNavigate = { section ->
                                    navController.navigate("repo/$owner/$repo/$section")
                                },
                            )
                        }

                        // Branches
                        composable("repo/{owner}/{repo}/branches") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            BranchesScreen(
                                owner = owner,
                                repo = repo,
                                viewModel = viewModel,
                                onBranchClick = { branch ->
                                    navController.navigate("repo/$owner/$repo/commits/$branch")
                                },
                            )
                        }

                        // Commits (default branch)
                        composable("repo/{owner}/{repo}/commits") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            CommitsScreen(
                                owner = owner,
                                repo = repo,
                                branch = "main",
                                viewModel = viewModel,
                                onCommitClick = { sha ->
                                    navController.navigate("repo/$owner/$repo/commit/$sha")
                                },
                            )
                        }

                        // Commits (specific branch - URL encoded)
                        composable("repo/{owner}/{repo}/commits/{branch}") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            val branch = URLDecoder.decode(
                                entry.arguments?.getString("branch") ?: return@composable, "UTF-8"
                            )
                            CommitsScreen(
                                owner = owner,
                                repo = repo,
                                branch = branch,
                                viewModel = viewModel,
                                onCommitClick = { sha ->
                                    navController.navigate("repo/$owner/$repo/commit/$sha")
                                },
                            )
                        }

                        // Commit detail
                        composable("repo/{owner}/{repo}/commit/{sha}") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            val sha = entry.arguments?.getString("sha") ?: return@composable
                            CommitDetailScreen(
                                owner = owner,
                                repo = repo,
                                sha = sha,
                                viewModel = viewModel,
                            )
                        }

                        // Issues
                        composable("repo/{owner}/{repo}/issues") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            IssuesScreen(
                                owner = owner,
                                repo = repo,
                                viewModel = viewModel,
                                onIssueClick = { number ->
                                    navController.navigate("repo/$owner/$repo/issue/$number")
                                },
                            )
                        }

                        // Issue detail
                        composable("repo/{owner}/{repo}/issue/{number}") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            val number = entry.arguments?.getString("number")?.toIntOrNull() ?: return@composable
                            IssueDetailScreen(
                                owner = owner,
                                repo = repo,
                                number = number,
                                viewModel = viewModel,
                            )
                        }

                        // Pull Requests
                        composable("repo/{owner}/{repo}/pulls") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            PrListScreen(
                                owner = owner,
                                repo = repo,
                                viewModel = viewModel,
                                onPrClick = { number ->
                                    navController.navigate("repo/$owner/$repo/pr/$number")
                                },
                            )
                        }

                        // PR detail
                        composable("repo/{owner}/{repo}/pr/{number}") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            val number = entry.arguments?.getString("number")?.toIntOrNull() ?: return@composable
                            PrDetailScreen(
                                owner = owner,
                                repo = repo,
                                prNumber = number,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                            )
                        }

                        // Actions
                        composable("repo/{owner}/{repo}/actions") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            ActionsScreen(
                                owner = owner,
                                repo = repo,
                                viewModel = viewModel,
                            )
                        }

                        // Contributors
                        composable("repo/{owner}/{repo}/contributors") { entry ->
                            val owner = entry.arguments?.getString("owner") ?: return@composable
                            val repo = entry.arguments?.getString("repo") ?: return@composable
                            ContributorsScreen(
                                owner = owner,
                                repo = repo,
                                viewModel = viewModel,
                            )
                        }

                        // Webhook Events
                        composable("events") {
                            EventsScreen(
                                viewModel = viewModel,
                                onEventClick = { eventId ->
                                    navController.navigate("event/$eventId")
                                },
                            )
                        }

                        // Event detail
                        composable("event/{eventId}") { entry ->
                            val eventId = entry.arguments?.getString("eventId") ?: return@composable
                            EventDetailScreen(
                                eventId = eventId,
                                viewModel = viewModel,
                            )
                        }
                    }
                }
            }
        }
    }
}
