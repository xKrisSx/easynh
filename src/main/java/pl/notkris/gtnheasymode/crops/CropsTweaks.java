package pl.notkris.gtnheasymode.crops;

import java.util.Arrays;

import com.gtnewhorizon.cropsnh.handler.ConfigurationHandler;

import cpw.mods.fml.client.event.ConfigChangedEvent;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import pl.notkris.gtnheasymode.Config;
import pl.notkris.gtnheasymode.GTNHEasyMode;

/**
 * Overrides CropsNH's own config values (growth speed, breeding chance, stat variations) with ours, so the addon
 * works without touching CropsNH's config file. The Industrial Farm ignores CropsNH's growth multiplier, it is
 * handled by {@code IndustrialFarmMixin}.
 */
public final class CropsTweaks {

    public static final String CROPSNH_MODID = "cropsnh";

    private CropsTweaks() {}

    public static void postInit() {
        apply();
        // CropsNH reloads its config from the in-game config GUI, which would bring the old values back
        FMLCommonHandler.instance()
            .bus()
            .register(new CropsTweaks.ConfigReloadListener());
    }

    private static void apply() {
        ConfigurationHandler.growthMultiplier = (float) Config.cropGrowthMultiplier;
        ConfigurationHandler.breedingChance = Config.cropBreedingChance;
        ConfigurationHandler.lowFertilizerSpreadingVariations = orDefault(
            Config.cropLowSpreadingVariations,
            ConfigurationHandler.lowFertilizerSpreadingVariations);
        ConfigurationHandler.medFertilizerSpreadingVariations = orDefault(
            Config.cropMedSpreadingVariations,
            ConfigurationHandler.medFertilizerSpreadingVariations);
        ConfigurationHandler.highFertilizerSpreadingVariations = orDefault(
            Config.cropHighSpreadingVariations,
            ConfigurationHandler.highFertilizerSpreadingVariations);
        ConfigurationHandler.lowFertilizerBreedingVariations = orDefault(
            Config.cropLowBreedingVariations,
            ConfigurationHandler.lowFertilizerBreedingVariations);
        ConfigurationHandler.medFertilizerBreedingVariations = orDefault(
            Config.cropMedBreedingVariations,
            ConfigurationHandler.medFertilizerBreedingVariations);
        ConfigurationHandler.highFertilizerBreedingVariations = orDefault(
            Config.cropHighBreedingVariations,
            ConfigurationHandler.highFertilizerBreedingVariations);

        GTNHEasyMode.LOG.info(
            "CropsNH: growth {}x, breeding chance 1/{}, spreading low/med/high {} {} {}, breeding {} {} {}",
            Config.cropGrowthMultiplier,
            Config.cropBreedingChance,
            Arrays.toString(ConfigurationHandler.lowFertilizerSpreadingVariations),
            Arrays.toString(ConfigurationHandler.medFertilizerSpreadingVariations),
            Arrays.toString(ConfigurationHandler.highFertilizerSpreadingVariations),
            Arrays.toString(ConfigurationHandler.lowFertilizerBreedingVariations),
            Arrays.toString(ConfigurationHandler.medFertilizerBreedingVariations),
            Arrays.toString(ConfigurationHandler.highFertilizerBreedingVariations));
    }

    /** An empty list would crash CropsNH's random pick, so it keeps CropsNH's value instead. */
    private static int[] orDefault(int[] ours, int[] current) {
        return ours == null || ours.length == 0 ? current : ours.clone();
    }

    public static class ConfigReloadListener {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void onConfigChanged(ConfigChangedEvent.OnConfigChangedEvent event) {
            if (CROPSNH_MODID.equals(event.modID)) apply();
        }
    }
}
