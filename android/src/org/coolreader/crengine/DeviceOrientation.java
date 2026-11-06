/*
 * KnownReader - fork of CoolReader.
 * Copyright (C) 2000-2026 Vadim Lopatin (buggins) and CoolReader contributors.
 * Copyright (C) 2018-2026 Yuri Plotnikov and KnownReader contributors.
 *
 * Licensed under the GNU GPL, version 2 or (at your option) any later version.
 * License clarification and contributor permissions:
 * https://github.com/buggins/coolreader/issues/338
 * Related projects: CoolReader, coolreader-ng / crengine-ng, KOReader.
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.coolreader.crengine;

import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.ExifInterface;

/**
 * Created by abdelhady on 9/23/14.
 *
 * <p>to use this class do the following 3 steps in your activity:
 *
 * <p>define 3 sensors as member variables Sensor accelerometer; Sensor magnetometer; Sensor
 * vectorSensor; DeviceOrientation deviceOrientation;
 *
 * <p>add this to the activity's onCreate mSensorManager = (SensorManager)
 * getSystemService(SENSOR_SERVICE); accelerometer =
 * mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER); magnetometer =
 * mSensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD); deviceOrientation = new
 * DeviceOrientation();
 *
 * <p>add this to onResume mSensorManager.registerListener(deviceOrientation.getEventListener(),
 * accelerometer, SensorManager.SENSOR_DELAY_UI);
 * mSensorManager.registerListener(deviceOrientation.getEventListener(), magnetometer,
 * SensorManager.SENSOR_DELAY_UI);
 *
 * <p>add this to onPause mSensorManager.unregisterListener(deviceOrientation.getEventListener());
 *
 * <p>then, you can simply call * deviceOrientation.getOrientation() * wherever you want
 *
 * <p>another alternative to this class's approach:
 * http://stackoverflow.com/questions/11175599/how-to-measure-the-tilt-of-the-phone-in-xy-plane-using-accelerometer-in-android/15149421#15149421
 */
public class DeviceOrientation {
  public static int ORIENTATION_PORTRAIT = ExifInterface.ORIENTATION_ROTATE_90; // 6
  public static int ORIENTATION_LANDSCAPE_REVERSE = ExifInterface.ORIENTATION_ROTATE_180; // 3
  public static int ORIENTATION_LANDSCAPE = ExifInterface.ORIENTATION_NORMAL; // 1
  public static int ORIENTATION_PORTRAIT_REVERSE = ExifInterface.ORIENTATION_ROTATE_270; // 8

  int smoothness = 1;
  private float averagePitch = 0;
  private float averageRoll = 0;
  private int orientation = ORIENTATION_PORTRAIT;

  private float[] pitches;
  private float[] rolls;

  public DeviceOrientation() {
    pitches = new float[smoothness];
    rolls = new float[smoothness];
  }

  public SensorEventListener getEventListener() {
    return sensorEventListener;
  }

  public int getOrientation() {
    return orientation;
  }

  SensorEventListener sensorEventListener =
      new SensorEventListener() {
        float[] mGravity;
        float[] mGeomagnetic;

        @Override
        public void onSensorChanged(SensorEvent event) {
          if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) mGravity = event.values;
          if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) mGeomagnetic = event.values;
          if (mGravity != null && mGeomagnetic != null) {
            float R[] = new float[9];
            float I[] = new float[9];
            boolean success = SensorManager.getRotationMatrix(R, I, mGravity, mGeomagnetic);
            if (success) {
              float orientationData[] = new float[3];
              SensorManager.getOrientation(R, orientationData);
              averagePitch = addValue(orientationData[1], pitches);
              averageRoll = addValue(orientationData[2], rolls);
              orientation = calculateOrientation();
            }
          }
        }

        @Override
        public void onAccuracyChanged(Sensor sensor, int accuracy) {
          // TODO Auto-generated method stub

        }
      };

  private float addValue(float value, float[] values) {
    value = (float) Math.round((Math.toDegrees(value)));
    float average = 0;
    for (int i = 1; i < smoothness; i++) {
      values[i - 1] = values[i];
      average += values[i];
    }
    values[smoothness - 1] = value;
    average = (average + value) / smoothness;
    return average;
  }

  private int calculateOrientation() {
    // finding local orientation dip
    if (((orientation == ORIENTATION_PORTRAIT || orientation == ORIENTATION_PORTRAIT_REVERSE)
        && (averageRoll > -30 && averageRoll < 30))) {
      if (averagePitch > 0) return ORIENTATION_PORTRAIT_REVERSE;
      else return ORIENTATION_PORTRAIT;
    } else {
      // divides between all orientations
      if (Math.abs(averagePitch) >= 30) {
        if (averagePitch > 0) return ORIENTATION_PORTRAIT_REVERSE;
        else return ORIENTATION_PORTRAIT;
      } else {
        if (averageRoll > 0) {
          return ORIENTATION_LANDSCAPE_REVERSE;
        } else {
          return ORIENTATION_LANDSCAPE;
        }
      }
    }
  }
}
