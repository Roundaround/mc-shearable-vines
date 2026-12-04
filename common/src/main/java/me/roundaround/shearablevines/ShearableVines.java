package me.roundaround.shearablevines;

import me.roundaround.trove.event.ServerLifecycle;

public final class ShearableVines {
  private ShearableVines() {
  }

  public static void init() {
    ServerLifecycle.onServerStarted(LegacyShearedVines::importSavedData);
  }
}
