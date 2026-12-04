package me.roundaround.shearablevines;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.Arrays;

/**
 * The sheared vines of one dimension, kept server-side instead of in a block-state property so the
 * block-state ID table stays vanilla and clients don't need the mod.
 */
public final class ShearedVines extends SavedData {
  private static final Codec<ShearedVines> CODEC = Codec.LONG_STREAM.fieldOf("positions")
      .xmap(
          (positions) -> new ShearedVines(new LongOpenHashSet(positions.toArray())),
          (data) -> Arrays.stream(data.positions.toLongArray())
      )
      .codec();
  public static final SavedDataType<ShearedVines> TYPE = new SavedDataType<>(
      "shearablevines_sheared_vines",
      ShearedVines::new,
      CODEC,
      // vanilla can't load saved data with a null fix type; this one has no fixes, so the data passes through as is
      DataFixTypes.SAVED_DATA_COMMAND_STORAGE
  );

  private final LongSet positions;

  private ShearedVines() {
    this(new LongOpenHashSet());
  }

  private ShearedVines(LongSet positions) {
    this.positions = positions;
  }

  public static boolean isSheared(ServerLevel level, BlockPos pos) {
    ShearedVines data = level.getDataStorage().get(TYPE);
    return data != null && data.contains(pos);
  }

  /** Mark the vine at {@code pos} sheared; false if it already was. */
  public static boolean shear(ServerLevel level, BlockPos pos) {
    ShearedVines data = level.getDataStorage().computeIfAbsent(TYPE);
    if (!data.positions.add(pos.asLong())) {
      return false;
    }
    data.setDirty();
    return true;
  }

  public static void shearAll(ServerLevel level, LongCollection positions) {
    ShearedVines data = level.getDataStorage().computeIfAbsent(TYPE);
    if (data.positions.addAll(positions)) {
      data.setDirty();
    }
  }

  public static void forget(ServerLevel level, BlockPos pos) {
    ShearedVines data = level.getDataStorage().get(TYPE);
    if (data != null && data.positions.remove(pos.asLong())) {
      data.setDirty();
    }
  }

  public boolean contains(BlockPos pos) {
    return this.positions.contains(pos.asLong());
  }
}
