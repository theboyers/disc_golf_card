#!/usr/bin/env bash
set -uo pipefail

MODEL="${OPENCODE_MODEL:-opencode-go/deepseek-v4.1-flash}"
AGENT="${OPENCODE_AGENT:-coder}"
TASK_FILE=""
VERIFY_CMD=""
TITLE=""
EXTRA_FILES=()

usage() {
  cat <<'EOF'
Usage: run-bite.sh --task <file> [--file <path>]... [--model <provider/model>] [--agent <name>] [--verify "<cmd>"] [--title "<title>"]
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --task)
      [[ $# -ge 2 ]] || { echo "Error: --task requires a value" >&2; exit 2; }
      TASK_FILE="$2"
      shift 2
      ;;
    --file)
      [[ $# -ge 2 ]] || { echo "Error: --file requires a value" >&2; exit 2; }
      EXTRA_FILES+=("$2")
      shift 2
      ;;
    --model)
      [[ $# -ge 2 ]] || { echo "Error: --model requires a value" >&2; exit 2; }
      MODEL="$2"
      shift 2
      ;;
    --agent)
      [[ $# -ge 2 ]] || { echo "Error: --agent requires a value" >&2; exit 2; }
      AGENT="$2"
      shift 2
      ;;
    --verify)
      [[ $# -ge 2 ]] || { echo "Error: --verify requires a value" >&2; exit 2; }
      VERIFY_CMD="$2"
      shift 2
      ;;
    --title)
      [[ $# -ge 2 ]] || { echo "Error: --title requires a value" >&2; exit 2; }
      TITLE="$2"
      shift 2
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    *)
      echo "Error: Unknown argument: $1" >&2
      usage >&2
      exit 2
      ;;
  esac
done

if ! command -v opencode >/dev/null 2>&1; then
  echo "Error: opencode CLI not found in PATH" >&2
  exit 127
fi

if [[ -z "$TASK_FILE" ]]; then
  echo "Error: --task <file> is required" >&2
  usage >&2
  exit 2
fi

if [[ ! -f "$TASK_FILE" ]]; then
  echo "Error: Task file not found: $TASK_FILE" >&2
  exit 2
fi

for f in "${EXTRA_FILES[@]}"; do
  if [[ ! -e "$f" ]]; then
    echo "Error: Context file not found: $f" >&2
    exit 2
  fi
done

BASE_NAME="$(basename "$TASK_FILE")"
SLUG="${BASE_NAME%.*}"
SLUG="$(printf '%s' "$SLUG" | tr -cs 'A-Za-z0-9._-' '-' | sed 's/^-//;s/-$//')"
[[ -n "$SLUG" ]] || SLUG="bite"

if [[ -z "$TITLE" ]]; then
  TITLE="$SLUG"
fi

LOG_DIR=".claude/tmp/logs"
mkdir -p "$LOG_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
OPENCODE_LOG="$LOG_DIR/${STAMP}-${SLUG}.log"
VERIFY_LOG="$LOG_DIR/${STAMP}-${SLUG}-verify.log"

FILE_ARGS=(-f "$TASK_FILE")
for f in "${EXTRA_FILES[@]}"; do
  FILE_ARGS+=(-f "$f")
done

SECONDS=0
opencode run \
  --model "$MODEL" \
  --agent "$AGENT" \
  --auto \
  --archived \
  --title "$TITLE" \
  "${FILE_ARGS[@]}" \
  "Read and execute the attached task brief strictly as written. Modify only files within its scope. Do not run state-modifying git commands. When finished, summarize the files changed and any issues concisely." \
  </dev/null >"$OPENCODE_LOG" 2>&1
OPENCODE_EXIT=$?
OPENCODE_SECS=$SECONDS

echo "=== OPENCODE RUN SUMMARY ==="
echo "model=$MODEL agent=$AGENT exit=$OPENCODE_EXIT duration=${OPENCODE_SECS}s log=$OPENCODE_LOG"
echo "--- output tail (last 25 non-empty lines) ---"
if [[ -s "$OPENCODE_LOG" ]]; then
  sed -E 's/\x1B\[[0-9;?]*[ -/]*[@-~]//g; s/\r$//' "$OPENCODE_LOG" | grep -v '^[[:space:]]*$' | tail -n 25
else
  echo "(empty log)"
fi

echo "--- git status --short ---"
git status --short || true
echo "--- git diff --stat ---"
git diff --stat || true

if [[ $OPENCODE_EXIT -ne 0 ]]; then
  exit "$OPENCODE_EXIT"
fi

if [[ -n "$VERIFY_CMD" ]]; then
  SECONDS=0
  bash -c "$VERIFY_CMD" >"$VERIFY_LOG" 2>&1
  VERIFY_EXIT=$?
  VERIFY_SECS=$SECONDS
  if [[ $VERIFY_EXIT -eq 0 ]]; then
    echo "VERIFY: PASS (${VERIFY_SECS}s) log=$VERIFY_LOG"
  else
    echo "VERIFY: FAIL (exit $VERIFY_EXIT, ${VERIFY_SECS}s) log=$VERIFY_LOG"
    echo "--- verify tail (last 35 lines) ---"
    if [[ -s "$VERIFY_LOG" ]]; then
      sed -E 's/\x1B\[[0-9;?]*[ -/]*[@-~]//g; s/\r$//' "$VERIFY_LOG" | tail -n 35
    fi
    exit "$VERIFY_EXIT"
  fi
fi

exit 0
