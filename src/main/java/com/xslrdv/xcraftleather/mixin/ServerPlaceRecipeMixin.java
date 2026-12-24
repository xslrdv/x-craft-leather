package com.xslrdv.xcraftleather.mixin;

import com.xslrdv.xcraftleather.recipe.ToolCraftingRecipe;
import com.xslrdv.xcraftleather.registry.ModTags;
import net.minecraft.core.Holder;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.neoforged.neoforge.common.Tags;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin<I extends RecipeInput, R extends Recipe<I>> {

    @Shadow @Final protected Inventory inventory;
    @Shadow @Final private List<Slot> inputGridSlots;
    @Shadow @Final private boolean useMaxItems;
    @Shadow @Final private int gridWidth;
    @Shadow @Final private int gridHeight;
    @Shadow @Final private ServerPlaceRecipe.CraftingMenuAccess<R> menu;

    @Shadow protected abstract void clearGrid();
    @Shadow protected abstract int moveItemToGrid(Slot targetSlot, Holder<Item> item, int amount);

    @Inject(method = "placeRecipe(Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/world/entity/player/StackedItemContents;)V",
            at = @At("HEAD"), cancellable = true)
    private void xcraftleather$handleToolRecipe(
            RecipeHolder<R> recipe,
            StackedItemContents availableItems,
            CallbackInfo ci
    ) {
        if (!(recipe.value() instanceof ToolCraftingRecipe)) {
            return;
        }

        // Obtain 1 set of ingredients (verify that the recipe can actually be crafted at least once)
        List<Holder<Item>> itemsUsedPerIngredient = new ArrayList<>();
        if (!availableItems.canCraft(recipe.value(), 1, itemsUsedPerIngredient::add)) {
            return;
        }

        boolean recipeMatchesPlaced = this.menu.recipeMatches(recipe);

        // Determine how many items you want to place in the REGULAR (non-tool) slots
        int targetConsumableAmount;
        if (this.useMaxItems) {
            targetConsumableAmount = xcraftleather$calcMaxConsumable(itemsUsedPerIngredient);
        } else if (recipeMatchesPlaced) {
            int smallest = Integer.MAX_VALUE;
            for (Slot slot : this.inputGridSlots) {
                ItemStack stack = slot.getItem();
                if (!stack.isEmpty() && !xcraftleather$isTool(stack)) {
                    smallest = Math.min(smallest, stack.getCount());
                }
            }
            targetConsumableAmount = (smallest == Integer.MAX_VALUE) ? 1 : smallest + 1;
        } else {
            targetConsumableAmount = 1;
        }

        // We limit this based on the number of items available in the inventory and the grid
        int maxAvailable = xcraftleather$calcMaxConsumable(itemsUsedPerIngredient);
        int finalAmount = Math.min(targetConsumableAmount, maxAvailable);
        if (finalAmount <= 0) {
            return;
        }

        // If the grid already matches and there’s no room to increase the number of elements, we do nothing
        if (recipeMatchesPlaced && !this.useMaxItems && finalAmount < targetConsumableAmount) {
            return;
        }

        this.clearGrid();

        PlaceRecipeHelper.placeRecipe(
                this.gridWidth,
                this.gridHeight,
                recipe.value(),
                recipe.value().placementInfo().slotsToIngredientIndex(),
                (ingredientIndex, gridIndex, gridXPos, gridYPos) -> {
                    if (ingredientIndex != -1) {
                        Slot targetGridSlot = this.inputGridSlots.get(gridIndex);
                        Holder<Item> itemUsed = itemsUsedPerIngredient.get(ingredientIndex);
                        boolean isTool = xcraftleather$isTool(new ItemStack(itemUsed));
                        int remainingCount = isTool ? 1 : finalAmount;

                        while (remainingCount > 0) {
                            remainingCount = this.moveItemToGrid(targetGridSlot, itemUsed, remainingCount);
                            if (remainingCount == -1) {
                                return;
                            }
                        }
                    }
                }
        );

        ci.cancel();
    }

    @Unique
    private boolean xcraftleather$isTool(ItemStack stack) {
        return stack.is(ModTags.AXE_TOOLS) || stack.is(Tags.Items.TOOLS_SHEAR);
    }

    @Unique
    private int xcraftleather$calcMaxConsumable(List<Holder<Item>> itemsUsed) {
        int minMax = 64;
        boolean found = false;

        for (Holder<Item> holder : itemsUsed) {
            ItemStack sample = new ItemStack(holder);
            if (xcraftleather$isTool(sample)) {
                continue;
            }
            found = true;
            int totalInInv = 0;
            for (int i = 0; i < this.inventory.getContainerSize(); i++) {
                ItemStack invStack = this.inventory.getItem(i);
                if (!invStack.isEmpty() && invStack.is(holder)) {
                    totalInInv += invStack.getCount();
                }
            }
            // What is currently in the grid (clearGrid will return this to the inventory)
            for (Slot slot : this.inputGridSlots) {
                ItemStack gridStack = slot.getItem();
                if (!gridStack.isEmpty() && gridStack.is(holder)) {
                    totalInInv += gridStack.getCount();
                }
            }
            int limit = Math.min(totalInInv, sample.getMaxStackSize());
            minMax = Math.min(minMax, limit);
        }

        return found ? Math.max(0, minMax) : 1;
    }
}
