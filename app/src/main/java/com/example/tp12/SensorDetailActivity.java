package com.example.tp12;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.List;
import java.util.Locale;

public class SensorDetailActivity extends AppCompatActivity implements SensorEventListener {

    public static final String EXTRA_SENSOR_TYPE = "extra_sensor_type";
    public static final String EXTRA_SENSOR_NAME = "extra_sensor_name";

    private SensorManager sensorManager;
    private Sensor targetSensor;

    private TextView tvDetailName;
    private TextView tvDetailType;
    private TextView tvDetailVendor;
    private TextView tvDetailVersion;
    private TextView tvDetailPower;
    private TextView tvDetailMaxRange;
    private TextView tvDetailResolution;
    private TextView tvDetailMinDelay;
    private TextView tvDetailStatusBadge;
    private TextView tvDetailAccuracy;
    private TextView tvDetailUnit;

    private TextView tvValueX;
    private TextView tvValueY;
    private TextView tvValueZ;
    private TextView tvValueExtra;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sensor_detail);

        MaterialToolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

        tvDetailName = findViewById(R.id.tvDetailName);
        tvDetailType = findViewById(R.id.tvDetailType);
        tvDetailVendor = findViewById(R.id.tvDetailVendor);
        tvDetailVersion = findViewById(R.id.tvDetailVersion);
        tvDetailPower = findViewById(R.id.tvDetailPower);
        tvDetailMaxRange = findViewById(R.id.tvDetailMaxRange);
        tvDetailResolution = findViewById(R.id.tvDetailResolution);
        tvDetailMinDelay = findViewById(R.id.tvDetailMinDelay);
        tvDetailStatusBadge = findViewById(R.id.tvDetailStatusBadge);
        tvDetailAccuracy = findViewById(R.id.tvDetailAccuracy);
        tvDetailUnit = findViewById(R.id.tvDetailUnit);

        tvValueX = findViewById(R.id.tvValueX);
        tvValueY = findViewById(R.id.tvValueY);
        tvValueZ = findViewById(R.id.tvValueZ);
        tvValueExtra = findViewById(R.id.tvValueExtra);

        int sensorType = getIntent().getIntExtra(EXTRA_SENSOR_TYPE, -1);
        String sensorName = getIntent().getStringExtra(EXTRA_SENSOR_NAME);

        if (sensorManager != null) {
            List<Sensor> sensors = sensorManager.getSensorList(Sensor.TYPE_ALL);
            for (Sensor s : sensors) {
                if (s.getType() == sensorType && (sensorName == null || s.getName().equals(sensorName))) {
                    targetSensor = s;
                    break;
                }
            }
        }

        if (targetSensor != null) {
            populateSensorData(targetSensor);
        } else {
            Toast.makeText(this, "Sensor not found on this device", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void populateSensorData(Sensor sensor) {
        String typeName = SensorUtils.getSensorTypeName(sensor.getType());
        tvDetailName.setText(sensor.getName());
        tvDetailType.setText("Type: " + typeName + " (" + sensor.getType() + ")");
        tvDetailVendor.setText(sensor.getVendor().isEmpty() ? "Unknown" : sensor.getVendor());
        tvDetailVersion.setText(String.valueOf(sensor.getVersion()));
        tvDetailPower.setText(String.format(Locale.getDefault(), "%.3f mA", sensor.getPower()));
        tvDetailMaxRange.setText(String.format(Locale.getDefault(), "%.3f", sensor.getMaximumRange()));
        tvDetailResolution.setText(String.format(Locale.getDefault(), "%.6f", sensor.getResolution()));
        tvDetailMinDelay.setText(sensor.getMinDelay() + " μs");

        String unit = SensorUtils.getSensorUnit(sensor.getType());
        tvDetailUnit.setText(unit.isEmpty() ? "Unit: N/A" : "Unit: " + unit);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(sensor.getName());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null && targetSensor != null) {
            boolean registered = sensorManager.registerListener(this, targetSensor, SensorManager.SENSOR_DELAY_UI);
            if (registered) {
                tvDetailStatusBadge.setText("Active / Listening");
                tvDetailStatusBadge.setBackgroundColor(getColor(R.color.temp_available));
            } else {
                tvDetailStatusBadge.setText("Unavailable / Error");
                tvDetailStatusBadge.setBackgroundColor(getColor(R.color.temp_unavailable));
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
            tvDetailStatusBadge.setText("Paused (Battery Saver)");
            tvDetailStatusBadge.setBackgroundColor(getColor(R.color.text_secondary));
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length == 0) return;

        float[] values = event.values;
        String unit = SensorUtils.getSensorUnit(targetSensor.getType());
        String unitSuffix = unit.isEmpty() ? "" : " " + unit;

        if (values.length >= 1) {
            tvValueX.setText(String.format(Locale.getDefault(), "Value [0] / X: %.3f%s", values[0], unitSuffix));
            tvValueX.setVisibility(View.VISIBLE);
        } else {
            tvValueX.setVisibility(View.GONE);
        }

        if (values.length >= 2) {
            tvValueY.setText(String.format(Locale.getDefault(), "Value [1] / Y: %.3f%s", values[1], unitSuffix));
            tvValueY.setVisibility(View.VISIBLE);
        } else {
            tvValueY.setVisibility(View.GONE);
        }

        if (values.length >= 3) {
            tvValueZ.setText(String.format(Locale.getDefault(), "Value [2] / Z: %.3f%s", values[2], unitSuffix));
            tvValueZ.setVisibility(View.VISIBLE);
        } else {
            tvValueZ.setVisibility(View.GONE);
        }

        if (values.length > 3) {
            StringBuilder extra = new StringBuilder("Additional values: ");
            for (int i = 3; i < values.length; i++) {
                extra.append(String.format(Locale.getDefault(), "[%d]: %.3f ", i, values[i]));
            }
            tvValueExtra.setText(extra.toString());
            tvValueExtra.setVisibility(View.VISIBLE);
        } else {
            tvValueExtra.setVisibility(View.GONE);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        String accuracyText = SensorUtils.getAccuracyName(accuracy);
        tvDetailAccuracy.setText("Accuracy: " + accuracyText);
    }
}
