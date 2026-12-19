package it.amethita.biomeremover.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

import it.amethita.biomeremover.BiomeRemover;

public record BiomeTimerPayload(int secondsRemaining, String biomeName, int noticeSecondsRemaining)
        implements CustomPacketPayload {
    public static final Type<BiomeTimerPayload> TYPE = new Type<>(
        Identifier.fromNamespaceAndPath(BiomeRemover.MOD_ID, "timer")
    );

    public static final StreamCodec<RegistryFriendlyByteBuf, BiomeTimerPayload> CODEC =
        StreamCodec.composite(
            ByteBufCodecs.INT, BiomeTimerPayload::secondsRemaining,
            ByteBufCodecs.STRING_UTF8, BiomeTimerPayload::biomeName,
            ByteBufCodecs.INT, BiomeTimerPayload::noticeSecondsRemaining,
            BiomeTimerPayload::new
        );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
