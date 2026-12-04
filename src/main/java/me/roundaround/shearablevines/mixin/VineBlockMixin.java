package me.roundaround.shearablevines.mixin;

import me.roundaround.shearablevines.ShearedVines;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(VineBlock.class)
public abstract class VineBlockMixin {
  @Inject(method = "randomTick", at = @At(value = "HEAD"), cancellable = true)
  private void randomTick(
      BlockState blockState,
      ServerLevel world,
      BlockPos blockPos,
      RandomSource random,
      CallbackInfo info
  ) {
    if (ShearedVines.isSheared(world, blockPos)) {
      info.cancel();
    }
  }
}
