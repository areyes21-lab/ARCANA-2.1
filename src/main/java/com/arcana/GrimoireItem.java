package com.arcana;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

public class GrimoireItem extends Item {
    public GrimoireItem(Properties properties) { super(properties); }

    public static ItemStack boundTo(Player player) {
        ItemStack stack = new ItemStack(Arcana.GRIMOIRE.get());
        stack.getOrCreateTag().putUUID("owner", player.getUUID());
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.hasUUID("owner") || !tag.getUUID("owner").equals(player.getUUID())) {
            if (!level.isClientSide) {
                player.sendSystemMessage(Component.literal("Este grimorio no te pertenece."));
            }
            return InteractionResultHolder.fail(stack);
        }
        if (player.isShiftKeyDown()) {
            if (player instanceof ServerPlayer sp) DemonSpells.cast(sp, tag.getInt("spell"));
        } else if (level.isClientSide) {
            boolean demon = tag.getBoolean("demon");
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GrimoireScreen.open(demon));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
