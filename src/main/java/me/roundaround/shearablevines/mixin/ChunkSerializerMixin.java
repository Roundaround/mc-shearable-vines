package me.roundaround.shearablevines.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.longs.LongList;
import me.roundaround.shearablevines.LegacyShearedVines;
import me.roundaround.shearablevines.ShearedVines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkSerializer.class)
public abstract class ChunkSerializerMixin {
  @Inject(method = "read", at = @At(value = "RETURN"))
  private static void migrateLegacyShearedVines(
      CallbackInfoReturnable<ProtoChunk> cir,
      @Local(argsOnly = true) ServerLevel level,
      @Local(argsOnly = true) CompoundTag chunkData
  ) {
    LongList sheared = LegacyShearedVines.find(chunkData);
    if (!sheared.isEmpty()) {
      // vanilla reads chunks on the server thread, but chunk-loading mods may not
      level.getServer().execute(() -> ShearedVines.shearAll(level, sheared));
    }
  }
}
