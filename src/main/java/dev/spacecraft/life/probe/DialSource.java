package dev.spacecraft.life.probe;

import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import net.minecraft.network.chat.MutableComponent;

/** Leva a leitura para paineis e valvulas nixie pelo Elo de Exibicao do Create. */
public class DialSource extends SingleLineDisplaySource {
    @Override protected MutableComponent provideLine(DisplayLinkContext c, DisplayTargetStats stats) {
        return c.getSourceBlockEntity() instanceof DialEntity d ? d.dial().text(d.value) : EMPTY_LINE;
    }
    @Override protected boolean allowsLabeling(DisplayLinkContext c) { return true; }
    @Override public int getPassiveRefreshTicks() { return 20; }
}
