package net.pearl.services.helper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.pearl.services.Services;

/**
 * One-line custom packet registration and sending.
 * Create one per mod in your constructor, then register packets on it.
 */
public final class NetworkHelper {
    private final List<Consumer<PayloadRegistrar>> entries = new ArrayList<>();

    private NetworkHelper(Services services, String protocolVersion) {
        services.bus().addListener((RegisterPayloadHandlersEvent event) -> {
            PayloadRegistrar registrar = event.registrar(protocolVersion);
            for (Consumer<PayloadRegistrar> entry : entries) {
                entry.accept(registrar);
            }
        });
    }

    /** protocolVersion: bump it when your packets change so mismatched clients are rejected. */
    public static NetworkHelper of(Services services, String protocolVersion) {
        return new NetworkHelper(services, protocolVersion);
    }

    /** Creates the packet type id (modid:name). Return it from your payload's type() method. */
    public static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(Services services, String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(services.modId(), name));
    }

    /** Client sends, server handles. */
    public <T extends CustomPacketPayload> NetworkHelper toServer(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        entries.add(r -> r.playToServer(type, codec, handler));
        return this;
    }

    /** Server sends, client handles. */
    public <T extends CustomPacketPayload> NetworkHelper toClient(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        entries.add(r -> r.playToClient(type, codec, handler));
        return this;
    }

    /** Either side sends, the same handler runs on the receiving side. */
    public <T extends CustomPacketPayload> NetworkHelper both(
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
            IPayloadHandler<T> handler) {
        entries.add(r -> r.playBidirectional(type, codec, handler));
        return this;
    }

    // --- sending ---

    /** Client to server. */
    public static void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    /** Server to one player. */
    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    /** Server to every player. */
    public static void sendToAll(CustomPacketPayload payload) {
        PacketDistributor.sendToAllPlayers(payload);
    }
}
