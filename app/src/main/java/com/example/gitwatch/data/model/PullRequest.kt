package com.example.gitwatch.data.model

import com.google.gson.annotations.SerializedName

// --- User ---

data class UserInfo(
    val login: String,
    val name: String?,
    @SerializedName("avatar_url") val avatarUrl: String,
    @SerializedName("public_repos") val publicRepos: Int,
    val followers: Int,
)

// --- Repos ---

data class RepoSummary(
    @SerializedName("full_name") val fullName: String,
    val name: String,
    val description: String?,
    val language: String?,
    val stars: Int,
    val forks: Int,
    @SerializedName("open_issues") val openIssues: Int,
    @SerializedName("updated_at") val updatedAt: String,
    val private: Boolean,
)

data class RepoDetail(
    @SerializedName("full_name") val fullName: String,
    val name: String,
    val description: String?,
    val language: String?,
    val stars: Int,
    val forks: Int,
    @SerializedName("open_issues") val openIssues: Int,
    val watchers: Int,
    @SerializedName("default_branch") val defaultBranch: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("updated_at") val updatedAt: String,
    val private: Boolean,
    val topics: List<String>,
)

// --- Branches ---

data class BranchInfo(
    val name: String,
    val sha: String,
    val protected: Boolean,
)

// --- Commits ---

data class CommitInfo(
    val sha: String,
    val message: String,
    val author: String,
    val date: String,
    @SerializedName("files_changed") val filesChanged: Int,
)

data class CommitDetail(
    val sha: String,
    val message: String,
    val author: String,
    val date: String,
    val files: List<String>,
    @SerializedName("diff_summary") val diffSummary: List<String>,
    val additions: Int,
    val deletions: Int,
)

// --- Issues ---

data class IssueInfo(
    val number: Int,
    val title: String,
    val state: String,
    val user: String,
    val labels: List<String>,
    @SerializedName("created_at") val createdAt: String,
    val comments: Int,
)

data class IssueDetail(
    val number: Int,
    val title: String,
    val body: String,
    val state: String,
    val user: String,
    val labels: List<String>,
    @SerializedName("created_at") val createdAt: String,
    val comments: Int,
    val assignees: List<String>,
)

// --- Pull Requests ---

data class PrSummary(
    val number: Int,
    val title: String,
    @SerializedName("created_at") val createdAt: String,
    val user: String,
    val state: String,
    @SerializedName("head_branch") val headBranch: String,
    @SerializedName("base_branch") val baseBranch: String,
)

data class PrDetail(
    val number: Int,
    val title: String,
    val body: String,
    @SerializedName("created_at") val createdAt: String,
    val user: String,
    @SerializedName("diff_summary") val diffSummary: List<String>,
    val mergeable: Boolean,
    @SerializedName("head_branch") val headBranch: String,
    @SerializedName("base_branch") val baseBranch: String,
    val additions: Int,
    val deletions: Int,
    @SerializedName("changed_files") val changedFiles: Int,
)

// --- Actions ---

data class WorkflowRun(
    val id: Int,
    val name: String,
    val status: String,
    val conclusion: String?,
    val branch: String,
    val event: String,
    @SerializedName("created_at") val createdAt: String,
    @SerializedName("head_sha") val headSha: String,
)

// --- Contributors ---

data class ContributorInfo(
    val login: String,
    @SerializedName("avatar_url") val avatarUrl: String,
    val contributions: Int,
)

// --- Common ---

data class ActionResult(
    val success: Boolean,
    val message: String,
)

// --- Push Events ---

data class PushEvent(
    val id: String,
    val repo: String,
    val branch: String,
    @SerializedName("commit_sha") val commitSha: String,
    @SerializedName("commit_message") val commitMessage: String,
    val author: String,
    val timestamp: String,
    @SerializedName("files_changed") val filesChanged: List<String>,
    @SerializedName("diff_preview") val diffPreview: List<String>,
    val seen: Boolean = false,
)
