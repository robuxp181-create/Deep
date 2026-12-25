package com.abyss.dupehunter.mixin;

import com.abyss.dupehunter.DesyncProber;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class ConnectionMixin {

    @Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;)V",
            at = @At("HEAD"), cancellable = true)
    private void onSend(Packet<?> packet, PacketSendListener listener, CallbackInfo ci) {
        if (DesyncProber.dropClose && packet instanceof ServerboundContainerClosePacket) {
            ci.cancel();
            return;
        }

        if (DesyncProber.captured.size() < 500) {
            DesyncProber.captured.add(packet);
        }

        if (DesyncProber.burstRemaining > 0 && packet instanceof ServerboundUseItemOnPacket use) {
            ci.cancel();
            int n = DesyncProber.burstRemaining;
            DesyncProber.burstRemaining = 0;
            Connection self = (Connection) (Object) this;
            for (int i = 0; i < n; i++) {
                self.send(use, listener);
            }
        }
    }
}
