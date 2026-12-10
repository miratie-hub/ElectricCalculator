package com.example.electriccalculator.data;

import android.os.Bundle;

import androidx.annotation.Nullable;

import com.example.electriccalculator.calculator.BillCalculator;

/**
 * One saved bill estimate. Month is stored as an index (0 = January ... 11 = December)
 * so the list can be sorted in calendar order.
 */
public class BillRecord {

    private final long id;
    private final int month;
    private final int units;
    private final double totalCharges;
    private final double rebatePercent;
    private final double finalCost;
    private final long createdAt;

    public BillRecord(long id, int month, int units, double totalCharges,
                      double rebatePercent, double finalCost, long createdAt) {
        this.id = id;
        this.month = month;
        this.units = units;
        this.totalCharges = totalCharges;
        this.rebatePercent = rebatePercent;
        this.finalCost = finalCost;
        this.createdAt = createdAt;
    }

    /**
     * Builds a new (unsaved) record from user input, computing the outputs with {@link BillCalculator}
     * so stored totals are always consistent with the inputs.
     */
    public static BillRecord fromInput(int month, int units, double rebatePercent) {
        double total = BillCalculator.calculateTotalCharges(units);
        double finalCost = BillCalculator.calculateFinalCost(total, rebatePercent);
        return new BillRecord(0, month, units, total, rebatePercent, finalCost, System.currentTimeMillis());
    }

    /**
     * Returns an edited copy of this record (same id and creation time) with the outputs
     * recalculated from the new inputs.
     */
    public BillRecord updatedWith(int newMonth, int newUnits, double newRebatePercent) {
        BillRecord calculated = fromInput(newMonth, newUnits, newRebatePercent);
        return new BillRecord(id, newMonth, newUnits, calculated.totalCharges,
                newRebatePercent, calculated.finalCost, createdAt);
    }

    /** Packs this record into a Bundle (used to undo a delete). */
    public Bundle toBundle() {
        Bundle b = new Bundle();
        b.putLong("id", id);
        b.putInt("month", month);
        b.putInt("units", units);
        b.putDouble("total", totalCharges);
        b.putDouble("rebate", rebatePercent);
        b.putDouble("final", finalCost);
        b.putLong("created", createdAt);
        return b;
    }

    @Nullable
    public static BillRecord fromBundle(@Nullable Bundle b) {
        if (b == null || !b.containsKey("units")) {
            return null;
        }
        return new BillRecord(b.getLong("id"), b.getInt("month"), b.getInt("units"),
                b.getDouble("total"), b.getDouble("rebate"), b.getDouble("final"), b.getLong("created"));
    }

    public long getId() {
        return id;
    }

    public int getMonth() {
        return month;
    }

    public int getUnits() {
        return units;
    }

    public double getTotalCharges() {
        return totalCharges;
    }

    public double getRebatePercent() {
        return rebatePercent;
    }

    public double getRebateAmount() {
        return totalCharges - finalCost;
    }

    public double getFinalCost() {
        return finalCost;
    }

    public long getCreatedAt() {
        return createdAt;
    }
}
