package io.github.abelandia.seasons.mixin;

import io.github.abelandia.seasons.Season;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fall colors depend on height, so they are applied where the position is known. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "calculateBlockTint", at = @At("RETURN"), cancellable = true)
    private void seasons$fallColors(BlockPos pos, ColorResolver resolver, CallbackInfoReturnable<Integer> info) {
        if (Season.current == Season.FALL && resolver != BiomeColors.WATER_COLOR_RESOLVER
                && pos.getY() >= Season.fallLine) {
            info.setReturnValue(Season.FALL.tintColor(info.getReturnValueI()));
        }
    }
}
