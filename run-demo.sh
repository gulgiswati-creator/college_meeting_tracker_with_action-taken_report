#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

echo "============================================================"
echo "  College Meeting Tracker - GSSSIETW, Mysuru (CSE)"
echo "  Zero-Setup Persistent Database Mode | Port: 8082"
echo "  Data saved automatically in: ./data/college_meeting_tracker_v4.mv.db"
echo "============================================================"

command -v java >/dev/null 2>&1 || { echo "ERROR: Java 17+ is not installed or not in PATH."; exit 1; }
command -v mvn >/dev/null 2>&1 || { echo "ERROR: Maven is not installed or not in PATH."; exit 1; }

echo "Starting College Meeting Tracker at http://localhost:8082 ..."
mvn spring-boot:run -Pdemo
