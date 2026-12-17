// SPDX-License-Identifier: LGPL-3.0-only
package com.shinoow.abyssalcraft.world.lair;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/** Immutable deterministic topology, independent of chunks, registries and generation order. */
public final class DreadLairPlan {
    public static final int GRID_STEP = 22;
    public static final int ROOM_RADIUS = 9;
    public static final int BOSS_RADIUS = 20;
    public static final int BOSS_GAP = 35;
    private static final Cell ENTRY = new Cell(-2, 0);
    private static final int[][] DIRECTIONS = {{-1, 0}, {0, 1}, {1, 0}, {0, -1}};

    public enum Style { ENTRY, GALLERY, TOMB, STORE, FORGE, WATCH, BOSS }
    public record Cell(int x, int z) {
        boolean inside() { return x >= -2 && x <= 1 && z >= -2 && z <= 2; }
        Cell offset(int[] delta) { return new Cell(x + delta[0], z + delta[1]); }
    }
    public record Link(Cell start, Cell end) {
        boolean incident(Cell cell) { return start.equals(cell) || end.equals(cell); }
        Cell other(Cell cell) { return start.equals(cell) ? end : start; }
    }
    public record Room(Cell cell, Style style, int x, int dy, int z, int quarterTurns) {
        int radius() { return style == Style.BOSS ? BOSS_RADIUS : ROOM_RADIUS; }
    }

    private final Map<Cell, Room> rooms;
    private final List<Link> halls;
    private final Room entry;
    private final Room arena;

    private DreadLairPlan(Map<Cell, Room> rooms, List<Link> halls, Room entry, Room arena) {
        this.rooms = java.util.Collections.unmodifiableMap(new LinkedHashMap<>(rooms));
        this.halls = List.copyOf(halls);
        this.entry = entry;
        this.arena = arena;
    }

    public List<Room> rooms() { return List.copyOf(rooms.values()); }
    public Room room(Cell cell) { return rooms.get(cell); }
    public List<Link> halls() { return halls; }
    public Room entry() { return entry; }
    public Room arena() { return arena; }

    public static DreadLairPlan fromSeed(long seed) {
        var random = new SplittableRandom(seed);
        // Keep a winding west/east spine, then grow a randomized frontier.
        // On the last attempt use the full grid, which cannot lack loop chords.
        for (int attempt = 0; ; attempt++) {
            var cells = new LinkedHashSet<Cell>();
            var tree = new ArrayList<Link>();
            cells.add(ENTRY);
            Cell tail = ENTRY;
            for (int x = -2; x < 1; x++) {
                int dz = random.nextInt(-1, 2);
                if (dz != 0 && Math.abs(tail.z() + dz) <= 2) {
                    var next = new Cell(x, tail.z() + dz);
                    tree.add(new Link(tail, next));
                    cells.add(next);
                    tail = next;
                }
                var next = new Cell(x + 1, tail.z());
                tree.add(new Link(tail, next));
                cells.add(next);
                tail = next;
            }
            int target = attempt < 12 ? random.nextInt(13, 17) : 20;
            while (cells.size() < target) {
                var frontier = new ArrayList<Link>();
                for (var c : cells) {
                    for (int[] delta : DIRECTIONS) {
                        var n = c.offset(delta);
                        if (n.inside() && !cells.contains(n)) frontier.add(new Link(c, n));
                    }
                }
                var link = frontier.get(random.nextInt(frontier.size()));
                tree.add(link);
                cells.add(link.end());
            }
            var chords = chords(cells, tree);
            if (chords.size() < 2) continue;
            var halls = new ArrayList<>(tree);
            int loops = Math.min(chords.size(), random.nextInt(2, 5));
            for (int i = 0; i < loops; i++) halls.add(chords.remove(random.nextInt(chords.size())));

            var depth = depthFromEntry(halls);
            var bossGateway = cells.stream().filter(c -> c.x() == 1)
                    .max(Comparator.comparingInt(depth::get)).orElseThrow();
            var bossCell = new Cell(2, bossGateway.z());
            var rooms = new LinkedHashMap<Cell, Room>();
            var alternatives = new ArrayList<>(cells);
            alternatives.remove(ENTRY);
            alternatives.remove(bossGateway);
            // Put guaranteed reward and challenge variants in different rooms.
            var store = alternatives.remove(random.nextInt(alternatives.size()));
            var forge = alternatives.remove(random.nextInt(alternatives.size()));
            var watch = alternatives.remove(random.nextInt(alternatives.size()));
            var tomb = alternatives.remove(random.nextInt(alternatives.size()));
            for (Cell c : cells) {
                var style = c.equals(ENTRY) ? Style.ENTRY : c.equals(store) ? Style.STORE
                        : c.equals(forge) ? Style.FORGE : c.equals(watch) ? Style.WATCH
                        : c.equals(tomb) ? Style.TOMB
                        : (random.nextInt(6) == 0 ? Style.TOMB : Style.GALLERY);
                int y = c.equals(ENTRY) ? 0 : c.equals(store) ? 1 : c.equals(forge) ? -1 : random.nextInt(-1, 2);
                rooms.put(c, new Room(c, style, c.x() * GRID_STEP, y, c.z() * GRID_STEP, random.nextInt(4)));
            }
            var boss = new Room(bossCell, Style.BOSS, bossGateway.x() * GRID_STEP + BOSS_GAP,
                    rooms.get(bossGateway).dy(), bossGateway.z() * GRID_STEP, 0);
            rooms.put(bossCell, boss);
            halls.add(new Link(bossGateway, bossCell));
            return new DreadLairPlan(rooms, halls, rooms.get(ENTRY), boss);
        }
    }

    private static ArrayList<Link> chords(Set<Cell> cells, List<Link> tree) {
        var chords = new ArrayList<Link>();
        for (var c : cells) {
            for (int[] delta : new int[][]{{0, 1}, {1, 0}}) {
                var n = c.offset(delta);
                var link = new Link(c, n);
                if (cells.contains(n) && !tree.contains(link) && !tree.contains(new Link(n, c))) chords.add(link);
            }
        }
        return chords;
    }

    private static Map<Cell, Integer> depthFromEntry(List<Link> halls) {
        Map<Cell, Integer> depth = new LinkedHashMap<>();
        var queue = new ArrayDeque<Cell>();
        queue.add(ENTRY);
        depth.put(ENTRY, 0);
        while (!queue.isEmpty()) {
            var here = queue.removeFirst();
            for (var link : halls) {
                if (!link.incident(here)) continue;
                var next = link.other(here);
                if (depth.putIfAbsent(next, depth.get(here) + 1) == null) queue.add(next);
            }
        }
        return depth;
    }
}
