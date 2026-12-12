package pl.notkris.gtnheasymode.machines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_DISTILLATION_TOWER_GLOW;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.structurelib.alignment.IAlignmentLimits;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.structure.error.TranslatableText;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import pl.notkris.gtnheasymode.Config;

/**
 * A budget Distillation Tower for LV/MV. It runs Distillation Tower recipes, but only one of their fluid outputs comes
 * out: Programmed Circuit N in the input bus selects the N-th fluid output, the other fluids are lost. Item outputs
 * are kept. Recipes up to MV run on any hatch: above the hatch voltage they underclock (EU/t / 4, duration x 4 per
 * tier), they never overclock, and parallels do not add EU/t.
 */
public class MTESimpleDistillery extends MTEEnhancedMultiBlockBase<MTESimpleDistillery>
    implements ISurvivalConstructable {

    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final Casings CASING = Casings.SolidSteelMachineCasing;
    private static final Casings PIPE = Casings.SteelPipeCasing;
    private static final int MIN_CASINGS = 20; // out of 28
    private static final int MAX_ENERGY_TIER = 2; // MV

    private static final CheckRecipeResult NO_CIRCUIT = SimpleCheckRecipeResult.ofFailure("gtnheasymode.no_circuit");

    // Layers from top to bottom, rows from front to back. 'b' = bottom casing (all hatches), 'c' = casing (energy and
    // maintenance only), 'p' = Steel Pipe Casing, ' ' = anything. Controller ('~') in the second layer from the bottom.
    // spotless:off
    private static final IStructureDefinition<MTESimpleDistillery> STRUCTURE_DEFINITION = StructureDefinition
        .<MTESimpleDistillery>builder()
        .addShape(STRUCTURE_PIECE_MAIN, transpose(new String[][] {
            { " c ", "cpc", " c " },
            { "ccc", "cpc", "ccc" },
            { "c~c", "cpc", "ccc" },
            { "bbb", "bbb", "bbb" } }))
        .addElement('b', ofChain(
            buildHatchAdder(MTESimpleDistillery.class)
                .atLeast(InputHatch, OutputHatch, InputBus, OutputBus, Energy, Maintenance)
                .casingIndex(CASING.getTextureId())
                .hint(1)
                .build(),
            onElementPass(MTESimpleDistillery::onCasingFound, ofBlock(CASING.getBlock(), CASING.getBlockMeta()))))
        .addElement('c', ofChain(
            buildHatchAdder(MTESimpleDistillery.class)
                .atLeast(Energy, Maintenance)
                .casingIndex(CASING.getTextureId())
                .hint(2)
                .build(),
            onElementPass(MTESimpleDistillery::onCasingFound, ofBlock(CASING.getBlock(), CASING.getBlockMeta()))))
        .addElement('p', ofBlock(PIPE.getBlock(), PIPE.getBlockMeta()))
        .build();
    // spotless:on

    private int casingCount;

    public MTESimpleDistillery(int id, String name, String regionalName) {
        super(id, name, regionalName);
    }

    public MTESimpleDistillery(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTESimpleDistillery(mName);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String bottom = tr("structure.bottom");
        String anyCasing = tr("structure.any_casing");
        // spotless:off
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(tr("type"))
            .addInfo(tr("info.0"))
            .addInfo(tr("info.1"))
            .addInfo(tr("info.2"))
            .addInfo(tr("info.3"))
            .addInfo(StatCollector.translateToLocalFormatted(key("info.4"), Config.simpleDistilleryParallelLV, Config.simpleDistilleryParallelMV))
            .beginStructureBlock(3, 4, 3, false)
            .addController(tr("structure.controller"))
            .addCasing(MIN_CASINGS + "+", CASING.getLocalizedName(), false)
            .addOtherStructurePart(PIPE.getLocalizedName(), tr("structure.pipe"))
            .addInputHatch("1+", bottom, 1)
            .addInputBus("1+", bottom, 1)
            .addOutputHatch("1", bottom, 1)
            .addOutputBus("0+", bottom, 1)
            .addEnergyHatch("1", tr("structure.energy"), 1, 2)
            .addMaintenanceHatch("1", anyCasing, 1, 2)
            .addStructureInfo(tr("structure.plus"))
            .toolTipFinisher();
        // spotless:on
        return tt;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstoneLevel) {
        ITexture casing = BlockIcons.getCasingTextureForId(CASING.getTextureId());
        if (side != facing) return new ITexture[] { casing };

        return new ITexture[] { casing, TextureFactory.builder()
            .addIcon(active ? OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE : OVERLAY_FRONT_DISTILLATION_TOWER)
            .extFacing()
            .build(),
            TextureFactory.builder()
                .addIcon(active ? OVERLAY_FRONT_DISTILLATION_TOWER_ACTIVE_GLOW : OVERLAY_FRONT_DISTILLATION_TOWER_GLOW)
                .extFacing()
                .glow()
                .build() };
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return RecipeMaps.distillationTowerRecipes;
    }

    @Override
    public IStructureDefinition<MTESimpleDistillery> getStructureDefinition() {
        return STRUCTURE_DEFINITION;
    }

    @Override
    protected IAlignmentLimits getInitialAlignmentLimits() {
        // Upright only, like the Distillation Tower
        return (d, r, f) -> (d.flag & (ForgeDirection.UP.flag | ForgeDirection.DOWN.flag)) == 0 && r.isNotRotated()
            && !f.isVerticallyFliped();
    }

    @Override
    public void checkMachine(IGregTechTileEntity baseMetaTileEntity, ItemStack stack, List<StructureError> errors) {
        casingCount = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, 1, 2, 0, errors)) return;

        checkCasingMin(errors, casingCount, MIN_CASINGS);
        checkHasInputHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasEnergyHatch(errors);

        if (mOutputHatches.size() > 1) {
            errors.add(
                StructureErrors.hatchCount(ErrorType.TOO_MANY, HatchElement.OutputHatch, mOutputHatches.size(), 1));
        }
        if (mEnergyHatches.size() > 1) {
            errors.add(StructureErrors.hatchCount(ErrorType.TOO_MANY, HatchElement.Energy, mEnergyHatches.size(), 1));
        } else if (getEnergyTier() > MAX_ENERGY_TIER) {
            errors.add(
                StructureErrors.of(
                    "gtnheasymode.structure_error.energy_hatch_tier_too_high",
                    TranslatableText.literal(GTValues.VN[MAX_ENERGY_TIER])));
        }
    }

    private void onCasingFound() {
        casingCount++;
    }

    /** Tier of the (single) energy hatch, 0 without one. */
    private int getEnergyTier() {
        return mEnergyHatches.isEmpty() ? 0 : mEnergyHatches.get(0).mTier;
    }

    private int getMaxParallel() {
        return getEnergyTier() >= 2 ? Config.simpleDistilleryParallelMV : Config.simpleDistilleryParallelLV;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new SelectedOutputLogic().setMaxParallelSupplier(this::getMaxParallel);
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        // Hatch voltage at 1A: recipes above it are underclocked in SelectedOutputLogic, not run on the hatch's 2nd amp
        logic.setAvailableVoltage(GTValues.V[getEnergyTier()]);
        logic.setAvailableAmperage(1);
        logic.setAmperageOC(false);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, 1, 2, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(STRUCTURE_PIECE_MAIN, stackSize, 1, 2, 0, elementBudget, env, false, true);
    }

    @SideOnly(Side.CLIENT)
    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_DISTILLERY_LOOP;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    private static String key(String suffix) {
        return "gtnheasymode.simple_distillery." + suffix;
    }

    private static String tr(String suffix) {
        return StatCollector.translateToLocal(key(suffix));
    }

    /**
     * Turns every matching Distillation Tower recipe into a copy with only the fluid output selected by the circuit,
     * underclocks it to the hatch voltage, runs it without overclocking and charges the recipe's EU/t once, whatever
     * the parallel.
     */
    private static class SelectedOutputLogic extends ProcessingLogic {

        SelectedOutputLogic() {
            setMaxTierSkips(0);
        }

        @Nonnull
        @Override
        public CheckRecipeResult process() {
            if (findCircuit(inputItems) < 1) return NO_CIRCUIT;
            return super.process();
        }

        @Nonnull
        @Override
        protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
            if (map == null) return Stream.empty();

            int circuit = findCircuit(inputItems);
            // No cached recipe here: the cache would hold an already reduced copy
            return map.findRecipeQuery()
                .items(inputItems)
                .fluids(inputFluids)
                .findAll()
                .filter(recipe -> recipe.mEUt <= GTValues.V[MAX_ENERGY_TIER])
                .map(recipe -> selectFluidOutput(recipe, circuit))
                .filter(Objects::nonNull)
                .map(recipe -> underclock(recipe, availableVoltage));
        }

        @Nonnull
        @Override
        protected ParallelHelper createParallelHelper(@Nonnull GTRecipe recipe) {
            // Parallels are limited only by maxParallel and inputs, not by power
            return super.createParallelHelper(recipe).setAvailableEUt(Long.MAX_VALUE);
        }

        @Nonnull
        @Override
        protected OverclockCalculator createOverclockCalculator(@Nonnull GTRecipe recipe) {
            return super.createOverclockCalculator(recipe).setNoOverclock(true);
        }

        @Nonnull
        @Override
        protected CheckRecipeResult applyRecipe(@Nonnull GTRecipe recipe, @Nonnull ParallelHelper helper,
            @Nonnull OverclockCalculator calculator, @Nonnull CheckRecipeResult result) {
            CheckRecipeResult applied = super.applyRecipe(recipe, helper, calculator, result);
            overwriteCalculatedEut(recipe.mEUt);
            return applied;
        }

        /** Config of the first Programmed Circuit in the inputs, -1 without one. */
        private static int findCircuit(@Nullable ItemStack[] inputs) {
            if (inputs == null) return -1;
            for (ItemStack stack : inputs) {
                if (GTUtility.isAnyIntegratedCircuit(stack)) return stack.getItemDamage();
            }
            return -1;
        }

        /** Copy of the recipe with only its circuit-th fluid output (1-based), or null if there is no such output. */
        @Nullable
        private static GTRecipe selectFluidOutput(GTRecipe recipe, int circuit) {
            FluidStack[] outputs = recipe.mFluidOutputs;
            if (outputs == null || circuit < 1 || circuit > outputs.length || outputs[circuit - 1] == null) {
                return null;
            }

            GTRecipe copy = recipe.copy();
            copy.mFluidOutputs = new FluidStack[] { outputs[circuit - 1].copy() };
            int[] chances = recipe.mFluidOutputChances;
            copy.mFluidOutputChances = chances == null || chances.length < circuit ? null
                : new int[] { chances[circuit - 1] };
            copy.mCanBeBuffered = false;
            return copy;
        }

        /**
         * Reverse overclock: while the recipe needs more than the hatch voltage, EU/t / 4 and duration x 4, so the
         * total
         * EU stays the same (an MV recipe on LV: 120 EU/t, 60 t -> 30 EU/t, 240 t). Modifies the given copy.
         */
        private static GTRecipe underclock(GTRecipe copy, long voltage) {
            while (copy.mEUt > voltage && voltage > 0) {
                copy.mEUt = (copy.mEUt + 3) / 4;
                copy.mDuration *= 4;
            }
            return copy;
        }
    }
}
