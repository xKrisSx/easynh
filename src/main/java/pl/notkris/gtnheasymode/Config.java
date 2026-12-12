package pl.notkris.gtnheasymode;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class Config {

    public static final String CATEGORY_RECIPES = "recipes";
    public static final String CATEGORY_ORES = "ores";
    public static final String CATEGORY_TINKERS = "tinkers";

    // Recipes
    public static double recipeSpeedMultiplier = 4.0;
    public static String[] recipeMapBlacklist = { "gt.recipe.dieselgeneratorfuel",
        "gt.recipe.extremedieselgeneratorfuel", "gt.recipe.gasturbinefuel", "gt.recipe.thermalgeneratorfuel",
        "gt.recipe.semifluidgeneratorfuels", "gt.recipe.semifluidboilerfuels", "gt.recipe.plasmageneratorfuels",
        "gt.recipe.magicfuels", "gt.recipe.rocketenginefuel", "gt.recipe.largeboilerfakefuels",
        "gt.recipe.RTGgenerators", "gt.recipe.smallnaquadahreactor", "gt.recipe.largenaquadahreactor",
        "gt.recipe.hugenaquadahreactor", "gt.recipe.extrahugenaquadahreactor", "gt.recipe.fluidnaquadahreactor",
        "gt.recipe.fissionfuel", "gt.recipe.lftr", "gt.recipe.thermalboiler", "gt.recipe.solartower",
        "gt.recipe.ic2nuke", "kubatech.htgrrecipes", "bw.fuels.acidgens", "gg.recipe.naquadah_reactor" };
    public static boolean logRecipeMaps = false;
    public static boolean enableWovenBackpackRecipes = true;

    // Ores
    public static double oreDropMultiplier = 2.0;
    public static double smallOreDropMultiplier = 2.0;
    public static int gtOreFortuneCap = 6;

    // Tinkers
    public static double toolXpMultiplier = 2.0;
    public static double minRepairPercentPerIngot = 10.0;
    public static int lapisMaxStacks = 2;

    // Crops (CropsNH). Stat variations: one entry is picked at random and added to the parents' average stat.
    // Low = parents' lowest fertilizer storage below 50, medium = 50-100 (manual fertilizer), high = 101+ (Crop
    // Manager).
    // Spreading = one parent next to the cross crop, breeding = two or more.
    public static final String CATEGORY_CROPS = "crops";
    public static double cropGrowthMultiplier = 1.5;
    public static int cropBreedingChance = 2;
    public static int[] cropLowSpreadingVariations = { 0, 0, 1 }; // avg +0.33
    public static int[] cropMedSpreadingVariations = { 0, 1, 1, 2, 3 }; // avg +1.40
    public static int[] cropHighSpreadingVariations = { 0, 1, 2, 3, 3, 4, 5 }; // avg +2.57
    public static int[] cropLowBreedingVariations = { 0, 0, 1, 1 }; // avg +0.50
    public static int[] cropMedBreedingVariations = { 0, 1, 2, 2, 3 }; // avg +1.60
    public static int[] cropHighBreedingVariations = { 0, 1, 2, 3, 3, 4, 5 }; // avg +2.57

    // Quests
    public static final String CATEGORY_QUESTS = "quests";
    public static boolean enableInfoQuest = true;
    public static boolean enableToolQuests = true;
    public static int hammerQuestIronCost = 16;
    public static int lumberAxeQuestIronCost = 12;
    public static boolean enableHealingAxeQuest = true;
    public static int healingAxeQuestDiamondCost = 8;
    public static boolean enableProspectorQuest = true;
    public static String prospectorQuestMaterial = "Orichalcum";
    public static String prospectorQuestDurabilityMaterial = "Infinity";
    public static int prospectorQuestWandCost = 1;
    public static boolean enableSilkQuest = true;
    public static int silkQuestCottonCost = 64;
    public static int silkQuestSilkReward = 8;
    public static boolean enableLootbagQuests = true;
    public static int lootbagQuestCircuitCost = 4;

    // Machines
    public static final String CATEGORY_MACHINES = "machines";
    public static boolean enableSimpleDistillery = true;
    public static int simpleDistilleryOutputsLV = 2;
    public static int simpleDistilleryOutputsMV = 3;
    public static double simpleDistilleryDurationMultiplier = 1.25;
    public static boolean enableSimpleDistilleryQuest = true;

    public static void synchronizeConfiguration(File configFile) {
        Configuration configuration = new Configuration(configFile);

        recipeSpeedMultiplier = configuration
            .get(
                CATEGORY_RECIPES,
                "recipeSpeedMultiplier",
                recipeSpeedMultiplier,
                "GregTech recipe durations are divided by this value (2.0 = twice as fast, also halves total EU cost). "
                    + "1.0 disables. Requires restart.",
                1.0,
                64.0)
            .getDouble();
        recipeMapBlacklist = configuration.getStringList(
            "recipeMapBlacklist",
            CATEGORY_RECIPES,
            recipeMapBlacklist,
            "Recipe map names (case-insensitive, exact) that are not sped up. Fuel/generator maps use duration as "
                + "burn time, so speeding them up would make fuels worse. Maps using GT's FuelBackend and "
                + "energy-producing recipes (negative EU/t) are always skipped. Use logRecipeMaps to see names.");
        logRecipeMaps = configuration.getBoolean(
            "logRecipeMaps",
            CATEGORY_RECIPES,
            logRecipeMaps,
            "Log every recipe map name and whether it was sped up (useful for tuning the blacklist).");
        enableWovenBackpackRecipes = configuration.getBoolean(
            "enableWovenBackpackRecipes",
            CATEGORY_RECIPES,
            enableWovenBackpackRecipes,
            "Adds crafting table recipes upgrading Forestry's Miner's, Digger's, Forester's, Hunter's, Adventurer's "
                + "and Builder's Backpack to the Woven version: the backpack in the middle, 8 Woven Silk around it. "
                + "Contents are kept.");

        oreDropMultiplier = configuration
            .get(
                CATEGORY_ORES,
                "oreDropMultiplier",
                oreDropMultiplier,
                "Multiplier for drops of naturally generated GregTech / BartWorks / GT++ ores (players, miners, "
                    + "ore drilling plants). Silk touch and player-placed ores are not affected. 1.0 disables.",
                0.0,
                64.0)
            .getDouble();
        smallOreDropMultiplier = configuration
            .get(
                CATEGORY_ORES,
                "smallOreDropMultiplier",
                smallOreDropMultiplier,
                "Same as oreDropMultiplier, but for small ores.",
                0.0,
                64.0)
            .getDouble();
        gtOreFortuneCap = configuration.getInt(
            "gtOreFortuneCap",
            CATEGORY_ORES,
            gtOreFortuneCap,
            3,
            100,
            "GregTech normally ignores Fortune above III on big ores. Fortune levels up to this value now count. "
                + "Only matters with oreDropSystem=FortuneItem (GTNH default). 3 = vanilla GT behaviour.");

        toolXpMultiplier = configuration
            .get(
                CATEGORY_TINKERS,
                "toolXpMultiplier",
                toolXpMultiplier,
                "Multiplier for XP gained by Tinkers' tools (IguanaTweaks leveling). 1.0 disables.",
                0.0,
                100.0)
            .getDouble();
        minRepairPercentPerIngot = configuration.get(
            CATEGORY_TINKERS,
            "minRepairPercentPerIngot",
            minRepairPercentPerIngot,
            "Minimum % of total durability restored per ingot (or ingot-equivalent) when repairing a Tinkers' tool. "
                + "Better vanilla results are kept. 0 disables.",
            0.0,
            100.0)
            .getDouble();
        lapisMaxStacks = configuration.getInt(
            "lapisMaxStacks",
            CATEGORY_TINKERS,
            lapisMaxStacks,
            1,
            10,
            "How many times the Lapis (Luck) modifier can be applied. Each 450 lapis costs one modifier slot and "
                + "gives up to +3 Fortune/Looting (2 = Fortune VI at 900 lapis). 1 = vanilla Tinkers. Requires restart.");

        cropGrowthMultiplier = configuration
            .get(
                CATEGORY_CROPS,
                "cropGrowthMultiplier",
                cropGrowthMultiplier,
                "Growth speed multiplier for all CropsNH crops, on crop sticks and in the Industrial Farm. "
                    + "Overrides CropsNH's own 'Growth rate multiplier'. 1.0 disables.",
                0.1,
                1000.0)
            .getDouble();
        cropBreedingChance = configuration.getInt(
            "cropBreedingChance",
            CATEGORY_CROPS,
            cropBreedingChance,
            1,
            100,
            "A cross crop attempts to spread/breed in 1 of N growth cycles (one cycle = 256 ticks). CropsNH default 3.");
        cropLowSpreadingVariations = variations(
            configuration,
            "cropLowSpreadingVariations",
            cropLowSpreadingVariations,
            "Stat changes when spreading (one parent) with fertilizer below 50. One value is picked at random "
                + "for each stat and added to the parent's stat. CropsNH default: -1, 0, 0.");
        cropMedSpreadingVariations = variations(
            configuration,
            "cropMedSpreadingVariations",
            cropMedSpreadingVariations,
            "Same, with fertilizer 50-100 (manual fertilizer). CropsNH default: 0.");
        cropHighSpreadingVariations = variations(
            configuration,
            "cropHighSpreadingVariations",
            cropHighSpreadingVariations,
            "Same, with fertilizer 101+ (Crop Manager). CropsNH default: 0, 0, 0, 1, 2, 3, 4.");
        cropLowBreedingVariations = variations(
            configuration,
            "cropLowBreedingVariations",
            cropLowBreedingVariations,
            "Stat changes when breeding (two or more parents, added to their average) with fertilizer below 50. "
                + "The lowest fertilizer among the parents counts. CropsNH default: -1, -1, 0, 1, 1.");
        cropMedBreedingVariations = variations(
            configuration,
            "cropMedBreedingVariations",
            cropMedBreedingVariations,
            "Same, with fertilizer 50-100. CropsNH default: -2, -1, 0, 1, 2.");
        cropHighBreedingVariations = variations(
            configuration,
            "cropHighBreedingVariations",
            cropHighBreedingVariations,
            "Same, with fertilizer 101+. CropsNH default: 0, 0, 0, 1, 2, 3, 4.");

        enableInfoQuest = configuration.getBoolean(
            "enableInfoQuest",
            CATEGORY_QUESTS,
            enableInfoQuest,
            "Adds an info quest (just a checkbox) listing everything this addon changes, with current config values.");
        enableToolQuests = configuration.getBoolean(
            "enableToolQuests",
            CATEGORY_QUESTS,
            enableToolQuests,
            "Adds a 'GTNH Easy Mode' quest chapter: trade iron ingots for an iron Tinkers' Hammer and Lumber Axe.");
        hammerQuestIronCost = configuration
            .getInt("hammerQuestIronCost", CATEGORY_QUESTS, hammerQuestIronCost, 1, 256, "Iron ingots for the Hammer.");
        lumberAxeQuestIronCost = configuration.getInt(
            "lumberAxeQuestIronCost",
            CATEGORY_QUESTS,
            lumberAxeQuestIronCost,
            1,
            256,
            "Iron ingots for the Lumber Axe.");
        enableHealingAxeQuest = configuration.getBoolean(
            "enableHealingAxeQuest",
            CATEGORY_QUESTS,
            enableHealingAxeQuest,
            "Adds a quest trading diamonds for an Extra Utilities Healing Axe.");
        healingAxeQuestDiamondCost = configuration.getInt(
            "healingAxeQuestDiamondCost",
            CATEGORY_QUESTS,
            healingAxeQuestDiamondCost,
            1,
            256,
            "Diamonds for the Healing Axe.");
        enableProspectorQuest = configuration.getBoolean(
            "enableProspectorQuest",
            CATEGORY_QUESTS,
            enableProspectorQuest,
            "Adds a quest trading an Ore Finder Wand (IFU) for a Prospector's Scanner (LV) made of a strong material.");
        prospectorQuestMaterial = configuration.getString(
            "prospectorQuestMaterial",
            CATEGORY_QUESTS,
            prospectorQuestMaterial,
            "GregTech material the Prospector's Scanner is made of. Its tool quality sets the scan range: "
                + "quality 0-2 = 1x1 chunk (Orichalcum, Vulcanite, Iron), 3-6 = 3x3 (Steel, Neutronium, Tritanium), "
                + "Infinity (17) = 9x9.");
        prospectorQuestDurabilityMaterial = configuration.getString(
            "prospectorQuestDurabilityMaterial",
            CATEGORY_QUESTS,
            prospectorQuestDurabilityMaterial,
            "The scanner gets the durability it would have if made of this material, without changing its range "
                + "(tool durability: Infinity 2621440, Tritanium 1435392, Neutronium 655360, Steel 512). "
                + "Empty = durability of prospectorQuestMaterial.");
        prospectorQuestWandCost = configuration.getInt(
            "prospectorQuestWandCost",
            CATEGORY_QUESTS,
            prospectorQuestWandCost,
            1,
            64,
            "Ore Finder Wands for the Prospector's Scanner.");
        enableSilkQuest = configuration.getBoolean(
            "enableSilkQuest",
            CATEGORY_QUESTS,
            enableSilkQuest,
            "Adds a repeatable quest trading Woven Cotton (Pam's HarvestCraft) for Woven Silk (Forestry).");
        silkQuestCottonCost = configuration
            .getInt("silkQuestCottonCost", CATEGORY_QUESTS, silkQuestCottonCost, 1, 1024, "Woven Cotton per trade.");
        silkQuestSilkReward = configuration
            .getInt("silkQuestSilkReward", CATEGORY_QUESTS, silkQuestSilkReward, 1, 64, "Woven Silk per trade.");
        enableLootbagQuests = configuration.getBoolean(
            "enableLootbagQuests",
            CATEGORY_QUESTS,
            enableLootbagQuests,
            "Adds repeatable quests trading circuits of a tier (any kind) for that tier's lootbag, LV to UHV. "
                + "Each one unlocks with the next tier's main quest (LV circuits -> LV lootbag after 'Tier 2 (MV)').");
        lootbagQuestCircuitCost = configuration.getInt(
            "lootbagQuestCircuitCost",
            CATEGORY_QUESTS,
            lootbagQuestCircuitCost,
            1,
            64,
            "Circuits per lootbag.");

        enableSimpleDistillery = configuration.getBoolean(
            "enableSimpleDistillery",
            CATEGORY_MACHINES,
            enableSimpleDistillery,
            "Adds the Simple Electrical Distillery: a short LV/MV Distillation Tower giving only the first fluid outputs "
                + "of a recipe, one per output layer. Disabling it breaks machines already placed. Requires restart.");
        simpleDistilleryOutputsLV = configuration.getInt(
            "simpleDistilleryOutputsLV",
            CATEGORY_MACHINES,
            simpleDistilleryOutputsLV,
            1,
            3,
            "Max fluid outputs of the Simple Electrical Distillery with an LV (or ULV) energy hatch. Each output also "
                + "needs its own output layer (the tower has 2 or 3).");
        simpleDistilleryOutputsMV = configuration.getInt(
            "simpleDistilleryOutputsMV",
            CATEGORY_MACHINES,
            simpleDistilleryOutputsMV,
            1,
            3,
            "Max fluid outputs of the Simple Electrical Distillery with an MV energy hatch.");
        simpleDistilleryDurationMultiplier = configuration
            .get(
                CATEGORY_MACHINES,
                "simpleDistilleryDurationMultiplier",
                simpleDistilleryDurationMultiplier,
                "Simple Electrical Distillery recipes take this many times longer than in a Distillation Tower "
                    + "(after recipeSpeedMultiplier), at the same EU/t.",
                0.1,
                100.0)
            .getDouble();
        enableSimpleDistilleryQuest = configuration.getBoolean(
            "enableSimpleDistilleryQuest",
            CATEGORY_QUESTS,
            enableSimpleDistilleryQuest,
            "Adds a Simple Electrical Distillery quest to GTNH's 'Working with Oil' chapter, after 'Simple "
                + "Distillation': show the controller, 64 Sulfuric Light Fuel and 32 Sulfuric Heavy Fuel cells for "
                + "2 LV lootbags (Fortune III), 64 Oil cells and 16 Large Steel Fluid Pipes.");

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    private static int[] variations(Configuration configuration, String key, int[] defaults, String comment) {
        int[] values = configuration.get(CATEGORY_CROPS, key, defaults, comment)
            .getIntList();
        return values.length == 0 ? defaults : values;
    }
}
