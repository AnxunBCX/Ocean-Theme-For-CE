package dev.hmclce.oceantheme;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;

import static dev.hmclce.oceantheme.OceanDontClickController.Effect.FLASH_COLORS;
import static dev.hmclce.oceantheme.OceanDontClickController.Effect.MIRROR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class OceanDontClickControllerTest {
    @Test
    void selectsTheExtendedWarningOnlyForFlashingPlans() {
        OceanDontClickController controller = new OceanDontClickController();

        assertEquals(OceanDontClickController.SHORT_WARNING,
                controller.warningFor(OceanDontClickController.EffectPlan.of(MIRROR)));
        assertEquals(OceanDontClickController.FLASH_WARNING,
                controller.warningFor(OceanDontClickController.EffectPlan.of(FLASH_COLORS)));
    }

    @Test
    void effectPlanDefensivelyCopiesInputAndOutput() {
        EnumSet<OceanDontClickController.Effect> source = EnumSet.of(MIRROR);
        OceanDontClickController.EffectPlan plan =
                new OceanDontClickController.EffectPlan(source);
        source.add(FLASH_COLORS);

        assertFalse(plan.effects().contains(FLASH_COLORS));

        EnumSet<OceanDontClickController.Effect> exposed = plan.effects();
        exposed.add(FLASH_COLORS);

        assertFalse(plan.effects().contains(FLASH_COLORS));
        assertTrue(plan.effects().contains(MIRROR));
    }

    @Test
    void emptyPlanKeepsARecoverableEffect() {
        OceanDontClickController.EffectPlan plan = new OceanDontClickController.EffectPlan(
                EnumSet.noneOf(OceanDontClickController.Effect.class));

        assertFalse(plan.effects().isEmpty());
    }
}
