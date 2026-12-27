#!/bin/bash
S=/home/user/ship; [ -f $S/pid ] && kill $(cat $S/pid) 2>/dev/null; for i in $(seq 30); do kill -0 $(cat $S/pid 2>/dev/null) 2>/dev/null || break; sleep 1; done; sleep 4; rm -f $S/READY $S/queue/*; cd /home/user/spacecraft; rm -rf run/saves/art*
setsid nohup xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -Pestudio --console=plain > /tmp/mc.log 2>&1 &
for i in $(seq 55); do sleep 2; [ -f $S/READY ] && break; grep -aq "BUILD FAILED" /tmp/mc.log && break; done
for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = /home/user/spacecraft/run ] && echo $p > $S/pid; done
[ -f $S/READY ] && echo pronto || { echo nao; grep -aE "error:|\.java:|rror|FAILED" /tmp/mc.log | head -20; tail -3 /tmp/mc.log; }
