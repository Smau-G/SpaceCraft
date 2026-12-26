package dev.spacecraft.client.dev;

import net.minecraft.client.Minecraft;

/** Uma cena automatica para conferir o visual em jogo: ./gradlew runClient -Pcena=nome */
public interface Scene {
    /** Um tick de cliente com o mundo carregado. Devolver true encerra o jogo. */
    boolean tick(int t, Minecraft mc);

    static void command(String c) { Minecraft.getInstance().getConnection().sendCommand(c); }

    /** Salva em run/screenshots/nome.png no fim do proximo quadro. */
    static void shot(String name) { Scenes.shot(name); }
}
