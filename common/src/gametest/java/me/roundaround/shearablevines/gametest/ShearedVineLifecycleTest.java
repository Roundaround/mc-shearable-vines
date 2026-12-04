package me.roundaround.shearablevines.gametest;

import me.roundaround.allay.api.gametest.ServerGameTest;
import me.roundaround.shearablevines.ShearedVines;
import me.roundaround.trove.gametest.GameTestAssertionException;
import me.roundaround.trove.gametest.ServerTest;
import me.roundaround.trove.gametest.ServerTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.storage.SavedDataStorage;

import java.nio.file.Path;

/**
 * Vines keep vanilla's block states (so clients without the mod see the same block-state IDs), a
 * vine stays sheared while it is still a vine, is forgotten once it isn't, and the record survives
 * a save and reload.
 */
@ServerGameTest
public class ShearedVineLifecycleTest implements ServerTest {
  private static final BlockPos VINE = new BlockPos(8, 200, 24);
  private static final BlockState EAST_VINE = Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true);

  @Override
  public void runTest(ServerTestContext context) {
    int vineStates = Blocks.VINE.getStateDefinition().getPossibleStates().size();
    if (vineStates != 32) {
      throw new GameTestAssertionException("vines have " + vineStates + " block states, not vanilla's 32");
    }

    context.onCleanup(() -> context.runOnServer((server) -> clear(server.overworld())));
    context.runOnServer((server) -> {
      ServerLevel level = server.overworld();
      level.setBlockAndUpdate(VINE.east(), Blocks.STONE.defaultBlockState());
      level.setBlockAndUpdate(VINE.north(), Blocks.STONE.defaultBlockState());
      level.setBlockAndUpdate(VINE, EAST_VINE);

      check(ShearedVines.shear(level, VINE), "shearing a fresh vine should report a change");
      check(!ShearedVines.shear(level, VINE), "shearing a sheared vine should report no change");

      level.setBlockAndUpdate(VINE, EAST_VINE.setValue(VineBlock.NORTH, true));
      check(ShearedVines.isSheared(level, VINE), "a sheared vine that gains a face should stay sheared");

      check(reloadedIsSheared(server, level), "a sheared vine should still be sheared after a save and reload");

      level.setBlockAndUpdate(VINE, Blocks.AIR.defaultBlockState());
      check(!ShearedVines.isSheared(level, VINE), "a broken vine should be forgotten");

      level.setBlockAndUpdate(VINE, EAST_VINE);
      check(!ShearedVines.isSheared(level, VINE), "a new vine where a sheared one was broken should start un-sheared");
    });
  }

  private static boolean reloadedIsSheared(MinecraftServer server, ServerLevel level) {
    level.getDataStorage().scheduleSave().join();
    Path dataFolder = DimensionType.getStorageFolder(level.dimension(), server.getWorldPath(LevelResource.ROOT))
        .resolve("data");
    try (SavedDataStorage fresh = new SavedDataStorage(dataFolder, server.getFixerUpper(), level.registryAccess())) {
      ShearedVines reloaded = fresh.get(ShearedVines.TYPE);
      return reloaded != null && reloaded.contains(VINE);
    } catch (Exception e) {
      throw new GameTestAssertionException("reloading the sheared vines failed: " + e);
    }
  }

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new GameTestAssertionException(message);
    }
  }

  private static void clear(ServerLevel level) {
    for (BlockPos pos : new BlockPos[]{VINE, VINE.east(), VINE.north()}) {
      level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }
  }
}
