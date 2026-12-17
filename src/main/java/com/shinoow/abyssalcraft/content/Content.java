// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.content;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Modern registry bindings for the materials, ores and equipment slice. */
public final class Content {
    private static final String MOD_ID = "abyssalcraft";
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    private static final Map<String, DeferredBlock<Block>> BLOCK_BY_NAME = new LinkedHashMap<>();
    private static final Map<String, DeferredItem<? extends Item>> ITEM_BY_NAME = new LinkedHashMap<>();
    private static final List<Supplier<? extends Item>> TAB_ITEMS = new ArrayList<>();

    private Content() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
    }

    public static Block block(String id) { return BLOCK_BY_NAME.get(id).get(); }
    public static Item item(String id) { return ITEM_BY_NAME.get(id).get(); }

    private static void block(String id, Supplier<Block> factory) {
        DeferredBlock<Block> block = BLOCKS.register(id, factory);
        BLOCK_BY_NAME.put(id, block);
        addItem(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static void addItem(String id, Supplier<? extends Item> factory) {
        DeferredItem<? extends Item> item = ITEMS.register(id, factory);
        ITEM_BY_NAME.put(id, item);
        TAB_ITEMS.add(item);
    }

    private static BlockBehaviour.Properties properties(MapColor mapColor, float hardness, float resistance,
                                                         SoundType sound, boolean correctTool, int light) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().mapColor(mapColor)
                .strength(hardness, resistance).sound(sound);
        if (correctTool) p.requiresCorrectToolForDrops();
        if (light > 0) p.lightLevel(state -> light);
        return p;
    }

    private static TreeGrower treeGrower(String feature) {
        return new TreeGrower(MOD_ID + ":" + feature, Optional.empty(),
                Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, id(feature))), Optional.empty());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private record MaterialTier(int uses, float speed, float damage, int enchantment, String repairItem)
            implements Tier {
        @Override public int getUses() { return uses; }
        @Override public float getSpeed() { return speed; }
        @Override public float getAttackDamageBonus() { return damage; }
        @Override public int getEnchantmentValue() { return enchantment; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() {
            return TagKey.create(Registries.BLOCK, id("incorrect_for_" + repairItem + "_tool"));
        }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(item(repairItem)); }
    }

    // Vanilla data codec & behavior retained where the original constructor is protected.
    private static final class ContentStairs extends StairBlock {
        private ContentStairs(Block block, BlockBehaviour.Properties props) { super(block.defaultBlockState(), props); }
    }

    private static final class ContentSapling extends SaplingBlock {
        private ContentSapling(String feature, BlockBehaviour.Properties props) { super(treeGrower(feature), props); }
    }

    private static final class ContentLeaves extends LeavesBlock {
        private ContentLeaves(BlockBehaviour.Properties props) { super(props); }
    }

    private static final class ContentGlass extends TransparentBlock {
        private ContentGlass(BlockBehaviour.Properties props) { super(props); }
    }

    private static final Tier ABYSSALNITE = new MaterialTier(1261, 10.0F, 4.0F, 12, "abyingot");
    private static final Tier CORALIUM = new MaterialTier(1800, 12.0F, 5.0F, 13, "cingot");
    private static final Tier DREADIUM = new MaterialTier(2300, 14.0F, 6.0F, 14, "dreadiumingot");
    private static final Tier ETHAXIUM = new MaterialTier(2800, 16.0F, 8.0F, 20, "ethaxiumingot");

    static {
        block("darkstone", () -> new Block(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("darkstone_cobble", () -> new Block(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("abystone", () -> new Block(properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("abyssalcobblestone", () -> new Block(properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("dreadstone", () -> new Block(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("dreadstonecobblestone", () -> new Block(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("elysian_stone", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("elysian_cobblestone", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("cstone", () -> new Block(properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("coraliumcobblestone", () -> new Block(properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("omotholstone", () -> new Block(properties(MapColor.COLOR_PURPLE, 10F, 12F, SoundType.STONE, true, 0)));
        block("monolithstone", () -> new Block(properties(MapColor.COLOR_BLACK, 6F, 24F, SoundType.STONE, true, 0)));
        block("ethaxium", () -> new Block(properties(MapColor.SAND, 100F, 1200F, SoundType.STONE, true, 0)));
        block("darkstone_brick", () -> new Block(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("chiseled_darkstone_brick", () -> new Block(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("cracked_darkstone_brick", () -> new Block(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("abybrick", () -> new Block(properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("chiseled_abyssal_stone_brick", () -> new Block(properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("cracked_abyssal_stone_brick", () -> new Block(properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("dreadbrick", () -> new Block(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("chiseled_dreadstone_brick", () -> new Block(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("cracked_dreadstone_brick", () -> new Block(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("elysian_stone_brick", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("chiseled_elysian_stone_brick", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("cracked_elysian_stone_brick", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("cstonebrick", () -> new Block(properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("chiseled_coralium_stone_brick", () -> new Block(properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("cracked_coralium_stone_brick", () -> new Block(properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("ethaxiumbrick", () -> new Block(properties(MapColor.SAND, 100F, 1200F, SoundType.STONE, true, 0)));
        block("chiseled_ethaxium_brick", () -> new Block(properties(MapColor.SAND, 100F, 1200F, SoundType.STONE, true, 0)));
        block("cracked_ethaxium_brick", () -> new Block(properties(MapColor.SAND, 100F, 1200F, SoundType.STONE, true, 0)));
        block("dsglow", () -> new Block(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 12)));
        block("darkstoneslab1", () -> new SlabBlock(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("darkbrickslab1", () -> new SlabBlock(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("dbstairs", () -> new ContentStairs(block("darkstone_brick"), properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("darkcobbleslab1", () -> new SlabBlock(properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("dcstairs", () -> new ContentStairs(block("darkstone_cobble"), properties(MapColor.COLOR_BLACK, 1.65F, 12F, SoundType.STONE, true, 0)));
        block("abyslab1", () -> new SlabBlock(properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("abystairs", () -> new ContentStairs(block("abybrick"), properties(MapColor.COLOR_GREEN, 1.8F, 12F, SoundType.STONE, true, 0)));
        block("dreadbrickslab1", () -> new SlabBlock(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("dreadbrickstairs", () -> new ContentStairs(block("dreadbrick"), properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("cstonebrickslab1", () -> new SlabBlock(properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("cstonebrickstairs", () -> new ContentStairs(block("cstonebrick"), properties(MapColor.COLOR_CYAN, 1.5F, 10F, SoundType.STONE, true, 0)));
        block("ethaxiumbrickslab1", () -> new SlabBlock(properties(MapColor.SAND, 100F, 1200F, SoundType.STONE, true, 0)));
        block("ethaxiumbrickstairs", () -> new ContentStairs(block("ethaxiumbrick"), properties(MapColor.SAND, 100F, 1200F, SoundType.STONE, true, 0)));
        block("abyore", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 3F, 6F, SoundType.STONE, true, 0)));
        block("coraliumore", () -> new DropExperienceBlock(UniformInt.of(0, 2), properties(MapColor.COLOR_CYAN, 3F, 6F, SoundType.STONE, true, 0)));
        block("coraliumstone", () -> new DropExperienceBlock(UniformInt.of(2, 5), properties(MapColor.COLOR_CYAN, 3F, 6F, SoundType.STONE, true, 0)));
        block("abycorore", () -> new DropExperienceBlock(UniformInt.of(0, 2), properties(MapColor.COLOR_CYAN, 3F, 6F, SoundType.STONE, true, 0)));
        block("abydreadore", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("dreadore", () -> new Block(properties(MapColor.COLOR_RED, 2.5F, 20F, SoundType.STONE, true, 0)));
        block("abyssal_abyssalnite_ore", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 3F, 6F, SoundType.STONE, true, 0)));
        block("abypcorore", () -> new DropExperienceBlock(UniformInt.of(2, 5), properties(MapColor.COLOR_LIGHT_GRAY, 8F, 10F, SoundType.STONE, true, 0)));
        block("abylcorore", () -> new Block(properties(MapColor.COLOR_CYAN, 10F, 12F, SoundType.STONE, true, 0)));
        block("abyiroore", () -> new Block(properties(MapColor.COLOR_ORANGE, 3F, 6F, SoundType.STONE, true, 0)));
        block("abygolore", () -> new Block(properties(MapColor.GOLD, 3F, 6F, SoundType.STONE, true, 0)));
        block("abydiaore", () -> new DropExperienceBlock(UniformInt.of(3, 7), properties(MapColor.COLOR_CYAN, 3F, 6F, SoundType.STONE, true, 0)));
        block("abynitore", () -> new DropExperienceBlock(UniformInt.of(0, 2), properties(MapColor.COLOR_LIGHT_GRAY, 3F, 6F, SoundType.STONE, true, 0)));
        block("nitreore", () -> new DropExperienceBlock(UniformInt.of(0, 2), properties(MapColor.COLOR_LIGHT_GRAY, 3F, 6F, SoundType.STONE, true, 0)));
        block("abyblock", () -> new Block(properties(MapColor.COLOR_LIGHT_BLUE, 5F, 9F, SoundType.METAL, true, 0)));
        block("corblock", () -> new Block(properties(MapColor.COLOR_CYAN, 5F, 9F, SoundType.METAL, true, 0)));
        block("dreadiumblock", () -> new Block(properties(MapColor.COLOR_RED, 5F, 9F, SoundType.METAL, true, 0)));
        block("ethaxiumblock", () -> new Block(properties(MapColor.SAND, 5F, 9F, SoundType.METAL, true, 0)));
        block("psdl", () -> new Block(properties(MapColor.COLOR_RED, 50F, 1200F, SoundType.STONE, true, 9)));
        block("dreadlandsdirt", () -> new Block(properties(MapColor.DIRT, 0.5F, 0.5F, SoundType.GRAVEL, false, 0)));
        block("dreadgrass", () -> new Block(properties(MapColor.COLOR_RED, 0.6F, 0.6F, SoundType.GRASS, false, 0)));
        block("abyssalsand", () -> new ColoredFallingBlock(new ColorRGBA(0xFF718352), properties(MapColor.SAND, 0.5F, 0.5F, SoundType.SAND, false, 0)));
        block("abyssalsandglass", () -> new ContentGlass(properties(MapColor.COLOR_GREEN, 0.3F, 0.3F, SoundType.GLASS, false, 0).noOcclusion()));
        block("dltlog", () -> new RotatedPillarBlock(properties(MapColor.COLOR_PURPLE, 2F, 2F, SoundType.WOOD, false, 0)));
        block("dltleaves", () -> new ContentLeaves(properties(MapColor.COLOR_PURPLE, 0.2F, 0.2F, SoundType.GRASS, false, 0).noOcclusion().randomTicks()));
        block("dltplank", () -> new Block(properties(MapColor.COLOR_PURPLE, 2F, 3F, SoundType.WOOD, false, 0)));
        block("dltsapling", () -> new ContentSapling("content_darklands_oak", properties(MapColor.COLOR_PURPLE, 0F, 0F, SoundType.GRASS, false, 0).noOcclusion().noCollission().randomTicks()));
        block("dreadlog", () -> new RotatedPillarBlock(properties(MapColor.COLOR_RED, 2F, 2F, SoundType.WOOD, false, 0)));
        block("dreadleaves", () -> new ContentLeaves(properties(MapColor.COLOR_RED, 0.2F, 0.2F, SoundType.GRASS, false, 0).noOcclusion().randomTicks()));
        block("dreadplanks", () -> new Block(properties(MapColor.COLOR_RED, 2F, 3F, SoundType.WOOD, false, 0)));
        block("dreadsapling", () -> new ContentSapling("content_dreadwood", properties(MapColor.COLOR_RED, 0F, 0F, SoundType.GRASS, false, 0).noOcclusion().noCollission().randomTicks()));
        block("dltstairs", () -> new ContentStairs(block("dltplank"), properties(MapColor.COLOR_PURPLE, 2F, 3F, SoundType.WOOD, false, 0)));
        block("dltslab1", () -> new SlabBlock(properties(MapColor.COLOR_PURPLE, 2F, 3F, SoundType.WOOD, false, 0)));
        block("dreadwood_stairs", () -> new ContentStairs(block("dreadplanks"), properties(MapColor.COLOR_RED, 2F, 3F, SoundType.WOOD, false, 0)));
        block("dreadwood_slab1", () -> new SlabBlock(properties(MapColor.COLOR_RED, 2F, 3F, SoundType.WOOD, false, 0)));
        block("shoggothblock", () -> new Block(properties(MapColor.COLOR_GREEN, 0.65F, 2.0F, SoundType.GRAVEL, false, 0)));
        addItem("abyingot", () -> new Item(new Item.Properties()));
        addItem("cingot", () -> new Item(new Item.Properties()));
        addItem("dreadiumingot", () -> new Item(new Item.Properties()));
        addItem("ethaxiumingot", () -> new Item(new Item.Properties()));
        addItem("nugget_abyssalnite", () -> new Item(new Item.Properties()));
        addItem("nugget_coralium", () -> new Item(new Item.Properties()));
        addItem("nugget_dreadium", () -> new Item(new Item.Properties()));
        addItem("nugget_ethaxium", () -> new Item(new Item.Properties()));
        addItem("coralium", () -> new Item(new Item.Properties()));
        addItem("cpearl", () -> new Item(new Item.Properties()));
        addItem("cchunk", () -> new Item(new Item.Properties()));
        addItem("cbrick", () -> new Item(new Item.Properties()));
        addItem("ethbrick", () -> new Item(new Item.Properties()));
        addItem("platec", () -> new Item(new Item.Properties()));
        addItem("dreadplate", () -> new Item(new Item.Properties()));
        addItem("dreadshard", () -> new Item(new Item.Properties()));
        addItem("dreadfragment", () -> new Item(new Item.Properties()));
        addItem("nitre", () -> new Item(new Item.Properties()));
        addItem("sulfur", () -> new Item(new Item.Properties()));
        addItem("lifecrystal", () -> new Item(new Item.Properties()));
        addItem("shadowfragment", () -> new Item(new Item.Properties()));
        addItem("shadowshard", () -> new Item(new Item.Properties()));
        addItem("shadowgem", () -> new Item(new Item.Properties()));
        addItem("oblivionshard", () -> new Item(new Item.Properties()));
        addItem("oc", () -> new Item(new Item.Properties()));
        addItem("dreadkey", () -> new Item(new Item.Properties().stacksTo(1)));
        addItem("ghoul_flesh", () -> new Item(new Item.Properties()));
        addItem("omotholflesh", () -> new Item(new Item.Properties()));
        addItem("dreaded_ghoul_flesh", () -> new Item(new Item.Properties()));
        addItem("shadow_ghoul_flesh", () -> new Item(new Item.Properties()));
        addItem("shoggothflesh_abyssal", () -> new Item(new Item.Properties()));
        addItem("shoggothflesh_dreaded", () -> new Item(new Item.Properties()));
        addItem("shoggothflesh_omothol", () -> new Item(new Item.Properties()));
        addItem("shoggothflesh_shadow", () -> new Item(new Item.Properties()));
        addItem("skin_abyssalwasteland", () -> new Item(new Item.Properties()));
        addItem("skin_dreadlands", () -> new Item(new Item.Properties()));
        addItem("skin_omothol", () -> new Item(new Item.Properties()));
        addItem("eldritchscale", () -> new Item(new Item.Properties()));
        addItem("essence_abyssalwasteland", () -> new Item(new Item.Properties()));
        addItem("essence_dreadlands", () -> new Item(new Item.Properties()));
        addItem("essence_omothol", () -> new Item(new Item.Properties()));
        addItem("gatekeeperessence", () -> new Item(new Item.Properties()));
        addItem("ccluster2", () -> new Item(new Item.Properties()));
        addItem("ccluster3", () -> new Item(new Item.Properties()));
        addItem("ccluster4", () -> new Item(new Item.Properties()));
        addItem("ccluster5", () -> new Item(new Item.Properties()));
        addItem("ccluster6", () -> new Item(new Item.Properties()));
        addItem("ccluster7", () -> new Item(new Item.Properties()));
        addItem("ccluster8", () -> new Item(new Item.Properties()));
        addItem("ccluster9", () -> new Item(new Item.Properties()));
        addItem("apick", () -> new PickaxeItem(ABYSSALNITE, new Item.Properties().attributes(PickaxeItem.createAttributes(ABYSSALNITE, 1.0F, -2.8F))));
        addItem("aaxe", () -> new AxeItem(ABYSSALNITE, new Item.Properties().attributes(AxeItem.createAttributes(ABYSSALNITE, 5.0F, -3.0F))));
        addItem("ashovel", () -> new ShovelItem(ABYSSALNITE, new Item.Properties().attributes(ShovelItem.createAttributes(ABYSSALNITE, 1.5F, -3.0F))));
        addItem("asword", () -> new SwordItem(ABYSSALNITE, new Item.Properties().attributes(SwordItem.createAttributes(ABYSSALNITE, 3, -2.4F))));
        addItem("ahoe", () -> new HoeItem(ABYSSALNITE, new Item.Properties().attributes(HoeItem.createAttributes(ABYSSALNITE, -2.0F, -1.0F))));
        addItem("corpick", () -> new PickaxeItem(CORALIUM, new Item.Properties().attributes(PickaxeItem.createAttributes(CORALIUM, 1.0F, -2.8F))));
        addItem("coraxe", () -> new AxeItem(CORALIUM, new Item.Properties().attributes(AxeItem.createAttributes(CORALIUM, 5.0F, -3.0F))));
        addItem("corshovel", () -> new ShovelItem(CORALIUM, new Item.Properties().attributes(ShovelItem.createAttributes(CORALIUM, 1.5F, -3.0F))));
        addItem("corsword", () -> new SwordItem(CORALIUM, new Item.Properties().attributes(SwordItem.createAttributes(CORALIUM, 3, -2.4F))));
        addItem("corhoe", () -> new HoeItem(CORALIUM, new Item.Properties().attributes(HoeItem.createAttributes(CORALIUM, -2.0F, -1.0F))));
        addItem("dreadiumpickaxe", () -> new PickaxeItem(DREADIUM, new Item.Properties().attributes(PickaxeItem.createAttributes(DREADIUM, 1.0F, -2.8F))));
        addItem("dreadiumaxe", () -> new AxeItem(DREADIUM, new Item.Properties().attributes(AxeItem.createAttributes(DREADIUM, 5.0F, -3.0F))));
        addItem("dreadiumshovel", () -> new ShovelItem(DREADIUM, new Item.Properties().attributes(ShovelItem.createAttributes(DREADIUM, 1.5F, -3.0F))));
        addItem("dreadiumsword", () -> new SwordItem(DREADIUM, new Item.Properties().attributes(SwordItem.createAttributes(DREADIUM, 3, -2.4F))));
        addItem("dreadiumhoe", () -> new HoeItem(DREADIUM, new Item.Properties().attributes(HoeItem.createAttributes(DREADIUM, -2.0F, -1.0F))));
        addItem("ethaxiumpickaxe", () -> new PickaxeItem(ETHAXIUM, new Item.Properties().attributes(PickaxeItem.createAttributes(ETHAXIUM, 1.0F, -2.8F))));
        addItem("ethaxiumaxe", () -> new AxeItem(ETHAXIUM, new Item.Properties().attributes(AxeItem.createAttributes(ETHAXIUM, 5.0F, -3.0F))));
        addItem("ethaxiumshovel", () -> new ShovelItem(ETHAXIUM, new Item.Properties().attributes(ShovelItem.createAttributes(ETHAXIUM, 1.5F, -3.0F))));
        addItem("ethaxiumsword", () -> new SwordItem(ETHAXIUM, new Item.Properties().attributes(SwordItem.createAttributes(ETHAXIUM, 3, -2.4F))));
        addItem("ethaxiumhoe", () -> new HoeItem(ETHAXIUM, new Item.Properties().attributes(HoeItem.createAttributes(ETHAXIUM, -2.0F, -1.0F))));
        TABS.register("content", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.abyssalcraft.content"))
                .icon(() -> item("abyingot").getDefaultInstance())
                .displayItems((parameters, output) -> TAB_ITEMS.forEach(ref -> output.accept(ref.get())))
                .build());
    }
}
