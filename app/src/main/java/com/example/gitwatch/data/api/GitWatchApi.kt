package com.example.gitwatch.data.api

import com.example.gitwatch.BuildConfig
import com.example.gitwatch.data.model.*
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface GitWatchApi {

    // User
    @GET("api/user")
    suspend fun getUser(): UserInfo

    // Repos
    @GET("api/repos")
    suspend fun listRepos(@Query("sort") sort: String = "updated"): List<RepoSummary>

    @GET("api/repos/{owner}/{repo}")
    suspend fun getRepo(@Path("owner") owner: String, @Path("repo") repo: String): RepoDetail

    // Branches
    @GET("api/repos/{owner}/{repo}/branches")
    suspend fun listBranches(@Path("owner") owner: String, @Path("repo") repo: String): List<BranchInfo>

    // Commits
    @GET("api/repos/{owner}/{repo}/commits")
    suspend fun listCommits(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("branch") branch: String = "main",
    ): List<CommitInfo>

    @GET("api/repos/{owner}/{repo}/commits/{sha}")
    suspend fun getCommit(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("sha") sha: String,
    ): CommitDetail

    // Issues
    @GET("api/repos/{owner}/{repo}/issues")
    suspend fun listIssues(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "open",
    ): List<IssueInfo>

    @GET("api/repos/{owner}/{repo}/issues/{number}")
    suspend fun getIssue(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("number") number: Int,
    ): IssueDetail

    // Pull Requests
    @GET("api/repos/{owner}/{repo}/pulls")
    suspend fun listPulls(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("state") state: String = "open",
    ): List<PrSummary>

    @GET("api/repos/{owner}/{repo}/pulls/{number}")
    suspend fun getPull(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("number") number: Int,
    ): PrDetail

    @POST("api/repos/{owner}/{repo}/pulls/{number}/merge")
    suspend fun mergePull(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("number") number: Int,
    ): ActionResult

    @POST("api/repos/{owner}/{repo}/pulls/{number}/reject")
    suspend fun rejectPull(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path("number") number: Int,
    ): ActionResult

    // Actions
    @GET("api/repos/{owner}/{repo}/actions/runs")
    suspend fun listWorkflowRuns(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): List<WorkflowRun>

    // Contributors
    @GET("api/repos/{owner}/{repo}/contributors")
    suspend fun listContributors(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
    ): List<ContributorInfo>

    // Events
    @GET("api/events")
    suspend fun listEvents(@Query("since") since: String? = null): List<PushEvent>

    @POST("api/events/{eventId}/seen")
    suspend fun markSeen(@Path("eventId") eventId: String): ActionResult

    companion object {
        private const val BASE_URL = "https://gitwatch.petrupodut.dev/"

        private val client: OkHttpClient by lazy {
            val authInterceptor = Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .addHeader("X-API-Key", BuildConfig.API_KEY)
                    .build()
                chain.proceed(request)
            }

            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }

            OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(logging)
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .build()
        }

        private val retrofit: Retrofit by lazy {
            Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }

        fun create(): GitWatchApi = retrofit.create(GitWatchApi::class.java)
    }
}
