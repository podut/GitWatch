package com.example.gitwatch.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gitwatch.data.api.GitWatchApi
import com.example.gitwatch.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed class UiState<out T> {
    data object Loading : UiState<Nothing>()
    data class Success<T>(val data: T) : UiState<T>()
    data class Error(val message: String) : UiState<Nothing>()
}

sealed class ActionState {
    data object Idle : ActionState()
    data object Loading : ActionState()
    data class Done(val success: Boolean, val message: String) : ActionState()
}

class GitWatchViewModel : ViewModel() {
    val api = GitWatchApi.create()

    // ── Cache maps ──
    private val MAX_CACHE_SIZE = 15
    private val repoDetailCache = mutableMapOf<String, RepoDetail>()
    private val branchesCache = mutableMapOf<String, List<BranchInfo>>()
    private val commitsCache = mutableMapOf<String, List<CommitInfo>>()
    private val commitDetailCache = mutableMapOf<String, CommitDetail>()
    private val issuesCache = mutableMapOf<String, List<IssueInfo>>()
    private val issueDetailCache = mutableMapOf<String, IssueDetail>()
    private val pullsCache = mutableMapOf<String, List<PrSummary>>()
    private val prDetailCache = mutableMapOf<String, PrDetail>()
    private val actionsCache = mutableMapOf<String, List<WorkflowRun>>()
    private val contributorsCache = mutableMapOf<String, List<ContributorInfo>>()

    private fun <K, V> manageCache(cache: MutableMap<K, V>, key: K, value: V) {
        if (cache.size >= MAX_CACHE_SIZE && !cache.containsKey(key)) {
            val oldestKey = cache.keys.firstOrNull()
            if (oldestKey != null) cache.remove(oldestKey)
        }
        cache[key] = value
    }

    // Track last sync time per cache key
    private val lastSyncTime = mutableMapOf<String, Long>()
    private val SYNC_INTERVAL = 120_000L // 2 minutes

    // ── Exposed StateFlows (current view) ──
    private val _userState = MutableStateFlow<UiState<UserInfo>>(UiState.Loading)
    val userState: StateFlow<UiState<UserInfo>> = _userState

    private val _reposState = MutableStateFlow<UiState<List<RepoSummary>>>(UiState.Loading)
    val reposState: StateFlow<UiState<List<RepoSummary>>> = _reposState

    private val _repoDetailState = MutableStateFlow<UiState<RepoDetail>>(UiState.Loading)
    val repoDetailState: StateFlow<UiState<RepoDetail>> = _repoDetailState

    private val _branchesState = MutableStateFlow<UiState<List<BranchInfo>>>(UiState.Loading)
    val branchesState: StateFlow<UiState<List<BranchInfo>>> = _branchesState

    private val _commitsState = MutableStateFlow<UiState<List<CommitInfo>>>(UiState.Loading)
    val commitsState: StateFlow<UiState<List<CommitInfo>>> = _commitsState

    private val _commitDetailState = MutableStateFlow<UiState<CommitDetail>>(UiState.Loading)
    val commitDetailState: StateFlow<UiState<CommitDetail>> = _commitDetailState

    private val _issuesState = MutableStateFlow<UiState<List<IssueInfo>>>(UiState.Loading)
    val issuesState: StateFlow<UiState<List<IssueInfo>>> = _issuesState

    private val _issueDetailState = MutableStateFlow<UiState<IssueDetail>>(UiState.Loading)
    val issueDetailState: StateFlow<UiState<IssueDetail>> = _issueDetailState

    private val _pullsState = MutableStateFlow<UiState<List<PrSummary>>>(UiState.Loading)
    val pullsState: StateFlow<UiState<List<PrSummary>>> = _pullsState

    private val _prDetailState = MutableStateFlow<UiState<PrDetail>>(UiState.Loading)
    val prDetailState: StateFlow<UiState<PrDetail>> = _prDetailState

    private val _actionsState = MutableStateFlow<UiState<List<WorkflowRun>>>(UiState.Loading)
    val actionsState: StateFlow<UiState<List<WorkflowRun>>> = _actionsState

    private val _contributorsState = MutableStateFlow<UiState<List<ContributorInfo>>>(UiState.Loading)
    val contributorsState: StateFlow<UiState<List<ContributorInfo>>> = _contributorsState

    private val _actionState = MutableStateFlow<ActionState>(ActionState.Idle)
    val actionState: StateFlow<ActionState> = _actionState

    private val _eventsState = MutableStateFlow<UiState<List<PushEvent>>>(UiState.Loading)
    val eventsState: StateFlow<UiState<List<PushEvent>>> = _eventsState

    private val _hasNewEvents = MutableStateFlow(false)
    val hasNewEvents: StateFlow<Boolean> = _hasNewEvents

    private var lastSeenEventId: String? = null
    private var pollingActive = true

    init {
        loadUser()
        loadRepos()
        startEventPolling()
    }

    private fun needsSync(key: String): Boolean {
        val last = lastSyncTime[key] ?: return true
        return System.currentTimeMillis() - last > SYNC_INTERVAL
    }

    private fun markSynced(key: String) {
        lastSyncTime[key] = System.currentTimeMillis()
    }

    private fun startEventPolling() {
        viewModelScope.launch {
            while (pollingActive) {
                loadEvents()
                delay(15_000L)
            }
        }
    }

    // ── User ──
    fun loadUser() {
        if (_userState.value is UiState.Success) return
        viewModelScope.launch {
            try {
                val user = withContext(Dispatchers.IO) { api.getUser() }
                _userState.value = UiState.Success(user)
            } catch (e: Exception) {
                _userState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Repos ──
    fun loadRepos(force: Boolean = false) {
        if (!force && _reposState.value is UiState.Success && !needsSync("repos")) return
        viewModelScope.launch {
            try {
                val repos = withContext(Dispatchers.IO) { api.listRepos() }
                _reposState.value = UiState.Success(repos)
                markSynced("repos")
            } catch (e: Exception) {
                if (_reposState.value !is UiState.Success) {
                    _reposState.value = UiState.Error("Offline - Reîncearcă")
                }
            }
        }
    }

    // ── Repo detail ──
    fun loadRepoDetail(owner: String, repo: String) {
        val key = "$owner/$repo"
        val cached = repoDetailCache[key]
        if (cached != null) {
            _repoDetailState.value = UiState.Success(cached)
            if (!needsSync("detail:$key")) return
        } else {
            _repoDetailState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val detail = withContext(Dispatchers.IO) { api.getRepo(owner, repo) }
                manageCache(repoDetailCache, key, detail)
                _repoDetailState.value = UiState.Success(detail)
                markSynced("detail:$key")
            } catch (e: Exception) {
                if (cached == null) _repoDetailState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Branches ──
    fun loadBranches(owner: String, repo: String) {
        val key = "$owner/$repo"
        val cached = branchesCache[key]
        if (cached != null) {
            _branchesState.value = UiState.Success(cached)
            if (!needsSync("branches:$key")) return
        } else {
            _branchesState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val branches = withContext(Dispatchers.IO) { api.listBranches(owner, repo) }
                manageCache(branchesCache, key, branches)
                _branchesState.value = UiState.Success(branches)
                markSynced("branches:$key")
            } catch (e: Exception) {
                if (cached == null) _branchesState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Commits ──
    fun loadCommits(owner: String, repo: String, branch: String) {
        val key = "$owner/$repo/$branch"
        val cached = commitsCache[key]
        if (cached != null) {
            _commitsState.value = UiState.Success(cached)
            if (!needsSync("commits:$key")) return
        } else {
            _commitsState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val commits = withContext(Dispatchers.IO) { api.listCommits(owner, repo, branch) }
                manageCache(commitsCache, key, commits)
                _commitsState.value = UiState.Success(commits)
                markSynced("commits:$key")
            } catch (e: Exception) {
                if (cached == null) _commitsState.value = UiState.Error("Offline")
            }
        }
    }

    fun loadCommitDetail(owner: String, repo: String, sha: String) {
        val key = "$owner/$repo/$sha"
        val cached = commitDetailCache[key]
        if (cached != null) {
            _commitDetailState.value = UiState.Success(cached)
            return // commit details don't change
        }
        _commitDetailState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val detail = withContext(Dispatchers.IO) { api.getCommit(owner, repo, sha) }
                manageCache(commitDetailCache, key, detail)
                _commitDetailState.value = UiState.Success(detail)
            } catch (e: Exception) {
                _commitDetailState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Issues ──
    fun loadIssues(owner: String, repo: String) {
        val key = "$owner/$repo"
        val cached = issuesCache[key]
        if (cached != null) {
            _issuesState.value = UiState.Success(cached)
            if (!needsSync("issues:$key")) return
        } else {
            _issuesState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val issues = withContext(Dispatchers.IO) { api.listIssues(owner, repo) }
                manageCache(issuesCache, key, issues)
                _issuesState.value = UiState.Success(issues)
                markSynced("issues:$key")
            } catch (e: Exception) {
                if (cached == null) _issuesState.value = UiState.Error("Offline")
            }
        }
    }

    fun loadIssueDetail(owner: String, repo: String, number: Int) {
        val key = "$owner/$repo/$number"
        val cached = issueDetailCache[key]
        if (cached != null) {
            _issueDetailState.value = UiState.Success(cached)
            if (!needsSync("issueDetail:$key")) return
        } else {
            _issueDetailState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val detail = withContext(Dispatchers.IO) { api.getIssue(owner, repo, number) }
                manageCache(issueDetailCache, key, detail)
                _issueDetailState.value = UiState.Success(detail)
                markSynced("issueDetail:$key")
            } catch (e: Exception) {
                if (cached == null) _issueDetailState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Pull Requests ──
    fun loadPulls(owner: String, repo: String) {
        val key = "$owner/$repo"
        val cached = pullsCache[key]
        if (cached != null) {
            _pullsState.value = UiState.Success(cached)
            if (!needsSync("pulls:$key")) return
        } else {
            _pullsState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val pulls = withContext(Dispatchers.IO) { api.listPulls(owner, repo) }
                manageCache(pullsCache, key, pulls)
                _pullsState.value = UiState.Success(pulls)
                markSynced("pulls:$key")
            } catch (e: Exception) {
                if (cached == null) _pullsState.value = UiState.Error("Offline")
            }
        }
    }

    fun loadPrDetail(owner: String, repo: String, number: Int) {
        val key = "$owner/$repo/$number"
        val cached = prDetailCache[key]
        if (cached != null) {
            _prDetailState.value = UiState.Success(cached)
            if (!needsSync("prDetail:$key")) return
        } else {
            _prDetailState.value = UiState.Loading
        }
        _actionState.value = ActionState.Idle
        viewModelScope.launch {
            try {
                val detail = withContext(Dispatchers.IO) { api.getPull(owner, repo, number) }
                manageCache(prDetailCache, key, detail)
                _prDetailState.value = UiState.Success(detail)
                markSynced("prDetail:$key")
            } catch (e: Exception) {
                if (cached == null) _prDetailState.value = UiState.Error("Offline")
            }
        }
    }

    fun mergePull(owner: String, repo: String, number: Int) {
        _actionState.value = ActionState.Loading
        viewModelScope.launch {
            try {
                val result = api.mergePull(owner, repo, number)
                _actionState.value = ActionState.Done(result.success, result.message)
                if (result.success) {
                    // Invalidate PR caches for this repo
                    invalidateRepo(owner, repo)
                }
            } catch (e: Exception) {
                _actionState.value = ActionState.Done(false, "Merge failed: ${e.message}")
            }
        }
    }

    fun rejectPull(owner: String, repo: String, number: Int) {
        _actionState.value = ActionState.Loading
        viewModelScope.launch {
            try {
                val result = api.rejectPull(owner, repo, number)
                _actionState.value = ActionState.Done(result.success, result.message)
                if (result.success) {
                    invalidateRepo(owner, repo)
                }
            } catch (e: Exception) {
                _actionState.value = ActionState.Done(false, "Reject failed: ${e.message}")
            }
        }
    }

    fun resetAction() {
        _actionState.value = ActionState.Idle
    }

    // ── Actions ──
    fun loadActions(owner: String, repo: String) {
        val key = "$owner/$repo"
        val cached = actionsCache[key]
        if (cached != null) {
            _actionsState.value = UiState.Success(cached)
            if (!needsSync("actions:$key")) return
        } else {
            _actionsState.value = UiState.Loading
        }
        viewModelScope.launch {
            try {
                val runs = api.listWorkflowRuns(owner, repo)
                actionsCache[key] = runs
                _actionsState.value = UiState.Success(runs)
                markSynced("actions:$key")
            } catch (e: Exception) {
                if (cached == null) _actionsState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Contributors ──
    fun loadContributors(owner: String, repo: String) {
        val key = "$owner/$repo"
        val cached = contributorsCache[key]
        if (cached != null) {
            _contributorsState.value = UiState.Success(cached)
            return // contributors rarely change
        }
        _contributorsState.value = UiState.Loading
        viewModelScope.launch {
            try {
                val contributors = api.listContributors(owner, repo)
                contributorsCache[key] = contributors
                _contributorsState.value = UiState.Success(contributors)
            } catch (e: Exception) {
                _contributorsState.value = UiState.Error("Offline")
            }
        }
    }

    // ── Events ──
    fun loadEvents() {
        viewModelScope.launch {
            try {
                val events = api.listEvents(since = lastSeenEventId)
                if (events.isNotEmpty()) {
                    _hasNewEvents.value = true
                    val current = (_eventsState.value as? UiState.Success)?.data ?: emptyList()
                    val allEvents = (events + current).distinctBy { it.id }.take(50)
                    _eventsState.value = UiState.Success(allEvents)

                    // Invalidate caches for repos that got new pushes
                    events.map { it.repo }.distinct().forEach { repoFullName ->
                        val parts = repoFullName.split("/", limit = 2)
                        if (parts.size == 2) invalidateRepo(parts[0], parts[1])
                    }
                } else if (_eventsState.value is UiState.Loading) {
                    val all = api.listEvents()
                    _eventsState.value = UiState.Success(all)
                    if (all.isNotEmpty()) lastSeenEventId = all.first().id
                }
            } catch (e: Exception) {

                if (_eventsState.value is UiState.Loading) {
                    _eventsState.value = UiState.Error("Offline")
                }
            }
        }
    }

    fun markEventsSeen() {
        _hasNewEvents.value = false
        val events = (_eventsState.value as? UiState.Success)?.data ?: return
        if (events.isNotEmpty()) lastSeenEventId = events.first().id
    }

    fun markEventAsSeen(eventId: String) {
        viewModelScope.launch {
            try {
                // Update local state immediately for snappy UI
                val currentState = _eventsState.value
                if (currentState is UiState.Success) {
                    val updatedList = currentState.data.map {
                        if (it.id == eventId) it.copy(seen = true) else it
                    }
                    _eventsState.value = UiState.Success(updatedList)
                }
                
                // Notify backend on IO thread
                withContext(Dispatchers.IO) {
                    api.markSeen(eventId)
                }
            } catch (e: Exception) {
                // Silent fail for "seen" status
            }
        }
    }

    // ── Cache invalidation ──
    private fun invalidateRepo(owner: String, repo: String) {
        val key = "$owner/$repo"
        // Clear sync timestamps so next navigation triggers a fresh fetch
        lastSyncTime.keys.filter { it.contains(key) }.forEach { lastSyncTime.remove(it) }
        // Clear list caches (keep detail caches — they're still valid)
        commitsCache.keys.filter { it.startsWith(key) }.forEach { commitsCache.remove(it) }
        pullsCache.remove(key)
        actionsCache.remove(key)
        issuesCache.remove(key)
    }

    override fun onCleared() {
        pollingActive = false
        super.onCleared()
    }
}
