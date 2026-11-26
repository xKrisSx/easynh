package pl.notkris.gtnheasymode.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizon.cropsnh.tileentity.multi.MTEIndustrialFarm;

import pl.notkris.gtnheasymode.Config;

/**
 * The Industrial Farm simulates growth on its own and never reads CropsNH's growth multiplier. Its upgrade multiplier
 * only feeds the growth progress per cycle (and the scanner readout), so scaling it speeds up output without changing
 * power or fluid use.
 */
@Mixin(value = MTEIndustrialFarm.class, remap = false)
public abstract class IndustrialFarmMixin {

    @Inject(method = "getGrowthSpeedMultiplier", at = @At("RETURN"), cancellable = true)
    private void gtnheasymode$scaleGrowth(CallbackInfoReturnable<Double> cir) {
        if (Config.cropGrowthMultiplier == 1.0) return;
        cir.setReturnValue(cir.getReturnValue() * Config.cropGrowthMultiplier);
    }
}
