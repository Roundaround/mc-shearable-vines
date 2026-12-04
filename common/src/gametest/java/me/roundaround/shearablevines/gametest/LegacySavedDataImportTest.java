package me.roundaround.shearablevines.gametest;

import me.roundaround.allay.api.gametest.ServerGameTest;
import me.roundaround.shearablevines.LegacyShearedVines;
import me.roundaround.shearablevines.ShearedVines;
import me.roundaround.trove.gametest.GameTestAssertionException;
import me.roundaround.trove.gametest.ServerTest;
import me.roundaround.trove.gametest.ServerTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Builds of the mod for Minecraft before 26.1 keep sheared vines in a file in each dimension's old
 * data folder, which 26.1's world upgrade leaves where it is; importing it marks those vines
 * sheared in the right dimension and removes the old file.
 */
@ServerGameTest
public class LegacySavedDataImportTest implements ServerTest {
  private static final BlockPos OVERWORLD_VINE = new BlockPos(-37, 90, 12);
  private static final BlockPos NETHER_VINE = new BlockPos(14, 60, -29);

  @Override
  public void runTest(ServerTestContext context) {
    context.onCleanup(() -> context.runOnServer((server) -> {
      ShearedVines.forget(server.overworld(), OVERWORLD_VINE);
      ShearedVines.forget(nether(server), NETHER_VINE);
    }));
    context.runOnServer((server) -> {
      Path root = server.getWorldPath(LevelResource.ROOT);
      Path overworldFile = writeLegacyData(root, Level.OVERWORLD, OVERWORLD_VINE);
      Path netherFile = writeLegacyData(root, Level.NETHER, NETHER_VINE);

      LegacyShearedVines.importSavedData(server);

      if (!ShearedVines.isSheared(server.overworld(), OVERWORLD_VINE)) {
        throw new GameTestAssertionException("the overworld's legacy sheared vine was not imported");
      }
      if (!ShearedVines.isSheared(nether(server), NETHER_VINE)) {
        throw new GameTestAssertionException("the nether's legacy sheared vine was not imported");
      }
      if (ShearedVines.isSheared(server.overworld(), NETHER_VINE)) {
        throw new GameTestAssertionException("the nether's legacy vine was imported into the overworld");
      }
      if (Files.exists(overworldFile) || Files.exists(netherFile)) {
        throw new GameTestAssertionException("an imported legacy file was left behind");
      }

      ResourceKey<Level> custom = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath("example", "sky"));
      Path expected = root.resolve("dimensions").resolve("example").resolve("sky").resolve("data");
      if (!LegacyShearedVines.legacyDataFolder(root, custom).equals(expected)) {
        throw new GameTestAssertionException("a datapack dimension's legacy data folder resolved to " +
                                             LegacyShearedVines.legacyDataFolder(root, custom));
      }
    });
  }

  private static ServerLevel nether(MinecraftServer server) {
    ServerLevel nether = server.getLevel(Level.NETHER);
    if (nether == null) {
      throw new GameTestAssertionException("the test server has no nether");
    }
    return nether;
  }

  private static Path writeLegacyData(Path root, ResourceKey<Level> dimension, BlockPos pos) {
    CompoundTag data = new CompoundTag();
    data.putLongArray("positions", new long[]{pos.asLong()});
    CompoundTag file = new CompoundTag();
    file.put("data", data);
    Path path = LegacyShearedVines.legacyDataFolder(root, dimension).resolve("shearablevines_sheared_vines.dat");
    try {
      Files.createDirectories(path.getParent());
      NbtIo.writeCompressed(file, path);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return path;
  }
}
