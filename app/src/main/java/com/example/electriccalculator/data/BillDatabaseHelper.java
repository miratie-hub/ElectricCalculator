package com.example.electriccalculator.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Local (offline) SQLite database storing every bill estimate: all inputs and outputs. */
public class BillDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "electric_bills.db";
    private static final int DATABASE_VERSION = 1;

    static final String TABLE_BILLS = "bills";
    static final String COL_ID = "_id";
    static final String COL_MONTH = "month";
    static final String COL_UNITS = "units";
    static final String COL_TOTAL_CHARGES = "total_charges";
    static final String COL_REBATE_PERCENT = "rebate_percent";
    static final String COL_FINAL_COST = "final_cost";
    static final String COL_CREATED_AT = "created_at";

    private static final String SQL_CREATE_BILLS =
            "CREATE TABLE " + TABLE_BILLS + " ("
                    + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                    + COL_MONTH + " INTEGER NOT NULL, "
                    + COL_UNITS + " INTEGER NOT NULL, "
                    + COL_TOTAL_CHARGES + " REAL NOT NULL, "
                    + COL_REBATE_PERCENT + " REAL NOT NULL, "
                    + COL_FINAL_COST + " REAL NOT NULL, "
                    + COL_CREATED_AT + " INTEGER NOT NULL)";

    private static final String[] ALL_COLUMNS = {
            COL_ID, COL_MONTH, COL_UNITS, COL_TOTAL_CHARGES,
            COL_REBATE_PERCENT, COL_FINAL_COST, COL_CREATED_AT
    };

    /** Calendar order (Jan..Dec), oldest entry first within the same month. */
    private static final String ORDER_BY_MONTH = COL_MONTH + " ASC, " + COL_ID + " ASC";

    private static volatile BillDatabaseHelper instance;

    public static BillDatabaseHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (BillDatabaseHelper.class) {
                if (instance == null) {
                    instance = new BillDatabaseHelper(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private BillDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(SQL_CREATE_BILLS);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BILLS);
        onCreate(db);
    }

    // ---- Create ----

    /** Inserts the record and returns its new id, or -1 on failure. */
    public long insert(BillRecord record) {
        return getWritableDatabase().insert(TABLE_BILLS, null, toContentValues(record));
    }

    // ---- Read ----

    public List<BillRecord> getAll() {
        List<BillRecord> records = new ArrayList<>();
        try (Cursor c = getReadableDatabase().query(
                TABLE_BILLS, ALL_COLUMNS, null, null, null, null, ORDER_BY_MONTH)) {
            while (c.moveToNext()) {
                records.add(fromCursor(c));
            }
        }
        return records;
    }

    @Nullable
    public BillRecord getById(long id) {
        try (Cursor c = getReadableDatabase().query(
                TABLE_BILLS, ALL_COLUMNS, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null)) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    /** Returns the first saved record for the month (0-11), or null if none. */
    @Nullable
    public BillRecord findByMonth(int month) {
        try (Cursor c = getReadableDatabase().query(
                TABLE_BILLS, ALL_COLUMNS, COL_MONTH + " = ?",
                new String[]{String.valueOf(month)}, null, null, ORDER_BY_MONTH, "1")) {
            return c.moveToFirst() ? fromCursor(c) : null;
        }
    }

    // ---- Update ----

    /** Updates the record with the same id. Returns true if a row was changed. */
    public boolean update(BillRecord record) {
        return getWritableDatabase().update(
                TABLE_BILLS, toContentValues(record), COL_ID + " = ?",
                new String[]{String.valueOf(record.getId())}) > 0;
    }

    // ---- Delete ----

    /** Deletes the record. Returns true if a row was removed. */
    public boolean delete(long id) {
        return getWritableDatabase().delete(
                TABLE_BILLS, COL_ID + " = ?", new String[]{String.valueOf(id)}) > 0;
    }

    // ---- Mapping ----

    private static ContentValues toContentValues(BillRecord r) {
        ContentValues v = new ContentValues();
        v.put(COL_MONTH, r.getMonth());
        v.put(COL_UNITS, r.getUnits());
        v.put(COL_TOTAL_CHARGES, r.getTotalCharges());
        v.put(COL_REBATE_PERCENT, r.getRebatePercent());
        v.put(COL_FINAL_COST, r.getFinalCost());
        v.put(COL_CREATED_AT, r.getCreatedAt());
        return v;
    }

    private static BillRecord fromCursor(Cursor c) {
        return new BillRecord(
                c.getLong(c.getColumnIndexOrThrow(COL_ID)),
                c.getInt(c.getColumnIndexOrThrow(COL_MONTH)),
                c.getInt(c.getColumnIndexOrThrow(COL_UNITS)),
                c.getDouble(c.getColumnIndexOrThrow(COL_TOTAL_CHARGES)),
                c.getDouble(c.getColumnIndexOrThrow(COL_REBATE_PERCENT)),
                c.getDouble(c.getColumnIndexOrThrow(COL_FINAL_COST)),
                c.getLong(c.getColumnIndexOrThrow(COL_CREATED_AT)));
    }
}
