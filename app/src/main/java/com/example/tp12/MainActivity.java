package com.example.tp12;

import android.content.Context;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor tempSensor;
    private SensorAdapter adapter;
    private List<Sensor> sensorList;

    private TextView tvTempStatus;
    private TextView tvTempBadge;
    private TextView tvSensorCount;
    private EditText etSearch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvTempStatus = findViewById(R.id.tvTempStatus);
        tvTempBadge = findViewById(R.id.tvTempBadge);
        tvSensorCount = findViewById(R.id.tvSensorCount);
        etSearch = findViewById(R.id.etSearch);
        NonScrollListView listView = findViewById(R.id.sensorListView);
        Button btnOpenBonus = findViewById(R.id.btnOpenBonus);

        btnOpenBonus.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, BonusActivity.class);
            startActivity(intent);
        });

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        if (sensorManager != null) {
            // Part A — List all sensors
            sensorList = sensorManager.getSensorList(Sensor.TYPE_ALL);
            tvSensorCount.setText(sensorList.size() + " sensors found");

            adapter = new SensorAdapter(this, sensorList);
            listView.setAdapter(adapter);

            // Part B — When user selects a sensor, launch detail activity
            listView.setOnItemClickListener((parent, view, position, id) -> {
                Sensor selectedSensor = adapter.getItem(position);
                if (selectedSensor != null) {
                    Intent intent = new Intent(MainActivity.this, SensorDetailActivity.class);
                    intent.putExtra(SensorDetailActivity.EXTRA_SENSOR_TYPE, selectedSensor.getType());
                    intent.putExtra(SensorDetailActivity.EXTRA_SENSOR_NAME, selectedSensor.getName());
                    startActivity(intent);
                }
            });

            // Part B Requirement 2: Check ambient temperature sensor
            tempSensor = sensorManager.getDefaultSensor(Sensor.TYPE_AMBIENT_TEMPERATURE);
            if (tempSensor == null) {
                // Fallback to legacy temperature sensor type if present
                tempSensor = sensorManager.getDefaultSensor(Sensor.TYPE_TEMPERATURE);
            }

            if (tempSensor == null) {
                tvTempStatus.setText(R.string.temp_not_available);
                tvTempStatus.setTextColor(getColor(R.color.temp_unavailable));
                tvTempBadge.setText("Unavailable");
                tvTempBadge.setBackgroundColor(getColor(R.color.temp_unavailable));
            } else {
                tvTempStatus.setText("Ambient Temperature Sensor Available (" + tempSensor.getName() + "). Reading live temperature...");
                tvTempStatus.setTextColor(getColor(R.color.text_primary));
                tvTempBadge.setText("Active");
                tvTempBadge.setBackgroundColor(getColor(R.color.temp_available));
            }
        }

        // Setup real-time search filtering
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (adapter != null) {
                    adapter.getFilter().filter(s);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    // Part B Requirement 3: Lifecycle Management (register in onResume, unregister in onPause)
    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && tempSensor != null) {
            sensorManager.registerListener(this, tempSensor, SensorManager.SENSOR_DELAY_UI);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null && tempSensor != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event != null && event.values != null && event.values.length > 0) {
            float temperature = event.values[0];
            tvTempStatus.setText(String.format(Locale.getDefault(), getString(R.string.temp_available_format), temperature));
            tvTempStatus.setTextColor(getColor(R.color.temp_available));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not needed for temperature listener
    }
}
