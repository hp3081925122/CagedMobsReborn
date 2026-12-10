package com.corgam.cagedmobsreborn.network;

import com.corgam.cagedmobsreborn.CagedMobsReborn;
import com.corgam.cagedmobsreborn.blocks.mob_cage.MobCageBlockEntity;
import com.corgam.cagedmobsreborn.blocks.mob_cage.MobCageContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CageFilterActionPacket {

    public static final int ACTION_TOGGLE_WHITELIST = 0;
    public static final int ACTION_TOGGLE_MATCH_DATA = 1;
    public static final int ACTION_SET_SLOT = 2;
    public static final int ACTION_CLEAR_ALL = 3;

    private final BlockPos pos;
    private final int action;
    private final int slotIndex;
    private final ItemStack stack;

    public CageFilterActionPacket(BlockPos pos, int action, int slotIndex, ItemStack stack) {
        this.pos = pos;
        this.action = action;
        this.slotIndex = slotIndex;
        this.stack = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    public static void encode(CageFilterActionPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.action);
        buf.writeVarInt(msg.slotIndex);
        buf.writeItem(msg.stack);
    }

    public static CageFilterActionPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int action = buf.readVarInt();
        int slotIndex = buf.readVarInt();
        ItemStack stack = buf.readItem();
        return new CageFilterActionPacket(pos, action, slotIndex, stack);
    }

    public static void handle(CageFilterActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) {
                return;
            }
            // 仅允许正在打开对应笼子界面的玩家修改过滤配置
            if (!(player.containerMenu instanceof MobCageContainer menu)
                    || !menu.pos.equals(msg.pos)
                    || !menu.stillValid(player)) {
                return;
            }
            BlockEntity be = player.level().getBlockEntity(msg.pos);
            if (!(be instanceof MobCageBlockEntity cage)) {
                return;
            }
            switch (msg.action) {
                case ACTION_TOGGLE_WHITELIST -> cage.setFilterWhitelist(!cage.isFilterWhitelist());
                case ACTION_TOGGLE_MATCH_DATA -> cage.setFilterMatchData(!cage.isFilterMatchData());
                case ACTION_SET_SLOT -> cage.setFilterItem(msg.slotIndex, msg.stack);
                case ACTION_CLEAR_ALL -> cage.clearFilterItems();
                default -> CagedMobsReborn.LOGGER.debug("[FILTER] Ignored unknown filter action {} at {}", msg.action, msg.pos);
            }
        });
        ctx.setPacketHandled(true);
    }
}
