package me.roundaround.shearablevines;

import it.unimi.dsi.fastutil.longs.LongCollection;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * The sheared vines of one dimension, kept server-side instead of in a block-state property so the
 * block-state ID table stays vanilla and clients don't need the mod.
 */
public final class ShearedVines extends SavedData {
  private static final String ID = "shearablevines_sheared_vines";
  private static final Factory<ShearedVines> FACTORY = new Factory<>(
      ShearedVines::new,
      ShearedVines::load,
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

  private static ShearedVines load(CompoundTag tag, HolderLookup.Provider registries) {
    return new ShearedVines(new LongOpenHashSet(tag.getLongArray("positions")));
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
    tag.putLongArray("positions", this.positions.toLongArray());
    return tag;
  }

  public static boolean isSheared(ServerLevel level, BlockPos pos) {
    ShearedVines data = level.getDataStorage().get(FACTORY, ID);
    return data != null && data.contains(pos);
  }

  /** Mark the vine at {@code pos} sheared; false if it already was. */
  public static boolean shear(ServerLevel level, BlockPos pos) {
    ShearedVines data = level.getDataStorage().computeIfAbsent(FACTORY, ID);
    if (!data.positions.add(pos.asLong())) {
      return false;
    }
    data.setDirty();
    return true;
  }

  public static void shearAll(ServerLevel level, LongCollection positions) {
    ShearedVines data = level.getDataStorage().computeIfAbsent(FACTORY, ID);
    if (data.positions.addAll(positions)) {
      data.setDirty();
    }
  }

  public static void forget(ServerLevel level, BlockPos pos) {
    ShearedVines data = level.getDataStorage().get(FACTORY, ID);
    if (data != null && data.positions.remove(pos.asLong())) {
      data.setDirty();
    }
  }

  public boolean contains(BlockPos pos) {
    return this.positions.contains(pos.asLong());
  }
}
