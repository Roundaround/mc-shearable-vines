package me.roundaround.shearablevines;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.StateHolder;

import java.util.BitSet;
import java.util.Optional;

/**
 * Reads sheared vines from the {@code sheared=true} block-state property that versions before 3.0.0 saved in chunk
 * palettes.
 */
public final class LegacyShearedVines {
  private static final int SECTION_SIZE = 16 * 16 * 16;

  private LegacyShearedVines() {
  }

  public static LongList find(CompoundTag chunk) {
    LongList found = new LongArrayList();
    int minX = chunk.getIntOr("xPos", 0) * 16;
    int minZ = chunk.getIntOr("zPos", 0) * 16;
    ListTag sections = chunk.getListOrEmpty("sections");
    for (int i = 0; i < sections.size(); i++) {
      CompoundTag section = sections.getCompoundOrEmpty(i);
      CompoundTag blockStates = section.getCompoundOrEmpty("block_states");
      ListTag palette = blockStates.getListOrEmpty("palette");

      BitSet sheared = new BitSet();
      for (int entry = 0; entry < palette.size(); entry++) {
        if (isLegacySheared(palette.getCompoundOrEmpty(entry))) {
          sheared.set(entry);
        }
      }
      if (sheared.isEmpty()) {
        continue;
      }

      int minY = section.getByteOr("Y", (byte) 0) * 16;
      if (palette.size() == 1) {
        for (int index = 0; index < SECTION_SIZE; index++) {
          found.add(asLong(minX, minY, minZ, index));
        }
        continue;
      }

      Optional<long[]> data = blockStates.getLongArray("data");
      if (data.isEmpty()) {
        continue;
      }
      int bits = Math.max(4, Mth.ceillog2(palette.size()));
      SimpleBitStorage storage = new SimpleBitStorage(bits, SECTION_SIZE, data.get());
      for (int index = 0; index < SECTION_SIZE; index++) {
        if (sheared.get(storage.get(index))) {
          found.add(asLong(minX, minY, minZ, index));
        }
      }
    }
    return found;
  }

  private static boolean isLegacySheared(CompoundTag entry) {
    if (!entry.getCompoundOrEmpty(StateHolder.PROPERTIES_TAG).getStringOr("sheared", "").equals("true")) {
      return false;
    }
    ResourceLocation id = ResourceLocation.tryParse(entry.getStringOr(StateHolder.NAME_TAG, ""));
    return id != null && BuiltInRegistries.BLOCK.getValue(id) instanceof VineBlock;
  }

  private static long asLong(int minX, int minY, int minZ, int index) {
    return BlockPos.asLong(minX + (index & 15), minY + (index >> 8), minZ + ((index >> 4) & 15));
  }
}
