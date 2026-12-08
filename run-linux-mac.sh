#!/usr/bin/env bash
set -e
if ! command -v mvn >/dev/null 2>&1; then
  echo "Maven 3.9+ is required. Install Maven and Java 17+, then run this script again."
  exit 1
fi
mvn -q javafx:run
