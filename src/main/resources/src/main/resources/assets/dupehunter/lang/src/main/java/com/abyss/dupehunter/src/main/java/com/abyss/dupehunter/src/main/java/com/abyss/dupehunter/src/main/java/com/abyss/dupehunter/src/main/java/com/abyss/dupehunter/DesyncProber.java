package com.abyss.dupehunter;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DesyncProber {
    public enum ProbeType { CONTAINER_DESYNC, DOUBLE_CONFIRM, USE_BURST, PACKET_REPLAY, SWAP_OFFHAND }

    public record ProbeResult(String name, boolean flagged, String detail) {}

    public static final List<ProbeResult> results = new ArrayList<>();
    public static final List<Packet<?>> captured = new ArrayList<>();
    public static boolean dropClose;
    public static int burstRemaining;
    private static boolean busy;
    private static ProbeType running;
    private static Map<Item, Integer> before = new HashMap<>();
    private static int sequence;

    public static boolean isBusy() { return busy; }

    public static void run(ProbeType type, Minecraft client) {
        if (busy) return;
        busy = true;
        running = type;
        before = snapshot(client);

        switch (type) {
            case CONTAINER_DESYNC -> scheduleContainerDesync(client);
            case DOUBLE_CONFIRM -> scheduleDoubleConfirm(client);
            case USE_BURST -> scheduleUseBurst(client);
            case PACKET_REPLAY -> schedulePacketReplay(client);
            case SWAP_OFFHAND -> scheduleSwapOffhand(client);
        }
    }

    private static void scheduleContainerDesync(Minecraft client) {
        if (!(client.screen instanceof AbstractContainerScreen<?> screen)) {
            finish("container_desync", false, "no container screen open");
            return;
        }
        int id = screen.getMenu().containerId;
        client.gameMode.handleInventoryMouseClick(id, 0, 0, ClickType.QUICK_MOVE, client.player);
        Ticker.schedule(() -> {
            dropClose = true;
            client.setScreen(null);
        }, 1);
        Ticker.schedule(() -> dropClose = false, 6);
        Ticker.schedule(() -> finish("container_desync", hasGain(client), "close-without-packet"), Config.get().waitAfterProbeTicks);
    }

    private static void scheduleDoubleConfirm(Minecraft client) {
        if (!(client.screen instanceof AbstractContainerScreen<?> screen)) {
            finish("double_confirm", false, "no container screen open");
            return;
        }
        int id = screen.getMenu().containerId;
        int slot = Config.get().confirmSlot;
        client.gameMode.handleInventoryMouseClick(id, slot, 0, ClickType.PICKUP, client.player);
        Ticker.schedule(() -> {
            if (client.screen instanceof AbstractContainerScreen<?> s2) {
                client.gameMode.handleInventoryMouseClick(s2.getMenu().containerId, slot, 0, ClickType.PICKUP, client.player);
            }
        }, Config.get().clickGapTicks);
        Ticker.schedule(() -> finish("double_confirm", hasGain(client), "gap=" + Config.get().clickGapTicks + "t"), Config.get().waitAfterProbeTicks);
    }

    private static void scheduleUseBurst(Minecraft client) {
        if (!(client.hitResult instanceof BlockHitResult hit)) {
            finish("use_burst", false, "not looking at a block");
            return;
        }
        burstRemaining = Config.get().burstCount;
        client.getConnection().send(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, hit, sequence++));
        Ticker.schedule(() -> finish("use_burst", hasGain(client), "n=" + Config.get().burstCount), Config.get().waitAfterProbeTicks);
    }

    private static void schedulePacketReplay(Minecraft client) {
        Packet<?> last = null;
        for (int i = captured.size() - 1; i >= 0; i--) {
            if (captured.get(i) instanceof net.minecraft.network.protocol.game.ServerboundContainerClickPacket) {
                last = captured.get(i);
                break;
            }
        }
        if (last == null) {
            finish("packet_replay", false, "no captured click packet");
            return;
        }
        var conn = client.getConnection().getConnection();
        for (int i = 0; i < Config.get().burstCount; i++) conn.send(last, null);
        Ticker.schedule(() -> finish("packet_replay", hasGain(client), "n=" + Config.get().burstCount), Config.get().waitAfterProbeTicks);
    }

    private static void scheduleSwapOffhand(Minecraft client) {
        if (!(client.screen instanceof AbstractContainerScreen<?> screen)) {
            finish("swap_offhand", false, "no container screen open");
            return;
        }
        client.gameMode.handleInventoryMouseClick(screen.getMenu().containerId, 0, 40, ClickType.SWAP, client.player);
        Ticker.schedule(() -> finish("swap_offhand", hasGain(client), "button=40"), Config.get().waitAfterProbeTicks);
    }

    private static Map<Item, Integer> snapshot(Minecraft client) {
        Map<Item, Integer> map = new HashMap<>();
        LocalPlayer p = client.player;
        if (p == null) return map;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (!s.isEmpty()) map.merge(s.getItem(), s.getCount(), Integer::sum);
        }
        return map;
    }

    private static boolean hasGain(Minecraft client) {
        Map<Item, Integer> after = snapshot(client);
        int gain = 0;
        for (var e : after.entrySet()) {
            int b = before.getOrDefault(e.getKey(), 0);
            if (e.getValue() > b) gain += e.getValue() - b;
        }
        return gain > 0;
    }

    private static void finish(String name, boolean flagged, String detail) {
        results.add(new ProbeResult(name, flagged, detail));
        busy = false;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.displayClientMessage(
                    Component.literal("§e[DupeHunter] §f" + name + " " + (flagged ? "§aFLAGGED" : "§7clean") + " §8" + detail), false);
        }
        if (flagged && Config.get().autoLoop) {
            AutoRunner.start(running);
        }
    }

    public static void clear() {
        results.clear();
        captured.clear();
        dropClose = false;
        burstRemaining = 0;
    }
}
