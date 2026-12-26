/*
 * CatClient, based on Meteor Client (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.utils.schematic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Schematic {
    public record PlacedBlock(BlockPos pos, BlockState state) {}

    public final List<PlacedBlock> blocks = new ArrayList<>();
    public int sizeX, sizeY, sizeZ;

    public static Schematic load(Path path) throws Exception {
        String name = path.getFileName().toString().toLowerCase();
        try (InputStream in = Files.newInputStream(path)) {
            CompoundTag tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            if (name.endsWith(".litematic")) return fromLitematic(tag);
            if (name.endsWith(".schem") || name.endsWith(".schematic")) return fromSponge(tag);
            return fromVanilla(tag);
        }
    }

    private static Schematic fromVanilla(CompoundTag tag) {
        Schematic schematic = new Schematic();
        ListTag size = tag.getListOrEmpty("size");
        if (size.size() >= 3) {
            schematic.sizeX = size.get(0).asInt().orElse(0);
            schematic.sizeY = size.get(1).asInt().orElse(0);
            schematic.sizeZ = size.get(2).asInt().orElse(0);
        }

        List<BlockState> palette = readPalette(tag.getListOrEmpty("palette"));
        for (Tag blockTag : tag.getListOrEmpty("blocks")) {
            CompoundTag block = (CompoundTag) blockTag;
            ListTag pos = block.getListOrEmpty("pos");
            int state = block.getIntOr("state", 0);
            if (pos.size() < 3 || state < 0 || state >= palette.size()) continue;
            BlockState blockState = palette.get(state);
            if (blockState.isAir()) continue;
            schematic.blocks.add(new PlacedBlock(new BlockPos(
                pos.get(0).asInt().orElse(0),
                pos.get(1).asInt().orElse(0),
                pos.get(2).asInt().orElse(0)
            ), blockState));
        }
        return schematic;
    }

    private static Schematic fromSponge(CompoundTag root) throws Exception {
        CompoundTag tag = root.getCompoundOrEmpty("Schematic");
        if (tag.isEmpty()) tag = root;

        int version = tag.getIntOr("Version", root.getIntOr("Version", 0));
        if (version > 3) throw new IllegalArgumentException("Unsupported sponge schematic version " + version);

        CompoundTag blocks = tag.getCompoundOrEmpty("Blocks");
        Schematic schematic = new Schematic();
        schematic.sizeX = tag.getIntOr("Width", tag.getIntOr("width", 0));
        schematic.sizeY = tag.getIntOr("Height", tag.getIntOr("height", 0));
        schematic.sizeZ = tag.getIntOr("Length", tag.getIntOr("length", 0));

        CompoundTag paletteTag = blocks.isEmpty() ? tag.getCompoundOrEmpty("Palette") : blocks.getCompoundOrEmpty("Palette");
        if (paletteTag.isEmpty()) paletteTag = tag.getCompoundOrEmpty("palette");

        Map<Integer, BlockState> palette = new HashMap<>();
        for (String key : paletteTag.keySet()) {
            palette.put(paletteTag.getIntOr(key, 0), parseState(key));
        }

        byte[] data = blocks.isEmpty()
            ? tag.getByteArray("BlockData").orElse(tag.getByteArray("block_data").orElse(new byte[0]))
            : blocks.getByteArray("Data").orElse(new byte[0]);

        if (schematic.sizeX <= 0 || schematic.sizeY <= 0 || schematic.sizeZ <= 0 || palette.isEmpty() || data.length == 0) {
            throw new IllegalArgumentException("Schematic is missing size, palette, or block data.");
        }
        int[] ids = decodeVarInts(data, schematic.sizeX * schematic.sizeY * schematic.sizeZ);
        int i = 0;
        for (int y = 0; y < schematic.sizeY; y++) {
            for (int z = 0; z < schematic.sizeZ; z++) {
                for (int x = 0; x < schematic.sizeX; x++) {
                    if (i >= ids.length) return schematic;
                    BlockState state = palette.getOrDefault(ids[i++], Blocks.AIR.defaultBlockState());
                    if (!state.isAir()) schematic.blocks.add(new PlacedBlock(new BlockPos(x, y, z), state));
                }
            }
        }
        return schematic;
    }

    private static Schematic fromLitematic(CompoundTag tag) {
        Schematic schematic = new Schematic();
        CompoundTag regions = tag.getCompoundOrEmpty("Regions");
        for (String regionName : regions.keySet()) {
            CompoundTag region = regions.getCompoundOrEmpty(regionName);
            CompoundTag size = region.getCompoundOrEmpty("Size");
            int sizeX = size.getIntOr("x", 0);
            int sizeY = size.getIntOr("y", 0);
            int sizeZ = size.getIntOr("z", 0);
            int sx = Math.abs(sizeX);
            int sy = Math.abs(sizeY);
            int sz = Math.abs(sizeZ);
            CompoundTag position = region.getCompoundOrEmpty("Position");
            int originX = position.getIntOr("x", 0) + (sizeX < 0 ? sizeX + 1 : 0);
            int originY = position.getIntOr("y", 0) + (sizeY < 0 ? sizeY + 1 : 0);
            int originZ = position.getIntOr("z", 0) + (sizeZ < 0 ? sizeZ + 1 : 0);

            List<BlockState> palette = readPalette(region.getListOrEmpty("BlockStatePalette"));
            long[] packed = region.getLongArray("BlockStates").orElse(new long[0]);
            if (palette.isEmpty() || packed.length == 0 || sx == 0 || sy == 0 || sz == 0) continue;

            int bits = Math.max(2, Integer.SIZE - Integer.numberOfLeadingZeros(Math.max(1, palette.size() - 1)));
            long mask = (1L << bits) - 1L;
            int volume = sx * sy * sz;
            for (int i = 0; i < volume; i++) {
                int startBit = i * bits;
                int startLong = startBit / 64;
                int offset = startBit % 64;
                if (startLong >= packed.length) break;
                long value = packed[startLong] >>> offset;
                if (offset + bits > 64 && startLong + 1 < packed.length) {
                    value |= packed[startLong + 1] << (64 - offset);
                }
                int paletteId = (int) (value & mask);
                if (paletteId < 0 || paletteId >= palette.size()) continue;
                BlockState state = palette.get(paletteId);
                if (state.isAir()) continue;
                int x = i % sx;
                int z = (i / sx) % sz;
                int y = i / (sx * sz);
                schematic.blocks.add(new PlacedBlock(new BlockPos(originX + x, originY + y, originZ + z), state));
            }
        }

        if (schematic.blocks.isEmpty()) return schematic;

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (PlacedBlock block : schematic.blocks) {
            minX = Math.min(minX, block.pos().getX());
            minY = Math.min(minY, block.pos().getY());
            minZ = Math.min(minZ, block.pos().getZ());
            maxX = Math.max(maxX, block.pos().getX());
            maxY = Math.max(maxY, block.pos().getY());
            maxZ = Math.max(maxZ, block.pos().getZ());
        }

        for (int i = 0; i < schematic.blocks.size(); i++) {
            PlacedBlock block = schematic.blocks.get(i);
            schematic.blocks.set(i, new PlacedBlock(block.pos().offset(-minX, -minY, -minZ), block.state()));
        }
        schematic.sizeX = maxX - minX + 1;
        schematic.sizeY = maxY - minY + 1;
        schematic.sizeZ = maxZ - minZ + 1;
        return schematic;
    }

    private static List<BlockState> readPalette(ListTag list) {
        List<BlockState> palette = new ArrayList<>();
        for (Tag entry : list) {
            CompoundTag stateTag = (CompoundTag) entry;
            palette.add(parseState(stateTag));
        }
        return palette;
    }

    private static BlockState parseState(CompoundTag tag) {
        String name = tag.getStringOr("Name", "minecraft:air");
        BlockState state = parseState(name);
        CompoundTag props = tag.getCompoundOrEmpty("Properties");
        for (String key : props.keySet()) {
            Property<?> property = state.getBlock().getStateDefinition().getProperty(key);
            if (property == null) continue;
            state = setProperty(state, property, props.getStringOr(key, ""));
        }
        return state;
    }

    private static BlockState parseState(String key) {
        String name = key;
        String props = null;
        int bracket = key.indexOf('[');
        if (bracket >= 0) {
            name = key.substring(0, bracket);
            props = key.substring(bracket + 1, key.endsWith("]") ? key.length() - 1 : key.length());
        }

        Identifier id = Identifier.parse(name.contains(":") ? name : "minecraft:" + name);
        Block block = BuiltInRegistries.BLOCK.getValue(id);
        BlockState state = block.defaultBlockState();
        if (props == null || props.isEmpty()) return state;

        for (String pair : props.split(",")) {
            String[] kv = pair.split("=", 2);
            if (kv.length != 2) continue;
            Property<?> property = state.getBlock().getStateDefinition().getProperty(kv[0]);
            if (property != null) state = setProperty(state, property, kv[1]);
        }
        return state;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static BlockState setProperty(BlockState state, Property property, String value) {
        return (BlockState) property.getValue(value).map(v -> state.setValue(property, (Comparable) v)).orElse(state);
    }

    private static int[] decodeVarInts(byte[] data, int expected) {
        int[] out = new int[Math.max(expected, 0)];
        int index = 0;
        int i = 0;
        while (i < data.length && index < out.length) {
            int value = 0;
            int shift = 0;
            while (i < data.length) {
                int b = data[i++] & 0xFF;
                value |= (b & 0x7F) << shift;
                if ((b & 0x80) == 0) break;
                shift += 7;
            }
            out[index++] = value;
        }
        return out;
    }
}
