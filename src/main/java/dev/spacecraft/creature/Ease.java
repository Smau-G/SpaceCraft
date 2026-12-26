package dev.spacecraft.creature;

import net.minecraft.util.Mth;

/** Valor de animacao que persegue um alvo com mola, lido entre dois ticks. E o que tira os trancos. */
public final class Ease {
    private final float stiffness, damping;
    private float value, old, speed;

    /** damping 1 = chega sem balancar; menor que 1 = passa do ponto e volta. */
    public Ease(float stiffness, float damping) { this.stiffness = stiffness; this.damping = damping; }

    public void tick(float target) {
        old = value;
        speed += (target - value) * stiffness - speed * Math.min(1, 2 * damping * (float) Math.sqrt(stiffness));
        value += speed;
    }

    public void kick(float amount) { speed += amount; }
    public void set(float v) { value = old = v; speed = 0; }
    public float value() { return value; }
    public float get(float partial) { return Mth.lerp(partial, old, value); }
}
