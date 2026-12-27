#!/bin/bash
S=/home/user/ship; [ -f $S/pid ] && kill $(cat $S/pid) 2>/dev/null; sleep 2; rm -f $S/READY $S/queue/*; cd $S/mod; rm -rf run/saves/art*
setsid nohup xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient --console=plain > /tmp/mc.log 2>&1 &
for i in $(seq 55); do sleep 2; [ -f $S/READY ] && break; grep -q "BUILD FAILED" /tmp/mc.log && break; done
for p in $(pgrep java); do [ "$(readlink /proc/$p/cwd)" = $S/mod/run ] && echo $p > $S/pid; done
[ -f $S/READY ] && echo pronto || { echo nao; grep -E "error:|\.java:|rror|FAILED" /tmp/mc.log | head -20; tail -3 /tmp/mc.log; }
