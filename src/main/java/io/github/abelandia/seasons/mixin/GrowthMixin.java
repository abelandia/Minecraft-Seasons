package io.github.abelandia.seasons.mixin;

import io.github.abelandia.seasons.Season;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StemBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nothing grows in winter. */
@Mixin({CropBlock.class, SaplingBlock.class, StemBlock.class})
abstract class GrowthMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void seasons$noWinterGrowth(CallbackInfo info) {
        if (Season.current == Season.WINTER) info.cancel();
    }
}
