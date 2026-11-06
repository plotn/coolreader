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

import java.io.File;
import java.util.ArrayList;
import org.coolreader.cloud.CloudFileInfo;
import org.coolreader.cloud.CloudSync;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.L;
import org.coolreader.crengine.Logger;
import org.coolreader.utils.Utils;

/**
 * Settings migration: detects settings files left in the old .cr3 location, backs up the current
 * cr3e profiles and restores the old profiles through CloudSync.
 *
 * <p>Phase B9 of the refactoring; CoolReader keeps thin checkIfWeCanMigrate/ backupSettings
 * delegates for the storage controller and OptionsDialog.
 */
public class SettingsMigrationController {

  private static final Logger log = L.create("cr");

  private final CoolReader cr;

  private int settingsCanBeMigratedLastInd = -1;
  private int settingsMayBeMigratedLastInd = -1;
  private int reserveSettingsLastInd = -1;
  private int currentSettingsLastInd = -1;

  public SettingsMigrationController(CoolReader cr) {
    this.cr = cr;
  }

  boolean canMigrate() {
    return settingsCanBeMigratedLastInd >= 0;
  }

  int getSettingsMayBeMigratedLastInd() {
    return settingsMayBeMigratedLastInd;
  }

  private File migrationMarker() {
    return new File(cr.getSettingsFileExt("[DEFAULT]", 0).getParent(), ".settings_migrated");
  }

  void migrateSettings() {
    ArrayList<CloudFileInfo> afi = new ArrayList<>();
    for (int i = 0; i <= settingsMayBeMigratedLastInd; i++) {
      if (cr.getSettingsFileExtExists(".cr3", i))
        if (cr.getSettingsFileExt(".cr3", i).isFile()) {
          CloudFileInfo cfi = new CloudFileInfo();
          cfi.name = cr.getSettingsFileExt(".cr3", i).getName();
          cfi.path = cr.getSettingsFileExt(".cr3", i).getPath();
          afi.add(cfi);
        }
    }
    CloudSync.restoreSettingsFiles(cr, null, afi, false);
    // Remember that the user already applied the migration: otherwise the notice is shown on
    // every start while the old .cr3 files are still present.
    try {
      migrationMarker().createNewFile();
    } catch (Exception e) {
      log.w("cannot create settings migration marker", e);
    }
  }

  void showReadyNotice() {
    if (!canMigrate()) return;
    cr.showNotice(R.string.note1_can_be_migrated, () -> {}, () -> {});
  }

  void showMigrationNoticeIfNeeded(boolean dataDirIsRemoved) {
    if (dataDirIsRemoved) {
      // show message
      cr.showNotice(
          cr.getString(R.string.datadir_is_removed, Engine.getExternalSettingsDirName()),
          () -> {
            if (canMigrate()) {
              cr.showNotice(R.string.note1_can_be_migrated, this::migrateSettings, () -> {});
            }
          },
          null);
      // this could cause to show book not in correct dimensions - till it was resized (by sensor
      // etc.) - so I replaced by notice
    } else {
      if (canMigrate()) {
        cr.showNotice(R.string.note1_can_be_migrated, this::migrateSettings, () -> {});
      }
    }
  }

  void checkIfWeCanMigrateSettings() {
    if (migrationMarker().exists()) {
      settingsCanBeMigratedLastInd = -1;
      settingsMayBeMigratedLastInd = -1;
      return;
    }
    int i = 0;
    // move files to safe place if exists in old
    String fpath1 = cr.getSettingsFileF(0).getParent() + "/ynd_cloud_settings.json";
    String fpath2 = cr.getSettingsFileF(0).getParent() + "/dbx.token";
    String fpath3 = cr.getSettingsFileF(0).getParent() + "/ynd.token";
    String nfpath1 = cr.getSettingsFileExt("[DEFAULT]", 0).getParent() + "/ynd_cloud_settings.json";
    String nfpath2 = cr.getSettingsFileExt("[DEFAULT]", 0).getParent() + "/dbx.token";
    String nfpath3 = cr.getSettingsFileExt("[DEFAULT]", 0).getParent() + "/ynd.token";
    File f1 = new File(fpath1);
    File nf1 = new File(nfpath1);
    if ((f1.exists()) && (!nf1.exists()) && (!fpath1.equals(nfpath1)))
      if (f1.isFile()) {
        if (Utils.copyFile(f1, nf1)) f1.delete();
      }
    File f2 = new File(fpath2);
    File nf2 = new File(nfpath2);
    if ((f2.exists()) && (!nf2.exists()) && (!fpath2.equals(nfpath2)))
      if (f2.isFile()) {
        if (Utils.copyFile(f2, nf2)) f2.delete();
      }
    File f3 = new File(fpath3);
    File nf3 = new File(nfpath3);
    if ((f3.exists()) && (!nf3.exists()) && (!fpath3.equals(nfpath3)))
      if (f3.isFile()) {
        if (Utils.copyFile(f3, nf3)) f3.delete();
      }
    if (!cr.getSettingsFileExtExists("cr3e", 0)) {
      if (cr.getSettingsFileExtExists(".cr3", 0))
        if (cr.getSettingsFileExt(".cr3", 0).isFile()) {
          settingsCanBeMigratedLastInd = 0;
          i++;
          boolean more = true;
          while (more) {
            if (!(cr.getSettingsFileExtExists(".cr3", i))) more = false;
            else settingsCanBeMigratedLastInd = i;
            i++;
          }
        }
    } else {
      currentSettingsLastInd = 0;
      boolean more = true;
      while (more) {
        if (!cr.getSettingsFileExtExists("cr3e", i)) more = false;
        else currentSettingsLastInd = i;
        i++;
      }
      if (cr.getSettingsFileExtExists(".cr3", 0))
        if (cr.getSettingsFileExt(".cr3", 0).isFile()) {
          settingsMayBeMigratedLastInd = 0;
          i++;
          more = true;
          while (more) {
            if (!(cr.getSettingsFileExtExists(".cr3", i))) more = false;
            else settingsMayBeMigratedLastInd = i;
            i++;
          }
        }
    }
    if (cr.getSettingsFileExtExists("[DEFAULT]", 0)) {
      reserveSettingsLastInd = 0;
      boolean more = true;
      while (more) {
        if (!cr.getSettingsFileExtExists("[DEFAULT]", i)) more = false;
        else reserveSettingsLastInd = i;
        i++;
      }
    }
  }

  public void backupSettings() {
    if (currentSettingsLastInd >= 0) {
      for (int i = 0; i <= currentSettingsLastInd; i++) {
        File fromFile = cr.getSettingsFileExt("cr3e", i);
        File toFile = cr.getSettingsFileExt("[DEFAULT]", i);
        if ((fromFile != null) && (toFile != null))
          if ((fromFile.exists()) && (fromFile.isFile())) {
            boolean bEq = false;
            boolean bDestExists = false;
            if ((toFile.exists()) && (toFile.isFile())) {
              bDestExists = true;
              if (fromFile.getAbsolutePath().equals(toFile.getAbsolutePath())) bEq = true;
            }
            if (!bEq) {
              boolean bOk = false;
              if (bDestExists) bOk = toFile.delete();
              if (bOk) Utils.copyFile(fromFile, toFile);
            }
          }
      }
    }
  }
}
