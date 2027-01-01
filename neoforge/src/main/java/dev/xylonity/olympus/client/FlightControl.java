package dev.xylonity.olympus.client;

import net.minecraft.world.entity.player.Input;

/** Only replace jump during an active Icarus glide. */
public final class FlightControl {
    private boolean pressed;
    private boolean thrust;
    private float lastYaw = Float.NaN;
    private float roll;

    public float updateRoll(float yaw, boolean enabled) {
        if (!enabled) {
            lastYaw = Float.NaN;
            roll = 0;
        } else {
            // Mouse input also changes yRotO, so sample the actual heading once per tick.
            if (!Float.isNaN(lastYaw)) {
                float turn = net.minecraft.util.Mth.wrapDegrees(yaw - lastYaw);
                roll += (Math.clamp(turn * 2f, -14f, 14f) - roll) * 0.25f;
            }
            lastYaw = yaw;
        }
        return roll;
    }

    public float decayRoll() {
        lastYaw = Float.NaN;
        roll *= 0.75f;
        if (Math.abs(roll) < 0.05f) roll = 0;
        return roll;
    }

    public Input update(Input input, boolean enabled) {
        if (!enabled) {
            pressed = input.jump();
            thrust = false;
            return input;
        }
        if (input.jump() && !pressed) thrust = !thrust;
        pressed = input.jump();
        return new Input(input.forward(), input.backward(), input.left(), input.right(), thrust, input.shift(), input.sprint());
    }
}
