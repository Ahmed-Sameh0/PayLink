#!/usr/bin/env bash
# Local, Spring-free test runner for domain + application layers (JUnit 5 only).
# Usage: ./run-tests.sh [test-class-pattern]   (full Maven build is still the source of truth in CI)
set -euo pipefail
CP=/usr/share/java/junit-platform-console-standalone.jar
OUT=/tmp/paylink-build; rm -rf "$OUT"; mkdir -p "$OUT/main" "$OUT/test"
# Spring/JPA-dependent code (adapters, controllers, config) needs Maven; domain/application + pure-JDK security run here.
MAIN=$(find src/main/java -name '*.java' | grep -v -E '/(infrastructure|presentation)/|PayLinkApplication|/config/' ; find src/main/java -path '*accounts/infrastructure/security/*' -name '*.java')
TEST=$(find src/test/java -name '*.java' | grep -v -E 'Mockito|InitiatePaymentTest|ReceiveTopUpNetCallbackTest|RefundFailedPaymentTest|/presentation/' | grep -v -E '/infrastructure/(persistence|web)/')
javac -d "$OUT/main" $MAIN 2>&1 | head -60
javac -cp "$CP:$OUT/main" -d "$OUT/test" $TEST 2>&1 | head -60
java -jar "$CP" execute -cp "$OUT/main:$OUT/test" ${1:+--select-class "$1"} ${1:---scan-classpath "$OUT/test"} --details=summary --disable-banner 2>&1 | tail -40
