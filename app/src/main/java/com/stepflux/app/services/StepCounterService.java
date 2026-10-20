package com.stepflux.app.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.stepflux.app.MainActivity;
import com.stepflux.app.R;

/**
 * Foreground Service that keeps counting steps even when app is in background.
 * Shows a persistent notification with current step count, distance, and
 * calories.
 */
public class StepCounterService extends Service implements SensorEventListener {

    private static final String TAG = "StepFlux_Service";
    private static final String CHANNEL_ID = "stepflux_tracking";
    private static final int NOTIFICATION_ID = 1001;

    private SensorManager sensorManager;
    private Sensor stepCounterSensor;
    private Sensor stepDetectorSensor;
    private int initialSteps = -1;
    private int currentSteps = 0;

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        stepCounterSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER);
        stepDetectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        // Load saved steps for today to build notification instantly
        android.content.SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        String todayDate = sdf.format(new java.util.Date());
        String savedDate = prefs.getString("last_tracking_date", "");
        int savedSteps = 0;
        if (todayDate.equals(savedDate)) {
            savedSteps = prefs.getInt("today_accumulated_steps", 0);
        }
        currentSteps = savedSteps;

        double distanceKm = (savedSteps * 0.75) / 1000.0;
        String distanceStr = String.format(java.util.Locale.US, "%.2f", distanceKm);
        int calories = (int) (savedSteps * 0.04);
        String caloriesStr = String.valueOf(calories);

        // Build foreground notification with saved steps
        Notification notification = buildNotification(savedSteps, distanceStr, caloriesStr);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION |
                            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }

        // Register step sensor with fallback to detector
        if (stepCounterSensor != null) {
            sensorManager.registerListener(this, stepCounterSensor, SensorManager.SENSOR_DELAY_UI);
        } else if (stepDetectorSensor != null) {
            sensorManager.registerListener(this, stepDetectorSensor, SensorManager.SENSOR_DELAY_UI);
        }

        return START_STICKY;
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Step Tracking",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Tracks your steps in the background for accurate step counting");
            channel.setShowBadge(false);
            channel.enableLights(false);
            channel.enableVibration(false);

            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    /**
     * Builds a rich notification with step count, distance, and calories.
     */
    private Notification buildNotification(int steps, String distanceKm, String calories) {
        Intent notificationIntent = new Intent(this, MainActivity.class);
        notificationIntent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String contentText = steps + " steps · " + distanceKm + " km · " + calories + " cal";
        String bigText = "👟 Steps: " + steps +
                "\n📏 Distance: " + distanceKm + " km" +
                "\n🔥 Calories: " + calories + " kcal" +
                "\n\nStepFlux is tracking your activity in the background.";

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("StepFlux Active")
                .setContentText(contentText)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(bigText))
                .setSmallIcon(R.drawable.ic_step_notification)
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setProgress(10000, steps, false)
                .setColor(0xFFFF4444) // Red color for progress bar and notification accent
                .build();
    }

    private void updateNotification(int steps) {
        // Calculate estimated distance (avg stride = 0.75m)
        double distanceKm = (steps * 0.75) / 1000.0;
        String distanceStr = String.format("%.2f", distanceKm);

        // Calculate estimated calories (0.04 kcal per step)
        int calories = (int) (steps * 0.04);
        String caloriesStr = String.valueOf(calories);

        Notification notification = buildNotification(steps, distanceStr, caloriesStr);

        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, notification);
        }
    }

    private int getTodaySteps(int totalStepsSinceBoot) {
        android.content.SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);

        // Format current date: YYYY-MM-DD
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        String todayDate = sdf.format(new java.util.Date());

        String savedDate = prefs.getString("last_tracking_date", "");
        int stepsAtStartOfDay = prefs.getInt("steps_at_start_of_day", -1);
        int todayAccumulatedSteps = prefs.getInt("today_accumulated_steps", 0);

        if (!todayDate.equals(savedDate)) {
            // New day! Reset start-of-day reference
            stepsAtStartOfDay = totalStepsSinceBoot;
            todayAccumulatedSteps = 0;

            prefs.edit()
                    .putString("last_tracking_date", todayDate)
                    .putInt("steps_at_start_of_day", stepsAtStartOfDay)
                    .putInt("today_accumulated_steps", 0)
                    .apply();
        } else {
            if (stepsAtStartOfDay == -1) {
                stepsAtStartOfDay = totalStepsSinceBoot;
                prefs.edit().putInt("steps_at_start_of_day", stepsAtStartOfDay).apply();
            } else if (totalStepsSinceBoot < stepsAtStartOfDay) {
                // Device rebooted!
                stepsAtStartOfDay = totalStepsSinceBoot - todayAccumulatedSteps;
                if (stepsAtStartOfDay < 0)
                    stepsAtStartOfDay = 0;
                prefs.edit().putInt("steps_at_start_of_day", stepsAtStartOfDay).apply();
            }
        }

        int todaySteps = totalStepsSinceBoot - stepsAtStartOfDay;
        if (todaySteps < 0)
            todaySteps = 0;

        if (todaySteps > todayAccumulatedSteps) {
            todayAccumulatedSteps = todaySteps;
            prefs.edit().putInt("today_accumulated_steps", todayAccumulatedSteps).apply();
        }

        return todayAccumulatedSteps;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_STEP_COUNTER) {
            int totalSteps = (int) event.values[0];
            currentSteps = getTodaySteps(totalSteps);
            updateNotification(currentSteps);
        } else if (event.sensor.getType() == Sensor.TYPE_STEP_DETECTOR) {
            android.content.SharedPreferences prefs = getSharedPreferences("StepFluxPrefs", MODE_PRIVATE);
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
            String todayDate = sdf.format(new java.util.Date());
            String savedDate = prefs.getString("last_tracking_date", "");

            int todayAccumulatedSteps = prefs.getInt("today_accumulated_steps", 0);
            if (!todayDate.equals(savedDate)) {
                todayAccumulatedSteps = 0;
                prefs.edit().putString("last_tracking_date", todayDate).apply();
            }

            todayAccumulatedSteps++;
            prefs.edit().putInt("today_accumulated_steps", todayAccumulatedSteps).apply();

            currentSteps = todayAccumulatedSteps;
            updateNotification(currentSteps);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        sensorManager.unregisterListener(this);
        super.onDestroy();
    }
}
