package com.example.tp12;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;

import java.util.Locale;

public class BonusActivity extends AppCompatActivity implements SensorEventListener {

    private SensorManager sensorManager;
    private Sensor accelerometer;
    private Sensor magnetometer;

    // Digital Compass fields
    private float[] lastAccelerometer = new float[3];
    private float[] lastMagnetometer = new float[3];
    private boolean lastAccelerometerSet = false;
    private boolean lastMagnetometerSet = false;
    private final float[] rotationMatrix = new float[9];
    private final float[] orientation = new float[3];

    private TextView tvCompassDegree;
    private TextView tvCompassStatus;

    // Spirit Level fields
    private TextView tvLevelPitch;
    private TextView tvLevelRoll;
    private TextView tvLevelState;
    private ProgressBar progressPitch;
    private ProgressBar progressRoll;

    // Shake Detector fields
    private TextView tvShakeCount;
    private int shakeCount = 0;
    private long lastShakeTime = 0;
    private static final float SHAKE_THRESHOLD_GRAVITY = 2.5f;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bonus);

        MaterialToolbar toolbar = findViewById(R.id.toolbarBonus);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        }

        tvCompassDegree = findViewById(R.id.tvCompassDegree);
        tvCompassStatus = findViewById(R.id.tvCompassStatus);

        tvLevelPitch = findViewById(R.id.tvLevelPitch);
        tvLevelRoll = findViewById(R.id.tvLevelRoll);
        tvLevelState = findViewById(R.id.tvLevelState);
        progressPitch = findViewById(R.id.progressPitch);
        progressRoll = findViewById(R.id.progressRoll);

        tvShakeCount = findViewById(R.id.tvShakeCount);
        Button btnResetShake = findViewById(R.id.btnResetShake);
        btnResetShake.setOnClickListener(v -> {
            shakeCount = 0;
            updateShakeCountDisplay();
        });

        if (accelerometer == null) {
            tvLevelState.setText("Accelerometer missing!");
        }
        if (magnetometer == null) {
            tvCompassStatus.setText("Magnetometer missing on device!");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null) {
            if (accelerometer != null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
            }
            if (magnetometer != null) {
                sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.sensor == null) return;

        if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, lastAccelerometer, 0, event.values.length);
            lastAccelerometerSet = true;

            processSpiritLevel(event.values);
            processShakeDetector(event.values);
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, lastMagnetometer, 0, event.values.length);
            lastMagnetometerSet = true;
        }

        if (lastAccelerometerSet && lastMagnetometerSet) {
            processCompass();
        }
    }

    private void processCompass() {
        if (SensorManager.getRotationMatrix(rotationMatrix, null, lastAccelerometer, lastMagnetometer)) {
            SensorManager.getOrientation(rotationMatrix, orientation);
            float azimuthInRadians = orientation[0];
            float azimuthInDegrees = (float) Math.toDegrees(azimuthInRadians);
            if (azimuthInDegrees < 0) {
                azimuthInDegrees += 360;
            }

            String direction = getDirectionString(azimuthInDegrees);
            tvCompassDegree.setText(String.format(Locale.getDefault(), "%.1f° (%s)", azimuthInDegrees, direction));
        }
    }

    private String getDirectionString(float degrees) {
        if (degrees >= 337.5 || degrees < 22.5) return "North";
        if (degrees >= 22.5 && degrees < 67.5) return "North-East";
        if (degrees >= 67.5 && degrees < 112.5) return "East";
        if (degrees >= 112.5 && degrees < 157.5) return "South-East";
        if (degrees >= 157.5 && degrees < 202.5) return "South";
        if (degrees >= 202.5 && degrees < 247.5) return "South-West";
        if (degrees >= 247.5 && degrees < 292.5) return "West";
        if (degrees >= 292.5 && degrees < 337.5) return "North-West";
        return "N/A";
    }

    private void processSpiritLevel(float[] values) {
        float x = values[0];
        float y = values[1];
        float z = values[2];

        double pitch = Math.toDegrees(Math.atan2(x, Math.sqrt(y * y + z * z)));
        double roll = Math.toDegrees(Math.atan2(y, Math.sqrt(x * x + z * z)));

        tvLevelPitch.setText(String.format(Locale.getDefault(), "Pitch (X-axis tilt): %.1f°", pitch));
        tvLevelRoll.setText(String.format(Locale.getDefault(), "Roll (Y-axis tilt): %.1f°", roll));

        int pitchProgress = (int) Math.max(0, Math.min(180, pitch + 90));
        int rollProgress = (int) Math.max(0, Math.min(180, roll + 90));

        progressPitch.setProgress(pitchProgress);
        progressRoll.setProgress(rollProgress);

        if (Math.abs(pitch) < 3.0 && Math.abs(roll) < 3.0) {
            tvLevelState.setText("Status: Perfectly Level ✓");
            tvLevelState.setTextColor(getColor(R.color.temp_available));
        } else {
            tvLevelState.setText("Status: Tilted");
            tvLevelState.setTextColor(getColor(R.color.primary));
        }
    }

    private void processShakeDetector(float[] values) {
        float x = values[0];
        float y = values[1];
        float z = values[2];

        float gX = x / SensorManager.GRAVITY_EARTH;
        float gY = y / SensorManager.GRAVITY_EARTH;
        float gZ = z / SensorManager.GRAVITY_EARTH;

        float gForce = (float) Math.sqrt(gX * gX + gY * gY + gZ * gZ);

        if (gForce > SHAKE_THRESHOLD_GRAVITY) {
            long now = System.currentTimeMillis();
            if (lastShakeTime + 500 > now) {
                return;
            }
            lastShakeTime = now;
            shakeCount++;
            updateShakeCountDisplay();
            Toast.makeText(this, "Shake Detected!", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateShakeCountDisplay() {
        tvShakeCount.setText("Shakes Detected: " + shakeCount);
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // No action needed for compass/level accuracy changes
    }
}
