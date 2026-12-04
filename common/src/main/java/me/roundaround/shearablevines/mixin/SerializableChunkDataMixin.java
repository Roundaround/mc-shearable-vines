package me.roundaround.shearablevines.mixin;

import it.unimi.dsi.fastutil.longs.LongList;
import me.roundaround.shearablevines.LegacyShearedVines;
import me.roundaround.shearablevines.ShearedVines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SerializableChunkData.class)
public abstract class SerializableChunkDataMixin {
  @Inject(method = "parse", at = @At(value = "RETURN"))
  private static void migrateLegacyShearedVines(
      LevelHeightAccessor levelHeight,
      PalettedContainerFactory containerFactory,
      CompoundTag chunkData,
      CallbackInfoReturnable<SerializableChunkData> cir
  ) {
    if (cir.getReturnValue() == null || !(levelHeight instanceof ServerLevel level)) {
      return;
    }
    LongList sheared = LegacyShearedVines.find(chunkData);
    if (!sheared.isEmpty()) {
      // parse runs on a chunk-loading worker thread
      level.getServer().execute(() -> ShearedVines.shearAll(level, sheared));
    }
  }
}
