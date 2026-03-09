import hashlib
import hmac
import json
import os
import uuid
from collections import deque
from contextlib import asynccontextmanager
from datetime import datetime, timezone

from dotenv import load_dotenv
from fastapi import Depends, FastAPI, HTTPException, Query, Request, Security
from fastapi.security import APIKeyHeader
from github import Auth, Github
from pydantic import BaseModel

load_dotenv()

GITHUB_TOKEN = os.getenv("GITHUB_TOKEN", "")
API_KEY = os.getenv("API_KEY", "")
WEBHOOK_SECRET = os.getenv("WEBHOOK_SECRET", "")
WATCH_BRANCH = os.getenv("WATCH_BRANCH", "main")
AUTO_PR_RULES_RAW = os.getenv("AUTO_PR_RULES", "")

# Parse auto-PR rules: "source->target,source2->target2"
AUTO_PR_RULES: dict[str, str] = {}
for rule in AUTO_PR_RULES_RAW.split(","):
    rule = rule.strip()
    if "->" in rule:
        src, tgt = rule.split("->", 1)
        AUTO_PR_RULES[src.strip()] = tgt.strip()

api_key_header = APIKeyHeader(name="X-API-Key")

_github_client: Github | None = None
_events: deque = deque(maxlen=100)
_tunnel_url: str = ""


@asynccontextmanager
async def lifespan(app: FastAPI):
    global _github_client
    _github_client = Github(auth=Auth.Token(GITHUB_TOKEN))
    yield
    if _github_client:
        _github_client.close()


app = FastAPI(title="GitWatch API", lifespan=lifespan)


def verify_api_key(key: str = Security(api_key_header)) -> str:
    if not API_KEY:
        return key
    if key != API_KEY:
        raise HTTPException(status_code=403, detail="Invalid API key")
    return key


def verify_github_signature(payload: bytes, signature: str) -> bool:
    if not WEBHOOK_SECRET:
        return True
    expected = "sha256=" + hmac.new(
        WEBHOOK_SECRET.encode(), payload, hashlib.sha256
    ).hexdigest()
    return hmac.compare_digest(expected, signature)


def gh():
    if not _github_client:
        raise HTTPException(status_code=500, detail="GitHub client not initialized")
    return _github_client


# ──────────────────────────────────────────────
#  Models
# ──────────────────────────────────────────────

class UserInfo(BaseModel):
    login: str
    name: str | None
    avatar_url: str
    public_repos: int
    followers: int


class RepoSummary(BaseModel):
    full_name: str
    name: str
    description: str | None
    language: str | None
    stars: int
    forks: int
    open_issues: int
    updated_at: str
    private: bool


class RepoDetail(BaseModel):
    full_name: str
    name: str
    description: str | None
    language: str | None
    stars: int
    forks: int
    open_issues: int
    watchers: int
    default_branch: str
    created_at: str
    updated_at: str
    private: bool
    topics: list[str]


class BranchInfo(BaseModel):
    name: str
    sha: str
    protected: bool


class CommitInfo(BaseModel):
    sha: str
    message: str
    author: str
    date: str
    files_changed: int


class CommitDetail(BaseModel):
    sha: str
    message: str
    author: str
    date: str
    files: list[str]
    diff_summary: list[str]
    additions: int
    deletions: int


class IssueInfo(BaseModel):
    number: int
    title: str
    state: str
    user: str
    labels: list[str]
    created_at: str
    comments: int


class IssueDetail(BaseModel):
    number: int
    title: str
    body: str
    state: str
    user: str
    labels: list[str]
    created_at: str
    comments: int
    assignees: list[str]


class PrSummary(BaseModel):
    number: int
    title: str
    created_at: str
    user: str
    state: str
    head_branch: str
    base_branch: str


class PrDetail(BaseModel):
    number: int
    title: str
    body: str
    created_at: str
    user: str
    diff_summary: list[str]
    mergeable: bool
    head_branch: str
    base_branch: str
    additions: int
    deletions: int
    changed_files: int


class WorkflowRun(BaseModel):
    id: int
    name: str
    status: str
    conclusion: str | None
    branch: str
    event: str
    created_at: str
    head_sha: str


class ContributorInfo(BaseModel):
    login: str
    avatar_url: str
    contributions: int


class ActionResult(BaseModel):
    success: bool
    message: str


class PushEvent(BaseModel):
    id: str
    repo: str
    branch: str
    commit_sha: str
    commit_message: str
    author: str
    timestamp: str
    files_changed: list[str]
    diff_preview: list[str]
    seen: bool = False


# ──────────────────────────────────────────────
#  Health
# ──────────────────────────────────────────────

@app.get("/health")
async def health():
    return {
        "status": "ok",
        "watching": WATCH_BRANCH,
        "tunnel_url": _tunnel_url,
        "pending_events": sum(1 for e in _events if not e.seen),
    }


class TunnelUrlPayload(BaseModel):
    url: str


@app.post("/internal/tunnel-url")
async def register_tunnel_url(payload: TunnelUrlPayload):
    global _tunnel_url
    _tunnel_url = payload.url
    return {"status": "ok", "url": _tunnel_url}


@app.get("/api/discover")
async def discover():
    """Public endpoint - no auth. Returns current tunnel URL for app auto-config."""
    return {"url": _tunnel_url}


# ──────────────────────────────────────────────
#  User & Repos
# ──────────────────────────────────────────────

@app.get("/api/user", response_model=UserInfo)
async def get_user(_: str = Depends(verify_api_key)):
    user = gh().get_user()
    return UserInfo(
        login=user.login,
        name=user.name,
        avatar_url=user.avatar_url,
        public_repos=user.public_repos,
        followers=user.followers,
    )


@app.get("/api/repos", response_model=list[RepoSummary])
async def list_repos(
    sort: str = Query("updated", enum=["updated", "pushed", "full_name", "created"]),
    _: str = Depends(verify_api_key),
):
    user = gh().get_user()
    repos = user.get_repos(sort=sort, direction="desc")
    result = []
    for i, repo in enumerate(repos):
        if i >= 30:
            break
        result.append(
            RepoSummary(
                full_name=repo.full_name,
                name=repo.name,
                description=repo.description,
                language=repo.language,
                stars=repo.stargazers_count,
                forks=repo.forks_count,
                open_issues=repo.open_issues_count,
                updated_at=repo.updated_at.isoformat() if repo.updated_at else "",
                private=repo.private,
            )
        )
    return result


@app.get("/api/repos/{owner}/{repo}", response_model=RepoDetail)
async def get_repo_detail(owner: str, repo: str, _: str = Depends(verify_api_key)):
    r = gh().get_repo(f"{owner}/{repo}")
    return RepoDetail(
        full_name=r.full_name,
        name=r.name,
        description=r.description,
        language=r.language,
        stars=r.stargazers_count,
        forks=r.forks_count,
        open_issues=r.open_issues_count,
        watchers=r.watchers_count,
        default_branch=r.default_branch,
        created_at=r.created_at.isoformat() if r.created_at else "",
        updated_at=r.updated_at.isoformat() if r.updated_at else "",
        private=r.private,
        topics=r.get_topics(),
    )


# ──────────────────────────────────────────────
#  Branches
# ──────────────────────────────────────────────

@app.get("/api/repos/{owner}/{repo}/branches", response_model=list[BranchInfo])
async def list_branches(owner: str, repo: str, _: str = Depends(verify_api_key)):
    r = gh().get_repo(f"{owner}/{repo}")
    result = []
    for i, branch in enumerate(r.get_branches()):
        if i >= 30:
            break
        result.append(
            BranchInfo(
                name=branch.name,
                sha=branch.commit.sha[:8],
                protected=branch.protected,
            )
        )
    return result


# ──────────────────────────────────────────────
#  Commits
# ──────────────────────────────────────────────

@app.get("/api/repos/{owner}/{repo}/commits", response_model=list[CommitInfo])
async def list_commits(
    owner: str,
    repo: str,
    branch: str = Query("main"),
    _: str = Depends(verify_api_key),
):
    r = gh().get_repo(f"{owner}/{repo}")
    commits = r.get_commits(sha=branch)
    result = []
    for i, c in enumerate(commits):
        if i >= 25:
            break
        result.append(
            CommitInfo(
                sha=c.sha[:8],
                message=c.commit.message,
                author=c.commit.author.name if c.commit.author else "unknown",
                date=c.commit.author.date.isoformat() if c.commit.author and c.commit.author.date else "",
                files_changed=c.stats.total if c.stats else 0,
            )
        )
    return result


@app.get("/api/repos/{owner}/{repo}/commits/{sha}", response_model=CommitDetail)
async def get_commit_detail(
    owner: str, repo: str, sha: str, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    c = r.get_commit(sha)
    diff_lines = []
    files = []
    for f in (c.files or [])[:10]:
        files.append(f.filename)
        if f.patch:
            for line in f.patch.split("\n"):
                if line.startswith("+") and not line.startswith("+++"):
                    diff_lines.append(f"+ {line[1:].strip()}")
                elif line.startswith("-") and not line.startswith("---"):
                    diff_lines.append(f"- {line[1:].strip()}")
                if len(diff_lines) >= 20:
                    break
        if len(diff_lines) >= 20:
            break
    return CommitDetail(
        sha=c.sha[:8],
        message=c.commit.message,
        author=c.commit.author.name if c.commit.author else "unknown",
        date=c.commit.author.date.isoformat() if c.commit.author and c.commit.author.date else "",
        files=files,
        diff_summary=diff_lines[:20],
        additions=c.stats.additions if c.stats else 0,
        deletions=c.stats.deletions if c.stats else 0,
    )


# ──────────────────────────────────────────────
#  Issues
# ──────────────────────────────────────────────

@app.get("/api/repos/{owner}/{repo}/issues", response_model=list[IssueInfo])
async def list_issues(
    owner: str,
    repo: str,
    state: str = Query("open"),
    _: str = Depends(verify_api_key),
):
    r = gh().get_repo(f"{owner}/{repo}")
    issues = r.get_issues(state=state, sort="updated", direction="desc")
    result = []
    for i, issue in enumerate(issues):
        if i >= 30:
            break
        if issue.pull_request:
            continue
        result.append(
            IssueInfo(
                number=issue.number,
                title=issue.title,
                state=issue.state,
                user=issue.user.login if issue.user else "unknown",
                labels=[l.name for l in issue.labels],
                created_at=issue.created_at.isoformat() if issue.created_at else "",
                comments=issue.comments,
            )
        )
    return result


@app.get("/api/repos/{owner}/{repo}/issues/{number}", response_model=IssueDetail)
async def get_issue_detail(
    owner: str, repo: str, number: int, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    issue = r.get_issue(number)
    return IssueDetail(
        number=issue.number,
        title=issue.title,
        body=issue.body or "",
        state=issue.state,
        user=issue.user.login if issue.user else "unknown",
        labels=[l.name for l in issue.labels],
        created_at=issue.created_at.isoformat() if issue.created_at else "",
        comments=issue.comments,
        assignees=[a.login for a in issue.assignees],
    )


# ──────────────────────────────────────────────
#  Pull Requests
# ──────────────────────────────────────────────

@app.get("/api/repos/{owner}/{repo}/pulls", response_model=list[PrSummary])
async def list_pulls(
    owner: str,
    repo: str,
    state: str = Query("open"),
    _: str = Depends(verify_api_key),
):
    r = gh().get_repo(f"{owner}/{repo}")
    pulls = r.get_pulls(state=state, sort="created", direction="desc")
    result = []
    for i, pr in enumerate(pulls):
        if i >= 30:
            break
        result.append(
            PrSummary(
                number=pr.number,
                title=pr.title,
                created_at=pr.created_at.isoformat() if pr.created_at else "",
                user=pr.user.login if pr.user else "unknown",
                state=pr.state,
                head_branch=pr.head.ref,
                base_branch=pr.base.ref,
            )
        )
    return result


@app.get("/api/repos/{owner}/{repo}/pulls/{number}", response_model=PrDetail)
async def get_pull(
    owner: str, repo: str, number: int, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    try:
        pr = r.get_pull(number)
    except Exception:
        raise HTTPException(status_code=404, detail="PR not found")

    diff_lines = []
    for f in pr.get_files():
        if f.patch:
            for line in f.patch.split("\n"):
                if line.startswith("+") and not line.startswith("+++"):
                    diff_lines.append(f"+ {line[1:].strip()}")
                elif line.startswith("-") and not line.startswith("---"):
                    diff_lines.append(f"- {line[1:].strip()}")
        if len(diff_lines) >= 20:
            break

    return PrDetail(
        number=pr.number,
        title=pr.title,
        body=pr.body or "",
        created_at=pr.created_at.isoformat() if pr.created_at else "",
        user=pr.user.login if pr.user else "unknown",
        diff_summary=diff_lines[:20],
        mergeable=pr.mergeable if pr.mergeable is not None else True,
        head_branch=pr.head.ref,
        base_branch=pr.base.ref,
        additions=pr.additions,
        deletions=pr.deletions,
        changed_files=pr.changed_files,
    )


@app.post("/api/repos/{owner}/{repo}/pulls/{number}/merge", response_model=ActionResult)
async def merge_pull(
    owner: str, repo: str, number: int, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    try:
        pr = r.get_pull(number)
        
        if pr.state != "open":
            return ActionResult(success=False, message=f"PR is already {pr.state}")
            
        if not pr.mergeable and pr.mergeable is not None:
            return ActionResult(success=False, message="PR has conflicts or failed checks")

        # Try merge methods in order: squash → merge → rebase
        last_err_msg = "Unknown error"
        for method in ("squash", "merge", "rebase"):
            try:
                result = pr.merge(merge_method=method)
                return ActionResult(success=result.merged, message=result.message or f"Merged via {method}")
            except Exception as e:
                # Clean up the error message from GitHub if possible
                msg = str(e)
                if "{" in msg:
                    try:
                        # Extract JSON part if present: "405 {"message": "...", ...}"
                        import json
                        start = msg.find("{")
                        err_data = json.loads(msg[start:])
                        msg = err_data.get("message", msg)
                    except:
                        pass
                last_err_msg = msg
                continue
        
        return ActionResult(success=False, message=f"Merge failed: {last_err_msg}")
    except Exception as e:
        # Fallback for other errors (like 404)
        return ActionResult(success=False, message=str(e))


@app.post("/api/repos/{owner}/{repo}/pulls/{number}/reject", response_model=ActionResult)
async def reject_pull(
    owner: str, repo: str, number: int, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    try:
        pr = r.get_pull(number)
        pr.edit(state="closed")
        return ActionResult(success=True, message=f"PR #{number} closed")
    except Exception as e:
        raise HTTPException(status_code=400, detail=str(e))


# ──────────────────────────────────────────────
#  Actions / Workflows
# ──────────────────────────────────────────────

@app.get("/api/repos/{owner}/{repo}/actions/runs", response_model=list[WorkflowRun])
async def list_workflow_runs(
    owner: str, repo: str, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    runs = r.get_workflow_runs()
    result = []
    for i, run in enumerate(runs):
        if i >= 20:
            break
        result.append(
            WorkflowRun(
                id=run.id,
                name=run.name or "Workflow",
                status=run.status or "",
                conclusion=run.conclusion,
                branch=run.head_branch or "",
                event=run.event or "",
                created_at=run.created_at.isoformat() if run.created_at else "",
                head_sha=run.head_sha[:8] if run.head_sha else "",
            )
        )
    return result


# ──────────────────────────────────────────────
#  Contributors
# ──────────────────────────────────────────────

@app.get("/api/repos/{owner}/{repo}/contributors", response_model=list[ContributorInfo])
async def list_contributors(
    owner: str, repo: str, _: str = Depends(verify_api_key)
):
    r = gh().get_repo(f"{owner}/{repo}")
    result = []
    for i, c in enumerate(r.get_contributors()):
        if i >= 20:
            break
        result.append(
            ContributorInfo(
                login=c.login,
                avatar_url=c.avatar_url,
                contributions=c.contributions,
            )
        )
    return result


# ──────────────────────────────────────────────
#  Webhook
# ──────────────────────────────────────────────

@app.post("/webhook/github")
async def github_webhook(request: Request):
    body = await request.body()

    signature = request.headers.get("X-Hub-Signature-256", "")
    if WEBHOOK_SECRET and not verify_github_signature(body, signature):
        raise HTTPException(status_code=403, detail="Invalid signature")

    event_type = request.headers.get("X-GitHub-Event", "")
    if event_type == "ping":
        return {"status": "pong"}

    if event_type != "push":
        return {"status": "ignored", "event": event_type}

    payload = json.loads(body)

    ref = payload.get("ref", "")
    branch = ref.replace("refs/heads/", "")
    watched = [b.strip() for b in WATCH_BRANCH.split(",")]

    if branch not in watched:
        return {"status": "ignored", "branch": branch}

    repo_name = payload.get("repository", {}).get("full_name", "")
    commits = payload.get("commits", [])
    for commit in commits:
        files = commit.get("added", []) + commit.get("modified", []) + commit.get("removed", [])

        diff_preview = []
        try:
            r = gh().get_repo(repo_name)
            gh_commit = r.get_commit(commit["id"])
            for f in (gh_commit.files or [])[:5]:
                if f.patch:
                    for line in f.patch.split("\n"):
                        if line.startswith("+") and not line.startswith("+++"):
                            diff_preview.append(f"+ {line[1:].strip()}")
                        elif line.startswith("-") and not line.startswith("---"):
                            diff_preview.append(f"- {line[1:].strip()}")
                        if len(diff_preview) >= 15:
                            break
                if len(diff_preview) >= 15:
                    break
        except Exception:
            pass

        event = PushEvent(
            id=str(uuid.uuid4()),
            repo=repo_name,
            branch=branch,
            commit_sha=commit["id"][:8],
            commit_message=commit["message"],
            author=commit.get("author", {}).get("username", "unknown"),
            timestamp=commit.get("timestamp", datetime.now(timezone.utc).isoformat()),
            files_changed=files[:10],
            diff_preview=diff_preview[:15],
        )
        _events.appendleft(event)

    # Auto-create PR if there's a rule for this branch
    pr_created = None
    if branch in AUTO_PR_RULES:
        target_branch = AUTO_PR_RULES[branch]
        try:
            r = gh().get_repo(repo_name)
            # Check if there's already an open PR for this source->target
            existing = False
            for pr in r.get_pulls(state="open", head=f"{repo_name.split('/')[0]}:{branch}", base=target_branch):
                existing = True
                break
            if not existing:
                last_commit_msg = commits[-1]["message"] if commits else "Auto PR"
                pr_obj = r.create_pull(
                    title=f"Merge {branch} → {target_branch}: {last_commit_msg.split(chr(10))[0][:60]}",
                    body=f"Auto-created by GitWatch.\n\n**Source:** `{branch}`\n**Target:** `{target_branch}`\n\nCommits included:\n"
                         + "\n".join(f"- `{c['id'][:8]}` {c['message'].split(chr(10))[0]}" for c in commits[:10]),
                    head=branch,
                    base=target_branch,
                )
                pr_created = pr_obj.number
        except Exception as e:
            pr_created = f"error: {e}"

    return {"status": "ok", "events_added": len(commits), "auto_pr": pr_created}


# ──────────────────────────────────────────────
#  Events (for watch polling)
# ──────────────────────────────────────────────

@app.get("/api/events", response_model=list[PushEvent])
async def list_events(
    since: str | None = None,
    _: str = Depends(verify_api_key),
):
    events = list(_events)
    if since:
        new_events = []
        for e in events:
            if e.id == since:
                break
            new_events.append(e)
        return new_events
    return events[:20]


@app.post("/api/events/{event_id}/seen", response_model=ActionResult)
async def mark_seen(event_id: str, _: str = Depends(verify_api_key)):
    for e in _events:
        if e.id == event_id:
            e.seen = True
            return ActionResult(success=True, message="Marked as seen")
    raise HTTPException(status_code=404, detail="Event not found")


if __name__ == "__main__":
    import uvicorn

    uvicorn.run(app, host="0.0.0.0", port=8000)
