#!/bin/sh
# Gradle wrapper script
APP_NAME="gradle"
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
GRADLE_HOME="$APP_HOME/gradle"
GRADLE_JAR="$GRADLE_HOME/wrapper/gradle-wrapper.jar"

exec java -jar "$GRADLE_JAR" "$@"
