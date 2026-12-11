package me.roundaround.shearablevines.gametest;

import it.unimi.dsi.fastutil.longs.LongList;
import me.roundaround.allay.api.gametest.ServerGameTest;
import me.roundaround.shearablevines.LegacyShearedVines;
import me.roundaround.shearablevines.ShearedVines;
import me.roundaround.trove.gametest.GameTestAssertionException;
import me.roundaround.trove.gametest.ServerTest;
import me.roundaround.trove.gametest.ServerTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerFactory;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;

import java.util.Iterator;
import java.util.List;

/**
 * Chunks saved by mod versions before 3.0.0 mark sheared vines with a {@code sheared=true}
 * block-state property. Those vines are found in the chunk NBT for every on-disk palette layout
 * (single value, linear, hash map and global), and loading such a chunk records them as sheared.
 */
@ServerGameTest
public class LegacyShearedVineMigrationTest implements ServerTest {
  private static final int CHUNK_X = -3;
  private static final int CHUNK_Z = 5;
  private static final int SECTION_Y = -2;
  private static final BlockState SHEARED = Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true);
  private static final BlockState UNSHEARED = Blocks.VINE.defaultBlockState().setValue(VineBlock.NORTH, true);

  @Override
  public void runTest(ServerTestContext context) {
    BlockPos expected = new BlockPos(CHUNK_X * 16 + 3, SECTION_Y * 16 + 5, CHUNK_Z * 16 + 7);

    context.onCleanup(() -> context.runOnServer((server) -> ShearedVines.forget(server.overworld(), expected)));
    context.runOnServer((server) -> {
      PalettedContainerFactory factory = server.overworld().palettedContainerFactory();

      LongList whole = LegacyShearedVines.find(legacyChunk(factory, 0, true));
      if (whole.size() != 16 * 16 * 16) {
        throw new GameTestAssertionException("a section of only sheared vines yielded " + whole.size() + " vines");
      }

      // filler counts that land the palette in the 4-bit linear, 5-bit hash map and 9-bit global layouts
      for (int filler : new int[]{2, 20, 300}) {
        List<Long> found = LegacyShearedVines.find(legacyChunk(factory, filler, false));
        if (!found.equals(List.of(expected.asLong()))) {
          throw new GameTestAssertionException("with " + filler + " filler states, found " +
                                               found.stream().map(BlockPos::of).toList() + " instead of " + expected);
        }
      }

      CompoundTag chunk = legacyChunk(factory, 20, false);
      chunk.putString(SerializableChunkData.STATUS_TAG, "minecraft:full");
      SerializableChunkData.parse(server.overworld(), factory, chunk);
    });

    context.waitTicks(1);
    boolean migrated = context.computeOnServer((server) -> ShearedVines.isSheared(server.overworld(), expected));
    if (!migrated) {
      throw new GameTestAssertionException("loading a legacy chunk did not record its sheared vine");
    }
  }

  /**
   * A chunk with one saved section: {@code filler} distinct non-vine states, one sheared vine at
   * local (3, 5, 7) and one un-sheared vine beside it, or with {@code allSheared} nothing but
   * sheared vines.
   */
  private static CompoundTag legacyChunk(PalettedContainerFactory factory, int filler, boolean allSheared) {
    PalettedContainer<BlockState> states = factory.createForBlockStates();
    if (allSheared) {
      for (int index = 0; index < 16 * 16 * 16; index++) {
        states.set(index & 15, index >> 8, (index >> 4) & 15, SHEARED);
      }
    } else {
      Iterator<BlockState> fillers = Block.BLOCK_STATE_REGISTRY.iterator();
      for (int index = 0; index < filler; ) {
        BlockState state = fillers.next();
        if (!(state.getBlock() instanceof VineBlock) && !state.isAir()) {
          states.set(index & 15, 15 - (index >> 8), (index >> 4) & 15, state);
          index++;
        }
      }
      states.set(3, 5, 7, SHEARED);
      states.set(4, 5, 7, UNSHEARED);
    }

    CompoundTag blockStates = (CompoundTag) factory.blockStatesContainerCodec()
        .encodeStart(NbtOps.INSTANCE, states)
        .getOrThrow();
    for (CompoundTag entry : blockStates.getListOrEmpty("palette").compoundStream().toList()) {
      CompoundTag properties = entry.getCompoundOrEmpty(StateHolder.PROPERTIES_TAG);
      if (entry.getStringOr(StateHolder.ID_TAG, "").equals("minecraft:vine") && properties.getStringOr("east", "").equals("true")) {
        properties.putString("sheared", "true");
        entry.put(StateHolder.PROPERTIES_TAG, properties);
      }
    }

    CompoundTag section = new CompoundTag();
    section.putByte("Y", (byte) SECTION_Y);
    section.put("block_states", blockStates);
    ListTag sections = new ListTag();
    sections.add(section);

    CompoundTag chunk = new CompoundTag();
    chunk.putInt("xPos", CHUNK_X);
    chunk.putInt("zPos", CHUNK_Z);
    chunk.put("sections", sections);
    return chunk;
  }
}
