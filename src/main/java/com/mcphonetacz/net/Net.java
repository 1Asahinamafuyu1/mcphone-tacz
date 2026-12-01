package com.mcphonetacz.net;

import com.mcphonetacz.MCphoneTacz;
import com.mcphonetacz.client.data.ClientState;
import com.mcphonetacz.server.TaczServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.ArrayList;
import java.util.List;

/**
 * One channel, five messages, all fields plain strings and ints.
 *
 * <p>Nothing here names a TaCZ type: an attachment is sent as {@code type name + id string}
 * and the server resolves it. The guard in front of {@link TaczServer} also means a server
 * without TaCZ simply ignores these requests instead of throwing {@code NoClassDefFoundError}.
 */
public final class Net {

    private static final String VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(MCphoneTacz.MOD_ID, "main"))
            .networkProtocolVersion(() -> VERSION)
            .clientAcceptedVersions(VERSION::equals)
            .serverAcceptedVersions(VERSION::equals)
            .simpleChannel();

    private Net() {
    }

    public static void register() {
        int id = 0;
        CHANNEL.messageBuilder(C2SModifyAttachment.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SModifyAttachment::encode)
                .decoder(C2SModifyAttachment::decode)
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    ctx.get().setPacketHandled(true);
                    if (sender != null && MCphoneTacz.taczLoaded()) {
                        TaczServer.modifyAttachment(sender, msg);
                    }
                })
                .add();

        CHANNEL.messageBuilder(C2SArmoryScan.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {
                })
                .decoder(buf -> new C2SArmoryScan())
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    ctx.get().setPacketHandled(true);
                    if (sender != null && MCphoneTacz.taczLoaded()) {
                        TaczServer.scanArmory(sender);
                    }
                })
                .add();

        CHANNEL.messageBuilder(C2SStatsRequest.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder((msg, buf) -> {
                })
                .decoder(buf -> new C2SStatsRequest())
                .consumerMainThread((msg, ctx) -> {
                    ServerPlayer sender = ctx.get().getSender();
                    ctx.get().setPacketHandled(true);
                    if (sender != null) {
                        TaczServer.sendStats(sender);
                    }
                })
                .add();

        CHANNEL.messageBuilder(S2CArmoryResult.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CArmoryResult::encode)
                .decoder(S2CArmoryResult::decode)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().setPacketHandled(true);
                    ClientState.setArmory(msg.lines());
                })
                .add();

        CHANNEL.messageBuilder(S2CStatsResult.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CStatsResult::encode)
                .decoder(S2CStatsResult::decode)
                .consumerMainThread((msg, ctx) -> {
                    ctx.get().setPacketHandled(true);
                    ClientState.setStats(msg.shots(), msg.hits(), msg.headshots(), msg.kills(),
                            msg.damage(), msg.guns());
                })
                .add();
    }

    public static void toServer(Object message) {
        CHANNEL.sendToServer(message);
    }

    public static void toClient(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    // ---- messages ----

    /**
     * {@code holder} is an inventory slot of the player; when {@code inner} is {@code -1} the
     * stack in that slot is the gun, otherwise the slot holds a backpack and {@code inner}
     * indexes into it. An empty {@code attachmentId} means "take the attachment off".
     */
    public record C2SModifyAttachment(int holder, int inner, String type, String attachmentId) {

        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(holder);
            buf.writeVarInt(inner + 1);
            buf.writeUtf(type == null ? "" : type, 32);
            buf.writeUtf(attachmentId == null ? "" : attachmentId, 128);
        }

        static C2SModifyAttachment decode(FriendlyByteBuf buf) {
            return new C2SModifyAttachment(buf.readVarInt(), buf.readVarInt() - 1,
                    buf.readUtf(32), buf.readUtf(128));
        }
    }

    public record C2SArmoryScan() {
    }

    public record C2SStatsRequest() {
    }

    public record S2CArmoryResult(List<String> lines) {

        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(lines.size());
            for (String line : lines) {
                buf.writeUtf(line, 512);
            }
        }

        static S2CArmoryResult decode(FriendlyByteBuf buf) {
            int size = Math.min(buf.readVarInt(), 128);
            List<String> lines = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                lines.add(buf.readUtf(512));
            }
            return new S2CArmoryResult(lines);
        }
    }

    public record S2CStatsResult(int shots, int hits, int headshots, int kills, int damage, List<String> guns) {

        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(shots);
            buf.writeVarInt(hits);
            buf.writeVarInt(headshots);
            buf.writeVarInt(kills);
            buf.writeVarInt(damage);
            buf.writeVarInt(guns.size());
            for (String line : guns) {
                buf.writeUtf(line, 128);
            }
        }

        static S2CStatsResult decode(FriendlyByteBuf buf) {
            int shots = buf.readVarInt();
            int hits = buf.readVarInt();
            int headshots = buf.readVarInt();
            int kills = buf.readVarInt();
            int damage = buf.readVarInt();
            int size = Math.min(buf.readVarInt(), 64);
            List<String> guns = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                guns.add(buf.readUtf(128));
            }
            return new S2CStatsResult(shots, hits, headshots, kills, damage, guns);
        }
    }
}
