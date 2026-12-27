#!/bin/bash
mkdir -p /home/user/ver/out; javac -nowarn -d /home/user/ver/out /home/user/mod3/src/main/java/dev/spacecraft/creature/gen/{Shapes,Sculpt,Skin}.java /home/user/ver/Ver.java 2>&1 | grep -v Picked; java -Djava.awt.headless=true -cp /home/user/ver/out dev.spacecraft.creature.gen.Ver $1 $2 2>&1 | grep -v Picked
