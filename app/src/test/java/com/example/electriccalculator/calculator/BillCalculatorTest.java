package com.example.electriccalculator.calculator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

/** Verifies the calculator against the sample calculations in the assignment brief. */
public class BillCalculatorTest {

    private static final double DELTA = 1e-9;

    // ---- Sample calculations from the brief ----

    @Test
    public void sample_150kWh_firstBlockOnly() {
        // 150 * 0.218 = 32.70
        assertEquals(32.7, BillCalculator.calculateTotalCharges(150), DELTA);
    }

    @Test
    public void sample_250kWh_twoBlocks() {
        // 200 * 0.218 + 50 * 0.334 = 43.6 + 16.7
        assertEquals(60.3, BillCalculator.calculateTotalCharges(250), DELTA);
    }

    @Test
    public void sample_467kWh_threeBlocks() {
        // 43.6 + 33.4 + 167 * 0.516
        assertEquals(163.172, BillCalculator.calculateTotalCharges(467), DELTA);
    }

    @Test
    public void sample_551kWh_threeBlocks() {
        // 43.6 + 33.4 + 251 * 0.516
        assertEquals(206.516, BillCalculator.calculateTotalCharges(551), DELTA);
    }

    @Test
    public void sample_115kWh_firstBlockOnly() {
        assertEquals(25.07, BillCalculator.calculateTotalCharges(115), DELTA);
    }

    @Test
    public void sample_rebate_5percentOf32() {
        // RM32 - (32 * 0.05) = RM30.40
        assertEquals(30.4, BillCalculator.calculateFinalCost(32, 5), DELTA);
        assertEquals("RM 30.40", MoneyFormat.rm(BillCalculator.calculateFinalCost(32, 5)));
    }

    // ---- Block boundaries ----

    @Test
    public void boundaries() {
        assertEquals(0.218, BillCalculator.calculateTotalCharges(1), DELTA);
        assertEquals(43.6, BillCalculator.calculateTotalCharges(200), DELTA);
        assertEquals(43.6 + 0.334, BillCalculator.calculateTotalCharges(201), DELTA);
        assertEquals(77.0, BillCalculator.calculateTotalCharges(300), DELTA);
        assertEquals(77.0 + 154.8, BillCalculator.calculateTotalCharges(600), DELTA);
        assertEquals(231.8 + 0.546, BillCalculator.calculateTotalCharges(601), DELTA);
        // 43.6 + 33.4 + 154.8 + 400 * 0.546
        assertEquals(450.2, BillCalculator.calculateTotalCharges(1000), DELTA);
    }

    @Test
    public void breakdown_467kWh() {
        List<BillCalculator.BlockCharge> b = BillCalculator.getBreakdown(467);
        assertEquals(3, b.size());
        assertEquals(200, b.get(0).getUnits());
        assertEquals(100, b.get(1).getUnits());
        assertEquals(167, b.get(2).getUnits());
        assertEquals(51.6, b.get(2).getRateSen(), DELTA);
        assertEquals(86.172, b.get(2).getCharge(), DELTA);
    }

    // ---- Rebate ----

    @Test
    public void rebate_zeroAndFractional() {
        assertEquals(60.3, BillCalculator.calculateFinalCost(60.3, 0), DELTA);
        assertEquals(1.5075, BillCalculator.calculateRebateAmount(60.3, 2.5), DELTA);
        assertEquals(58.7925, BillCalculator.calculateFinalCost(60.3, 2.5), DELTA);
    }

    // ---- Validation ----

    @Test
    public void validation() {
        assertFalse(BillCalculator.isValidUnits(0));
        assertTrue(BillCalculator.isValidUnits(1));
        assertTrue(BillCalculator.isValidUnits(1000));
        assertFalse(BillCalculator.isValidUnits(1001));
        assertTrue(BillCalculator.isValidRebate(0));
        assertTrue(BillCalculator.isValidRebate(5));
        assertFalse(BillCalculator.isValidRebate(-0.1));
        assertFalse(BillCalculator.isValidRebate(5.1));
    }

    @Test(expected = IllegalArgumentException.class)
    public void unitsAboveMax_throws() {
        BillCalculator.calculateTotalCharges(1001);
    }

    @Test(expected = IllegalArgumentException.class)
    public void unitsBelowMin_throws() {
        BillCalculator.calculateTotalCharges(0);
    }

    @Test(expected = IllegalArgumentException.class)
    public void rebateAboveMax_throws() {
        BillCalculator.calculateFinalCost(100, 6);
    }

    // ---- Tariff blocks (live notice on the units step) ----

    @Test
    public void blockFor_returnsHighestBlockReached() {
        assertEquals(1, BillCalculator.blockFor(1).getNumber());
        assertEquals(1, BillCalculator.blockFor(200).getNumber());
        assertEquals(2, BillCalculator.blockFor(201).getNumber());
        assertEquals(3, BillCalculator.blockFor(467).getNumber());
        assertEquals(4, BillCalculator.blockFor(601).getNumber());
        assertEquals(4, BillCalculator.blockFor(1000).getNumber());
    }

    @Test
    public void breakdown_sumsToTotal() {
        double sum = 0;
        for (BillCalculator.BlockCharge c : BillCalculator.getBreakdown(551)) {
            sum += c.getCharge();
        }
        assertEquals(BillCalculator.calculateTotalCharges(551), sum, 0.0001);
        assertEquals(3, BillCalculator.getBreakdown(551).size());
    }

    // ---- Formatting ----

    @Test
    public void formatting() {
        assertEquals("RM 163.17", MoneyFormat.rm(163.172));
        assertEquals("RM 1,234.50", MoneyFormat.rm(1234.5));
        assertEquals("5%", MoneyFormat.percent(5));
        assertEquals("2.5%", MoneyFormat.percent(2.5));
    }
}
