#!/usr/bin/env bash
# Runs on an isolated CI runner with a disposable world.
set -euo pipefail
: "${RUN_DIR:?}" "${RUN_TASK:?}"
./gradlew shadowJar integrationJar --stacktrace
mkdir -p "$RUN_DIR/config" "$RUN_DIR/plugins/RayTraceAntiXray"
cp build/integration/OreVisibilityTest.jar "$RUN_DIR/plugins/"
echo 'eula=true' > "$RUN_DIR/eula.txt"
cat > "$RUN_DIR/server.properties" <<'PROPERTIES'
server-ip=127.0.0.1
server-port=25565
online-mode=false
enforce-secure-profile=false
network-compression-threshold=-1
white-list=false
view-distance=3
simulation-distance=3
spawn-protection=0
generate-structures=false
level-type=minecraft:flat
generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1}]}
PROPERTIES
cat > "$RUN_DIR/config/paper-world-defaults.yml" <<'YAML'
anticheat:
  anti-xray:
    enabled: true
    engine-mode: 1
    max-block-height: 64
YAML
cat > "$RUN_DIR/plugins/RayTraceAntiXray/config.yml" <<'YAML'
world-settings:
  default:
    anti-xray:
      ray-trace: true
      rehide-blocks: true
      ray-trace-blocks: [diamond_ore]
YAML
timeout 600 ./gradlew "$RUN_TASK" --no-daemon --stacktrace &
server_pid=$!
trap 'kill "$server_pid" 2>/dev/null || true' EXIT
log="$RUN_DIR/logs/latest.log"
until test -f "$log" && grep -q 'Done (' "$log"; do
  kill -0 "$server_pid" || exit 1
  sleep 1
done
python3 integration/observer.py 25565 "$RUN_DIR/packet-ids.json" &
observer_pid=$!
wait "$server_pid"
wait "$observer_pid" || true  # Paper can close the socket while sending its shutdown message.
grep -F '[RayTraceIntegration] PASS:' "$log"
