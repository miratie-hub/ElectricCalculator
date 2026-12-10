package com.example.electriccalculator.calculator;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Calculates monthly electricity bills using block (tiered) tariff rates.
 *
 * <pre>
 * Block   Units                       Rate (sen/kWh)
 * B1      1   - 200 kWh               21.8
 * B2      201 - 300 kWh               33.4
 * B3      301 - 600 kWh               51.6
 * B4      601 kWh onwards (max 1000)  54.6
 * </pre>
 *
 * BigDecimal is used internally so results such as 163.172 are exact (no floating-point drift).
 */
public final class BillCalculator {

    public static final int MIN_UNITS = 1;
    public static final int MAX_UNITS = 1000;
    public static final double MIN_REBATE_PERCENT = 0.0;
    public static final double MAX_REBATE_PERCENT = 5.0;

    private static final List<Block> BLOCKS = Collections.unmodifiableList(Arrays.asList(
            new Block(1, 1, 200, new BigDecimal("21.8")),
            new Block(2, 201, 300, new BigDecimal("33.4")),
            new Block(3, 301, 600, new BigDecimal("51.6")),
            new Block(4, 601, MAX_UNITS, new BigDecimal("54.6"))
    ));

    private static final BigDecimal HUNDRED_PERCENT = new BigDecimal("100");

    private BillCalculator() {
        // Utility class
    }

    public static boolean isValidUnits(int units) {
        return units >= MIN_UNITS && units <= MAX_UNITS;
    }

    public static boolean isValidRebate(double rebatePercent) {
        return rebatePercent >= MIN_REBATE_PERCENT && rebatePercent <= MAX_REBATE_PERCENT;
    }

    /** All tariff blocks, B1..B4. */
    public static List<Block> getBlocks() {
        return BLOCKS;
    }

    /** The highest block the given usage reaches, e.g. 467 kWh -> B3 (301-600 kWh). */
    public static Block blockFor(int units) {
        requireValidUnits(units);
        for (Block block : BLOCKS) {
            if (units <= block.getToKwh()) {
                return block;
            }
        }
        return BLOCKS.get(BLOCKS.size() - 1);
    }

    /**
     * Splits the units into tariff blocks, e.g. 250 kWh -> [200 x 21.8 sen, 50 x 33.4 sen].
     */
    public static List<BlockCharge> getBreakdown(int units) {
        requireValidUnits(units);
        List<BlockCharge> breakdown = new ArrayList<>();
        for (Block block : BLOCKS) {
            if (units < block.getFromKwh()) {
                break;
            }
            int unitsInBlock = Math.min(units, block.getToKwh()) - (block.getFromKwh() - 1);
            BigDecimal chargeRm = block.rateSen
                    .multiply(BigDecimal.valueOf(unitsInBlock))
                    .movePointLeft(2); // sen -> RM
            breakdown.add(new BlockCharge(block, unitsInBlock, chargeRm));
        }
        return Collections.unmodifiableList(breakdown);
    }

    /** Total charges in RM before rebate. */
    public static double calculateTotalCharges(int units) {
        return totalChargesExact(units).doubleValue();
    }

    /** Rebate amount in RM = total charges * rebate%. */
    public static double calculateRebateAmount(double totalCharges, double rebatePercent) {
        return rebateAmountExact(totalCharges, rebatePercent).doubleValue();
    }

    /** Final cost in RM = total charges - (total charges * rebate%). */
    public static double calculateFinalCost(double totalCharges, double rebatePercent) {
        BigDecimal total = BigDecimal.valueOf(totalCharges);
        return total.subtract(rebateAmountExact(totalCharges, rebatePercent)).doubleValue();
    }

    private static BigDecimal totalChargesExact(int units) {
        BigDecimal total = BigDecimal.ZERO;
        for (BlockCharge block : getBreakdown(units)) {
            total = total.add(block.charge);
        }
        return total;
    }

    private static BigDecimal rebateAmountExact(double totalCharges, double rebatePercent) {
        if (totalCharges < 0) {
            throw new IllegalArgumentException("Total charges cannot be negative: " + totalCharges);
        }
        requireValidRebate(rebatePercent);
        return BigDecimal.valueOf(totalCharges)
                .multiply(BigDecimal.valueOf(rebatePercent))
                .divide(HUNDRED_PERCENT, 10, RoundingMode.HALF_UP)
                .stripTrailingZeros();
    }

    private static void requireValidUnits(int units) {
        if (!isValidUnits(units)) {
            throw new IllegalArgumentException(
                    "Units must be between " + MIN_UNITS + " and " + MAX_UNITS + " kWh: " + units);
        }
    }

    private static void requireValidRebate(double rebatePercent) {
        if (!isValidRebate(rebatePercent)) {
            throw new IllegalArgumentException(
                    "Rebate must be between " + MIN_REBATE_PERCENT + "% and " + MAX_REBATE_PERCENT + "%: " + rebatePercent);
        }
    }

    /** One tariff block, e.g. B3 = 301-600 kWh at 51.6 sen/kWh. */
    public static final class Block {
        private final int number;
        private final int fromKwh;
        private final int toKwh;
        private final BigDecimal rateSen;

        Block(int number, int fromKwh, int toKwh, BigDecimal rateSen) {
            this.number = number;
            this.fromKwh = fromKwh;
            this.toKwh = toKwh;
            this.rateSen = rateSen;
        }

        /** 1..4 (B1..B4). */
        public int getNumber() {
            return number;
        }

        public int getFromKwh() {
            return fromKwh;
        }

        public int getToKwh() {
            return toKwh;
        }

        /** Rate in sen per kWh. */
        public double getRateSen() {
            return rateSen.doubleValue();
        }
    }

    /** Charge for the units that fall inside a single tariff block. */
    public static final class BlockCharge {
        private final Block block;
        private final int units;
        private final BigDecimal charge;

        BlockCharge(Block block, int units, BigDecimal charge) {
            this.block = block;
            this.units = units;
            this.charge = charge;
        }

        public Block getBlock() {
            return block;
        }

        public int getUnits() {
            return units;
        }

        /** Rate in sen per kWh. */
        public double getRateSen() {
            return block.getRateSen();
        }

        /** Charge in RM. */
        public double getCharge() {
            return charge.doubleValue();
        }
    }
}
