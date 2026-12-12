package com.example.tp12;

import android.content.Context;
import android.hardware.Sensor;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Filter;
import android.widget.Filterable;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SensorAdapter extends BaseAdapter implements Filterable {

    private final Context context;
    private final List<Sensor> originalList;
    private List<Sensor> filteredList;
    private final LayoutInflater inflater;

    public SensorAdapter(Context context, List<Sensor> sensorList) {
        this.context = context;
        this.originalList = sensorList;
        this.filteredList = new ArrayList<>(sensorList);
        this.inflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return filteredList.size();
    }

    @Override
    public Sensor getItem(int position) {
        return filteredList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    private static class ViewHolder {
        TextView tvName;
        TextView tvType;
        TextView tvVendor;
        TextView tvPower;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_sensor, parent, false);
            holder = new ViewHolder();
            holder.tvName = convertView.findViewById(R.id.tvSensorName);
            holder.tvType = convertView.findViewById(R.id.tvSensorType);
            holder.tvVendor = convertView.findViewById(R.id.tvSensorVendor);
            holder.tvPower = convertView.findViewById(R.id.tvSensorPower);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Sensor sensor = getItem(position);
        if (sensor != null) {
            holder.tvName.setText(sensor.getName());
            String typeName = SensorUtils.getSensorTypeName(sensor.getType());
            holder.tvType.setText(context.getString(R.string.title_sensor_list) + ": " + typeName + " (" + sensor.getType() + ")");
            holder.tvVendor.setText("Vendor: " + (sensor.getVendor().isEmpty() ? "Unknown" : sensor.getVendor()));
            holder.tvPower.setText(String.format(Locale.getDefault(), "%.3f mA", sensor.getPower()));
        }

        return convertView;
    }

    @Override
    public Filter getFilter() {
        return new Filter() {
            @Override
            protected FilterResults performFiltering(CharSequence constraint) {
                FilterResults results = new FilterResults();
                if (constraint == null || constraint.length() == 0) {
                    results.values = new ArrayList<>(originalList);
                    results.count = originalList.size();
                } else {
                    String query = constraint.toString().toLowerCase(Locale.getDefault()).trim();
                    List<Sensor> filtered = new ArrayList<>();
                    for (Sensor s : originalList) {
                        String name = s.getName().toLowerCase(Locale.getDefault());
                        String typeName = SensorUtils.getSensorTypeName(s.getType()).toLowerCase(Locale.getDefault());
                        String vendor = s.getVendor().toLowerCase(Locale.getDefault());
                        if (name.contains(query) || typeName.contains(query) || vendor.contains(query)) {
                            filtered.add(s);
                        }
                    }
                    results.values = filtered;
                    results.count = filtered.size();
                }
                return results;
            }

            @SuppressWarnings("unchecked")
            @Override
            protected void publishResults(CharSequence constraint, FilterResults results) {
                filteredList = (List<Sensor>) results.values;
                notifyDataSetChanged();
            }
        };
    }
}
