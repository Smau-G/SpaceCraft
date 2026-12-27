# so na minha copia: a cena segura o botao ate a nave ligar (no original solta em 1 tick)
sed -i 's|^\( *\)in.up = false;$|\1in.up = f.phase == ShipEntity.Phase.PARKED;|' ~/teste/jogo/src/main/java/dev/spacecraft/client/dev/FlightScenes.java
