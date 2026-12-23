#!/usr/bin/env bash
# Screenshots of the moving parts and Ponder scenes in a hidden client, on Create and on Slagworks at once.
# Needs kwin_wayland. Pictures and logs: build/visualtest/{create,slagworks}.
set -u
cd "$(dirname "$0")/.."
for d in create slagworks; do
    mkdir -p build/visualtest/$d/shots build/visualtest/$d/config
    cat > build/visualtest/$d/options.txt <<EOT
onboardAccessibility:false
skipMultiplayerWarning:true
tutorialStep:none
renderDistance:4
maxFps:60
overrideWidth:1280
overrideHeight:960
enableVsync:false
soundCategory_master:0.0
narrator:0
inactivityFpsLimit:"minimized"
EOT
    echo 'backend = "flywheel:instancing"' > build/visualtest/$d/config/flywheel-client.toml
done
cat > build/visualtest/run.sh <<EOT
#!/usr/bin/env bash
exec ./gradlew runVisualTest runSlagworksVisualTest -PnoBump --continue --console=plain --parallel --max-workers=4 --configuration-cache
EOT
chmod +x build/visualtest/run.sh
timeout "${VISUAL_TEST_TIMEOUT:-280}" dbus-run-session kwin_wayland --virtual --width 1280 --height 960 --no-lockscreen --xwayland \
    -s "wayland-blightworks-$$" --exit-with-session "$PWD/build/visualtest/run.sh" > build/visualtest/run.log 2>&1
for d in create slagworks; do echo "== $d"; grep -E "VISUALTEST" build/visualtest/$d/logs/latest.log | cut -c1-240; done
