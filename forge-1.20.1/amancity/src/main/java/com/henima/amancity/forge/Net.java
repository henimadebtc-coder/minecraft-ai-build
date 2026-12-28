package com.henima.amancity.forge;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** The lift's floor buttons: server -> client "show the panel of car id", client -> server "floor n, please". */
public final class Net {
    private Net() {}
    private static final String V = "2";
    static final SimpleChannel CH = NetworkRegistry.newSimpleChannel(new ResourceLocation(AmanCity.MOD_ID, "main"), () -> V, V::equals, V::equals);
    public static final int CLOSE = -1;
    record Panel(int car, java.util.List<String> names) {}
    record Board(int npc, java.util.List<String> names) {}
    record Go(int npc, int place) {}
    record Choose(int car, int floor) {}
    static void init() {
        CH.messageBuilder(Panel.class, 0, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> { b.writeVarInt(m.car); names(b, m.names); }).decoder(b -> new Panel(b.readVarInt(), names(b)))
                .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.henima.amancity.forge.client.LiftScreen.open(m.car, m.names))).add();
        CH.messageBuilder(Choose.class, 1, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> { b.writeVarInt(m.car); b.writeVarInt(m.floor); }).decoder(b -> new Choose(b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, c) -> { ServerPlayer p = c.get().getSender(); if (p == null) return; Entity e = p.level().getEntity(m.car); if (e instanceof LiftCar l && l.holds(p)) { if (m.floor == CLOSE) l.hurry(); else l.request(m.floor); } }).add();
        CH.messageBuilder(Board.class, 2, NetworkDirection.PLAY_TO_CLIENT).encoder((m, b) -> { b.writeVarInt(m.npc); names(b, m.names); }).decoder(b -> new Board(b.readVarInt(), names(b)))
                .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> com.henima.amancity.forge.client.TravelScreen.open(m.npc, m.names))).add();
        CH.messageBuilder(Go.class, 3, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> { b.writeVarInt(m.npc); b.writeVarInt(m.place); }).decoder(b -> new Go(b.readVarInt(), b.readVarInt()))
                .consumerMainThread((m, c) -> { ServerPlayer p = c.get().getSender(); if (p != null && p.level().getEntity(m.npc) instanceof Citizen z) Megas.go(z, p, m.place); }).add();
    }
    private static void names(net.minecraft.network.FriendlyByteBuf b, java.util.List<String> n) { b.writeCollection(n, net.minecraft.network.FriendlyByteBuf::writeUtf); }
    private static java.util.List<String> names(net.minecraft.network.FriendlyByteBuf b) { return b.readList(net.minecraft.network.FriendlyByteBuf::readUtf); }
    static void openPanel(ServerPlayer p, int car, java.util.List<String> names) { CH.send(PacketDistributor.PLAYER.with(() -> p), new Panel(car, names)); }
    static void openTravel(ServerPlayer p, int npc, java.util.List<String> names) { CH.send(PacketDistributor.PLAYER.with(() -> p), new Board(npc, names)); }
    public static void travel(int npc, int place) { CH.sendToServer(new Go(npc, place)); }
    public static void choose(int car, int floor) { CH.sendToServer(new Choose(car, floor)); }
}
