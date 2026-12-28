#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

echo "============================================================"
echo "  College Meeting Tracker - GSSSIETW, Mysuru (CSE)"
echo "  Database: MySQL (college_meeting_tracker_v4) | Port: 8082"
echo "============================================================"

if [ -f ".env" ]; then
    set -a
    # shellcheck disable=SC1091
    source ".env"
    set +a
fi

export DB_HOST="${DB_HOST:-localhost}"
export DB_PORT="${DB_PORT:-3306}"
export DB_NAME="${DB_NAME:-college_meeting_tracker_v4}"
export DB_USERNAME="${DB_USERNAME:-root}"

if [ -z "${DB_PASSWORD:-}" ]; then
    echo
    echo "First-time setup: enter your local MySQL password for user '${DB_USERNAME}'."
    echo "It will be saved locally in .env (ignored by Git) so you are not asked again."
    read -r -s -p "MySQL Password: " DB_PASSWORD
    echo
    export DB_PASSWORD
    umask 077
    cat > ".env" <<EOF
DB_HOST=${DB_HOST}
DB_PORT=${DB_PORT}
DB_NAME=${DB_NAME}
DB_USERNAME=${DB_USERNAME}
DB_PASSWORD=${DB_PASSWORD}
EOF
    echo "Saved to .env."
fi

command -v java >/dev/null 2>&1 || { echo "ERROR: Java 17+ is not installed or not in PATH."; exit 1; }
command -v mvn >/dev/null 2>&1 || { echo "ERROR: Maven is not installed or not in PATH."; exit 1; }

echo "Starting College Meeting Tracker at http://localhost:8082 ..."
mvn spring-boot:run
