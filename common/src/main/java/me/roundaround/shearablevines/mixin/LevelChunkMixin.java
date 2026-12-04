package me.roundaround.shearablevines.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import me.roundaround.shearablevines.ShearedVines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
  @Shadow
  @Final
  private Level level;

  @ModifyExpressionValue(
      method = "setBlockState", at = @At(
      value = "INVOKE",
      target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;setBlockState" +
               "(IIILnet/minecraft/world/level/block/state/BlockState;)" +
               "Lnet/minecraft/world/level/block/state/BlockState;"
  )
  )
  private BlockState forgetReplacedVine(
      BlockState oldState,
      @Local(argsOnly = true) BlockPos pos,
      @Local(argsOnly = true) BlockState state
  ) {
    if (this.level instanceof ServerLevel serverLevel && isVine(oldState) != isVine(state)) {
      ShearedVines.forget(serverLevel, pos);
    }
    return oldState;
  }

  private static boolean isVine(BlockState state) {
    return state.getBlock() instanceof VineBlock;
  }
}
