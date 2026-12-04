package me.roundaround.shearablevines.mixin;

import me.roundaround.shearablevines.ShearedVines;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShearsItem.class)
public abstract class ShearsItemMixin {
  @Inject(method = "useOn", at = @At(value = "HEAD"), cancellable = true)
  private void useOnVine(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
    BlockPos pos = context.getClickedPos();
    BlockState state = context.getLevel().getBlockState(pos);
    if (!(state.getBlock() instanceof VineBlock)) {
      return;
    }

    // only the server knows which vines are sheared, so it alone decides whether to swing
    if (!(context.getLevel() instanceof ServerLevel level)) {
      cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
      return;
    }

    if (!ShearedVines.shear(level, pos)) {
      return;
    }

    Player player = context.getPlayer();
    ItemStack stack = context.getItemInHand();
    if (player instanceof ServerPlayer serverPlayer) {
      CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
    }

    level.playSound(null, pos, SoundEvents.GROWING_PLANT_CROP, SoundSource.BLOCKS, 1f, 1f);
    level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));

    if (player != null) {
      stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
    }

    cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
  }
}
