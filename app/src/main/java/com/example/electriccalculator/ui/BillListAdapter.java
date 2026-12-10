package com.example.electriccalculator.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.example.electriccalculator.R;
import com.example.electriccalculator.calculator.MoneyFormat;
import com.example.electriccalculator.data.BillRecord;

import java.util.List;

/** ListView adapter showing only Month and Final cost for each saved bill. */
public class BillListAdapter extends ArrayAdapter<BillRecord> {

    public BillListAdapter(@NonNull Context context, @NonNull List<BillRecord> records) {
        super(context, 0, records);
    }

    @Override
    public long getItemId(int position) {
        BillRecord r = getItem(position);
        return r != null ? r.getId() : -1;
    }

    @Override
    public boolean hasStableIds() {
        return true;
    }

    @NonNull
    @Override
    public View getView(int position, View convertView, @NonNull ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_bill, parent, false);
            holder = new ViewHolder(convertView);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }
        BillRecord r = getItem(position);
        if (r != null) {
            Context c = getContext();
            String month = UiUtils.monthName(c, r.getMonth());
            String cost = MoneyFormat.rm(r.getFinalCost());
            holder.badge.setText(UiUtils.monthShort(c, r.getMonth()));
            holder.month.setText(month);
            holder.finalCost.setText(cost);
            convertView.setContentDescription(c.getString(R.string.history_item_desc, month, cost));
        }
        return convertView;
    }

    private static final class ViewHolder {
        final TextView badge;
        final TextView month;
        final TextView finalCost;

        ViewHolder(View row) {
            badge = row.findViewById(R.id.tv_item_badge);
            month = row.findViewById(R.id.tv_item_month);
            finalCost = row.findViewById(R.id.tv_item_final_cost);
        }
    }
}
