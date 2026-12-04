package me.roundaround.shearablevines;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.StateHolder;

import java.util.BitSet;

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
    int minX = chunk.getInt("xPos") * 16;
    int minZ = chunk.getInt("zPos") * 16;
    ListTag sections = chunk.getList("sections", Tag.TAG_COMPOUND);
    for (int i = 0; i < sections.size(); i++) {
      CompoundTag section = sections.getCompound(i);
      CompoundTag blockStates = section.getCompound("block_states");
      ListTag palette = blockStates.getList("palette", Tag.TAG_COMPOUND);

      BitSet sheared = new BitSet();
      for (int entry = 0; entry < palette.size(); entry++) {
        if (isLegacySheared(palette.getCompound(entry))) {
          sheared.set(entry);
        }
      }
      if (sheared.isEmpty()) {
        continue;
      }

      int minY = section.getByte("Y") * 16;
      if (palette.size() == 1) {
        for (int index = 0; index < SECTION_SIZE; index++) {
          found.add(asLong(minX, minY, minZ, index));
        }
        continue;
      }

      long[] data = blockStates.getLongArray("data");
      if (data.length == 0) {
        continue;
      }
      int bits = Math.max(4, Mth.ceillog2(palette.size()));
      SimpleBitStorage storage = new SimpleBitStorage(bits, SECTION_SIZE, data);
      for (int index = 0; index < SECTION_SIZE; index++) {
        if (sheared.get(storage.get(index))) {
          found.add(asLong(minX, minY, minZ, index));
        }
      }
    }
    return found;
  }

  private static boolean isLegacySheared(CompoundTag entry) {
    if (!entry.getCompound(StateHolder.PROPERTIES_TAG).getString("sheared").equals("true")) {
      return false;
    }
    ResourceLocation id = ResourceLocation.tryParse(entry.getString(StateHolder.NAME_TAG));
    return id != null && BuiltInRegistries.BLOCK.getValue(id) instanceof VineBlock;
  }

  private static long asLong(int minX, int minY, int minZ, int index) {
    return BlockPos.asLong(minX + (index & 15), minY + (index >> 8), minZ + ((index >> 4) & 15));
  }
}
