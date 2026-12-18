#!/usr/bin/env bash
# Run from the repository root after npm ci --prefix mcp.
set -euo pipefail
out=$(mkdir -p "$1" && cd "$1" && pwd)
if compgen -G "$out/applyer*" > /dev/null; then echo "Use an empty destination" >&2; exit 1; fi
(cd plugin
 zip -q -D -r "$out/applyer-openai.zip" .codex-plugin assets skills README.md LICENSE
 zip -q -D -r "$out/applyer-claude.zip" .claude-plugin assets skills README.md LICENSE
 cd skills
 zip -q -D -r "$out/applyer-skill.zip" applyer)
(cd mcp
 npm pack --pack-destination "$out" --ignore-scripts
 zip -q -D -r "$out/applyer.mcpb" manifest.json server.mjs LICENSE node_modules -x 'node_modules/.bin/*')
