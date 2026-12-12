package pl.notkris.gtnheasymode.machines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntSupplier;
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
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures.BlockIcons;
import gregtech.api.interfaces.IHatchElement;
import gregtech.api.interfaces.IOutputHatch;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.ErrorType;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.structure.error.TranslatableText;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.common.misc.GTStructureChannels;
import pl.notkris.gtnheasymode.Config;

/**
 * A short Distillation Tower for LV/MV. It runs Distillation Tower recipes one at a time, but only the first fluid
 * outputs come out, one per output layer and limited by the energy hatch tier (by default 2 with LV, 3 with MV); the
 * rest is lost, like in a Distillation Tower that is too short. Item outputs are kept. Recipes up to MV run on any
 * hatch: above the hatch voltage they underclock (EU/t / 4, duration x 4 per tier) and they never overclock.
 * <p>
 * Structure, bottom to top: a 3x3 hatch layer, the controller layer, one or two more output layers and a plus-shaped
 * top. Steel Pipe Casings run up the middle from the controller layer to the top.
 */
public class MTESimpleDistillery extends MTEEnhancedMultiBlockBase<MTESimpleDistillery>
    implements ISurvivalConstructable {

    private static final String PIECE_BOTTOM = "bottom";
    private static final String PIECE_CONTROLLER = "controller";
    private static final String PIECE_LAYER = "layer";
    private static final String PIECE_TOP = "top";
    private static final String PIECE_TOP_PROBE = "topProbe";

    private static final Casings CASING = Casings.SolidSteelMachineCasing;
    private static final Casings PIPE = Casings.SteelPipeCasing;
    private static final int MIN_OUTPUT_LAYERS = 2;
    private static final int MAX_OUTPUT_LAYERS = 3;
    private static final int MAX_ENERGY_TIER = 2; // MV

    // Every layer has 28 + 8 per extra layer casing slots; the minimum leaves room for all hatches
    private static int minCasings(int outputLayers) {
        return 20 + 7 * (outputLayers - MIN_OUTPUT_LAYERS);
    }

    // Single-layer pieces, rows from front to back. 'b' = bottom casing (all hatches but output hatches), 'l' = output
    // layer casing (output, energy and maintenance hatches), 'c' = top casing (energy and maintenance), 'p' = Steel
    // Pipe Casing, '-' = air. The top probe tells the top from another output layer without adding any hatches.
    // spotless:off
    private static final IStructureDefinition<MTESimpleDistillery> STRUCTURE_DEFINITION;

    static {
        IHatchElement<MTESimpleDistillery> layerOutputHatch = OutputHatch
            .withCount(MTESimpleDistillery::getCurrentLayerOutputHatchCount)
            .withAdder(MTESimpleDistillery::addLayerOutputHatch);
        IStructureElement<MTESimpleDistillery> casing =
            onElementPass(MTESimpleDistillery::onCasingFound, ofBlock(CASING.getBlock(), CASING.getBlockMeta()));

        STRUCTURE_DEFINITION = StructureDefinition.<MTESimpleDistillery>builder()
            .addShape(PIECE_BOTTOM, transpose(new String[][] { { "bbb", "bbb", "bbb" } }))
            .addShape(PIECE_CONTROLLER, transpose(new String[][] { { "l~l", "lpl", "lll" } }))
            .addShape(PIECE_LAYER, transpose(new String[][] { { "lll", "lpl", "lll" } }))
            .addShape(PIECE_TOP, transpose(new String[][] { { "-c-", "cpc", "-c-" } }))
            .addShape(PIECE_TOP_PROBE, transpose(new String[][] { { "- -", " p ", "- -" } }))
            .addElement('b', ofChain(
                buildHatchAdder(MTESimpleDistillery.class)
                    .atLeast(InputHatch, InputBus, OutputBus, Energy, Maintenance)
                    .casingIndex(CASING.getTextureId())
                    .hint(1)
                    .build(),
                casing))
            .addElement('l', ofChain(
                buildHatchAdder(MTESimpleDistillery.class)
                    .atLeast(layerOutputHatch)
                    .casingIndex(CASING.getTextureId())
                    .hint(2)
                    .build(),
                buildHatchAdder(MTESimpleDistillery.class)
                    .atLeast(Energy, Maintenance)
                    .casingIndex(CASING.getTextureId())
                    .hint(3)
                    .build(),
                casing))
            .addElement('c', ofChain(
                buildHatchAdder(MTESimpleDistillery.class)
                    .atLeast(Energy, Maintenance)
                    .casingIndex(CASING.getTextureId())
                    .hint(3)
                    .build(),
                casing))
            .addElement('p', ofBlock(PIPE.getBlock(), PIPE.getBlockMeta()))
            .addElement('-', isAir())
            .build();
    }
    // spotless:on

    /** Output hatches of each output layer, from the controller layer up; layer N gets the N-th fluid output. */
    private final List<List<MTEHatchOutput>> outputHatchesByLayer = new ArrayList<>();
    private int currentLayer; // 0-based output layer being checked
    private int outputLayers;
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
            .addInfo(StatCollector.translateToLocalFormatted(key("info.1"), Config.simpleDistilleryOutputsLV, Config.simpleDistilleryOutputsMV))
            .addInfo(tr("info.2"))
            .addInfo(tr("info.3"))
            .addInfo(StatCollector.translateToLocalFormatted(key("info.4"), fmt(Config.simpleDistilleryDurationMultiplier)))
            .beginVariableStructureBlock(3, 3, 4, 5, 3, 3, false)
            .addController(tr("structure.controller"))
            .addCasing(minCasings(MIN_OUTPUT_LAYERS) + "+", CASING.getLocalizedName(), false)
            .addOtherStructurePart(PIPE.getLocalizedName(), tr("structure.pipe"))
            .addInputHatch("1+", bottom, 1)
            .addInputBus("0+", bottom, 1)
            .addOutputBus("0+", bottom, 1)
            .addOutputHatch("2-3", tr("structure.output_hatch"), 2)
            .addEnergyHatch("1", tr("structure.energy"), 1, 3)
            .addMaintenanceHatch("1", anyCasing, 1, 3)
            .addStructureInfo(tr("structure.layers"))
            .addSubChannel(GTStructureChannels.STRUCTURE_HEIGHT)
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
    public boolean isRotationChangeAllowed() {
        return false;
    }

    @Override
    public void checkMachine(IGregTechTileEntity baseMetaTileEntity, ItemStack stack, List<StructureError> errors) {
        outputHatchesByLayer.forEach(List::clear);
        casingCount = 0;
        outputLayers = 0;

        if (!checkPiece(PIECE_BOTTOM, 1, -1, 0, errors)) return;
        currentLayer = 0;
        if (!checkPiece(PIECE_CONTROLLER, 1, 0, 0, errors)) return;
        outputLayers = 1;

        // Output layers go up until the plus-shaped top (corners of air), which can't come before MIN_OUTPUT_LAYERS
        for (int y = 1;; y++) {
            if (outputLayers >= MIN_OUTPUT_LAYERS && checkPiece(PIECE_TOP_PROBE, 1, y, 0, null)) {
                if (!checkPiece(PIECE_TOP, 1, y, 0, errors)) return;
                break;
            }
            if (outputLayers >= MAX_OUTPUT_LAYERS) {
                errors.add(StructureErrors.of("GT5U.gui.text.structure_error.missing_top"));
                return;
            }
            currentLayer = outputLayers;
            if (!checkPiece(PIECE_LAYER, 1, y, 0, errors)) return;
            outputLayers++;
        }

        List<Integer> missingOutputs = new ArrayList<>();
        for (int i = 0; i < outputLayers; i++) {
            if (i >= outputHatchesByLayer.size() || outputHatchesByLayer.get(i)
                .isEmpty()) missingOutputs.add(i + 2); // layer number counted from the bottom
        }
        if (!missingOutputs.isEmpty()) errors.add(StructureErrors.missingOutputHatchDT(missingOutputs));

        checkCasingMin(errors, casingCount, minCasings(outputLayers));
        checkHasInputHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasEnergyHatch(errors);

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

    private int getCurrentLayerOutputHatchCount() {
        return currentLayer < outputHatchesByLayer.size() ? outputHatchesByLayer.get(currentLayer)
            .size() : 0;
    }

    private boolean addLayerOutputHatch(IGregTechTileEntity tileEntity, int casingIndex) {
        if (tileEntity == null || tileEntity.isDead()
            || !(tileEntity.getMetaTileEntity() instanceof MTEHatchOutput hatch)) return false;

        while (outputHatchesByLayer.size() <= currentLayer) outputHatchesByLayer.add(new ArrayList<>());
        hatch.updateTexture(casingIndex);
        return outputHatchesByLayer.get(currentLayer)
            .add(hatch);
    }

    /** Tier of the (single) energy hatch, 0 without one. */
    private int getEnergyTier() {
        return mEnergyHatches.isEmpty() ? 0 : mEnergyHatches.get(0).mTier;
    }

    /** How many fluid outputs come out: one per output layer, capped by the energy hatch tier. */
    private int getFluidOutputCount() {
        int tierCap = getEnergyTier() >= 2 ? Config.simpleDistilleryOutputsMV : Config.simpleDistilleryOutputsLV;
        return Math.min(outputLayers, tierCap);
    }

    @Override
    protected boolean addFluidOutputs(FluidStack[] outputFluids) {
        boolean succeeded = true;
        for (int i = 0; i < outputFluids.length && i < outputHatchesByLayer.size(); i++) {
            if (outputFluids[i] == null) continue;
            FluidStack stack = outputFluids[i].copy();
            addOutputPartial(stack, outputHatchesByLayer.get(i));
            if (stack.amount > 0) succeeded = false;
        }
        return succeeded;
    }

    @Override
    public List<IOutputHatch> getOutputHatches(FluidStack[] toOutput) {
        return getOutputHatchesByLayers(toOutput, outputHatchesByLayer);
    }

    @Override
    public boolean canDumpFluidToME(List<GTUtility.FluidId> outputs) {
        return canDumpFluidToMEByLayer(outputs, outputHatchesByLayer);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ShortTowerLogic(this::getFluidOutputCount);
    }

    @Override
    protected void setProcessingLogicPower(ProcessingLogic logic) {
        // Hatch voltage at 1A: recipes above it are underclocked in ShortTowerLogic, not run on the hatch's 2nd amp
        logic.setAvailableVoltage(GTValues.V[getEnergyTier()]);
        logic.setAvailableAmperage(1);
        logic.setAmperageOC(false);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        int outputs = getHologramOutputLayers(stackSize);
        buildPiece(PIECE_BOTTOM, stackSize, hintsOnly, 1, -1, 0);
        buildPiece(PIECE_CONTROLLER, stackSize, hintsOnly, 1, 0, 0);
        for (int y = 1; y < outputs; y++) buildPiece(PIECE_LAYER, stackSize, hintsOnly, 1, y, 0);
        buildPiece(PIECE_TOP, stackSize, hintsOnly, 1, outputs, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int outputs = getHologramOutputLayers(stackSize);

        int built = survivalBuildPiece(PIECE_BOTTOM, stackSize, 1, -1, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        currentLayer = 0;
        built = survivalBuildPiece(PIECE_CONTROLLER, stackSize, 1, 0, 0, elementBudget, env, false, true);
        if (built >= 0) return built;
        for (int y = 1; y < outputs; y++) {
            currentLayer = y;
            built = survivalBuildPiece(PIECE_LAYER, stackSize, 1, y, 0, elementBudget, env, false, true);
            if (built >= 0) return built;
        }
        return survivalBuildPiece(PIECE_TOP, stackSize, 1, outputs, 0, elementBudget, env, false, true);
    }

    /** Output layers for the projector hologram: total height 4 or 5 from the height channel (default 4). */
    private static int getHologramOutputLayers(ItemStack trigger) {
        return GTStructureChannels.STRUCTURE_HEIGHT.getValueLimited(trigger, 4, 5) - 2;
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

    private static String fmt(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : String.valueOf(value);
    }

    private static String tr(String suffix) {
        return StatCollector.translateToLocal(key(suffix));
    }

    /**
     * Runs Distillation Tower recipes one at a time without overclocking, with fluid outputs cut to the first
     * {@code outputCount} and underclocked to the hatch voltage.
     */
    private static class ShortTowerLogic extends ProcessingLogic {

        private final IntSupplier outputCount;

        ShortTowerLogic(IntSupplier outputCount) {
            this.outputCount = outputCount;
            setMaxTierSkips(0);
        }

        @Nonnull
        @Override
        protected Stream<GTRecipe> findRecipeMatches(@Nullable RecipeMap<?> map) {
            if (map == null) return Stream.empty();

            int outputs = outputCount.getAsInt();
            // No cached recipe here: the cache would hold an already modified copy
            return map.findRecipeQuery()
                .items(inputItems)
                .fluids(inputFluids)
                .findAll()
                .filter(recipe -> recipe.mEUt <= GTValues.V[MAX_ENERGY_TIER])
                .map(recipe -> shorten(recipe, outputs, availableVoltage));
        }

        @Nonnull
        @Override
        protected OverclockCalculator createOverclockCalculator(@Nonnull GTRecipe recipe) {
            return super.createOverclockCalculator(recipe).setNoOverclock(true);
        }

        /**
         * Copy of the recipe with only the first {@code outputs} fluid outputs, underclocked: while it needs more than
         * the hatch voltage, EU/t / 4 and duration x 4, so the total EU stays the same (an MV recipe on LV: 120 EU/t,
         * 60 t -> 30 EU/t, 240 t). Duration is also multiplied by {@code simpleDistilleryDurationMultiplier}.
         */
        private static GTRecipe shorten(GTRecipe recipe, int outputs, long voltage) {
            GTRecipe copy = recipe.copy();
            if (copy.mFluidOutputs != null && copy.mFluidOutputs.length > outputs) {
                copy.mFluidOutputs = Arrays.copyOf(copy.mFluidOutputs, outputs);
                if (copy.mFluidOutputChances != null && copy.mFluidOutputChances.length > outputs) {
                    copy.mFluidOutputChances = Arrays.copyOf(copy.mFluidOutputChances, outputs);
                }
            }
            copy.mDuration = (int) Math.ceil(copy.mDuration * Config.simpleDistilleryDurationMultiplier);
            while (copy.mEUt > voltage && voltage > 0) {
                copy.mEUt = (copy.mEUt + 3) / 4;
                copy.mDuration *= 4;
            }
            copy.mCanBeBuffered = false;
            return copy;
        }
    }
}
