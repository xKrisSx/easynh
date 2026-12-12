package pl.notkris.gtnheasymode.machines;

import net.minecraft.item.ItemStack;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTModHandler;
import pl.notkris.gtnheasymode.Config;
import pl.notkris.gtnheasymode.GTNHEasyMode;

/** Registers the addon's GregTech machines and their crafting recipes. */
public final class EasyMachines {

    /**
     * GregTech MetaTileEntity id, shared by every GT addon. Changing it breaks machines already placed in worlds.
     * 18500 lies in a range GT5-Unofficial leaves unused (17000-19999).
     */
    public static final int SIMPLE_DISTILLERY_ID = 18500;

    private static ItemStack simpleDistillery;

    private EasyMachines() {}

    /** Must run in preInit, after GregTech registered its own machines. */
    public static void register() {
        if (!Config.enableSimpleDistillery) return;

        simpleDistillery = new MTESimpleDistillery(
            SIMPLE_DISTILLERY_ID,
            "multimachine.gtnheasymode.simpledistillery",
            "Simple Electrical Distillery").getStackForm(1);
        GTNHEasyMode.LOG.info("Registered Simple Electrical Distillery (MetaTileEntity id {})", SIMPLE_DISTILLERY_ID);
    }

    /** The controller, or null when the machine is disabled. */
    public static ItemStack getSimpleDistillery() {
        return simpleDistillery == null ? null : simpleDistillery.copy();
    }

    public static void registerRecipes() {
        if (simpleDistillery == null) return;

        // spotless:off
        GTModHandler.addCraftingRecipe(
            simpleDistillery.copy(),
            GTModHandler.RecipeBits.NOT_REMOVABLE,
            new Object[] {
                "CPC",
                "WDW",
                "CPC",
                'C', OrePrefixes.circuit.get(Materials.LV),
                'P', ItemList.Electric_Pump_LV,
                'W', OrePrefixes.plate.get(Materials.Steel),
                'D', ItemList.Machine_LV_Distillery });
        // spotless:on
    }
}
