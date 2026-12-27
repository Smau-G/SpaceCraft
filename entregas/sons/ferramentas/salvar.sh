#!/bin/bash
# entrega na pasta comum e envia para o ramo "sons" do repositorio: ./salvar.sh "mensagem"
set -e
cd /home/user/work && python3 deliver.py
S=/mnt/project-files/spacecraft/entregas/sons
cp O-QUE-FALTA.md $S/ && cp salvar.sh $S/ferramentas/
rsync -a --delete $S/ /home/user/spacecraft/entregas/sons/ 2>/dev/null || cp -r $S/. /home/user/spacecraft/entregas/sons/
cd /home/user/spacecraft && git add entregas/sons
git commit -q -m "$1

Co-Authored-By: Claude Opus 5.6 <noreply@anthropic.com>
Claude-Session: https://claude.ai/code/session_01YDcTkqnXTEDWCZAca4n7xU"
git push -q origin sons && git log --oneline -1 && git status -sb | head -2
