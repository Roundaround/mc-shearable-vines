package me.roundaround.shearablevines.fabric;

import me.roundaround.allay.api.Entrypoint;
import me.roundaround.shearablevines.ShearableVines;
import net.fabricmc.api.ModInitializer;

@Entrypoint(Entrypoint.MAIN)
public final class ShearableVinesFabricMod implements ModInitializer {
  @Override
  public void onInitialize() {
    ShearableVines.init();
  }
}
