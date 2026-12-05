package com.xslrdv.xcraftleather.registry;

import com.xslrdv.xcraftleather.XCraftLeather;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class ModTags {
    public static final TagKey<Item> AXE_TOOLS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(XCraftLeather.MODID, "axe_tools"));
}
