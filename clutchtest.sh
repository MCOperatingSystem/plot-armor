#!/bin/bash
# Launches Minecraft with the mod for each given version (headless, software OpenGL) and falls
# down with clutch items (src/gametest). Needs Xvfb and Mesa. Usage: ./clutchtest.sh 26.3 1.21.11 ...
# Logs in build/clutchtest/
cd "$(dirname "$0")"
mkdir -p build/clutchtest
if [ -z "$DISPLAY" ]; then
  Xvfb :97 -screen 0 1280x720x24 +extension GLX +extension RANDR +render -noreset >/dev/null 2>&1 &
  XVFB=$!
  export DISPLAY=:97
  sleep 2
fi
export LIBGL_ALWAYS_SOFTWARE=1
# 26.x creates its window through SDL; EGL finds a software OpenGL config where GLX may not
export SDL_VIDEO_FORCE_EGL=1
status=0
for v in "$@"; do
  log=build/clutchtest/$v.log
  timeout ${SMOKE_TIMEOUT:-600} ./gradlew ":$v:runGametest" --no-parallel -q > "$log" 2>&1
  if grep -q "\[clutch test\] OK" "$log"; then
    echo "PASS $v"
  else
    echo "FAIL $v ($log)"
    status=1
  fi
done
[ -n "$XVFB" ] && kill $XVFB
exit $status
