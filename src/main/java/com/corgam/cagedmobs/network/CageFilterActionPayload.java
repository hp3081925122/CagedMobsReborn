package com.corgam.cagedmobsreborn.network;

import com.corgam.cagedmobsreborn.CagedMobsReborn;
import com.corgam.cagedmobsreborn.blocks.mob_cage.MobCageBlockEntity;
import com.corgam.cagedmobsreborn.blocks.mob_cage.MobCageContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record CageFilterActionPayload(BlockPos pos, int action, int slotIndex, ItemStack stack) implements CustomPacketPayload {

    public static final int ACTION_TOGGLE_WHITELIST = 0;
    public static final int ACTION_TOGGLE_MATCH_DATA = 1;
    public static final int ACTION_SET_SLOT = 2;
    public static final int ACTION_CLEAR_ALL = 3;

    public static final Type<CageFilterActionPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(CagedMobsReborn.MOD_ID, "cage_filter_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CageFilterActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, CageFilterActionPayload::pos,
            ByteBufCodecs.VAR_INT, CageFilterActionPayload::action,
            ByteBufCodecs.VAR_INT, CageFilterActionPayload::slotIndex,
            ItemStack.OPTIONAL_STREAM_CODEC, CageFilterActionPayload::stack,
            CageFilterActionPayload::new);

    public CageFilterActionPayload {
        stack = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CageFilterActionPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            // 仅允许正在打开对应笼子界面的玩家修改过滤配置
            if (!(player.containerMenu instanceof MobCageContainer menu)
                    || !menu.pos.equals(payload.pos())
                    || !menu.stillValid(player)) {
                return;
            }
            BlockEntity be = player.level().getBlockEntity(payload.pos());
            if (!(be instanceof MobCageBlockEntity cage)) {
                return;
            }
            switch (payload.action()) {
                case ACTION_TOGGLE_WHITELIST -> cage.setFilterWhitelist(!cage.isFilterWhitelist());
                case ACTION_TOGGLE_MATCH_DATA -> cage.setFilterMatchData(!cage.isFilterMatchData());
                case ACTION_SET_SLOT -> cage.setFilterItem(payload.slotIndex(), payload.stack());
                case ACTION_CLEAR_ALL -> cage.clearFilterItems();
                default -> CagedMobsReborn.LOGGER.debug("[FILTER] Ignored unknown filter action {} at {}", payload.action(), payload.pos());
            }
        });
    }
}
