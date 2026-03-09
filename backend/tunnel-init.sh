#!/bin/sh
# Start cloudflared in background, capture URL, auto-configure everything

LOGFILE="/tmp/cloudflared.log"

# Start cloudflared
cloudflared tunnel --no-autoupdate --url http://api:8000 > "$LOGFILE" 2>&1 &
TUNNEL_PID=$!

echo "Waiting for tunnel URL..."

# Wait for URL to appear in logs (max 30 seconds)
TUNNEL_URL=""
for i in $(seq 1 60); do
    TUNNEL_URL=$(grep -o 'https://[a-z0-9\-]*\.trycloudflare\.com' "$LOGFILE" | head -1)
    if [ -n "$TUNNEL_URL" ]; then
        break
    fi
    sleep 0.5
done

if [ -z "$TUNNEL_URL" ]; then
    echo "ERROR: Could not get tunnel URL"
    wait $TUNNEL_PID
    exit 1
fi

echo "Tunnel URL: $TUNNEL_URL"

# 1. Update GitHub webhook
echo "Updating GitHub webhook..."
HOOKS=$(curl -sf \
    -H "Authorization: token $GITHUB_TOKEN" \
    -H "Accept: application/vnd.github+json" \
    "https://api.github.com/repos/$GITHUB_REPO/hooks" 2>/dev/null)

if [ $? -eq 0 ] && [ -n "$HOOKS" ]; then
    # Find existing webhook with trycloudflare or gitwatch in URL
    HOOK_ID=$(echo "$HOOKS" | python3 -c "
import sys, json
hooks = json.load(sys.stdin)
for h in hooks:
    url = h.get('config', {}).get('url', '')
    if 'trycloudflare.com' in url or 'gitwatch' in url:
        print(h['id'])
        break
" 2>/dev/null)

    if [ -n "$HOOK_ID" ]; then
        # Update existing webhook
        curl -sf -X PATCH \
            -H "Authorization: token $GITHUB_TOKEN" \
            -H "Accept: application/vnd.github+json" \
            "https://api.github.com/repos/$GITHUB_REPO/hooks/$HOOK_ID" \
            -d "{\"config\":{\"url\":\"$TUNNEL_URL/webhook/github\",\"content_type\":\"json\",\"secret\":\"$WEBHOOK_SECRET\",\"insecure_ssl\":\"0\"}}" \
            > /dev/null 2>&1
        if [ $? -eq 0 ]; then
            echo "Webhook updated (hook #$HOOK_ID)"
        else
            echo "WARNING: Could not update webhook (no admin:repo_hook permission?)"
        fi
    else
        echo "No existing gitwatch webhook found to update"
    fi
else
    echo "WARNING: Could not list webhooks"
fi

# 2. Write URL to GitHub repo for app discovery (with retry)
echo "Writing tunnel URL to repo..."
# base64 -w0 to avoid line wrapping that breaks JSON
DISCOVERY_CONTENT=$(echo -n "$TUNNEL_URL" | base64 | tr -d '\n')

WRITE_OK=false
for attempt in 1 2 3; do
    # Get current file SHA using python3 (reliable JSON parsing in sh)
    EXISTING_SHA=$(curl -sf \
        -H "Authorization: token $GITHUB_TOKEN" \
        -H "Accept: application/vnd.github+json" \
        "https://api.github.com/repos/$GITHUB_REPO/contents/.gitwatch-url" 2>/dev/null \
        | python3 -c "import sys,json; print(json.load(sys.stdin).get('sha',''))")

    if [ -n "$EXISTING_SHA" ]; then
        # Update existing file
        HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" -X PUT \
            -H "Authorization: token $GITHUB_TOKEN" \
            -H "Accept: application/vnd.github+json" \
            "https://api.github.com/repos/$GITHUB_REPO/contents/.gitwatch-url" \
            -d "{\"message\":\"GitWatch: update tunnel URL\",\"content\":\"$DISCOVERY_CONTENT\",\"sha\":\"$EXISTING_SHA\"}")
    else
        # Create new file
        HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" -X PUT \
            -H "Authorization: token $GITHUB_TOKEN" \
            -H "Accept: application/vnd.github+json" \
            "https://api.github.com/repos/$GITHUB_REPO/contents/.gitwatch-url" \
            -d "{\"message\":\"GitWatch: add tunnel URL\",\"content\":\"$DISCOVERY_CONTENT\"}")
    fi

    if [ "$HTTP_CODE" = "200" ] || [ "$HTTP_CODE" = "201" ]; then
        WRITE_OK=true
        echo "Discovery URL written to repo (attempt $attempt)"
        break
    fi
    echo "Retry writing discovery URL (attempt $attempt, HTTP $HTTP_CODE)..."
    sleep 2
done

if [ "$WRITE_OK" = "false" ]; then
    echo "WARNING: Could not write discovery URL to repo after 3 attempts"
fi

# 3. Notify backend of the URL
curl -sf -X POST "http://api:8000/internal/tunnel-url" \
    -H "Content-Type: application/json" \
    -d "{\"url\":\"$TUNNEL_URL\"}" > /dev/null 2>&1

echo "=== GitWatch tunnel ready ==="
echo "URL: $TUNNEL_URL"
echo "Webhook: $TUNNEL_URL/webhook/github"
echo "============================"

# Wait for cloudflared to exit
wait $TUNNEL_PID
