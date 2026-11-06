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
package org.coolreader;

import static android.os.Build.VERSION.SDK_INT;
import static android.os.Build.VERSION_CODES.JELLY_BEAN_MR1;
import static android.os.Build.VERSION_CODES.KITKAT;
import static android.os.Build.VERSION_CODES.M;
import static android.os.Build.VERSION_CODES.N;

import android.Manifest;
import android.annotation.TargetApi;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import android.text.TextUtils;
import androidx.annotation.DrawableRes;
import androidx.core.app.ActivityCompat;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.Services;
import org.coolreader.utils.FileUtils;
import org.coolreader.utils.SingletonUsbOtg;
import org.coolreader.utils.StorageDirectory;

/**
 * Storage volumes, document URIs and the runtime permission flow for external storage and phone
 * state.
 *
 * <p>Phase B6 of the refactoring; CoolReader keeps thin delegates for the public entry points
 * (getStorageDirectories(), onRequestPermissionsResult()) and hands the permission results to the
 * controller after checking the notification permission.
 */
public class StorageAccessController {

  private static final Logger log = L.create("cr");

  private static final int REQUEST_CODE_STORAGE_PERM = 1;
  private static final int REQUEST_CODE_READ_PHONE_STATE_PERM = 2;

  private final CoolReader cr;

  private boolean hasStoragePermissions = false; // check all files storage permissions

  public StorageAccessController(CoolReader cr) {
    this.cr = cr;
  }

  @TargetApi(N)
  private synchronized ArrayList<StorageDirectory> getStorageDirectoriesNew() {
    // Final set of paths
    ArrayList<StorageDirectory> volumes = new ArrayList<>();
    StorageManager sm = cr.getSystemService(StorageManager.class);
    for (StorageVolume volume : sm.getStorageVolumes()) {
      if (!volume.getState().equalsIgnoreCase(Environment.MEDIA_MOUNTED)
          && !volume.getState().equalsIgnoreCase(Environment.MEDIA_MOUNTED_READ_ONLY)) {
        continue;
      }
      File path = FileUtils.getVolumeDirectory(volume);
      String name = volume.getDescription(cr);
      if (FileUtils.INTERNAL_SHARED_STORAGE.equalsIgnoreCase(name)) {
        name = cr.getString(R.string.storage_internal);
      }
      int dirType;
      if (!volume.isRemovable()) {
        dirType = StorageDirectory.STORAGE_INTERNAL; // R.drawable.ic_phone_android_white_24dp;
      } else {
        // HACK: There is no reliable way to distinguish USB and SD external storage
        // However it is often enough to check for "USB" String
        if (name.toUpperCase().contains("USB") || path.getPath().toUpperCase().contains("USB")) {
          dirType = StorageDirectory.STORAGE_USB_CARD; // icon = R.drawable.ic_usb_white_24dp;
        } else {
          dirType = StorageDirectory.STORAGE_SD_CARD; // icon = R.drawable.ic_sd_storage_white_24dp;
        }
      }
      volumes.add(new StorageDirectory(path.getPath(), name, dirType));
    }
    return volumes;
  }

  private synchronized ArrayList<StorageDirectory> getStorageDirectoriesLegacy() {
    List<String> rv = new ArrayList<>();
    // Primary physical SD-CARD (not emulated)
    final String rawExternalStorage = System.getenv("EXTERNAL_STORAGE");
    // All Secondary SD-CARDs (all exclude primary) separated by ":"
    final String rawSecondaryStoragesStr = System.getenv("SECONDARY_STORAGE");
    // Primary emulated SD-CARD
    final String rawEmulatedStorageTarget = System.getenv("EMULATED_STORAGE_TARGET");
    if (TextUtils.isEmpty(rawEmulatedStorageTarget)) {
      // Device has physical external storage; use plain paths.
      if (TextUtils.isEmpty(rawExternalStorage)) {
        // EXTERNAL_STORAGE undefined; falling back to default.
        // Check for actual existence of the directory before adding to list
        if (new File(FileUtils.DEFAULT_FALLBACK_STORAGE_PATH).exists()) {
          rv.add(FileUtils.DEFAULT_FALLBACK_STORAGE_PATH);
        } else {
          // We know nothing else, use Environment's fallback
          rv.add(Environment.getExternalStorageDirectory().getAbsolutePath());
        }
      } else {
        rv.add(rawExternalStorage);
      }
    } else {
      // Device has emulated storage; external storage paths should have
      // userId burned into them.
      final String rawUserId;
      if (SDK_INT < JELLY_BEAN_MR1) {
        rawUserId = "";
      } else {
        final String path = Environment.getExternalStorageDirectory().getAbsolutePath();
        final String[] folders = FileUtils.DIR_SEPARATOR.split(path);
        final String lastFolder = folders[folders.length - 1];
        boolean isDigit = false;
        try {
          Integer.valueOf(lastFolder);
          isDigit = true;
        } catch (NumberFormatException ignored) {
        }
        rawUserId = isDigit ? lastFolder : "";
      }
      // /storage/emulated/0[1,2,...]
      if (TextUtils.isEmpty(rawUserId)) {
        rv.add(rawEmulatedStorageTarget);
      } else {
        rv.add(rawEmulatedStorageTarget + File.separator + rawUserId);
      }
    }
    // Add all secondary storages
    if (!TextUtils.isEmpty(rawSecondaryStoragesStr)) {
      // All Secondary SD-CARDs splited into array
      final String[] rawSecondaryStorages = rawSecondaryStoragesStr.split(File.pathSeparator);
      Collections.addAll(rv, rawSecondaryStorages);
    }
    if (SDK_INT >= M && checkStoragePermission()) rv.clear();
    if (SDK_INT >= KITKAT) {
      String strings[] = FileUtils.getExtSdCardPathsForActivity(cr);
      for (String s : strings) {
        File f = new File(s);
        if (!rv.contains(s) && FileUtils.canListFiles(f)) rv.add(s);
      }
    }
    File usb = FileUtils.getUsbDrive();
    if (usb != null && !rv.contains(usb.getPath())) rv.add(usb.getPath());

    if (SDK_INT >= KITKAT) {
      if (SingletonUsbOtg.getInstance().isDeviceConnected()) {
        rv.add(FileInfo.OTG_DIR_PREFIX + "/");
      }
    }

    // Assign a label and icon to each directory
    ArrayList<StorageDirectory> volumes = new ArrayList<>();
    for (String file : rv) {
      File f = new File(file);
      @DrawableRes int icon;

      if ("/storage/emulated/legacy".equals(file)
          || "/storage/emulated/0".equals(file)
          || "/mnt/sdcard".equals(file)) {
        icon = StorageDirectory.STORAGE_INTERNAL;
      } else if ("/storage/sdcard1".equals(file)) {
        icon = StorageDirectory.STORAGE_SD_CARD;
      } else if ("/".equals(file)) {
        icon = StorageDirectory.ROOT;
      } else {
        icon = StorageDirectory.NOT_KNOWN;
      }

      int deviceDescription = FileUtils.getDeviceDescriptionLegacy(f);
      String name = FileUtils.getNameForDeviceDescription(cr, f, deviceDescription);

      volumes.add(new StorageDirectory(file, name, icon));
    }

    return volumes;
  }

  public synchronized ArrayList<StorageDirectory> getStorageDirectories() {
    ArrayList<StorageDirectory> volumes;
    if (SDK_INT >= N) {
      volumes = getStorageDirectoriesNew();
    } else {
      volumes = getStorageDirectoriesLegacy();
    }
    // I think this is not needed
    //		if (isRootExplorer()) {
    //			volumes.add(
    //					new StorageDirectory(
    //							"/",
    //							getResources().getString(R.string.root_directory),
    //							StorageDirectory.ROOT));
    //		}
    return volumes;
  }

  public String filePathFromUri(Uri uri) {
    if (null == uri) return null;
    String filePath = null;
    String scheme = uri.getScheme();
    String host = uri.getHost();
    if ("file".equals(scheme)) {
      filePath = uri.getPath();
      // patch for opening of books from ReLaunch (under Nook Simple Touch)
      if (null != filePath) {
        if (filePath.contains("%2F")) filePath = filePath.replace("%2F", "/");
      }
    } else if (("content".equals(scheme))
        || ("coolreader".equals(scheme))
        || ("knownreader".equals(scheme))) {
      if (uri.getEncodedPath().contains("%00")) filePath = uri.getEncodedPath();
      else filePath = uri.getPath();
      if (null != filePath) {
        // parse uri from system filemanager
        if (filePath.contains("%00")) {
          // splitter between archive file name and inner file.
          filePath = filePath.replace("%00", "@/");
          filePath = Uri.decode(filePath);
        }
        if ("com.android.externalstorage.documents".equals(host)) {
          // application "Files" by Google, package="com.android.externalstorage.documents"
          if (filePath.matches("^/document/.*:.*$")) {
            // decode special uri form: /document/primary:<somebody>
            //                          /document/XXXX-XXXX:<somebody>
            String shortcut = filePath.replaceFirst("^/document/(.*):.*$", "$1");
            String mountRoot = Engine.getMountRootByShortcut(shortcut);
            if (mountRoot != null) {
              filePath = filePath.replaceFirst("^/document/.*:(.*)$", mountRoot + "/$1");
            }
          }
        } else if ("com.google.android.apps.nbu.files.provider".equals(host)) {
          // application "Files" by Google, package="com.google.android.apps.nbu.files"
          if (filePath.startsWith("/1////")) {
            // skip "/1///"
            filePath = filePath.substring(5);
            filePath = Uri.decode(filePath);
          } else if (filePath.startsWith("/1/file:///")) {
            // skip "/1/file://"
            filePath = filePath.substring(10);
            filePath = Uri.decode(filePath);
          }
        } else {
          // Try some common conversions...
          if (filePath.startsWith("/file%3A%2F%2F")) {
            filePath = filePath.substring(14);
            filePath = Uri.decode(filePath);
            if (filePath.contains("%20")) {
              filePath = filePath.replace("%20", " ");
            }
          }
        }
      }
    }
    if (null != filePath) {
      File file;
      int pos = filePath.indexOf("@/");
      if (pos > 0) file = new File(filePath.substring(0, pos));
      else file = new File(filePath);
      if (!file.exists()) filePath = null;
    }
    return filePath;
  }

  public boolean checkStoragePermission() {
    // Verify that all required contact permissions have been granted.
    return ActivityCompat.checkSelfPermission(cr, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        == PackageManager.PERMISSION_GRANTED;
  }

  public void requestStoragePermissions() {
    hasStoragePermissions = true;
    // check or request permission for storage
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      ArrayList<String> needPerms = new ArrayList<>();
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        int readExtStoragePermissionCheck =
            cr.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE);
        int writeExtStoragePermissionCheck =
            cr.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        if (PackageManager.PERMISSION_GRANTED != readExtStoragePermissionCheck) {
          needPerms.add(Manifest.permission.READ_EXTERNAL_STORAGE);
        } else {
          log.i("READ_EXTERNAL_STORAGE permission already granted.");
        }
        if (PackageManager.PERMISSION_GRANTED != writeExtStoragePermissionCheck) {
          needPerms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        } else {
          log.i("WRITE_EXTERNAL_STORAGE permission already granted.");
        }
        hasStoragePermissions = needPerms.isEmpty();
      } else {
        if (!Environment.isExternalStorageManager()) {
          int manageExtStoragePermissionCheck =
              cr.checkSelfPermission(Manifest.permission.MANAGE_EXTERNAL_STORAGE);
          if (PackageManager.PERMISSION_GRANTED != manageExtStoragePermissionCheck) {
            hasStoragePermissions = false;
            Uri uri = Uri.parse("package:" + cr.getApplicationContext().getPackageName());
            Intent intent =
                new Intent(
                    android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, uri);
            try {
              cr.startActivity(intent);
            } catch (Exception e) {
              try {
                Intent intent2 = new Intent();
                intent2.setAction(
                    android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                cr.startActivity(intent2);
              } catch (Exception e2) {
                needPerms.add(Manifest.permission.MANAGE_EXTERNAL_STORAGE);
              }
            }
          } else {
            log.i("MANAGE_EXTERNAL_STORAGE permission already granted.");
            hasStoragePermissions = true;
          }
        } else {
          log.i("MANAGE_EXTERNAL_STORAGE permission already granted.");
          hasStoragePermissions = true;
        }
        int queryAllPackages = cr.checkSelfPermission(Manifest.permission.QUERY_ALL_PACKAGES);
        if (PackageManager.PERMISSION_GRANTED != queryAllPackages) {
          needPerms.add(Manifest.permission.QUERY_ALL_PACKAGES);
        } else {
          log.i("QUERY_ALL_PACKAGES permission already granted.");
        }
        hasStoragePermissions = needPerms.isEmpty();
      }
      if (!needPerms.isEmpty()) {
        // TODO: Show an explanation to the user
        // Show an explanation to the user *asynchronously* -- don't block
        // this thread waiting for the user's response! After the user
        // sees the explanation, try again to request the permission.
        String[] templ = new String[0];
        log.i(
            "Some permissions DENIED, resting from user these permissions: "
                + needPerms.toString());
        // request permission from user
        cr.requestPermissions(needPerms.toArray(templ), REQUEST_CODE_STORAGE_PERM);
      } else {
        cr.checkIfWeCanMigrateSettings();
        cr.backupSettings();
      }
    } else {
      cr.checkIfWeCanMigrateSettings();
      cr.backupSettings();
    }
  }

  public void requestReadPhoneStatePermissions() {
    // check or request permission to read phone state
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      int phoneStatePermissionCheck = cr.checkSelfPermission(Manifest.permission.READ_PHONE_STATE);
      if (PackageManager.PERMISSION_GRANTED != phoneStatePermissionCheck) {
        log.i("READ_PHONE_STATE permission DENIED, requesting from user");
        // TODO: Show an explanation to the user
        // Show an explanation to the user *asynchronously* -- don't block
        // this thread waiting for the user's response! After the user
        // sees the explanation, try again to request the permission.
        // request permission from user
        cr.requestPermissions(
            new String[] {Manifest.permission.READ_PHONE_STATE},
            REQUEST_CODE_READ_PHONE_STATE_PERM);
      } else {
        log.i("READ_PHONE_STATE permission already granted.");
      }
    }
  }

  public void onRequestPermissionsResult(
      int requestCode, String[] permissions, int[] grantResults) {
    if (REQUEST_CODE_STORAGE_PERM == requestCode) { // external storage read & write permissions
      int ext_sd_perm_count = 0;
      // boolean read_phone_state_granted = false;
      for (int i = 0; i < permissions.length; i++) {
        if (grantResults[i] == PackageManager.PERMISSION_GRANTED)
          log.i("Permission " + permissions[i] + " GRANTED");
        else log.i("Permission " + permissions[i] + " DENIED");
        if (permissions[i].compareTo(Manifest.permission.READ_EXTERNAL_STORAGE) == 0
            && grantResults[i] == PackageManager.PERMISSION_GRANTED) ext_sd_perm_count++;
        else if (permissions[i].compareTo(Manifest.permission.WRITE_EXTERNAL_STORAGE) == 0
            && grantResults[i] == PackageManager.PERMISSION_GRANTED) ext_sd_perm_count++;
      }
      if (2 == ext_sd_perm_count) {
        log.i("read&write to storage permissions GRANTED, adding sd card mount point...");
        Services.refreshServices(cr);
        cr.checkIfWeCanMigrateSettings();
        cr.rebaseSettings();
        cr.settingsMigration().showReadyNotice();
        cr.waitForCRDBService(() -> {
          cr.getDBService().setPathCorrector(Engine.getInstance(cr).getPathCorrector());
          cr.getDB().reopenDatabase();
          Services.getHistory().loadFromDB(cr.getDB(), 200);
        });
        cr.mHomeFrame.refreshView();
      }
      if (Engine.getExternalSettingsDirName() != null) {
        cr.setExtDataDirCreateTime(new Date());
      } else {
        cr.setExtDataDirCreateTime(null);
      }
    } else if (REQUEST_CODE_READ_PHONE_STATE_PERM == requestCode) {
      if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
        log.i("read phone state permission is GRANTED, registering phone activity handler...");
        PhoneStateReceiver.setPhoneActivityHandler(() -> {
          if (cr.mReaderView != null) {
            cr.mReaderView.pauseTTS();
            cr.mReaderView.save();
          }
        });
        cr.phoneStateChangeHandlerInstalled = true;
      } else {
        log.i("Read phone state permission is DENIED!");
      }
    }
  }
}
