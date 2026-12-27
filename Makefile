.DEFAULT_GOAL := help

SHELL := /bin/bash
OPENCLAUDE ?= openclaude
GRADLE ?= ./gradlew

.PHONY: help build test check fmt run setup doctor

help:
	@echo "Targets:"
	@echo "  build   Build all sources"
	@echo "  test    Run tests"
	@echo "  check   Verify style (ktlint) and run tests"
	@echo "  fmt     Format Kotlin sources with ktlint"
	@echo "  run     Run the HTTP server"
	@echo "  setup   Install the superpowers plugin for this project"
	@echo "  doctor  Check local tooling"
	@echo "  help    Show this help"

build:
	$(GRADLE) assemble

test:
	$(GRADLE) test

check:
	$(GRADLE) check

fmt:
	$(GRADLE) ktlintFormat

run:
	$(GRADLE) run

setup:
	$(OPENCLAUDE) plugin install superpowers@superpowers-marketplace --scope project

doctor:
	@command -v java >/dev/null 2>&1 || { echo "error: java not found in PATH"; exit 1; }
	@command -v "$(OPENCLAUDE)" >/dev/null 2>&1 || { echo "error: openclaude not found in PATH"; exit 1; }
	@test -x "$(GRADLE)" || { echo "error: gradle wrapper $(GRADLE) not found"; exit 1; }
	@echo "java:          $$(java -version 2>&1 | head -n 1)"
	@echo "gradle:        $$(GRADLE='$(GRADLE)'; $$GRADLE --version 2>/dev/null | grep '^Gradle' || echo unknown)"
	@echo "openclaude:    $$($(OPENCLAUDE) --version 2>/dev/null || echo unknown)"
