package me.roundaround.shearablevines.gametest;

import me.roundaround.allay.api.gametest.ClientGameTest;
import me.roundaround.shearablevines.ShearedVines;
import me.roundaround.trove.gametest.ClientTest;
import me.roundaround.trove.gametest.ClientTestContext;
import me.roundaround.trove.gametest.ClientWorld;
import me.roundaround.trove.gametest.GameTestAssertionException;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Boot a world, hang a vine on a solid block, and shear it — the mod's core feature. The server
 * records the vine as sheared, while the block itself stays a plain vanilla vine.
 */
@ClientGameTest
public class ShearableVinesClientUsageTest implements ClientTest {
  @Override
  public void runTest(ClientTestContext context) {
    BlockPos anchor = new BlockPos(2, 65, 0);
    BlockPos vine = new BlockPos(1, 65, 0);

    try (ClientWorld world = context.worldBuilder().creative().stopTime(true).create()) {
      world.setBlock(anchor, "minecraft:stone");
      world.setBlock(vine, "minecraft:vine[east=true]");
      world.teleport(1.5, 65.0, -3.5);
      context.waitTicks(2);

      if (isSheared(world, vine)) {
        throw new GameTestAssertionException("fresh vine should start un-sheared");
      }

      world.setMainHandItem("minecraft:shears");
      world.useItemOn(vine);
      context.waitTicks(2);

      if (!isSheared(world, vine)) {
        throw new GameTestAssertionException("shearing the vine did not mark it sheared");
      }
      BlockState state = world.getBlockState(vine);
      if (!state.equals(Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true))) {
        throw new GameTestAssertionException("shearing changed the vine's block state: " + state);
      }
    }
  }

  private static boolean isSheared(ClientWorld world, BlockPos pos) {
    return world.computeOnServerPlayer((player) -> ShearedVines.isSheared(player.level(), pos));
  }
}
