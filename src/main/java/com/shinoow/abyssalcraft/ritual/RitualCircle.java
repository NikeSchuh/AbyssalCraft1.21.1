package com.shinoow.abyssalcraft.ritual;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class RitualCircle {
    // Traditional circle with eight stations: cardinal 3 blocks, diagonals 2+2.
    static final List<BlockPos> OFFSETS = List.of(
            new BlockPos(-3, 0, 0), new BlockPos(0, 0, -3), new BlockPos(3, 0, 0), new BlockPos(0, 0, 3),
            new BlockPos(-2, 0, 2), new BlockPos(-2, 0, -2), new BlockPos(2, 0, 2), new BlockPos(2, 0, -2));

    private record Rite(String id, int tier, String dimension, int cost, String input, List<String> offerings,
                        String outputItem, String entityType) {}

    private static final List<Rite> RITES = List.of(
            new Rite("transmutation", 0, RitualRules.gate(0), 300, ac("cpearl"),
                    List.of(mc("diamond"), mc("diamond"), mc("ender_pearl"), mc("ender_pearl"),
                            mc("blaze_powder"), mc("blaze_powder"), mc("blaze_powder"), mc("blaze_powder")),
                    ac("transmutationgem"), ""),
            new Rite("oblivion", 0, RitualRules.gate(0), 5_000, mc("ender_eye"),
                    List.of(mc("redstone"), mc("redstone"), mc("redstone"), mc("redstone"),
                            ac("oblivionshard"), ac("oblivionshard"), ac("oblivionshard"), ac("oblivionshard")),
                    ac("oc"), ""),
            new Rite("sacthoth", 1, RitualRules.gate(1), 1_000, "",
                    List.of(mc("obsidian"), mc("obsidian"), mc("obsidian"), mc("obsidian"),
                            ac("oc"), ac("liquid_coralium_bucket"), ac("shadowgem"), ac("psdl")),
                    "", ac("shadowboss")),
            new Rite("asorah", 1, RitualRules.gate(1), 1_000, "",

                    List.of(mc("gold_ingot"), mc("gold_ingot"), mc("gold_ingot"), mc("gold_ingot"),
                            ac("transmutationgem"), ac("liquid_coralium_bucket"), mc("enchanting_table")),
                    "", ac("dragonboss")),
            new Rite("dreadlands_gateway", 1, RitualRules.gate(1), 10_000, ac("gatewaykey"),
                    List.of(ac("transmutationgem"), ac("psdl"), ac("eoa")), ac("gatewaykeydl"), ""),
            new Rite("ethaxium_infusion", 3, RitualRules.gate(3), 1_000, ac("lifecrystal"),
                    List.of(ac("ethbrick"), ac("ethbrick"), ac("ethbrick"), ac("ethbrick")),
                    ac("ethaxiumingot"), ""));

    private RitualCircle() {}
    private static String ac(String path) { return RitualContent.MOD_ID + ":" + path; }
    private static String mc(String path) { return "minecraft:" + path; }

    static void form(ServerLevel level, BlockPos center, RitualStone stone, Player player, NecronomiconItem book) {
        String current = level.dimension().location().toString();
        boolean shadowAltar = stone.tier >= 1 && current.equals(ac("dark_realm"));
        if (book.tier() < stone.tier || (!shadowAltar && !current.equals(RitualRules.gate(stone.tier)))) {
            message(player, "formation_tier", stone.tier + 1, RitualRules.gate(stone.tier));
            return;
        }

        // All positions are read before any block is changed.
        BlockState centerState = level.getBlockState(center);
        List<BlockPos> ring = OFFSETS.stream().map(center::offset).toList();
        if (!level.getBlockState(center.above()).canBeReplaced() || ring.stream().anyMatch(pos ->
                !level.hasChunkAt(pos) || level.getBlockState(pos).getBlock() != centerState.getBlock()
                        || !level.getBlockState(pos.above()).canBeReplaced())) {
            message(player, "formation_ring");
            return;
        }

        level.setBlock(center, stone.altar.get().defaultBlockState(), Block.UPDATE_ALL);
        for (BlockPos pos : ring) level.setBlock(pos, stone.pedestal.get().defaultBlockState(), Block.UPDATE_ALL);
        announce(level, center);
        message(player, "formed");
    }

    static void perform(ServerLevel level, BlockPos center, RitualVesselBlock altar, RitualVesselEntity vessel,
                        ServerPlayer player, ItemStack heldBook, NecronomiconItem book) {
        List<RitualVesselEntity> stations = new ArrayList<>(8);
        List<String> offered = new ArrayList<>(8);
        for (BlockPos offset : OFFSETS) {
            BlockPos pos = center.offset(offset);
            if (!level.hasChunkAt(pos)
                    || !(level.getBlockState(pos).getBlock() instanceof RitualVesselBlock pedestal)
                    || pedestal.role != RitualVesselBlock.Role.PEDESTAL || pedestal.tier != altar.tier
                    || !(level.getBlockEntity(pos) instanceof RitualVesselEntity station)) {
                message(player, "invalid_ring");
                return;
            }
            stations.add(station);
            if (!station.offering().isEmpty()) offered.add(id(station.offering()));
        }

        String input = id(vessel.offering());
        String current = level.dimension().location().toString();
        Optional<Rite> match = RITES.stream().filter(r -> r.input.equals(input)
                && RitualRules.matches(r.offerings, offered)).findFirst();
        if (match.isEmpty()) {
            message(player, "no_match");
            return;
        }

        Rite rite = match.get();
        boolean shadowRite = rite.id.equals("sacthoth");
        if (altar.tier < rite.tier || book.tier() < rite.tier
                || (!current.equals(rite.dimension) && !(shadowRite && current.equals(ac("dark_realm"))))) {
            message(player, "wrong_tier", rite.tier + 1, rite.dimension);
            return;
        }

        if (shadowRite && level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            message(player, "sacthoth_peaceful");
            return;
        }
        if (shadowRite && !level.getEntitiesOfClass(com.shinoow.abyssalcraft.entity.Sacthoth.class,
                new net.minecraft.world.phys.AABB(center).inflate(60), Entity::isAlive).isEmpty()) {
            message(player, "sacthoth_present");
            return;
        }
        if (book.energy(heldBook) < rite.cost) {
            message(player, "not_enough_energy", rite.cost, book.energy(heldBook));
            return;
        }

        Optional<Item> result = rite.outputItem.isEmpty() ? Optional.empty()
                : BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(rite.outputItem));
        if (!rite.outputItem.isEmpty() && result.isEmpty()) {
            message(player, "missing_output", rite.outputItem);
            return;
        }

        if (!rite.entityType.isEmpty() && !summon(level, center, rite.entityType)) {
            message(player, "missing_summon");
            return;
        }

        // This runs only on the server thread. Nothing before this point has removed
        // offerings or changed PE; after a summon succeeds there are no fallible checks.
        stations.forEach(station -> station.setOffering(station.offering().getCraftingRemainingItem()));
        vessel.setOffering(result.map(ItemStack::new).orElse(ItemStack.EMPTY));
        book.spend(heldBook, rite.cost);
        announce(level, center);
        message(player, "completed", Component.translatable("abyssalcraft.ritual.name." + rite.id));
    }

    private static boolean summon(ServerLevel level, BlockPos center, String typeId) {
        Optional<EntityType<?>> registered = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(typeId));
        if (registered.isEmpty()) return false;
        Entity mob = registered.get().create(level);
        if (mob == null) return false;
        // Put the summon above the altar rather than intersecting the altar or the ring.
        mob.moveTo(center.getX() + .5, center.getY() + 2, center.getZ() + .5, 0, 0);
        return level.noCollision(mob) && level.addFreshEntity(mob);
    }

    private static String id(ItemStack stack) {
        return stack.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static void announce(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + .5, pos.getY() + 1.15,
                pos.getZ() + .5, 24, .33, .28, .33, .035);
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.8F, .66F);
    }

    private static void message(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("abyssalcraft.ritual." + key, args), true);
    }
}
