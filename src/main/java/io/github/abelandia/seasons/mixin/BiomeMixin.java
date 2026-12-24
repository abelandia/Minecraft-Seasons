package io.github.abelandia.seasons.mixin;

import io.github.abelandia.seasons.Season;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Biome.class)
abstract class BiomeMixin {
    @Inject(method = "getTemperature", at = @At("RETURN"), cancellable = true)
    private void seasons$temperature(CallbackInfoReturnable<Float> info) {
        info.setReturnValue(info.getReturnValueF() + Season.current.temperatureOffset);
    }

    @Inject(method = "getGrassColor", at = @At("RETURN"), cancellable = true)
    private void seasons$grass(CallbackInfoReturnable<Integer> info) {
        info.setReturnValue(Season.current == Season.FALL
                ? info.getReturnValueI() : Season.current.tintColor(info.getReturnValueI()));
    }

    @Inject(method = "getFoliageColor", at = @At("RETURN"), cancellable = true)
    private void seasons$foliage(CallbackInfoReturnable<Integer> info) {
        info.setReturnValue(Season.current == Season.FALL
                ? info.getReturnValueI() : Season.current.tintColor(info.getReturnValueI()));
    }
}
