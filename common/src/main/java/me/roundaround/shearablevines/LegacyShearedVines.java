package me.roundaround.shearablevines;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.SimpleBitStorage;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.BitSet;
import java.util.Optional;

/**
 * Reads sheared vines from the formats older versions of the mod saved them in: a
 * {@code sheared=true} block-state property in chunk palettes (before 3.0.0), and the saved-data
 * file of a pre-26.1 build, which 26.1's world upgrade leaves in the dimension's old data folder.
 */
public final class LegacyShearedVines {
  private static final Logger LOGGER = LogUtils.getLogger();
  private static final int SECTION_SIZE = 16 * 16 * 16;
  private static final String LEGACY_DATA_FILE = "shearablevines_sheared_vines.dat";

  private LegacyShearedVines() {
  }

  public static void importSavedData(MinecraftServer server) {
    Path root = server.getWorldPath(LevelResource.ROOT);
    for (ServerLevel level : server.getAllLevels()) {
      Path file = legacyDataFolder(root, level.dimension()).resolve(LEGACY_DATA_FILE);
      if (Files.isRegularFile(file)) {
        importSavedData(level, file);
      }
    }
  }

  public static Path legacyDataFolder(Path root, ResourceKey<Level> dimension) {
    Path folder;
    if (dimension == Level.OVERWORLD) {
      folder = root;
    } else if (dimension == Level.NETHER) {
      folder = root.resolve("DIM-1");
    } else if (dimension == Level.END) {
      folder = root.resolve("DIM1");
    } else {
      folder = DimensionType.getStorageFolder(dimension, root);
    }
    return folder.resolve("data");
  }

  private static void importSavedData(ServerLevel level, Path file) {
    try {
      CompoundTag tag = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
      long[] positions = tag.getCompoundOrEmpty("data").getLongArray("positions").orElseGet(() -> new long[0]);
      ShearedVines.shearAll(level, LongArrayList.wrap(positions));
      // saved before the old file goes, so a crash in between can't lose the vines
      level.getDataStorage().saveAndJoin();
      Files.delete(file);
    } catch (IOException e) {
      LOGGER.error("Couldn't import sheared vines from {}", file, e);
    }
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
    Identifier id = Identifier.tryParse(entry.getStringOr(StateHolder.NAME_TAG, ""));
    return id != null && BuiltInRegistries.BLOCK.getValue(id) instanceof VineBlock;
  }

  private static long asLong(int minX, int minY, int minZ, int index) {
    return BlockPos.asLong(minX + (index & 15), minY + (index >> 8), minZ + ((index >> 4) & 15));
  }
}
