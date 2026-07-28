package com.vincenthuto.lavamotron.common.network;

import com.vincenthuto.lavamotron.Lavamotron;
import com.vincenthuto.lavamotron.common.menu.LavamotronMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ToggleMachineModePayload() implements CustomPacketPayload {
    public static final Type<ToggleMachineModePayload> TYPE =
            new Type<>(Lavamotron.id("toggle_machine_mode"));
    public static final StreamCodec<FriendlyByteBuf, ToggleMachineModePayload> STREAM_CODEC =
            StreamCodec.of(ToggleMachineModePayload::encode, ToggleMachineModePayload::decode);

    private static void encode(FriendlyByteBuf buffer, ToggleMachineModePayload payload) {
        buffer.writeByte(0);
    }

    private static ToggleMachineModePayload decode(FriendlyByteBuf buffer) {
        buffer.readByte();
        return new ToggleMachineModePayload();
    }

    public static void handle(ToggleMachineModePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player().containerMenu instanceof LavamotronMenu menu
                    && menu.stillValid(context.player())) {
                menu.getBlockEntity().toggleLiquidMode();
            }
        });
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
