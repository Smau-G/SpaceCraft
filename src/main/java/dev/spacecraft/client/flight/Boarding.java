package dev.spacecraft.client.flight;

import dev.spacecraft.client.ship.ShipPose;
import dev.spacecraft.ship.ShipEntity;
import net.minecraft.client.player.LocalPlayer;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** Coreografia de entrar e sair. Quem a escreve troca {@link #script}; sem ela, a camera so desliza ate a nave. */
public interface Boarding {
    /** Posicao da camera no mundo e giro; pose e a nave deste quadro, para mexer em cabine e escada; pilot falso esconde o corpo sentado. */
    record Shot(Vector3d camera, Quaterniond rotation, boolean pilot) {}

    /** Um quadro da entrada, com seconds desde que o jogador sentou, ou null quando acabou. */
    Shot enter(ShipEntity ship, LocalPlayer player, double seconds, ShipPose pose);
    /** Um quadro da saida; ao devolver null o servidor desmonta o jogador. */
    Shot exit(ShipEntity ship, LocalPlayer player, double seconds, ShipPose pose);

    Boarding[] script = {null};
}
