#!/bin/bash
# restart the test game (needed only when registry.json changes). Waits for others' jobs to finish first.
exec 9>/tmp/game.lock; flock 9
A=/home/user/art; for i in $(seq 120); do ls $A/queue/*.json >/dev/null 2>&1 || break; sleep 1; done
python3 -c "import json;json.load(open('$A/registry.json'))" || exit 1
[ -f /tmp/game.pid ] && kill $(cat /tmp/game.pid) 2>/dev/null; sleep 3
rm -f $A/READY; cd /home/user/harness; rm -rf run/saves
setsid nohup xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient --console=plain > /tmp/mc.log 2>&1 9>&- &
for i in $(seq 100); do sleep 2; [ -f $A/READY ] && break; done
for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = /home/user/harness/run ] && echo $p > /tmp/game.pid; done
[ -f $A/READY ] && echo pronto || { echo falhou; tail -20 /tmp/mc.log; exit 1; }
