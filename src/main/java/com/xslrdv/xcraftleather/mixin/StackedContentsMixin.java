package com.xslrdv.xcraftleather.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.xslrdv.xcraftleather.registry.ModTags;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.Tags;

@Mixin(Inventory.class)
public class StackedContentsMixin {

    @WrapOperation(
            method = "isUsableForCrafting",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;isDamaged()Z")
    )
    private static boolean xcraftleather$allowDamagedTools(ItemStack stack, Operation<Boolean> original) {
        if (stack.is(Tags.Items.TOOLS_SHEAR) && !stack.canPerformAction(ItemAbilities.SHEARS_HARVEST)) {
            return true; // do not use for book recipe
        }

        if (stack.is(ModTags.AXE_TOOLS) || stack.is(Tags.Items.TOOLS_SHEAR)) {
            return false;
        }
        return original.call(stack);
    }
}
