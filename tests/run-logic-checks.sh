#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
JAR=$(mktemp --suffix=.jar)
trap 'rm -f "$JAR"' EXIT
kotlinc app/src/main/java/app/acqua/{ChatMessageText,DrinkCatalog,LocalCommand,ReminderClock,CoachRules,CoachPlanner,HydrationScience,ContextRules,AnalyticsRules,AssistantPolicy,MdoAiRouting}.kt tests/LogicChecks.kt -include-runtime -d "$JAR"
java -jar "$JAR"
