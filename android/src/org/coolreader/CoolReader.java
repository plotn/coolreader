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
// Main Class
package org.coolreader;

import android.Manifest;
import android.annotation.TargetApi;
import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.Icon;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Debug;
import android.provider.Settings.Secure;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.rdrei.android.dirchooser.DirectoryChooserActivity;
import org.coolreader.cloud.CloudAction;
import org.coolreader.cloud.CloudSync;
import org.coolreader.cloud.deepl.DeeplCloudSettings;
import org.coolreader.cloud.dropbox.DBXInputTokenDialog;
import org.coolreader.cloud.lingvo.LingvoCloudSettings;
import org.coolreader.cloud.litres.LitresCloudSettings;
import org.coolreader.cloud.litres.LitresCredentialsDialog;
import org.coolreader.cloud.yandex.YNDInputTokenDialog;
import org.coolreader.cloud.yandex.YndCloudSettings;
import org.coolreader.crengine.AboutDialog;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.BaseDialog;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.BookInfoController;
import org.coolreader.crengine.BookInfoEditDialog;
import org.coolreader.crengine.BookInfoEntry;
import org.coolreader.crengine.BookStatusController;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.BookmarksDlg;
import org.coolreader.crengine.BrowserViewLayout;
import org.coolreader.crengine.CRRootView;
import org.coolreader.crengine.CRToolBar;
import org.coolreader.crengine.CalibreCatalogEditDialog;
import org.coolreader.crengine.CoverpageManager;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.DeviceOrientation;
import org.coolreader.crengine.DocumentFormat;
import org.coolreader.crengine.Engine;
import org.coolreader.crengine.PdfConverter;
import org.coolreader.crengine.ErrorDialog;
import org.coolreader.crengine.FileBrowser;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.FlavourConstants;
import org.coolreader.crengine.FolderSelectedCallback;
import org.coolreader.crengine.GenreSAXElem;
import org.coolreader.crengine.InputDialog;
import org.coolreader.crengine.InterfaceTheme;
import org.coolreader.crengine.L;
import org.coolreader.crengine.LogcatSaver;
import org.coolreader.crengine.Logger;
import org.coolreader.crengine.N2EpdController;
import org.coolreader.crengine.OPDSCatalogEditDialog;
import org.coolreader.crengine.PictureCameDialog;
import org.coolreader.crengine.PictureReceived;
import org.coolreader.crengine.PositionProperties;
import org.coolreader.crengine.Properties;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.crengine.ResizeHistory;
import org.coolreader.crengine.Services;
import org.coolreader.crengine.Settings;
import org.coolreader.crengine.SomeButtonsToolbarDlg;
import org.coolreader.db.BaseDB;
import org.coolreader.db.LongTaskService;
import org.coolreader.db.MainDB;
import org.coolreader.dic.Dictionaries;
import org.coolreader.dic.Dictionaries.DictionaryException;
import org.coolreader.dic.DictionaryController;
import org.coolreader.dic.TranslationDirectionDialog;
import org.coolreader.eink.sony.android.ebookdownloader.SonyBookSelector;
import org.coolreader.geo.GeoLastData;
import org.coolreader.options.OptionsDialog;
import org.coolreader.readerview.ReaderView;
import org.coolreader.readerview.ReaderViewLayout;
import org.coolreader.tts.TTSControlBinder;
import org.coolreader.tts.TTSControlServiceAccessor;
import org.coolreader.userdic.UserDicEntry;
import org.coolreader.userdic.UserDicDlg;
import org.coolreader.utils.StorageDirectory;
import org.coolreader.utils.StrUtils;
import org.coolreader.utils.Utils;

public class CoolReader extends BaseActivity implements SensorEventListener {
  public static final Logger log = L.create("cr");

  private int startBehaviour = 0; // 0 = open last reading book; 1 = main screen; 2 = reading folder
  private int pendingRootTab = -1;

  public Uri sdCardUri = null;

  public DBXInputTokenDialog dbxInputTokenDialog = null;
  public YNDInputTokenDialog yndInputTokenDialog = null;
  public LitresCredentialsDialog litresCredentialsDialog = null;

  ReaderView mReaderView;

  private CoverpageManager.CoverpageReadyListener mCoverpageListener;

  // move to flavor
  public GeoLastData geoLastData = new GeoLastData(this);

  public ArrayList<ResizeHistory> getResizeHist() {
    return resizeHist;
  }

  public static String BOOK_READING_STATE_NO_STATE = "[no_state]";
  public static String BOOK_READING_STATE_TO_READ = "[to read]";
  public static String BOOK_READING_STATE_READING = "[reading]";
  public static String BOOK_READING_STATE_FINISHED = "[finished]";
  public static String READ_ALOUD = "Read aloud";

  public ResizeHistory getNewResizeHistory() {
    ResizeHistory rh = new ResizeHistory();
    return rh;
  }

  public void setResizeHist(ArrayList<ResizeHistory> resizeHist) {
    this.resizeHist = resizeHist;
  }

  private ArrayList<ResizeHistory> resizeHist = new ArrayList<>();

  Sensor accelerometer;
  Sensor magnetometer;
  Sensor vectorSensor;
  DeviceOrientation deviceOrientation;
  SensorManager mSensorManager;

  public float mGravity[];

  @Override
  public void onSensorChanged(SensorEvent event) {
    if (event.sensor.getType() != Sensor.TYPE_ACCELEROMETER) return;
    float[] gravity = event.values.clone();
    if (gravity != null) if (gravity.length == 3) pageTurnDetector().check(gravity);
    mGravity = gravity;
    //		String s = "";
    //		for (float f: gravity) s = s + "; " + f;
    //		log.i("accel service: " + s);
    int ornt = deviceOrientation.getOrientation();
    if (sensorPrevRot == -1) sensorPrevRot = ornt;
    if (sensorCurRot == -1) {
      sensorCurRot = ornt;
    }
    if (sensorCurRot != ornt) {
      sensorPrevRot = sensorCurRot;
      sensorCurRot = ornt;
      if (mReaderView != null) mReaderView.resized();
    }
  }

  @Override
  public void onAccuracyChanged(Sensor sensor, int accuracy) {
    // TODO Auto-generated method stub

  }

  public ReaderViewLayout getmReaderFrame() {
    return mReaderFrame;
  }

  public void updateSavingMark(String s) {
    if (getmReaderFrame() != null)
      if (getmReaderFrame().getUserDicPanel() != null)
        getmReaderFrame().getUserDicPanel().updateSavingMark(s);
  }

  public LinearLayout getRVBottomView() {
    if (getmReaderFrame() != null)
      if (getmReaderFrame().getLlBottom() != null) return getmReaderFrame().getLlBottom();
    return null;
  }

  public View getRVBottomSepView() {
    if (getmReaderFrame() != null)
      if (getmReaderFrame().getSepBottom() != null) return getmReaderFrame().getSepBottom();
    return null;
  }

  public void clearRVBottomSepView() {
    if (getmReaderFrame() != null) getmReaderFrame().clearSepBottom();
  }

  public ReaderView getmReaderView() {
    return mReaderView;
  }

  public ReaderViewLayout mReaderFrame;
  FileBrowser mBrowser;
  View mBrowserTitleBar;
  CRToolBar mBrowserToolBar;
  public BrowserViewLayout mBrowserFrame;
  public CRRootView mHomeFrame;
  public Engine mEngine;
  private File currentPdfFile;
  private String pdfCachePath;
  private byte[] pendingPdfCover;
  public PictureReceived picReceived = null;

  public HashMap<String, UserDicEntry> getmUserDic() {
    return mUserDic;
  }

  /** Ensure user dictionary and translation history are loaded, then run the callback. */
  public void ensureUserDicLoaded(Runnable onLoaded) {
    if (mUserDicLoaded && mDicHistoryLoaded) {
      onLoaded.run();
      return;
    }
    waitForCRDBService(
        () -> {
          if (mUserDicLoaded && mDicHistoryLoaded) {
            onLoaded.run();
            return;
          }
          getDB()
              .loadUserDic(
                  list -> {
                    mUserDic = list;
                    mUserDicLoaded = true;
                    getDB()
                        .loadDicSearchHistory(
                            hlist -> {
                              UserDicDlg.mDicSearchHistoryAll.clear();
                              UserDicDlg.mDicSearchHistoryAll.addAll(hlist);
                              mDicHistoryLoaded = true;
                              onLoaded.run();
                            });
                  });
        });
  }

  public void forceUpdateUserDicWords() {
    if (getmReaderFrame() != null)
      getmReaderFrame().getUserDicPanel().updateUserDicWords(true);
  }

  public void updateUserDicWords() {
    if (getmReaderFrame() != null)
      if (getmReaderFrame().getUserDicPanel() != null)
        getmReaderFrame().getUserDicPanel().updateUserDicWords();
  }

  private HashMap<String, UserDicEntry> mUserDic;
  private boolean mUserDicLoaded = false;
  private boolean mDicHistoryLoaded = false;

  public boolean isUserDicLoaded() {
    return mUserDicLoaded;
  }

  public boolean isDicHistoryLoaded() {
    return mDicHistoryLoaded;
  }

  public HashMap<String, BaseDialog> getmBaseDialog() {
    return mBaseDialog;
  }

  private HashMap<String, BaseDialog> mBaseDialog = new HashMap<>();
  public Long mLastDialogClosed = 0L;

  public boolean ismDictWordCorrrection() {
    return mDictWordCorrrection;
  }

  private boolean mDictWordCorrrection = false;

  public boolean ismShowUserDicPanel() {
    return mShowUserDicPanel;
  }

  private boolean mShowUserDicPanel = false;

  public boolean ismDictLongtapChange() {
    return mDictLongtapChange;
  }

  private boolean mDictLongtapChange = false;

  // View startupView;
  // CRDB mDB;
  public ViewGroup mCurrentFrame;
  public ViewGroup mPreviousFrame;

  public boolean mAppUseEinkFrontlight = false;

  private String mOptionAppearance = "0";

  private String fileToLoadOnStart = null;
  String mFileToOpenFromExt = null;

  public int mOpenDocumentTreeCommand = ODT_CMD_NO_SPEC;
  public FileInfo mOpenDocumentTreeArg = null;

  boolean phoneStateChangeHandlerInstalled = false;
  private int initialBatteryState = ReaderView.BATTERY_STATE_NO_BATTERY;
  private int initialBatteryChargeConn = ReaderView.BATTERY_CHARGER_NO;
  private int initialBatteryLevel = 0;

  private boolean isFirstStart = true;

  private boolean justCreated = false;
  public boolean activityIsRunning = false;
  boolean isInterfaceCreated = false;

  private boolean dataDirIsRemoved = false;

  String ttsEnginePackage = "";
  public TTSControlServiceAccessor ttsControlServiceAccessor = null;

  public static final int REQUEST_CODE_OPEN_DOCUMENT_TREE = 11;
  public static final int REQUEST_CODE_CHOOSE_DIR = 10012;

  public FolderSelectedCallback dirChosenCallback = null; // for callback

  // open document tree activity commands
  public static final int ODT_CMD_NO_SPEC = -1;
  static final int ODT_CMD_DEL_FILE = 1;
  static final int ODT_CMD_DEL_FOLDER = 2;
  private static final int ODT_CMD_SAVE_LOGCAT = 3;
  public static final int ODT_CMD_SELECT_OTG = 4;
  public static final int ODT_CMD_OPEN_FILE = 5;

  private final BroadcastReceiver batteryChangeReceiver =
      new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
          // TODO: When minSDK increases to 5 or higher replace string constants:
          //  "status" -> BatteryManager.EXTRA_STATUS
          //  "plugged" -> BatteryManager.EXTRA_PLUGGED
          //  "level" -> BatteryManager.EXTRA_LEVEL
          int status = intent.getIntExtra("status", 0);
          int plugged = intent.getIntExtra("plugged", 0);
          int level = intent.getIntExtra("level", 0);
          // Translate android values to cr3 values
          switch (plugged) {
            case BatteryManager.BATTERY_PLUGGED_AC:
              plugged = ReaderView.BATTERY_CHARGER_AC;
              break;
            case BatteryManager.BATTERY_PLUGGED_USB:
              plugged = ReaderView.BATTERY_CHARGER_USB;
              break;
            case BatteryManager.BATTERY_PLUGGED_WIRELESS:
              plugged = ReaderView.BATTERY_CHARGER_WIRELESS;
              break;
            default:
              plugged = ReaderView.BATTERY_CHARGER_NO;
          }
          switch (status) {
            case BatteryManager.BATTERY_STATUS_CHARGING:
              status = ReaderView.BATTERY_STATE_CHARGING;
              break;
            case BatteryManager.BATTERY_STATUS_DISCHARGING:
            default:
              status = ReaderView.BATTERY_STATE_DISCHARGING;
              break;
          }
          if (mReaderView != null) mReaderView.setBatteryState(status, plugged, level);
          else {
            initialBatteryState = status;
            initialBatteryChargeConn = plugged;
            initialBatteryLevel = level;
          }
        }
      };

  private BroadcastReceiver timeTickReceiver =
      new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
          if (activityIsRunning && null != mReaderView) {
            mReaderView.onTimeTickReceived();
          }
        }
      };

  public String getAndroid_id() {
    return android_id;
  }

  private String android_id = "";

  public String getModel() {
    return mModel;
  }

  private String mModel = "";

  public boolean skipFindInDic = false; // skip find in dic when bookmark toast is shown

  public String optionsFilter = ""; // filter used for options

  public Map<String, Uri> usbDevices = new HashMap<>();

  // public Map<String, UsbDevice> usbDevices = new HashMap<>();

  /** Updates everything related to USB devices MUST ALWAYS be called after onResume() */
  /*@RequiresApi(api = Build.VERSION_CODES.KITKAT)
  	private void updateUsbInformation() {
  		boolean isInformationUpdated = false;
  		List<UsbOtgRepresentation> connectedDevices = OTGUtil.getMassStorageDevicesConnected(this);

  		if (!connectedDevices.isEmpty()) {
  			if (SingletonUsbOtg.getInstance().getUsbOtgRoot() != null
  					&& OTGUtil.isUsbUriAccessible(this)) {
  				for (UsbOtgRepresentation device : connectedDevices) {
  					if (SingletonUsbOtg.getInstance().checkIfRootIsFromDevice(device)) {
  						isInformationUpdated = true;
  						break;
  					}
  				}

  				if (!isInformationUpdated) {
  					SingletonUsbOtg.getInstance().resetUsbOtgRoot();
  				}
  			}

  			if (!isInformationUpdated) {
  				SingletonUsbOtg.getInstance().setConnectedDevice(connectedDevices.get(0));
  				isInformationUpdated = true;
  			}
  		}

  		if (!isInformationUpdated) {
  			SingletonUsbOtg.getInstance().resetUsbOtgRoot();
  			drawer.refreshDrawer();
  		}

  		// Registering intent filter for OTG
  		IntentFilter otgFilter = new IntentFilter();
  		otgFilter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);
  		otgFilter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
  		registerReceiver(mOtgReceiver, otgFilter);
  	}
  */
  /** Receiver to check if a USB device is connected at the runtime of application */
  /*BroadcastReceiver mOtgReceiver =
  			new BroadcastReceiver() {
  				@Override
  				public void onReceive(Context context, Intent intent) {
  					if (intent.getAction().equals(UsbManager.ACTION_USB_DEVICE_ATTACHED)) {
  						List<UsbOtgRepresentation> connectedDevices =
  								OTGUtil.getMassStorageDevicesConnected(MainActivity.this);
  						if (!connectedDevices.isEmpty()) {
  							SingletonUsbOtg.getInstance().resetUsbOtgRoot();
  							SingletonUsbOtg.getInstance().setConnectedDevice(connectedDevices.get(0));
  							drawer.refreshDrawer();
  						}
  					} else if (intent.getAction().equals(UsbManager.ACTION_USB_DEVICE_DETACHED)) {
  						SingletonUsbOtg.getInstance().resetUsbOtgRoot();
  						drawer.refreshDrawer();
  						goToMain(null);
  					}
  				}
  			};
  */
  /**
   * @return paths to all available volumes in the system (include emulated)
   */
  public synchronized ArrayList<StorageDirectory> getStorageDirectories() {
    return storageAccess().getStorageDirectories();
  }

  //	private void scanUsbOTGDevices() {
  //		usbDevices.clear();
  //		UsbManager usbManager = (UsbManager)
  // getApplicationContext().getSystemService(Context.USB_SERVICE);
  //		if (usbManager != null)
  //			for (Map.Entry<String, UsbDevice> entry : usbManager.getDeviceList().entrySet()) {
  //				String key = entry.getKey();
  //				UsbDevice device = entry.getValue();
  //				for (int i = 0; i < device.getInterfaceCount(); i++) {
  //					if (device.getInterface(i).getInterfaceClass() == UsbConstants.USB_CLASS_MASS_STORAGE) {
  //						usbDevices.put(key, device);
  //					}
  //				}
  //			}
  //	}

  /** Called when the activity is first created. */
  @Override
  protected void onCreate(Bundle savedInstanceState) {
    startServices();
    final String interruptedTask = LongTaskService.takeInterruptedTask(this);
    if (interruptedTask != null) {
      BackgroundThread.instance()
          .postGUI(
              () -> showToast(getString(R.string.long_task_interrupted)),
              1500);
    }
    log.i("CoolReader.onCreate() entered");
    super.onCreate(savedInstanceState);
    applyPageBackgroundToWindow();

    themeColors = Utils.getThemeColors(this, isEInk);

    isFirstStart = true;
    justCreated = true;
    activityIsRunning = false;
    isInterfaceCreated = false;

    // AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO); -- к сожалению не
    // работает ((

    mCoverpageListener =
        files -> {
          if (mHomeFrame != null) mHomeFrame.onCoverpagesReady(files);
        };

    Services.getCoverpageManager().addCoverpageReadyListener(mCoverpageListener);

    mSensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
    if (mSensorManager.getSensorList(Sensor.TYPE_ACCELEROMETER).size() != 0) {
      Sensor s = mSensorManager.getSensorList(Sensor.TYPE_ACCELEROMETER).get(0);
      mSensorManager.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
    }
    accelerometer = mSensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    magnetometer = mSensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
    deviceOrientation = new DeviceOrientation();

    // Can request only one set of permissions at a time
    // Then request all permission at a time.
    storageAccess().requestStoragePermissions();

    // apply settings
    onSettingsChanged(settings(), null);

    mEngine = Engine.getInstance(this);

    // requestWindowFeature(Window.FEATURE_NO_TITLE);

    // Get battery level
    // ACTION_BATTERY_CHANGED is a sticky broadcast & we pass null instead of receiver, then
    // no receiver is registered -- the function simply returns the sticky Intent that matches
    // filter.
    Intent intent = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    if (null != intent) {
      // and process this Intent: save received values
      batteryChangeReceiver.onReceive(null, intent);
    }

    // For TTS volume control
    //  See TTSControlService
    setVolumeControlStream(AudioManager.STREAM_MUSIC);

    N2EpdController.n2MainActivity = this;

    android_id = Secure.getString(getApplicationContext().getContentResolver(), Secure.ANDROID_ID);

    GenreSAXElem.mActivity = this;

    //		too complex, not now
    //		ArrayList<StorageDirectory> arrStorages = getStorageDirectories();
    //		for (StorageDirectory storageDirectory: arrStorages) {
    //			log.i("STORAGE: " + storageDirectory.mName);
    //			log.i("STORAGE:1 " + storageDirectory.mPath);
    //			log.i("STORAGE:2 " + storageDirectory.mDirType);
    //		}
    //		scanUsbOTGDevices();

    String manufacturer = Build.MANUFACTURER;
    String model = Build.MODEL;
    if (model.startsWith(manufacturer)) {
      mModel = model.toUpperCase();
    } else {
      mModel = manufacturer.toUpperCase() + " " + model;
    }
    showRootWindow(false);
    if (null != Engine.getExternalSettingsDirName()) {
      // if external data directory created or already exist.
      if (!Engine.DATADIR_IS_EXIST_AT_START && getExtDataDirCreateTime() > 0) {
        dataDirIsRemoved = true;
        log.e("DataDir removed by other application!");
      }
    }
    CloudSync.saveSettingsFilesToHistory(CoolReader.this);
    createDynShortcuts();
    createGeoListener();
    GenreSAXElem.mActivity = CoolReader.this;
    try {
      if (GenreSAXElem.elemList.size() == 0) GenreSAXElem.initGenreList();
    } catch (Exception e) {
      log.e("exception while init genre list", e);
    }
    log.i("CoolReader.onCreate() exiting");
  }

  public static final boolean CLOSE_BOOK_ON_STOP = false;

  boolean mDestroyed = false;

  @Override
  protected void onDestroy() {

    log.i("CoolReader.onDestroy() entered");
    if (!CLOSE_BOOK_ON_STOP && mReaderView != null) mReaderView.close();

    // Shutdown TTS service if running
    if (null != ttsControlServiceAccessor) {
      ttsControlServiceAccessor.unbind();
      ttsControlServiceAccessor = null;
    }

    // Unbind from Cloud Sync service
    cloudSync().unbindSyncService();

    if (mHomeFrame != null) mHomeFrame.onClose();
    mDestroyed = true;

    if (mReaderView != null) {
      mReaderView.destroy();
    }
    mReaderView = null;

    log.i("CoolReader.onDestroy() exiting");
    super.onDestroy();

    Services.stopServices();
  }

  public ReaderView getReaderView() {
    return mReaderView;
  }

  // Absolute screen rotation
  int screenRotation = Surface.ROTATION_0;

  @Override
  protected void onScreenRotationChanged(int rotation) {
    screenRotation = rotation;
    if (null != mReaderView) {
      // mReaderView.doEngineCommand(ReaderCommand.DCMD_SET_ROTATION_INFO_FOR_AA, rotation);
      runOnUiThread(
          () -> mReaderView.doEngineCommand(ReaderCommand.DCMD_SET_ROTATION_INFO_FOR_AA, rotation));
    }
  }

  @Override
  public void applyAppSetting(String key, String value) {
    super.applyAppSetting(key, value);
    boolean flg = "1".equals(value);
    if (pageTurnDetector().applySetting(key, value)) return;
    if (cloudSync().applySetting(key, value)) return;
    if (key.equals(PROP_APP_DICTIONARY)) {
      setDict(value);
    } else if (key.equals(PROP_APP_DICTIONARY_2)) {
      setDict2(value);
    } else if (key.equals(PROP_APP_DICTIONARY_3)) {
      setDict3(value);
    } else if (key.equals(PROP_APP_DICTIONARY_4)) {
      setDict4(value);
    } else if (key.equals(PROP_APP_DICTIONARY_5)) {
      setDict5(value);
    } else if (key.equals(PROP_APP_DICTIONARY_6)) {
      setDict6(value);
    } else if (key.equals(PROP_APP_DICTIONARY_7)) {
      setDict7(value);
    } else if (key.equals(PROP_APP_DICTIONARY_8)) {
      setDict8(value);
    } else if (key.equals(PROP_APP_DICTIONARY_9)) {
      setDict9(value);
    } else if (key.equals(PROP_APP_DICTIONARY_10)) {
      setDict10(value);
    } else if (key.equals(PROP_APP_DICT_WORD_CORRECTION)) {
      setDictWordCorrection(value);
    } else if (key.equals(PROP_APP_SHOW_USER_DIC_PANEL)) {
      setShowUserDicPanel(value);
    } else if (key.equals(PROP_APP_DICT_LONGTAP_CHANGE)) {
      setDictLongtapChange(value);
    } else if (key.equals(PROP_TOOLBAR_APPEARANCE)) {
      setToolbarAppearance(value);
    } else if (key.equals(PROP_APP_BOOK_SORT_ORDER)) {
      if (mBrowser != null) mBrowser.setSortOrder(value);
    } else if (key.equals(PROP_APP_SHOW_COVERPAGES)) {
      if (mBrowser != null) mBrowser.setCoverPagesEnabled(flg);
    } else if (key.equals(PROP_APP_BOOK_PROPERTY_SCAN_ENABLED)) {
      Services.getScanner().setDirScanEnabled(flg);
    } else if (key.equals(PROP_FONT_FACE)) {
      if (mBrowser != null) mBrowser.setCoverPageFontFace(value);
    } else if (key.equals(PROP_APP_COVERPAGE_SIZE)) {
      if (mBrowser != null) mBrowser.setCoverPageSizeOption(Utils.parseInt(value, 0, 0, 2));
    } else if (key.equals(PROP_APP_FILE_BROWSER_ITEM_TYPE)) {
      if (mBrowser != null) mBrowser.setFileBrowserModeSelected(Utils.parseInt(value, 0, 0, 4));
    } else if (key.equals(PROP_APP_FILE_BROWSER_HIDE_EMPTY_FOLDERS)) {
      // already in super method:
      // Services.getScanner().setHideEmptyDirs(flg);
      // Here only refresh the file browser
      if (null != mBrowser) {
        mBrowser.showLastDirectory();
      }
    } else if (key.equals(PROP_APP_FILE_BROWSER_HIDE_EMPTY_GENRES)) {
      if (null != mBrowser) {
        mBrowser.setHideEmptyGenres(flg);
      }
    } else if (key.equals(PROP_APP_USE_EINK_FRONTLIGHT)) { // KR
      mAppUseEinkFrontlight = StrUtils.getNonEmptyStr(value, true).equals("1");
    } else if (key.equals(PROP_APP_TTS_ENGINE)) {
      ttsEnginePackage = value;
      if (null != mReaderView && mReaderView.isTTSActive()) {
        // Set new TTS engine if running
        initTTS(null /*, false*/);
      }
    } else if (key.equals(PROP_APP_FONT_SCALE)) {
      adjustFontScale(getResources().getConfiguration(), ((float) Utils.parseInt(value, 10)) / 10F);
    } else if (key.equals(PROP_APP_START_BEHAVIOUR)) {
      startBehaviour = Utils.parseInt(value, 0);
    }
  }

  void syncBookmarksOnHome() {
    cloudSync().syncBookmarksOnHome();
  }

  public void forceSyncToGoogleDrive() {
    cloudSync().forceSyncToGoogleDrive();
  }

  public void forceSyncFromGoogleDrive() {
    cloudSync().forceSyncFromGoogleDrive();
  }

  BookInfo getCurrentBookInfo() {
    BookInfo bookInfo = null;
    if (mReaderView != null) {
      bookInfo = mReaderView.getBookInfo();
      if (null != bookInfo && null == bookInfo.getFileInfo()) {
        // nullify if fileInfo is null
        bookInfo = null;
      }
    }
    return bookInfo;
  }

  @Override
  public void setFullscreen(boolean fullscreen) {
    super.setFullscreen(fullscreen);
    if (mReaderFrame != null) mReaderFrame.updateFullscreen(fullscreen);
  }

  @Override
  protected void onNewIntent(Intent intent) {
    log.i("onNewIntent : " + intent);
    if (mDestroyed) {
      log.e("engine is already destroyed");
      return;
    }
    processIntent(intent);
  }

  public void loadDocumentExt(String fileToOpen, String fileLink) {
    final String finalFileToOpen = fileToOpen;
    loadDocument(
        fileToOpen,
        fileLink,
        null,
        () ->
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      // if document not loaded show error & then root window
                      ErrorDialog errDialog =
                          new ErrorDialog(
                              CoolReader.this,
                              CoolReader.this.getString(R.string.error),
                              CoolReader.this.getString(R.string.cant_open_file, finalFileToOpen));
                      errDialog.setOnDismissListener(dialog -> showRootWindow());
                      errDialog.show();
                    },
                    500),
        true);
  }

  public void loadDocumentExt(final FileInfo fi) {
    loadDocument(
        fi,
        null,
        () ->
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      // if document not loaded show error & then root window
                      ErrorDialog errDialog =
                          new ErrorDialog(
                              CoolReader.this,
                              CoolReader.this.getString(R.string.error),
                              CoolReader.this.getString(R.string.cant_open_file, fi.pathname));
                      errDialog.setOnDismissListener(dialog -> showRootWindow());
                      errDialog.show();
                    },
                    500),
        true);
  }

  public void loadDocumentExt(final FileInfo fi, final Bookmark bmk) {
    loadDocument(
        fi,
        null,
        () ->
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      // if document not loaded show error & then root window
                      ErrorDialog errDialog =
                          new ErrorDialog(
                              CoolReader.this,
                              CoolReader.this.getString(R.string.error),
                              CoolReader.this.getString(R.string.cant_open_file, fi.pathname));
                      errDialog.setOnDismissListener(dialog -> showRootWindow());
                      errDialog.show();
                    },
                    500),
        true,
        bmk);
  }

  public void loadDocumentFromStreamExt(final InputStream is, final String path) {
    loadDocumentFromStream(
        is,
        path,
        null,
        () ->
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      // if document not loaded show error & then root window
                      ErrorDialog errDialog =
                          new ErrorDialog(
                              CoolReader.this,
                              CoolReader.this.getString(R.string.error),
                              CoolReader.this.getString(R.string.cant_open_file, path));
                      errDialog.setOnDismissListener(dialog -> showRootWindow());
                      errDialog.show();
                    },
                    500));
  }

  //	private boolean checkIntentIsBitmap(String fFName) {
  //		BitmapFactory.Options options = new BitmapFactory.Options();
  //		options.inJustDecodeBounds = true;
  //		Bitmap bitmap = BitmapFactory.decodeFile(fFName, options);
  //		if (options.outWidth != -1 && options.outHeight != -1) {
  //			File f = new File(fFName);
  //			File f2 = new File(fFName.replace(".html", ""));
  //			f.renameTo(f2);
  //			BackgroundThread.instance().postBackground(new Runnable() {
  //				@Override
  //				public void run() {
  //					BackgroundThread.instance().postGUI(new Runnable() {
  //						@Override
  //						public void run() {
  //							PictureCameDialog dlg = new PictureCameDialog(CoolReader.this,
  //									fFName.replace(".html", ""), "", "");
  //							dlg.show();
  //						}
  //					}, 500);
  //				}
  //			});
  //			return true;
  //		}
  //		return false;
  //	}

  public boolean processIntent(final Intent intent) {
    return intentController().processIntent(intent);
  }

  @Override
  public boolean dispatchKeyEvent(android.view.KeyEvent event) {
    if (event.getKeyCode() == android.view.KeyEvent.KEYCODE_BACK
        && event.getAction() == android.view.KeyEvent.ACTION_DOWN) {
      BaseDialog article = getmBaseDialog().get("DicArticleDlgDetailed");
      if (article == null) article = getmBaseDialog().get("DicArticleDlg");
      if (article != null) {
        article.handleBackKey();
        if (article.isShowing()) article.dismiss();
        return true;
      }
    }
    return super.dispatchKeyEvent(event);
  }

  @Override
  public void onBackPressed() {
    // The article dialog may not have window focus on the first Back: handle it here
    // as a fallback so one press always closes one article layer.
    BaseDialog article = getmBaseDialog().get("DicArticleDlgDetailed");
    if (article == null) article = getmBaseDialog().get("DicArticleDlg");
    if (article != null) {
      article.handleBackKey();
      if (article.isShowing()) article.dismiss();
      return;
    }
    super.onBackPressed();
  }

  @Override
  protected void onPause() {
    activityIsRunning = false;
    mSensorManager.unregisterListener(deviceOrientation.getEventListener());
    mSensorManager.unregisterListener(this);
    geoLastData.gpsStop();
    geoLastData.netwStop();
    if (mReaderView != null) {
      mReaderView.onAppPause();
    }
    // Commit pending DB changes while the process is still alive: otherwise the journal is
    // replayed on the next start and the recent books list loses the last access time.
    try {
      if (getDB() != null) getDB().sync(null);
    } catch (RuntimeException e) {
      log.w("DB is not connected in onPause: " + e);
    }
    if (mBrowser != null) {
      mBrowser.stopCurrentScan();
    }
    try {
      unregisterReceiver(batteryChangeReceiver);
    } catch (IllegalArgumentException e) {
      log.e("Failed to unregister receiver: " + e.toString());
    }
    try {
      unregisterReceiver(timeTickReceiver);
    } catch (IllegalArgumentException e) {
      log.e("Failed to unregister receiver: " + e.toString());
    }
    // Services.getCoverpageManager().removeCoverpageReadyListener(mHomeFrame);
    cloudSync().syncToOnPause();
    if (mReaderView != null)
      if (mReaderView.curReadingTime > 0) {
        long curTime = System.currentTimeMillis();
        mReaderView.lastCalendarSaveTime = curTime;
        mReaderView.updateCalendarEntry(mReaderView.curReadingTime);
        mReaderView.curReadingTime = 0;
      }
    super.onPause();
  }

  @Override
  protected void onPostCreate(Bundle savedInstanceState) {
    log.i("CoolReader.onPostCreate()");
    super.onPostCreate(savedInstanceState);
  }

  @Override
  protected void onPostResume() {
    log.i("CoolReader.onPostResume()");
    ReaderView.lastResumeTime = System.currentTimeMillis();
    super.onPostResume();
  }

  //	private boolean restarted = false;
  @Override
  protected void onRestart() {
    log.i("CoolReader.onRestart()");
    // restarted = true;
    ReaderView.lastResumeTime = System.currentTimeMillis();
    super.onRestart();
  }

  @Override
  protected void onRestoreInstanceState(Bundle savedInstanceState) {
    log.i("CoolReader.onRestoreInstanceState()");
    super.onRestoreInstanceState(savedInstanceState);
  }

  @Override
  protected void onResume() {
    ReaderView.lastResumeTime = System.currentTimeMillis();
    if (null == mFileToOpenFromExt) log.i("CoolReader.onResume()");
    else log.i("CoolReader.onResume(), mFileToOpenFromExt=" + mFileToOpenFromExt);
    super.onResume();
    restoreSensorsAndScreenModeOnResume();

    if (mReaderView != null) mReaderView.onAppResume();

    registerResumeReceivers();
    updateSonyReadingTimeOnResume();
    cloudSync().syncFromOnResume();
    activityIsRunning = true;
    restoreCloudPositionOnResume();
  }

  private void restoreSensorsAndScreenModeOnResume() {
    mSensorManager.registerListener(
        deviceOrientation.getEventListener(), accelerometer, SensorManager.SENSOR_DELAY_UI);
    mSensorManager.registerListener(
        deviceOrientation.getEventListener(), magnetometer, SensorManager.SENSOR_DELAY_UI);

    // due to some reasons the screen mode did not restore after A2 mode when calling dictionary, so
    // do it this way
    if (mOnyxSwitchToA2)
      BackgroundThread.instance()
          .postGUI(
              () -> {
                // Only when the reader was left in A2 mode (selection, dictionary...) and could
                // not restore it; an unconditional toggle repaints the screen on every resume.
                if ((getReaderView() != null) && (getReaderView().isA2ModeForced())) {
                  getReaderView().toggleScreenUpdateModeMode(true);
                  getReaderView().toggleScreenUpdateModeMode(false);
                }
              },
              1000);

    int iGeo = settings().getInt(Settings.PROP_APP_GEO, 0);
    if (iGeo > 1) {
      geoLastData.gpsStart();
      geoLastData.netwStart();
    }

    if (mSensorManager.getSensorList(Sensor.TYPE_ACCELEROMETER).size() != 0) {
      Sensor s = mSensorManager.getSensorList(Sensor.TYPE_ACCELEROMETER).get(0);
      mSensorManager.registerListener(this, s, SensorManager.SENSOR_DELAY_NORMAL);
    }
  }

  private void registerResumeReceivers() {
    // ACTION_BATTERY_CHANGED: This is a sticky broadcast containing the charging state, level, and
    // other information about the battery.
    Intent intent =
        registerReceiver(batteryChangeReceiver, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    if (null != intent) {
      // process this Intent
      batteryChangeReceiver.onReceive(null, intent);
    }
    // ACTION_TIME_TICK: The current time has changed. Sent every minute.
    registerReceiver(timeTickReceiver, new IntentFilter(Intent.ACTION_TIME_TICK));
  }

  private void updateSonyReadingTimeOnResume() {
    if (DeviceInfo.isEinkScreen(getScreenForceEink())) {
      if (DeviceInfo.EINK_SONY) {
        SharedPreferences pref = getSharedPreferences(PREF_FILE, 0);
        String res = pref.getString(PREF_LAST_BOOK, null);
        if (res != null && res.length() > 0) {
          SonyBookSelector selector = new SonyBookSelector(this);
          long l = selector.getContentId(res);
          if (l != 0) {
            selector.setReadingTime(l);
            selector.requestBookSelection(l);
          }
        }
      }
    }
  }

  private void restoreCloudPositionOnResume() {
    if (getReaderView() != null) {
      if (getReaderView().ttsToolbar != null) getReaderView().ttsToolbar.repaintButtons();
      BackgroundThread.instance()
          .postGUI(
              () -> {
                log.i("Load last rpos from CLOUD");
                int iSyncVariant3 = settings().getInt(PROP_CLOUD_SYNC_VARIANT, 0);
                if (iSyncVariant3 != 0) {
                  if (mCurrentFrame == mReaderFrame)
                    CloudSync.loadFromJsonInfoFileList(
                        CoolReader.this,
                        CloudSync.CLOUD_SAVE_READING_POS,
                        true,
                        iSyncVariant3 == 1,
                        CloudAction.FINDING_LAST_POS,
                        true);
                }
              },
              5000);
    }
  }

  @Override
  protected void onSaveInstanceState(Bundle outState) {
    log.i("CoolReader.onSaveInstanceState()");
    super.onSaveInstanceState(outState);
  }

  static final boolean LOAD_LAST_DOCUMENT_ON_START = true;

  void checkIfWeCanMigrateSettings() {
    settingsMigration().checkIfWeCanMigrateSettings();
  }

  public void backupSettings() {
    settingsMigration().backupSettings();
  }

  public int getSettingsMayBeMigratedLastInd() {
    return settingsMigration().getSettingsMayBeMigratedLastInd();
  }

  public void migrateSettings() {
    settingsMigration().migrateSettings();
  }

  @Override
  protected void onStart() {
    log.i(
        "KnownReader.onStart() version="
            + getVersion()
            + ", fileToLoadOnStart="
            + fileToLoadOnStart);
    super.onStart();
    checkDatabaseHealthOnStart();
    initHomeFrameIfNeeded();
    initUserDictionaryIfNeeded();

    if (isBookOpened()) {
      showOpenedBook();
      return;
    }

    if (!isFirstStart) return;
    isFirstStart = false;

    handleFirstStartOnStart();

    log.i("CoolReader.onStart() exiting");
  }

  private void checkDatabaseHealthOnStart() {
    waitForCRDBService(() -> {
      BaseDB db = null;
      BaseDB cdb = null;
      try {
        db = Services.getHistory().getMainDB(getDB());
        cdb = Services.getHistory().getCoverDB(getDB());
      } catch (RuntimeException re) {
        startServices();
      }
      if (db == null) db = Services.getHistory().getMainDB(getDB());
      if (cdb == null) cdb = Services.getHistory().getCoverDB(getDB());
      String sMesg = buildDatabaseHealthMessage(db, cdb);
      if (!StrUtils.isEmptyStr(sMesg)) {
        notificationDB(sMesg);
        resetDatabaseHealthFlags(db, cdb);
      }
      PdfConverter.cleanupLegacyHistory(getDB());
    });
  }

  private String buildDatabaseHealthMessage(BaseDB db, BaseDB cdb) {
    String sMesg = "";

    if (db != null) {
      if (!StrUtils.isEmptyStr(db.mOriginalDBFile)) {
        sMesg = sMesg + "MainDB:" + getString(R.string.db_action_corrupted) + ". \n";
        sMesg =
            sMesg
                + "MainDB:"
                + getString(R.string.db_action_performed_ren)
                + db.mOriginalDBFile
                + " -> "
                + db.mBackedDBFile
                + " \n";
      }
      if ((!StrUtils.isEmptyStr(db.mDeletedDBFile))
          || (!StrUtils.isEmptyStr(db.mBackupRestoredDBFile))) {
        sMesg = sMesg + "MainDB:" + getString(R.string.db_action_restored) + ". \n";
        if (!StrUtils.isEmptyStr(db.mDeletedDBFile))
          sMesg =
              sMesg
                  + "MainDB:"
                  + getString(R.string.db_action_performed_del)
                  + " "
                  + db.mDeletedDBFile
                  + " \n";
        if (!StrUtils.isEmptyStr(db.mBackupRestoredDBFile))
          sMesg =
              sMesg
                  + "MainDB:"
                  + getString(R.string.db_action_performed_ren)
                  + " "
                  + db.mBackupRestoredDBFile
                  + " -> "
                  + db.mBackupRestoredToDBFile
                  + " \n";
      }
    }
    if (cdb != null) {
      if (!StrUtils.isEmptyStr(cdb.mOriginalDBFile)) {
        sMesg = sMesg + "CoverDB:" + getString(R.string.db_action_corrupted) + ". \n";
        sMesg =
            sMesg
                + "CoverDB:"
                + getString(R.string.db_action_performed_ren)
                + " "
                + cdb.mOriginalDBFile
                + " -> "
                + cdb.mBackedDBFile
                + " \n";
      }
      if ((!StrUtils.isEmptyStr(cdb.mDeletedDBFile))
          || (!StrUtils.isEmptyStr(cdb.mBackupRestoredDBFile))) {
        sMesg = sMesg + "CoverDB:" + getString(R.string.db_action_restored) + ". \n";
        if (!StrUtils.isEmptyStr(cdb.mDeletedDBFile))
          sMesg =
              sMesg
                  + "CoverDB:"
                  + getString(R.string.db_action_performed_del)
                  + " "
                  + cdb.mDeletedDBFile
                  + " \n";
        if (!StrUtils.isEmptyStr(cdb.mBackupRestoredDBFile))
          sMesg =
              sMesg
                  + "CoverDB:"
                  + getString(R.string.db_action_performed_ren)
                  + " "
                  + cdb.mBackupRestoredDBFile
                  + " -> "
                  + cdb.mBackupRestoredToDBFile
                  + " \n";
      }
    }
    return sMesg;
  }

  private void resetDatabaseHealthFlags(BaseDB db, BaseDB cdb) {
    if (db != null) {
      db.mOriginalDBFile = "";
      db.mBackedDBFile = "";
      db.mDeletedDBFile = "";
      db.mBackupRestoredDBFile = "";
    }
    if (cdb != null) {
      cdb.mOriginalDBFile = "";
      cdb.mBackedDBFile = "";
      cdb.mDeletedDBFile = "";
      cdb.mBackupRestoredDBFile = "";
    }
  }

  private void initHomeFrameIfNeeded() {
    if (mHomeFrame == null) {
      waitForCRDBService(() -> {
        Services.getHistory().loadFromDB(getDB(), 200);

        mHomeFrame = new CRRootView(CoolReader.this);
        if (pendingRootTab >= 0) {
          mHomeFrame.showTabFromStart(pendingRootTab);
          pendingRootTab = -1;
        }
        BackgroundThread.instance()
            .postBackground(
                () -> {
                  Services.getHistory().loadRecentBooksFromDB(getDB());
                  BackgroundThread.instance()
                      .postGUI(() -> {
                        if (mHomeFrame != null) {
                          mHomeFrame.refreshRecentBooks();
                          mHomeFrame.refreshCurrentBook();
                        }
                      });
                });
        // Services.getCoverpageManager().addCoverpageReadyListener(mHomeFrame);
        mHomeFrame.requestFocus();
        showRootWindow(LAST_LOCATION.startsWith(FileInfo.ROOT_DIR_TAG));
        setSystemUiVisibility();
        notifySettingsChanged();
        // prevent if background was set temporarily
        if (settings() != null) {
          boolean bgWas = settings().getBool(Settings.PROP_BACKGROUND_COLOR_SAVE_WAS, false);
          if (bgWas) {
            int col = settings().getColor(Settings.PROP_BACKGROUND_COLOR_SAVE, Color.BLACK);
            String tx = settings().getProperty(Settings.PROP_PAGE_BACKGROUND_IMAGE_SAVE, "(NONE)");
            settings().setColor(PROP_BACKGROUND_COLOR, col);
            settings().setProperty(PROP_PAGE_BACKGROUND_IMAGE, tx);
            settings().setBool(PROP_BACKGROUND_COLOR_SAVE_WAS, false);
            setSettings(settings(), 2000, true);
          }
        }
        showNotifications();
        isInterfaceCreated = true;
        // if (optionsDialog == null)
        optionsDialog = new OptionsDialog(this);
      });
    }
  }

  private void initUserDictionaryIfNeeded() {
    if (mUserDic == null) {
      waitForCRDBService(() -> getDB().loadUserDic(list -> mUserDic = list));
    }
  }

  private void handleFirstStartOnStart() {
    if (justCreated) {
      justCreated = false;
      if (!processIntent(getIntent())) {
        showLastLocation();
      }
    }
    settingsMigration().showMigrationNoticeIfNeeded(dataDirIsRemoved);
    if (Engine.getExternalSettingsDirName() != null) {
      setExtDataDirCreateTime(new Date());
    } else {
      setExtDataDirCreateTime(null);
    }
    stopped = false;
  }

  private boolean stopped = false;

  @Override
  protected void onStop() {
    log.i("CoolReader.onStop() entering");
    // Donations support code
    super.onStop();
    stopped = true;
    // will close book at onDestroy()
    if (CLOSE_BOOK_ON_STOP) mReaderView.close();

    log.i("CoolReader.onStop() exiting");
  }

  public void onRequestPermissionsResult(
      int requestCode, String[] permissions, int[] grantResults) {
    log.i("CoolReader.onRequestPermissionsResult()");
    if (notificationPermission.onRequestPermissionsResult(requestCode, grantResults)) return;
    storageAccess().onRequestPermissionsResult(requestCode, permissions, grantResults);
  }

  private static Debug.MemoryInfo info = new Debug.MemoryInfo();
  private static Field[] infoFields = Debug.MemoryInfo.class.getFields();

  private static String dumpFields(Field[] fields, Object obj) {
    StringBuilder buf = new StringBuilder();
    try {
      for (Field f : fields) {
        if (buf.length() > 0) buf.append(", ");
        buf.append(f.getName());
        buf.append("=");
        buf.append(f.get(obj));
      }
    } catch (Exception e) {

    }
    return buf.toString();
  }

  public static void dumpHeapAllocation() {
    Debug.getMemoryInfo(info);
    log.d(
        "nativeHeapAlloc="
            + Debug.getNativeHeapAllocatedSize()
            + ", nativeHeapSize="
            + Debug.getNativeHeapSize()
            + ", info: "
            + dumpFields(infoFields, info));
  }

  @Override
  public void setCurrentTheme(InterfaceTheme theme) {
    super.setCurrentTheme(theme);
    if (mHomeFrame != null) mHomeFrame.onThemeChange(theme);
    if (mBrowser != null) mBrowser.onThemeChanged();
    if (mBrowserFrame != null) mBrowserFrame.onThemeChanged(theme);
    // getWindow().setBackgroundDrawable(theme.getActionBarBackgroundDrawableBrowser());
  }

  public void directoryUpdated(FileInfo dir, FileInfo selected) {
    if (dir != null) {
      if (dir.isOPDSRoot()) mHomeFrame.refreshOnlineCatalogs(true);
      else if (dir.isRecentDir()) mHomeFrame.refreshRecentBooks();
      if (mBrowser != null) mBrowser.refreshDirectory(dir, selected);
    }
  }

  public void directoryUpdated(FileInfo dir) {
    directoryUpdated(dir, null);
  }

  @Override
  public void onSettingsChanged(Properties props, Properties oldProps) {
    Properties changedProps = oldProps != null ? props.diff(oldProps) : props;
    updateFramesForSettings(props);
    applyChangedSettings(changedProps);
    updateReadingStateLabels();
    applyFullscreenAndValidate(changedProps);
  }

  private void updateFramesForSettings(Properties props) {
    if (mHomeFrame != null) {
      mHomeFrame.refreshOnlineCatalogs(true);
    }
    if (mReaderFrame != null) {
      mReaderFrame.updateSettings(props);
      if (mReaderView != null) mReaderView.updateSettings(props);
    }
  }

  private void applyChangedSettings(Properties changedProps) {
    for (Map.Entry<Object, Object> entry : changedProps.entrySet()) {
      String key = (String) entry.getKey();
      final String value = (String) entry.getValue();
      applyAppSetting(key, value);
      applyDbGroupSizeSetting(key, value);
    }
  }

  private static boolean isDbGroupSizeKey(String key) {
    return key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE)
        || key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_AUTHOR)
        || key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_SERIES)
        || key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_GENRES)
        || key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_TAGS)
        || key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_DATES);
  }

  private void applyDbGroupSizeSetting(final String key, final String value) {
    if (!isDbGroupSizeKey(key)) return;
    waitForCRDBService(() -> {
      BaseDB db = Services.getHistory().getMainDB(getDB());
      MainDB mainDb = (MainDB) db;
      if (key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE))
        mainDb.iMaxGroupSize = Integer.valueOf(value);
      else if (key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_AUTHOR))
        mainDb.iMaxGroupSizeAuthor = Integer.valueOf(value);
      else if (key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_SERIES))
        mainDb.iMaxGroupSizeSeries = Integer.valueOf(value);
      else if (key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_GENRES))
        mainDb.iMaxGroupSizeGenres = Integer.valueOf(value);
      else if (key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_TAGS))
        mainDb.iMaxGroupSizeTags = Integer.valueOf(value);
      else if (key.equals(PROP_APP_FILE_BROWSER_MAX_GROUP_SIZE_DATES))
        mainDb.iMaxGroupSizeDates = Integer.valueOf(value);
    });
  }

  private void updateReadingStateLabels() {
    BOOK_READING_STATE_NO_STATE = "[" + getString(R.string.book_state_none) + "]";
    BOOK_READING_STATE_TO_READ = "[" + getString(R.string.book_state_toread) + "]";
    BOOK_READING_STATE_READING = "[" + getString(R.string.book_state_reading) + "]";
    BOOK_READING_STATE_FINISHED = "[" + getString(R.string.book_state_finished) + "]";
    READ_ALOUD = getString(R.string.read_aloud);
  }

  private void applyFullscreenAndValidate(Properties changedProps) {
    // Show/Hide soft navbar after OptionDialog is closed.
    applyFullscreen(getWindow());
    if (!justCreated && isInterfaceCreated) {
      // Only after onStart()!
      if (cloudSync().handleSettingsChanged(changedProps)) return;
      validateSettings();
    }
  }

  protected boolean allowLowBrightness() {
    // override to force higher brightness in non-reading mode (to avoid black screen on some
    // devices when brightness level set to small value)
    return mCurrentFrame == mReaderFrame;
  }

  public ViewGroup getPreviousFrame() {
    return mPreviousFrame;
  }

  public boolean isPreviousFrameHome() {
    return mPreviousFrame != null && mPreviousFrame == mHomeFrame;
  }

  @SuppressWarnings("unchecked")
  void setCurrentFrame(ViewGroup newFrame) {
    if (newFrame == mReaderFrame) setCutoutMode(this.iCutoutMode);
    else setCutoutModeRaw(WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT);
    if (mCurrentFrame != newFrame) {
      // Stop autoscroll if frame is switched
      if (mCurrentFrame == mReaderFrame) if (mReaderView != null) mReaderView.stopAutoScroll();
      mPreviousFrame = mCurrentFrame;
      if ((newFrame.getClass()) != null) log.i("New current frame: " + newFrame.getClass());
      else log.i("New current frame: null");
      if (mCurrentFrame == mBrowserFrame) {
        FileBrowser.mListPosCacheOld = (HashMap<String, Integer>) FileBrowser.mListPosCache.clone();
      }
      mCurrentFrame = newFrame;
      setContentView(mCurrentFrame);
      mCurrentFrame.requestFocus();
      if (mCurrentFrame != mReaderFrame) releaseBacklightControl();
      if (mCurrentFrame == mHomeFrame) {
        // update recent books
        mHomeFrame.refreshRecentBooks();
        mHomeFrame.refreshFileSystemFolders(true);
        if (mHomeFrame.needRefreshOnlineCatalogs) refreshOPDSRootDirectory(false);
        setLastLocationRoot();
        mCurrentFrame.invalidate();
      }
      if ((mCurrentFrame == mReaderFrame) && (mPreviousFrame == mBrowserFrame)) {
        // post draw update
        BackgroundThread.instance()
            .postBackground(() ->
                BackgroundThread.instance()
                    .postGUI(
                        () -> {
                          // Strange bug on Onyx Poke 3/4 - page does not refreshes after browser
                          mReaderFrame.contentView.toggleScreenUpdateModeMode(true);
                          mReaderFrame.contentView.toggleScreenUpdateModeMode(false);
                        },
                        500));
      }
      if (mCurrentFrame == mBrowserFrame) {
        // update recent books directory
        mBrowser.refreshDirectory(Services.getScanner().getRecentDir(), null);
        // mBrowser.scrollToLastPos(true);
        // mBrowser.scrollToLastPos(false);
      } else {
        if (null != mBrowser) mBrowser.stopCurrentScan();
      }
      onUserActivity();
    }
  }

  public void showReader() {
    applyPageBackgroundToWindow();
    frameController().showReader();
    if (mReaderView != null) mReaderView.applyPendingLoadingOverlay();
  }

  public void showRootWindow() {
    frameController().showRootWindow();
  }

  public void showRootWindow(boolean setFrame) {
    frameController().showRootWindow(setFrame);
  }

  public void runInReader(final Runnable task) {
    if (null != mBrowser) mBrowser.stopCurrentScan();
    waitForCRDBService(() -> {
      if (mReaderFrame != null) {
        task.run();
        setCurrentFrame(mReaderFrame);
        if (mReaderView != null && mReaderView.getSurface() != null) {
          mReaderView.getSurface().setFocusable(true);
          mReaderView.getSurface().setFocusableInTouchMode(true);
          mReaderView.getSurface().requestFocus();
        } else {
          log.w("runInReader: mReaderView or mReaderView.getSurface() is null");
        }
      } else {
        mReaderView = new ReaderView(CoolReader.this, mEngine, settings());
        mReaderFrame = new ReaderViewLayout(CoolReader.this, mReaderView);
        mReaderFrame
            .getToolBar()
            .setOnActionHandler(item -> {
              if (mReaderView != null) mReaderView.onAction(item);
              return true;
            });
        task.run();
        setCurrentFrame(mReaderFrame);
        if (mReaderView.getSurface() != null) {
          mReaderView.getSurface().setFocusable(true);
          mReaderView.getSurface().setFocusableInTouchMode(true);
          mReaderView.getSurface().requestFocus();
        }
        mReaderView.setBatteryState(
            initialBatteryState, initialBatteryChargeConn, initialBatteryLevel);
        mReaderView.doEngineCommand(ReaderCommand.DCMD_SET_ROTATION_INFO_FOR_AA, screenRotation);
      }
    });
  }

  public boolean isBrowserCreated() {
    return mBrowserFrame != null;
  }

  private void runInBrowser(final Runnable task, final boolean dontShowBrowser) {
    frameController().runInBrowser(task, dontShowBrowser);
  }

  public void showBrowser() {
    runInBrowser(
        () -> {
          // do nothing, browser is shown
        },
        false);
  }

  public void showManual() {
    loadDocument("@manual", "", null, null, false);
  }

  public static final String OPEN_FILE_PARAM = "FILE_TO_OPEN";

  public void loadDocument(
      final String item,
      final Object fileLink,
      final Runnable doneCallback,
      final Runnable errorCallback,
      final boolean forceSync) {
    loadDocument(item, fileLink, doneCallback, errorCallback, forceSync, null);
  }

  public void loadDocument(
      final String item,
      final Object fileLink,
      final Runnable doneCallback,
      final Runnable errorCallback,
      final boolean forceSync,
      final Bookmark bmk) {
    if (item != null
        && item.length() > 4
        && item.regionMatches(true, item.length() - 4, ".pdf", 0, 4)) {
      File pdfFile = new File(item);
      if (pdfFile.isFile()) {
        try {
          pdfFile = pdfFile.getCanonicalFile();
        } catch (Exception e) {
          // keep the original path
        }
        convertPdfAndLoad(pdfFile, fileLink, doneCallback, errorCallback, forceSync, bmk);
        return;
      }
    }
    runInReader(() ->
        mReaderView.loadDocument(
            item,
            fileLink,
            forceSync
                ? () -> {
                  if (null != doneCallback) doneCallback.run();
                  if (bmk != null) {
                    mReaderView.goToBookmark(bmk);
                  }
                  cloudSync().saveCurrentBookToCloud();
                }
                : doneCallback,
            errorCallback));
  }

  /**
   * The engine copies a stream-loaded document into its own bookCache and replaces the FileInfo
   * with that copy. Restore the PDF identity (path, name, format) so the user only ever sees the
   * original PDF, and drop the cache-file history row.
   */
  private void restorePdfBookIdentity(File pdf) {
    BookInfo bookInfo = mReaderView.getBookInfo();
    if (bookInfo == null || bookInfo.getFileInfo() == null) return;
    FileInfo fi = bookInfo.getFileInfo();
    String cachePath = fi.pathname;
    if (!StrUtils.isEmptyStr(cachePath) && cachePath.contains("/cache/"))
      pdfCachePath = cachePath;
    applyPdfIdentityTo(fi);
    if (pdfCachePath != null && !pdfCachePath.equals(fi.pathname)) {
      PdfConverter.registerIdentity(pdfCachePath, pdf.getAbsolutePath());
      // Drop the cache identity from the in-memory history as well, otherwise the same document
      // is listed twice (cache copy + PDF).
      Services.getHistory().removeBookInfoByPath(getDB(), pdfCachePath, true, false);
      getDB().deleteBookByPath(pdfCachePath);
      fixCurPosFiles(pdf);
    }
    // The stream load registered the cache file as "last book" and in the history; replace it
    // with the real PDF so the home screen shows the document the user actually opened.
    Services.getHistory().updateBookAccess(bookInfo, 0);
    setLastBook(fi.getPathName());
    getDB().saveBookInfo(bookInfo);
  }

  /** Stores the rendered first-page cover once the book row exists in the database. */
  private void savePendingPdfCover(File pdf) {
    final byte[] cover = pendingPdfCover;
    pendingPdfCover = null;
    if (cover == null) return;
    // Never overwrite a good cover with undecodable data.
    android.graphics.BitmapFactory.Options bounds = new android.graphics.BitmapFactory.Options();
    bounds.inJustDecodeBounds = true;
    android.graphics.BitmapFactory.decodeByteArray(cover, 0, cover.length, bounds);
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
      L.w("skipping invalid PDF cover: " + bounds.outWidth + "x" + bounds.outHeight);
      return;
    }
    final File pdfFile = pdf;
    final String canonical = pdfFile.getAbsolutePath();
    final String sdcardAlias =
        canonical.startsWith("/storage/emulated/0/")
            ? "/sdcard/" + canonical.substring("/storage/emulated/0/".length())
            : null;
    // The cover DB may still be closed right after the book is opened: retry a few times.
    for (int delay : new int[] {1000, 4000, 10000}) {
      BackgroundThread.instance()
          .postGUI(
              () ->
                  BackgroundThread.instance()
                      .postBackground(
                          () -> {
                            org.coolreader.db.CRDBService.LocalBinder db = getDB();
                            if (db == null) return; // service may be disconnected already
                            db.loadBookCoverpage(
                                new FileInfo(canonical),
                                (fileInfo, existing) -> {
                                  // Keep an already stored cover: re-saving clears the in-memory
                                  // bitmap and makes the home cover flicker/disappear.
                                  if (existing != null && existing.length > 0) return;
                                  Services.getCoverpageManager()
                                      .setCoverpageData(db, new FileInfo(canonical), cover);
                                  BackgroundThread.instance()
                                      .postGUI(
                                          () -> {
                                            if (mHomeFrame != null)
                                              mHomeFrame.refreshCurrentBook();
                                          });
                                });
                          }),
              delay);
    }
  }

  /** Rewrites cur_pos*.json so that safe-mode detection sees the PDF and not the engine cache. */
  private void fixCurPosFiles(File pdf) {
    for (boolean is0 : new boolean[] {true, false}) {
      Bookmark bmk = readCurPosFile(is0);
      if (bmk == null || StrUtils.isEmptyStr(bmk.bookPath)) continue;
      if (!"stream".equals(bmk.bookPath) && !bmk.bookPath.contains("/cache/bookCache/")) continue;
      bmk.bookFile = pdf.getName();
      bmk.bookPath = pdf.getAbsolutePath();
      bmk.bookFileArc = "";
      saveCurPosFile(is0, new GsonBuilder().setPrettyPrinting().create().toJson(bmk));
    }
  }

  /** Converts a PDF to HTML in the background and then opens the generated book. */
  private void convertPdfAndLoad(
      final File pdf,
      final Object fileLink,
      final Runnable doneCallback,
      final Runnable errorCallback,
      final boolean forceSync,
      final Bookmark bmk) {
    currentPdfFile = pdf;
    mEngine.showProgress(0, getString(R.string.pdf_converting), "");
    BackgroundThread.instance()
        .postBackground(
            () -> {
              try {
                File html =
                    PdfConverter.convert(
                        this,
                        pdf,
                        percent ->
                            mEngine.showProgress(
                                percent * 100, getString(R.string.pdf_converting), ""));
                // Render now, but store after the book row exists (see restorePdfBookIdentity):
                // saving a cover for an unknown book is a no-op.
                pendingPdfCover = PdfConverter.renderCover(this, pdf);
                BackgroundThread.instance()
                    .postGUI(
                        () -> {
                          mEngine.hideProgress();
                          runInReader(
                              () -> {
                                // Load the generated HTML from a buffer but keep the PDF path as
                                // the book identity, so the user never sees the cache file.
                                try (java.io.InputStream is =
                                    new java.io.FileInputStream(html)) {
                                  Runnable onLoaded =
                                      () -> {
                                        restorePdfBookIdentity(pdf);
                                        // The engine may replace the FileInfo in
                                        // updateLoadedBookInfo() right after the load callback,
                                        // so restore it once more.
                                        BackgroundThread.instance()
                                            .postGUI(
                                                () -> {
                                                  restorePdfBookIdentity(pdf);
                                                  savePendingPdfCover(pdf);
                                                },
                                                800);
                                        if (doneCallback != null) doneCallback.run();
                                      };
                                  mReaderView.loadDocumentFromStream(
                                      is, pdf.getAbsolutePath(), onLoaded, errorCallback);
                                } catch (Exception e) {
                                  L.e("PDF buffer open failed", e);
                                  if (errorCallback != null) errorCallback.run();
                                }
                              });
                        });
              } catch (Exception e) {
                L.e("PDF conversion failed", e);
                BackgroundThread.instance()
                    .postGUI(
                        () -> {
                          mEngine.hideProgress();
                          showToast(getString(R.string.pdf_conversion_failed) + ": " + e.getMessage());
                          if (errorCallback != null) errorCallback.run();
                        });
              }
            });
  }

  public void pictureCame(final String item) {
    PictureCameDialog dlg = new PictureCameDialog(CoolReader.this, item, "", "");
    dlg.show();
  }

  public void loadDocumentFromUri(Uri uri, Runnable doneCallback, Runnable errorCallback) {
    runInReader(() -> {
      ContentResolver contentResolver = getContentResolver();
      try {
        InputStream inputStream = contentResolver.openInputStream(uri);
        // TODO: Fix this
        // Don't save the last opened document from the stream in the cloud, since we still cannot
        // open it later in this program.
        mReaderView.loadDocumentFromStream(inputStream, uri.getPath(), doneCallback, errorCallback);
      } catch (Exception e) {
        errorCallback.run();
      }
    });
  }

  public void loadDocumentFromUriExt(Uri uri, String uriString) {
    loadDocumentFromUri(
        uri,
        null,
        () ->
            BackgroundThread.instance()
                .postGUI(
                    () -> {
                      // if document not loaded show error & then root window
                      ErrorDialog errDialog =
                          new ErrorDialog(
                              CoolReader.this,
                              CoolReader.this.getString(R.string.error),
                              CoolReader.this.getString(R.string.cant_open_file, uriString));
                      errDialog.setOnDismissListener(dialog -> showRootWindow());
                      errDialog.show();
                    },
                    500));
  }

  public void loadDocumentFromStream(
      final InputStream is, final String path, Runnable doneCallback, Runnable errorCallback) {
    runInReader(() -> {
      try {
        mReaderView.loadDocumentFromStream(is, path, doneCallback, errorCallback);
      } catch (Exception e) {
        if (errorCallback != null) errorCallback.run();
      }
    });
  }

  public void loadDocument(FileInfo item, boolean forceSync) {
    loadDocument(item, null, null, forceSync);
  }

  public void loadDocument(
      FileInfo item, Runnable doneCallback, Runnable errorCallback, boolean forceSync) {
    log.d("Activities.loadDocument(" + item.pathname + ")");
    Object link = item.documentFile;
    if (link == null) link = "";
    loadDocument(item.getPathName(), link, doneCallback, errorCallback, forceSync);
  }

  public void loadDocument(
      FileInfo item,
      Runnable doneCallback,
      Runnable errorCallback,
      boolean forceSync,
      Bookmark bmk) {
    log.d("Activities.loadDocument(" + item.pathname + ")");
    Object link = item.documentFile;
    if (link == null) link = "";
    loadDocument(item.getPathName(), link, doneCallback, errorCallback, forceSync, bmk);
  }

  /**
   * When current book is opened, switch to previous book.
   *
   * @param errorCallback
   */
  public void loadPreviousDocument(Runnable errorCallback) {
    BookInfo bi = Services.getHistory().getPreviousBook();
    if (bi != null && bi.getFileInfo() != null) {
      log.i("loadPreviousDocument() is called, prevBookName = " + bi.getFileInfo().getPathName());
      loadDocument(bi.getFileInfo(), null, errorCallback, true);
      return;
    }
    errorCallback.run();
  }

  public void showOpenedBook() {
    showReader();
  }

  public static final String OPEN_DIR_PARAM = "DIR_TO_OPEN";

  public void showBrowser(final FileInfo dir, String addFilter) {
    String pathname = "";
    if (dir != null) pathname = dir.pathname;
    runInBrowser(
        () -> mBrowser.showDirectory(dir, null, addFilter, null, -1),
        FileInfo.RESCAN_LIBRARY_TAG.equals(pathname));
  }

  public void showBrowser(final String dir) {
    runInBrowser(
        () -> mBrowser.showDirectory(Services.getScanner().pathToFileInfo(dir), null, "", null, -1),
        FileInfo.RESCAN_LIBRARY_TAG.equals(dir));
  }

  public void showBrowser(final String dir, String addFilter) {
    runInBrowser(
        () ->
            mBrowser.showDirectory(
                Services.getScanner().pathToFileInfo(dir), null, addFilter, null, -1),
        FileInfo.RESCAN_LIBRARY_TAG.equals(dir));
  }

  public void showBrowser(final String dir, Object params) {
    runInBrowser(
        () ->
            mBrowser.showDirectory(Services.getScanner().pathToFileInfo(dir), null, "", params, -1),
        FileInfo.RESCAN_LIBRARY_TAG.equals(dir));
  }

  public void showRecentBooks() {
    log.d("Activities.showRecentBooks() is called");
    runInBrowser(() -> mBrowser.showRecentBooks(), false);
  }

  public void showOnlineCatalogs() {
    log.d("Activities.showOnlineCatalogs() is called");
    runInBrowser(() -> mBrowser.showOPDSRootDirectory(), false);
  }

  public void showDirectory(FileInfo path, String addFilter) {
    log.d("Activities.showDirectory(" + path + ") is called");
    showBrowser(path, addFilter);
  }

  public void showCatalog(final FileInfo path, String addFilter) {
    log.d("Activities.showCatalog(" + path + ") is called");
    runInBrowser(() -> mBrowser.showDirectory(path, null, addFilter, null, -1), false);
  }

  public void setBrowserTitle(String title, FileInfo dir) {
    if (mBrowserFrame != null) mBrowserFrame.setBrowserTitle(title, dir);
  }

  public void setBrowserProgressStatus(boolean enable) {
    if (mBrowserFrame != null) mBrowserFrame.setBrowserProgressStatus(enable);
  }

  public void setBrowserBottomBar(boolean isLitres) {
    if (mBrowserFrame != null) mBrowserFrame.setBrowserBottomBar(isLitres);
  }

  // Dictionary support

  public interface DictionaryCallback {
    boolean showDicToast();

    boolean saveToHist();

    void done(String result, String dslStruct);

    void fail(Exception e, String msg);
  }

  private DictionaryController dictionaryController;
  private BookStatusController bookStatusController;
  private CloudSyncController cloudSync;
  private SettingsMigrationController settingsMigration;
  private ReadingStatsController readingStats;
  private PageTurnDetector pageTurnDetector;
  private StorageAccessController storageAccess;
  private IntentController intentController;
  private BookActionsController bookActions;
  private FrameController frameController;
  private TtsLauncher ttsLauncher;

  private TtsLauncher ttsLauncher() {
    if (ttsLauncher == null) ttsLauncher = new TtsLauncher(this);
    return ttsLauncher;
  }

  private FrameController frameController() {
    if (frameController == null) frameController = new FrameController(this);
    return frameController;
  }

  private CloudSyncController cloudSync() {
    if (cloudSync == null) cloudSync = new CloudSyncController(this);
    return cloudSync;
  }

  SettingsMigrationController settingsMigration() {
    if (settingsMigration == null) settingsMigration = new SettingsMigrationController(this);
    return settingsMigration;
  }

  private ReadingStatsController readingStats() {
    if (readingStats == null) readingStats = new ReadingStatsController(this);
    return readingStats;
  }

  private PageTurnDetector pageTurnDetector() {
    if (pageTurnDetector == null) pageTurnDetector = new PageTurnDetector(this);
    return pageTurnDetector;
  }

  StorageAccessController storageAccess() {
    if (storageAccess == null) storageAccess = new StorageAccessController(this);
    return storageAccess;
  }

  private IntentController intentController() {
    if (intentController == null) intentController = new IntentController(this);
    return intentController;
  }

  private BookActionsController bookActions() {
    if (bookActions == null) bookActions = new BookActionsController(this);
    return bookActions;
  }

  private BookInfoController bookInfoController;

  private BookInfoController bookInfoController() {
    if (bookInfoController == null) bookInfoController = new BookInfoController(this);
    return bookInfoController;
  }

  private BookStatusController bookStatusController() {
    if (bookStatusController == null) bookStatusController = new BookStatusController(this);
    return bookStatusController;
  }

  private DictionaryController dictionaryController() {
    if (dictionaryController == null)
      dictionaryController = new DictionaryController(this, mDictionaries);
    return dictionaryController;
  }

  public void findInDictionary(String s, boolean fullScreen, View view) {
    dictionaryController().findInDictionary(s, fullScreen, view);
  }

  public void findInDictionary(String s, boolean fullScreen, View view, DictionaryCallback dcb) {
    dictionaryController().findInDictionary(s, fullScreen, view, dcb);
  }

  /** Lookup after an explicit dictionary choice: do not replace it with a user-dic card. */
  public void findInDictionaryNoUserDic(String s, boolean fullScreen, View view) {
    dictionaryController().findInDictionary(s, fullScreen, view, null, false);
  }

  public Dictionaries.DictInfo getCurOrFirstOnlineDic() {
    return dictionaryController().getCurOrFirstOnlineDic();
  }

  public void showDictionary(boolean fullScreen) {
    dictionaryController().showDictionary(fullScreen);
  }

  @Override
  protected void onActivityResult(int requestCode, int resultCode, Intent intent) {
    try {
      mDictionaries.onActivityResult(requestCode, resultCode, intent);
    } catch (DictionaryException e) {
      showToast(e.getMessage());
    }

    cloudSync().handleActivityResult(requestCode, resultCode, intent);
    if (requestCode == REQUEST_CODE_OPEN_DOCUMENT_TREE) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        if (resultCode == Activity.RESULT_OK) {
          switch (mOpenDocumentTreeCommand) {
            case ODT_CMD_DEL_FILE:
              if (mOpenDocumentTreeArg != null && !mOpenDocumentTreeArg.isDirectory) {
                Uri sdCardUri = intent.getData();
                DocumentFile documentFile = null;
                if (null != sdCardUri)
                  documentFile = Utils.getDocumentFile(mOpenDocumentTreeArg, this, sdCardUri);
                if (null != documentFile) {
                  if (documentFile.delete()) {
                    Services.getHistory().removeBookInfo(getDB(), mOpenDocumentTreeArg, true, true);
                    final FileInfo dirToUpdate = mOpenDocumentTreeArg.parent;
                    if (null != dirToUpdate)
                      BackgroundThread.instance().postGUI(() -> directoryUpdated(dirToUpdate), 700);
                    updateExtSDURI(mOpenDocumentTreeArg, sdCardUri);
                  } else {
                    showToast(R.string.could_not_delete_file, mOpenDocumentTreeArg);
                  }
                } else {
                  showToast(R.string.could_not_delete_on_sd);
                }
              }
              break;
            case ODT_CMD_DEL_FOLDER:
              if (mOpenDocumentTreeArg != null && mOpenDocumentTreeArg.isDirectory) {
                Uri sdCardUri = intent.getData();
                DocumentFile documentFile = null;
                if (null != sdCardUri)
                  documentFile = Utils.getDocumentFile(mOpenDocumentTreeArg, this, sdCardUri);
                if (null != documentFile) {
                  if (documentFile.exists()) {
                    updateExtSDURI(mOpenDocumentTreeArg, sdCardUri);
                    bookActions().deleteFolder(mOpenDocumentTreeArg);
                  }
                } else {
                  showToast(R.string.could_not_delete_on_sd);
                }
              }
              break;
            case ODT_CMD_SAVE_LOGCAT:
              if (mOpenDocumentTreeArg != null) {
                Uri uri = intent.getData();
                if (null != uri) {
                  DocumentFile docFolder = DocumentFile.fromTreeUri(this, uri);
                  if (null != docFolder) {
                    DocumentFile file =
                        docFolder.createFile("text/x-log", mOpenDocumentTreeArg.getFilename());
                    if (null != file) {
                      try {
                        OutputStream ostream = getContentResolver().openOutputStream(file.getUri());
                        if (null != ostream) {
                          saveLogcat(file.getName(), ostream);
                          ostream.close();
                        } else {
                          log.e("logcat: failed to open stream!");
                        }
                      } catch (Exception e) {
                        log.e("logcat: " + e);
                      }
                    } else {
                      log.e("logcat: can't create file!");
                    }
                  }
                } else {
                  log.d("logcat creation canceled by user");
                }
              }
              break;
            case ODT_CMD_SELECT_OTG:
              if (mOpenDocumentTreeArg != null) {
                if (intent.getData() != null) {
                  Uri usbOtgRoot = intent.getData();
                  usbDevices.put(mOpenDocumentTreeArg.pathname, usbOtgRoot);
                  // SingletonUsbOtg.getInstance().setUsbOtgRoot(usbOtgRoot);
                }
              }
              mOpenDocumentTreeArg = null;
              break;
            case ODT_CMD_OPEN_FILE:
              if (intent != null) {
                intent.setAction(Intent.ACTION_VIEW);
                processIntent(intent);
              } else {
                showToast(R.string.cannot_open_file);
              }
              break;
          }
          mOpenDocumentTreeArg = null;
        }
      }
    } // if (requestCode == REQUEST_CODE_OPEN_DOCUMENT_TREE)
    else if (requestCode == REQUEST_CODE_CHOOSE_DIR) {
      try {
        if (resultCode == DirectoryChooserActivity.RESULT_CODE_DIR_SELECTED) {
          if (dirChosenCallback != null)
            dirChosenCallback.folderSelected(
                intent.getStringExtra(DirectoryChooserActivity.RESULT_SELECTED_DIR));
        }
      } finally {
        // do nothing
      }
    }
    requestCode = 0;
  }

  public void setDict(String id) {
    dictionaryController().setDict(id);
  }

  public void setDict2(String id) {
    dictionaryController().setDict2(id);
  }

  public void setDict3(String id) {
    dictionaryController().setDict3(id);
  }

  public void setDict4(String id) {
    dictionaryController().setDict4(id);
  }

  public void setDict5(String id) {
    dictionaryController().setDict5(id);
  }

  public void setDict6(String id) {
    dictionaryController().setDict6(id);
  }

  public void setDict7(String id) {
    dictionaryController().setDict7(id);
  }

  public void setDict8(String id) {
    dictionaryController().setDict8(id);
  }

  public void setDict9(String id) {
    dictionaryController().setDict9(id);
  }

  public void setDict10(String id) {
    mDictionaries.setDict10(id, this);
  }

  public void setDictWordCorrection(String id) {
    mDictWordCorrrection = false;
    if (id.equals("1")) mDictWordCorrrection = true;
  }

  public void setShowUserDicPanel(String id) {
    mShowUserDicPanel = false;
    if (!id.equals("0")) mShowUserDicPanel = true;
  }

  public void setDictLongtapChange(String id) {
    mDictLongtapChange = false;
    if (id.equals("1")) mDictLongtapChange = true;
  }

  public void setToolbarAppearance(String id) {
    mOptionAppearance = id;
  }

  public String getToolbarAppearance() {
    return mOptionAppearance;
  }

  public void showAboutDialog() {
    AboutDialog dlg = new AboutDialog(this);
    dlg.show();
  }

  // TTS
  private static final long INIT_TTS_TIMEOUT = 10000; // 10 sec.

  // Pausing TTS on incoming call. In the normal mode audio focus handles calls by itself,
  // so READ_PHONE_STATE is needed only for "play with lock" mode, where audio focus changes are
  // ignored.
  // The permission is requested only when the user turns that mode on (requestIfDenied = true).
  public void ensurePhoneStateHandler(boolean requestIfDenied) {
    if (phoneStateChangeHandlerInstalled) return;
    boolean readPhoneStateIsAvailable;
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      readPhoneStateIsAvailable =
          checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
              == PackageManager.PERMISSION_GRANTED;
    } else readPhoneStateIsAvailable = true;
    if (!readPhoneStateIsAvailable) {
      // assumed Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
      if (requestIfDenied) storageAccess().requestReadPhoneStatePermissions();
    } else {
      // On Android API less than 23 phone read state permission is granted
      // after application install (permission requested while application installing).
      log.i("read phone state permission already GRANTED, registering phone activity handler...");
      PhoneStateReceiver.setPhoneActivityHandler(() -> {
        if (mReaderView != null) {
          mReaderView.pauseTTS();
          mReaderView.save();
        }
      });
      phoneStateChangeHandlerInstalled = true;
    }
  }

  public void initTTS(TTSControlServiceAccessor.Callback callback /*, boolean quiet*/) {
    ttsLauncher().initTTS(callback);
  }

  private void doInitTTS(TTSControlServiceAccessor.Callback callback /*, boolean quiet*/) {
    ttsLauncher().doInitTTS(callback);
  }

  public void showOptionsDialog(final OptionsDialog.Mode mode) {
    if (mode == OptionsDialog.Mode.BROWSER) {
      optionsFilter = "";
      showOptionsDialogExt(OptionsDialog.Mode.READER, PROP_FILEBROWSER_TITLE);
    } else
      BackgroundThread.instance()
          .postBackground(() -> {
            final String[] mFontFaces = Engine.getFontFaceList();
            final String[] mFontFacesFiles = Engine.getFontFaceAndFileNameList();
            BackgroundThread.instance()
                .executeGUI(() -> {
                  OptionsDialog.toastShowCnt++;
                  // if (OptionsDialog.toastShowCnt < 5)
                  // showToast(getString(R.string.settings_info));
                  if (ttsControlServiceAccessor == null) doInitTTS(null /*, true*/);
                  // if (optionsDialog == null)
                  optionsDialog = new OptionsDialog(CoolReader.this);
                  optionsDialog.init(
                      CoolReader.this,
                      mode,
                      mReaderView,
                      mFontFaces,
                      mFontFacesFiles,
                      null,
                      ttsControlServiceAccessor);
                  optionsDialog.show();
                });
          });
  }

  public void showOptionsDialogTab(final OptionsDialog.Mode mode, int tab) {
    if (mode == OptionsDialog.Mode.BROWSER) {
      optionsFilter = "";
      showOptionsDialogExt(OptionsDialog.Mode.READER, PROP_FILEBROWSER_TITLE);
    } else
      BackgroundThread.instance()
          .postBackground(() -> {
            final String[] mFontFaces = Engine.getFontFaceList();
            final String[] mFontFacesFiles = Engine.getFontFaceAndFileNameList();
            BackgroundThread.instance()
                .executeGUI(() -> {
                  if (ttsControlServiceAccessor == null) doInitTTS(null /*, true*/);
                  // if (optionsDialog == null)
                  optionsDialog = new OptionsDialog(CoolReader.this);
                  optionsDialog.init(
                      CoolReader.this,
                      mode,
                      mReaderView,
                      mFontFaces,
                      mFontFacesFiles,
                      null,
                      ttsControlServiceAccessor);
                  optionsDialog.selectedTab = tab;
                  optionsDialog.show();
                });
          });
  }

  public void showOptionsDialogExt(final OptionsDialog.Mode mode, final String selectOption) {
    showOptionsDialogExt(mode, selectOption, null);
  }

  public void showOptionsDialogExt(
      final OptionsDialog.Mode mode, final String selectOption, TTSControlBinder tts) {
    BackgroundThread.instance()
        .postBackground(() -> {
          final String[] mFontFaces = Engine.getFontFaceList();
          final String[] mFontFacesFiles = Engine.getFontFaceAndFileNameList();
          BackgroundThread.instance()
              .executeGUI(() -> {
                if ((!selectOption.equals(PROP_FILEBROWSER_TITLE)) && (selectOption == null)) {
                  OptionsDialog.toastShowCnt++;
                  // if (OptionsDialog.toastShowCnt < 5)
                  // showToast(getString(R.string.settings_info));
                }
                if (ttsControlServiceAccessor == null) doInitTTS(null /*, true*/);
                // if (optionsDialog == null)
                optionsDialog = new OptionsDialog(CoolReader.this);
                optionsDialog.init(
                    CoolReader.this,
                    mode,
                    mReaderView,
                    mFontFaces,
                    mFontFacesFiles,
                    tts,
                    ttsControlServiceAccessor);
                optionsDialog.selectedOption = selectOption;
                optionsDialog.show();
              });
        });
  }

  public void AskBookStars(FileInfo book) {
    bookStatusController().askBookStars(book);
  }

  public void updateCurrentPositionStatus(
      FileInfo book, Bookmark position, PositionProperties props) {
    if (getReaderView() == null) return;
    mReaderFrame.getStatusBar().updateCurrentPositionStatus(book, position, props);
    mReaderFrame.getUserDicPanel().updateCurrentPositionStatus(book, position, props);
    // showToast("sd "+props.pageNumber);
    // showToast("sdc "+props.pageCount);
    boolean bDontAsk = settings().getBool(Settings.PROP_APP_HIDE_STATE_DIALOGS, false);
    if ((!bDontAsk)
        && ((!book.askedMarkRead)
            && (book.getReadingState() != FileInfo.STATE_FINISHED)
            && (props.pageNumber + 1 == props.pageCount))) {
      book.askedMarkRead = true;
      int iSyncVariant2 = settings().getInt(PROP_CLOUD_SYNC_VARIANT, 0);
      final FileInfo book1 = book;
      BackgroundThread.instance()
          .postGUI(
              () -> {
                ArrayList<String> sButtons = new ArrayList<>();
                sButtons.add("*" + getString(R.string.mark_book_as_read));
                if (iSyncVariant2 == 2)
                  sButtons.add(getString(R.string.str_yes_and_del_pos)); // only for yandex
                sButtons.add(getString(R.string.str_yes));
                sButtons.add(getString(R.string.str_no));
                SomeButtonsToolbarDlg.showDialog(
                    this,
                    getReaderView().getSurface(),
                    10,
                    true,
                    "",
                    sButtons,
                    null,
                    (o22, btnPressed) -> {
                      if (btnPressed.equals(getString(R.string.str_yes))) {
                        setBookState(book1, FileInfo.STATE_FINISHED);
                        AskBookStars(book1);
                      }
                      if (btnPressed.equals(getString(R.string.str_yes_and_del_pos))) {
                        setBookState(book1, FileInfo.STATE_FINISHED);
                        AskBookStars(book1);
                        CloudSync.loadFromJsonInfoFileList(
                            this,
                            CloudSync.CLOUD_SAVE_READING_POS,
                            false,
                            iSyncVariant2 == 1,
                            CloudAction.DELETE_FILES,
                            false);
                      }
                    });
              },
              200);
    }
    checkAskReading(book, props, 13, false);
  }

  public void setBookState(FileInfo book1, int state) {
    bookStatusController().setBookState(book1, state);
  }

  public void setBookRate(FileInfo book1, int rate) {
    bookStatusController().setBookRate(book1, rate);
  }

  public void setBookRateAndReadingState(FileInfo book1, int rate, int state) {
    bookStatusController().setBookRateAndReadingState(book1, rate, state);
  }

  public boolean willBeCheckAskReading(FileInfo book, PositionProperties props, int pagesCnt) {
    return bookStatusController().willBeCheckAskReading(book, props, pagesCnt);
  }

  public void checkAskReading(
      FileInfo book, PositionProperties props, int pagesCnt, final boolean openBrowser) {
    bookStatusController().checkAskReading(book, props, pagesCnt, openBrowser);
  }

  @Override
  protected void setDimmingAlpha(int dimmingAlpha) {
    if (mReaderView != null) mReaderView.setDimmingAlpha(dimmingAlpha);
  }

  public void showReaderMenu() {
    //
    if (mReaderFrame != null) {
      mReaderFrame.showMenu();
    }
  }

  public void sendBookFragment(BookInfo bookInfo, String chapter, String text) {
    final Intent emailIntent = new Intent(android.content.Intent.ACTION_SEND);
    emailIntent.setType("text/plain");
    emailIntent.putExtra(
        android.content.Intent.EXTRA_SUBJECT,
        (bookInfo.getFileInfo().getAuthors()
                + " "
                + bookInfo.getFileInfo().getTitle()
                + " "
                + chapter)
            .trim());
    emailIntent.putExtra(android.content.Intent.EXTRA_TEXT, text);
    startActivity(Intent.createChooser(emailIntent, null));
  }

  public void showBookmarksDialog(final boolean bOnlyChoose, final Object obj) {
    BackgroundThread.instance()
        .executeGUI(() -> {
          BookmarksDlg dlg = new BookmarksDlg(CoolReader.this, mReaderView, null, bOnlyChoose, obj);
          dlg.show();
        });
  }

  public void openURL(String url, boolean withAsking) {
    if (!withAsking) {
      try {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setData(Uri.parse(url));
        startActivity(i);
      } catch (Exception e) {
        log.e("Exception " + e + " while trying to open URL " + url);
        showToast("Cannot open URL " + url);
      }
    } else {
      ArrayList<String> sButtons = new ArrayList<>();
      sButtons.add("*" + getString(R.string.open_url, url));
      sButtons.add(getString(R.string.open_url_browser));
      sButtons.add(getString(R.string.open_url_kr));
      sButtons.add(getString(R.string.open_url_cancel));
      View anch = mCurrentFrame;
      if (mCurrentFrame == mReaderFrame) anch = getReaderView().getSurface();
      SomeButtonsToolbarDlg.showDialog(
          this,
          anch,
          10,
          true,
          "",
          sButtons,
          null,
          (o22, btnPressed) -> {
            if (btnPressed.equals(getString(R.string.open_url_browser))) {
              try {
                Intent i = new Intent(Intent.ACTION_VIEW);
                i.setData(Uri.parse(url));
                startActivity(i);
              } catch (Exception e) {
                log.e("Exception " + e + " while trying to open URL " + url);
                showToast("Cannot open URL " + url);
              }
            }
            if (btnPressed.equals(getString(R.string.open_url_kr))) {
              intentController().processIntentContent("", url, "");
              return;
            }
          });
    }
  }

  public boolean isBookOpened() {
    if (mReaderView == null) return false;
    return mReaderView.isBookLoaded();
  }

  public void closeBookIfOpened(FileInfo book) {
    if (mReaderView == null) return;
    mReaderView.closeIfOpened(book);
  }

  public void askDeleteBook(final FileInfo item, FileBrowser.FileInfoCallbackExt cb) {
    bookActions().askDeleteBook(item, cb);
  }

  public void askMoveBook(final FileInfo item, FileBrowser.FileInfoCallbackExt cb) {
    bookActions().askMoveBook(item, cb);
  }

  public void DeleteRecursive(File dir, FileInfo fi) {
    if (dir.isDirectory()) {
      String[] children = dir.list();
      for (int i = 0; i < children.length; i++) {
        File temp = new File(dir, children[i]);
        if (temp.isDirectory()) {
          DeleteRecursive(temp, null);
        } else {
          FileInfo item = new FileInfo(temp);
          closeBookIfOpened(item);
          FileInfo file = Services.getScanner().findFileInTree(item);
          if (file == null) file = item;
          if (file.deleteFile()) {
            Services.getHistory().removeBookInfo(getDB(), file, true, true);
          }
          //					boolean b = temp.delete();
          //					if (b == false)
          //					{
          //						Log.d("DeleteRecursive", "DELETE FAIL");
          //					}
        }
      }
    }
    dir.delete();
    if (fi != null) {
      if (fi.parent != null) directoryUpdated(fi.parent);
      else directoryUpdated(fi);
    }
  }

  public void askDeleteRecent(final FileInfo item) {
    askConfirmation(
        R.string.win_title_confirm_history_record_delete,
        () ->
            waitForCRDBService(() -> {
              Services.getHistory().removeBookInfo(getDB(), item, true, false);
              directoryUpdated(Services.getScanner().createRecentRoot());
            }));
  }

  public void askDeleteCatalog(final FileInfo item) {
    askConfirmation(
        R.string.win_title_confirm_catalog_delete,
        () -> {
          if (item != null && item.isOPDSDir()) {
            waitForCRDBService(() -> {
              getDB().removeOPDSCatalog(item.id);
              directoryUpdated(Services.getScanner().createOPDSRoot());
            });
          }
        });
  }

  public void askDeleteCalibreCatalog(final FileInfo item) {
    askConfirmation(
        R.string.win_title_confirm_catalog_delete,
        () -> {
          if (item != null && item.isCalibreRoot()) {
            waitForCRDBService(() -> {
              getDB().removeCalibreCatalog(item.id);
              directoryUpdated(Services.getScanner().createCalibreRoot());
              refreshOPDSRootDirectory(true);
            });
          }
        });
  }

  public void askDeleteFolder(final FileInfo item) {
    bookActions().askDeleteFolder(item);
  }

  public void createLogcatFile() {
    final SimpleDateFormat format =
        new SimpleDateFormat("'kr-'yyyy-MM-dd_HH_mm_ss'.log'", Locale.US);
    FileInfo dir = Services.getScanner().getSharedDownloadDirectory();
    if (null == dir) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
        log.d("logcat: no access to download directory, opening document tree...");
        askConfirmation(
            R.string.confirmation_select_folder_for_log,
            () -> {
              mOpenDocumentTreeCommand = ODT_CMD_SAVE_LOGCAT;
              mOpenDocumentTreeArg = new FileInfo(format.format(new Date()));
              Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
              startActivityForResult(intent, REQUEST_CODE_OPEN_DOCUMENT_TREE);
            });
      } else {
        log.e("Can't create logcat file: no access to download directory!");
      }
    } else {
      try {
        File outputFile = new File(dir.pathname, format.format(new Date()));
        FileOutputStream ostream = new FileOutputStream(outputFile);
        saveLogcat(outputFile.getCanonicalPath(), ostream);
      } catch (Exception e) {
        log.e("createLogcatFile: " + e);
      }
    }
  }

  private void saveLogcat(String fileName, OutputStream ostream) {
    Date since = getLastLogcatDate();
    Date now = new Date();
    if (LogcatSaver.saveLogcat(since, ostream)) {
      setLastLogcatDate(now);
      log.i("logcat saved to file " + fileName);
      // showToast("Logcat saved to " + fileName);
      BackgroundThread.instance()
          .postGUI(
              () -> {
                ArrayList<String> sButtons = new ArrayList<>();
                sButtons.add("*" + getString(R.string.notice_log_saved_to_, fileName));
                sButtons.add(getString(R.string.str_yes));
                sButtons.add(getString(R.string.str_no));
                View anch = mCurrentFrame;
                if (mCurrentFrame == mReaderFrame) anch = getReaderView().getSurface();
                // if (mCurrentFrame == mHomeFrame) anch = mHomeFrame.;
                SomeButtonsToolbarDlg.showDialog(
                    this,
                    anch,
                    10,
                    true,
                    "",
                    sButtons,
                    null,
                    (o22, btnPressed) -> {
                      if (btnPressed.equals(getString(R.string.str_yes))) {
                        File f = new File(fileName);
                        Uri path =
                            FileProvider.getUriForFile(
                                this, FlavourConstants.FILE_PROVIDER_NAME, f);
                        Intent emailIntent = new Intent(Intent.ACTION_SEND);
                        // set the type to 'email'
                        emailIntent.setType("vnd.android.cursor.dir/email");
                        // the attachment
                        emailIntent.putExtra(Intent.EXTRA_STREAM, path);
                        // the mail subject
                        emailIntent.putExtra(Intent.EXTRA_SUBJECT, "KnownReader logcat file");
                        startActivity(
                            Intent.createChooser(
                                emailIntent, getString(R.string.send_logcat) + "..."));
                      }
                    });
              },
              200);
    } else {
      log.e("Failed to save logcat to " + fileName);
      showToast("Failed to save logcat to " + fileName);
    }
  }

  public void saveSetting(String name, String value) {
    if (mReaderView != null) mReaderView.saveSetting(name, value);
  }

  public void editBookInfo(final FileInfo currDirectory, final FileInfo item) {
    editBookInfo(currDirectory, item, null);
  }

  public void editBookInfo(final FileInfo currDirectory, final FileInfo item, Runnable onSaved) {
    waitForCRDBService(() ->
        Services.getHistory()
            .getOrCreateBookInfo(
                getDB(),
                item,
                bookInfo -> {
                  if (bookInfo == null) bookInfo = new BookInfo(item);
                  BookInfoEditDialog dlg =
                      new BookInfoEditDialog(
                          CoolReader.this, currDirectory, bookInfo, currDirectory.isRecentDir());
                  dlg.setOnSaved(onSaved);
                  dlg.show();
                }));
  }

  public static int EDIT_BOOK_TRANSL_NORMAL = 0;
  public static int EDIT_BOOK_TRANSL_NO_QUICK = 1;
  public static int EDIT_BOOK_TRANSL_ONLY_CHOOSE_QUICK = 2;

  public interface EditBookTranslCallback {
    void done(String s);
  }

  public void editBookTransl(
      final int trType,
      final boolean fullScreen,
      final View anchor,
      final FileInfo currDirectory,
      final FileInfo item,
      final String lang_from,
      final String lang_to,
      final String search_text,
      BookInfoEditDialog bied,
      int iType,
      EditBookTranslCallback editBookTranslCallback) {
    if (trType != EDIT_BOOK_TRANSL_NO_QUICK) {
      String sQuickDirs = settings().getProperty(Settings.PROP_APP_QUICK_TRANSLATION_DIRS);
      boolean isEmprtyQuick =
          StrUtils.isEmptyStr(StrUtils.getNonEmptyStr(sQuickDirs, true).replace(";", ""));
      if (!isEmprtyQuick) {
        String[] sQuickDirsArr = sQuickDirs.split(";");
        int iCnt = 0;
        ArrayList<String> sButtons = new ArrayList<>();
        if ((trType != EDIT_BOOK_TRANSL_ONLY_CHOOSE_QUICK)
            && ((editBookTranslCallback == null)
                || (iType == TranslationDirectionDialog.FOR_COMMON_OPTIONS)))
          sButtons.add(getString(R.string.all_languages));
        for (String s : sQuickDirsArr)
          if (s.contains("=")) {
            sButtons.add(s.replace("=", " -> "));
            iCnt++;
          }
        if (iType != TranslationDirectionDialog.FOR_COMMON_OPTIONS)
          sButtons.add(getString(R.string.dictionary_settings));
        if (iCnt > 0) {
          View anch = anchor;
          if (anch == null) {
            anch = mCurrentFrame;
            if (mCurrentFrame == mReaderFrame) anch = getReaderView().getSurface();
          }
          SomeButtonsToolbarDlg.showDialog(
              this,
              anch,
              0,
              true,
              getString(R.string.select_transl_dir),
              sButtons,
              null,
              (o22, btnPressed) -> {
                if (btnPressed.equals(getString(R.string.all_languages))) {
                  editBookTransl(
                      EDIT_BOOK_TRANSL_NO_QUICK,
                      fullScreen,
                      anchor,
                      currDirectory,
                      item,
                      lang_from,
                      lang_to,
                      search_text,
                      bied,
                      iType,
                      editBookTranslCallback);
                  return;
                }
                if (btnPressed.equals(getString(R.string.dictionary_settings))) {
                  optionsFilter = "";
                  showOptionsDialogExt(OptionsDialog.Mode.READER, Settings.PROP_DICTIONARY_TITLE);
                }
                if (btnPressed.contains("->")) {
                  String[] pair = btnPressed.replace(" -> ", "=").split("=");
                  String l_from = pair[0];
                  String l_to = pair[1];
                  if (trType == EDIT_BOOK_TRANSL_ONLY_CHOOSE_QUICK) {
                    mDictionaries.setAdHocFromTo(l_from, l_to);
                    if (editBookTranslCallback != null)
                      editBookTranslCallback.done(l_from + " -> " + l_to);
                    return;
                  }
                  waitForCRDBService(() ->
                      Services.getHistory()
                          .getOrCreateBookInfo(
                              getDB(),
                              item,
                              bookInfo -> {
                                if (bookInfo == null) bookInfo = new BookInfo(item);
                                BookInfo bookInfoF = bookInfo;
                                FileInfo file = bookInfoF.getFileInfo();
                                if (bied != null) bied.edLangFrom.setText(l_from);
                                else file.lang_from = l_from;
                                if (bied != null) bied.edLangTo.setText(l_to);
                                else file.lang_to = l_to;
                                if (bied == null) {
                                  getDB().saveBookInfo(bookInfoF);
                                  getDB().flush();
                                  if (getReaderView() != null) {
                                    if (getReaderView().getBookInfo() != null) {
                                      BookInfo book = getReaderView().getBookInfo();
                                      book.getFileInfo().lang_from = file.lang_from;
                                      book.getFileInfo().lang_to = file.lang_to;
                                    }
                                  }
                                  BookInfo bi = Services.getHistory().getBookInfo(file);
                                  if (bi != null) bi.getFileInfo().setFileProperties(file);
                                  if (currDirectory != null) {
                                    currDirectory.setFile(file);
                                    directoryUpdated(currDirectory, file);
                                  }
                                  if (!StrUtils.isEmptyStr(search_text))
                                    findInDictionary(search_text, fullScreen, null, null);
                                  if (editBookTranslCallback != null)
                                    editBookTranslCallback.done(l_from + " -> " + l_to);
                                }
                              }));
                }
              });
          return;
        }
      }
    }
    waitForCRDBService(() ->
        Services.getHistory()
            .getOrCreateBookInfo(
                getDB(),
                item,
                bookInfo -> {
                  if (bookInfo == null) bookInfo = new BookInfo(item);
                  ArrayList<String[]> vl = new ArrayList<>();
                  String[] arrS1 = {getString(R.string.lang_from), "", lang_from};
                  vl.add(arrS1);
                  String[] arrS2 = {getString(R.string.lang_to), "", lang_to};
                  vl.add(arrS2);
                  BookInfo bookInfoF = bookInfo;
                  TranslationDirectionDialog dlgA =
                      new TranslationDirectionDialog(
                          CoolReader.this,
                          getString(R.string.specify_translation_dir),
                          getString(R.string.specify_translation_dir_full),
                          iType,
                          vl,
                          results -> {
                            if (results != null) {
                              FileInfo file = bookInfoF.getFileInfo();
                              if (results.size() >= 1) {
                                if (bied != null) bied.edLangFrom.setText(results.get(0));
                                else file.lang_from = results.get(0);
                              }
                              if (results.size() >= 2) {
                                if (bied != null) bied.edLangTo.setText(results.get(1));
                                else file.lang_to = results.get(1);
                              }
                              if (bied == null) {
                                getDB().saveBookInfo(bookInfoF);
                                getDB().flush();
                                if (getReaderView() != null) {
                                  if (getReaderView().getBookInfo() != null) {
                                    BookInfo book = getReaderView().getBookInfo();
                                    book.getFileInfo().lang_from = file.lang_from;
                                    book.getFileInfo().lang_to = file.lang_to;
                                  }
                                }
                                BookInfo bi = Services.getHistory().getBookInfo(file);
                                if (bi != null) bi.getFileInfo().setFileProperties(file);
                                if (currDirectory != null) {
                                  currDirectory.setFile(file);
                                  directoryUpdated(currDirectory, file);
                                }
                                if (!StrUtils.isEmptyStr(search_text))
                                  findInDictionary(search_text, fullScreen, null, null);
                              }
                              if (editBookTranslCallback != null)
                                editBookTranslCallback.done(file.lang_from + " -> " + file.lang_to);
                            }
                          });
                  dlgA.show();
                }));
  }

  private abstract class Task implements Engine.EngineTask {

    public void done() {
      // override to do something useful
    }

    public void fail(Exception e) {
      // do nothing, just log exception
      // override to do custom action
      log.e(
          "Task " + this.getClass().getSimpleName() + " is failed with exception " + e.getMessage(),
          e);
    }
  }

  public void execute(Engine.EngineTask task) {
    mEngine.execute(task);
  }

  public void showCloudItemInfo(final FileInfo item, final FileBrowser fb, FileInfo currDir) {
    bookInfoController().showCloudItemInfo(item, fb, currDir);
  }

  public String[] getReadingTimeLeft(FileInfo fi, boolean defString) {
    return readingStats().getReadingTimeLeft(fi, defString);
  }

  public void bookInfoAddPublisher(FileInfo fi, ArrayList<BookInfoEntry> itemsBook) {
    bookInfoController().bookInfoAddPublisher(fi, itemsBook);
  }

  public void showBookInfo(
      BookInfo setBI, final int actionType, final FileInfo currDir, final FileInfo origEntry) {
    if (setBI != null && setBI.getFileInfo() != null) applyPdfIdentityTo(setBI.getFileInfo());
    bookInfoController().showBookInfo(setBI, actionType, currDir, origEntry);
  }

  /** Replaces the engine's internal bookCache identity with the original PDF when applicable. */
  private void applyPdfIdentityTo(FileInfo fi) {
    File pdf = currentPdfFile;
    if (fi == null || pdf == null) return;
    String path = fi.pathname;
    String pdfPath = pdf.getAbsolutePath();
    // Enforce the PDF identity also when the path is already the PDF path: the engine overwrites
    // format/size with the HTML copy after loading, so those fields must be restored as well.
    if (!StrUtils.isEmptyStr(path)
        && !path.contains("/cache/bookCache/")
        && !path.contains("/cache/pdf/")
        && !path.equals(pdfPath)
        && fi.format != DocumentFormat.PDF) return;
    fi.pathname = pdf.getAbsolutePath();
    fi.setFilename(pdf.getName());
    fi.format = DocumentFormat.PDF;
    fi.size = pdf.length();
    fi.arcname = null;
    fi.title = pdf.getName();
  }

  public void editOPDSCatalog(FileInfo opds) {
    if (opds == null) {
      opds = new FileInfo();
      opds.isDirectory = true;
      opds.pathname = FileInfo.OPDS_DIR_PREFIX + "http://";
      opds.setFilename("New Catalog");
      opds.isListed = true;
      opds.isScanned = true;
      opds.parent = Services.getScanner().getOPDSRoot();
    }
    if (StrUtils.getNonEmptyStr(opds.pathname, false).startsWith("@calibre")) {
      CalibreCatalogEditDialog dlg =
          new CalibreCatalogEditDialog(
              CoolReader.this,
              opds,
              opds.cat_type == 0,
              opds.pathname,
              () -> refreshOPDSRootDirectory(true));
      dlg.show();
    } else {
      OPDSCatalogEditDialog dlg =
          new OPDSCatalogEditDialog(CoolReader.this, opds, () -> refreshOPDSRootDirectory(true));
      dlg.show();
    }
  }

  public void addOrEditCalibreCatalog(FileInfo fi, boolean isLocal, String remote_path) {
    if (fi == null) {
      fi = new FileInfo();
      fi.isDirectory = true;
      String lastSegm = Utils.getLastSlashSegment(remote_path);
      fi.setFilename("New Calibre Catalog");
      if (!StrUtils.isEmptyStr(lastSegm)) fi.setFilename(lastSegm);
      fi.isListed = true;
      fi.isScanned = true;
      fi.parent = Services.getScanner().getOPDSRoot();
      fi.remote_folder = remote_path;
      String sDir = "";
      ArrayList<String> tDirs =
          Engine.getDataDirsExt(Engine.DataDirType.CalibreLibrariesDirs, true);
      if (tDirs.size() > 0) sDir = tDirs.get(0);
      if (!StrUtils.isEmptyStr(sDir))
        if ((!sDir.endsWith("/")) && (!sDir.endsWith("\\"))) sDir = sDir + "/";
      fi.pathname = FileInfo.CALIBRE_DIR_PREFIX + sDir + fi.getFilename() + "/";
    }
    CalibreCatalogEditDialog dlg =
        new CalibreCatalogEditDialog(
            CoolReader.this, fi, isLocal, remote_path, () -> refreshOPDSRootDirectory(true));
    dlg.show();
  }

  public void refreshOPDSRootDirectory(boolean showInBrowser) {
    if (mBrowser != null) mBrowser.refreshOPDSRootDirectory(showInBrowser);
    if (mHomeFrame != null) mHomeFrame.refreshOnlineCatalogs(true);
  }

  public void setNeedRefreshOPDS() {
    if (mHomeFrame != null) mHomeFrame.needRefreshOnlineCatalogs = true;
  }

  private SharedPreferences mPreferences;
  private static final String BOOK_LOCATION_PREFIX = "@book:";
  private static final String DIRECTORY_LOCATION_PREFIX = "@dir:";

  private SharedPreferences getPrefs() {
    if (mPreferences == null) mPreferences = getSharedPreferences(PREF_FILE, 0);
    return mPreferences;
  }

  public void setLastBook(String path) {
    setLastLocation(BOOK_LOCATION_PREFIX + path);
  }

  public void setLastDirectory(String path) {
    setLastLocation(DIRECTORY_LOCATION_PREFIX + path);
  }

  public void setLastLocationRoot() {
    setLastLocation(FileInfo.ROOT_DIR_TAG);
  }

  /**
   * Store last location - to resume after program restart.
   *
   * @param location is file name, directory, or special folder tag
   */
  public void setLastLocation(String location) {
    try {
      String oldLocation = getPrefs().getString(PREF_LAST_LOCATION, null);
      if (oldLocation != null && oldLocation.equals(location)) return; // not changed
      SharedPreferences.Editor editor = getPrefs().edit();
      editor.putString(PREF_LAST_LOCATION, location);
      editor.commit();
    } catch (Exception e) {
      // ignore
    }
  }

  private static final int NOTIFICATION_READER_MENU_MASK = 0x01;
  private static final int NOTIFICATION_LOGCAT_MASK = 0x02;
  private static final int NOTIFICATION_MASK_ALL =
      NOTIFICATION_READER_MENU_MASK | NOTIFICATION_LOGCAT_MASK;

  public void setLastNotificationMask(int notificationId) {
    try {
      SharedPreferences.Editor editor = getPrefs().edit();
      editor.putInt(PREF_LAST_NOTIFICATION_MASK, notificationId);
      editor.commit();
    } catch (Exception e) {
      // ignore
    }
  }

  public int getLastNotificationMask() {
    int res = getPrefs().getInt(PREF_LAST_NOTIFICATION_MASK, 0);
    log.i("getLastNotification() = " + res);
    return res;
  }

  public void showNotifications() {
    int lastNoticeMask = getLastNotificationMask();
    if ((lastNoticeMask & NOTIFICATION_MASK_ALL) == NOTIFICATION_MASK_ALL) return;
    if (DeviceInfo.getSDKLevel() >= DeviceInfo.HONEYCOMB) {
      if ((lastNoticeMask & NOTIFICATION_READER_MENU_MASK) == 0) {
        notification1();
        return;
      }
    }
    if ((lastNoticeMask & NOTIFICATION_LOGCAT_MASK) == 0) {
      notification2();
    }
  }

  public void notification1() {
    if (hasHardwareMenuKey()) return; // don't show notice if hard key present
    setSetting(PROP_TOOLBAR_LOCATION, String.valueOf(VIEWER_TOOLBAR_SHORT_SIDE), false);
    setSetting(PROP_TOOLBAR_APPEARANCE, String.valueOf(6), true);
    // return; // KnownReader - decided to remove
    setLastNotificationMask(getLastNotificationMask() | NOTIFICATION_READER_MENU_MASK);
    showNotifications();

    //		showNotice(R.string.note1_reader_menu,
    //				R.string.dlg_button_yes, () -> {
    //					setSetting(PROP_TOOLBAR_LOCATION, String.valueOf(VIEWER_TOOLBAR_SHORT_SIDE), false);
    //					setLastNotificationMask(getLastNotificationMask() | NOTIFICATION_READER_MENU_MASK);
    //					showNotifications();
    //				},
    //				R.string.dlg_button_no, () -> {
    //					setSetting(PROP_TOOLBAR_LOCATION, String.valueOf(VIEWER_TOOLBAR_NONE), false);
    //					setLastNotificationMask(getLastNotificationMask() | NOTIFICATION_READER_MENU_MASK);
    //					showNotifications();
    //				}
    //		);
  }

  // KR - still thinking this is not needed and makes interface ugly
  //	public void notification1_CR() {
  //		if (hasHardwareMenuKey())
  //			return; // don't show notice if hard key present
  //		showNotice(R.string.note1_reader_menu,
  //				() -> {
  //					setSetting(PROP_TOOLBAR_LOCATION, String.valueOf(VIEWER_TOOLBAR_SHORT_SIDE), false);
  //					setLastNotificationMask(getLastNotificationMask() | NOTIFICATION_READER_MENU_MASK);
  //					showNotifications();
  //				},
  //				() -> {
  //					setSetting(PROP_TOOLBAR_LOCATION, String.valueOf(VIEWER_TOOLBAR_NONE), false);
  //					setLastNotificationMask(getLastNotificationMask() | NOTIFICATION_READER_MENU_MASK);
  //					showNotifications();
  //				}
  //		);
  //	}

  public void notification2() {
    //		showNotice(R.string.note2_logcat,
    //				() -> {
    setLastNotificationMask(getLastNotificationMask() | NOTIFICATION_LOGCAT_MASK);
    //					showNotifications();
    //				}
    //		);
  }

  public void notificationDB(String sMesg) {
    showNotice(sMesg, () -> {}, null);
  }

  /**
   * Get last stored location.
   *
   * @return
   */
  private String getLastLocation() {
    String res = getPrefs().getString(PREF_LAST_LOCATION, null);
    if (res != null && res.contains("/cache/bookCache")) {
      // Older builds stored the engine's bookCache copy as the last location.
      String raw = res.startsWith(BOOK_LOCATION_PREFIX)
          ? res.substring(BOOK_LOCATION_PREFIX.length()) : res;
      String mapped = PdfConverter.resolveIdentity(raw);
      res = mapped != null ? BOOK_LOCATION_PREFIX + mapped : null;
      if (mapped != null) {
        getPrefs().edit().putString(PREF_LAST_LOCATION, res).commit();
      } else {
        getPrefs().edit().remove(PREF_LAST_LOCATION).commit();
      }
    }
    if (res == null) {
      // import last book value from previous releases
      res = getPrefs().getString(PREF_LAST_BOOK, null);
      if (res != null) {
        res = BOOK_LOCATION_PREFIX + res;
        try {
          getPrefs().edit().remove(PREF_LAST_BOOK).commit();
        } catch (Exception e) {
          // ignore
        }
      }
    }
    log.i("getLastLocation() = " + res);
    return res;
  }

  public static String LAST_LOCATION = "";

  public void showMainScreenTab(int tab) {
    pendingRootTab = tab;
    if (mHomeFrame != null) {
      mHomeFrame.showTabFromStart(tab);
      pendingRootTab = -1;
      showRootWindow();
    } else {
      initHomeFrameIfNeeded();
    }
  }

  /** Open location - book, root view, folder... */
  public void showLastLocation() {
    String location = null;
    if (startBehaviour == 2) {
      intentController().checkIsShortcuts(FileInfo.STATE_READING_TAG);
      return;
    }
    if (startBehaviour == 3) {
      intentController().checkIsShortcuts(FileInfo.STATE_TO_READ_TAG);
      return;
    }
    if (startBehaviour == 4) {
      this.showRecentBooks();
      return;
    }
    if (startBehaviour >= 7 && startBehaviour <= 10) {
      showMainScreenTab(startBehaviour - 7);
      return;
    }
    if (startBehaviour != 1) location = getLastLocation();
    if (location == null) location = FileInfo.ROOT_DIR_TAG;
    LAST_LOCATION = location;
    if (location.startsWith(BOOK_LOCATION_PREFIX)) {
      location = location.substring(BOOK_LOCATION_PREFIX.length());
      final String floc = location;
      final boolean openTtsAfterLoad = startBehaviour == 6;
      loadDocument(
          location,
          "",
          openTtsAfterLoad
              ? () ->
                  BackgroundThread.instance()
                      .postGUI(
                          () -> {
                            if (mReaderView != null) mReaderView.openTTSDialog();
                          })
              : null,
          () ->
              BackgroundThread.instance()
                  .postGUI(
                      () -> {
                        // if document not loaded show error & then root window
                        ErrorDialog errDialog =
                            new ErrorDialog(CoolReader.this, "Error", "Can't open file: " + floc);
                        errDialog.setOnDismissListener(dialog -> showRootWindow());
                        errDialog.show();
                      },
                      1000),
          false);
      return;
    }
    if (location.startsWith(DIRECTORY_LOCATION_PREFIX)) {
      location = location.substring(DIRECTORY_LOCATION_PREFIX.length());
      showBrowser(location);
      return;
    }
    if (location.equals(FileInfo.RECENT_DIR_TAG)) {
      showBrowser(location);
      return;
    }
    // TODO: support other locations as well
    location = FileInfo.ROOT_DIR_TAG;
    showRootWindow();
  }

  public void setExtDataDirCreateTime(Date d) {
    try {
      SharedPreferences.Editor editor = getPrefs().edit();
      editor.putLong(PREF_EXT_DATADIR_CREATETIME, (null != d) ? d.getTime() : 0);
      editor.commit();
    } catch (Exception e) {
      // ignore
    }
  }

  public long getExtDataDirCreateTime() {
    long res = getPrefs().getLong(PREF_EXT_DATADIR_CREATETIME, 0);
    log.i("getExtDataDirCreateTime() = " + res);
    return res;
  }

  private boolean updateExtSDURI(FileInfo fi, Uri extSDUri) {
    String prefKey = null;
    String filePath = null;
    if (fi.isArchive && fi.arcname != null) {
      filePath = fi.arcname;
    } else filePath = fi.pathname;
    if (null != filePath) {
      File f = new File(filePath);
      filePath = f.getAbsolutePath();
      String[] parts = filePath.split("\\/");
      if (parts.length >= 3) {
        // For example,
        // parts[0] = ""
        // parts[1] = "storage"
        // parts[2] = "1501-3F19"
        // then prefKey = "/storage/1501-3F19"
        prefKey = "uri_for_/" + parts[1] + "/" + parts[2];
      }
    }
    if (null != prefKey) {
      SharedPreferences prefs = getPrefs();
      return prefs.edit().putString(prefKey, extSDUri.toString()).commit();
    }
    return false;
  }

  Uri getExtSDURIByFileInfo(FileInfo fi) {
    Uri uri = null;
    String prefKey = null;
    String filePath = null;
    if (fi.isArchive && fi.arcname != null) {
      filePath = fi.arcname;
    } else filePath = fi.pathname;
    if (null != filePath) {
      File f = new File(filePath);
      filePath = f.getAbsolutePath();
      String[] parts = filePath.split("\\/");
      if (parts.length >= 3) {
        prefKey = "uri_for_/" + parts[1] + "/" + parts[2];
      }
    }
    if (null != prefKey) {
      SharedPreferences prefs = getPrefs();
      String strUri = prefs.getString(prefKey, null);
      if (null != strUri) uri = Uri.parse(strUri);
    }
    return uri;
  }

  private Date getLastLogcatDate() {
    long dateMillis = getPrefs().getLong(PREF_LAST_LOGCAT, 0);
    return new Date(dateMillis);
  }

  private void setLastLogcatDate(Date date) {
    SharedPreferences.Editor editor = getPrefs().edit();
    editor.putLong(PREF_LAST_LOGCAT, date.getTime());
    editor.commit();
  }

  public void showCurrentBook() {
    BookInfo bi = Services.getHistory().getLastBook();
    if (bi != null) loadDocument(bi.getFileInfo(), false);
  }

  /**
   * Opens the folder of the last read book. The parent path is used instead of the cached
   * FileInfo: some devices keep a non-canonical path (/sdcard vs /storage/emulated/0) and the
   * scanner could not find the folder node, so the list came up empty.
   */
  public void showCurrentBookDirectory() {
    BookInfo bi = Services.getHistory().getLastBook();
    if (bi == null || bi.getFileInfo() == null) return;
    String parent = bi.getFileInfo().getFolderPath();
    if (parent != null) showBrowser(parent);
  }

  public void readResizeHistory() {
    log.d("Reading rh.json");
    String rh = Utils.readFileToStringOrEmpty(getSettingsFileF(0).getParent() + "/rh.json");
    if (StrUtils.isEmptyStr(rh)) return;
    try {
      setResizeHist(new ArrayList<>(StrUtils.stringToArray(rh, ResizeHistory[].class)));
    } catch (Exception e) {
    }
  }

  public void saveResizeHistory() {
    log.d("Starting save rh.json");
    try {
      final Gson gson = new GsonBuilder().setPrettyPrinting().create();
      final String prettyJson = gson.toJson(getResizeHist());
      Utils.saveStringToFileSafe(prettyJson, getSettingsFileF(0).getParent() + "/rh.json");
    } catch (Exception e) {
    }
  }

  public void saveCurPosFile(boolean is0, String json) {
    log.d("Starting save cur_pos.json");
    Utils.saveStringToFileSafe(
        json, getSettingsFileF(0).getParent() + "/cur_pos" + (is0 ? "0" : "") + ".json");
  }

  public Bookmark readCurPosFile(boolean is0) {
    log.d("Reading cur_pos.json");
    String cur_pos =
        Utils.readFileToStringOrEmpty(
            getSettingsFileF(0).getParent() + "/cur_pos" + (is0 ? "0" : "") + ".json");
    if (StrUtils.isEmptyStr(cur_pos)) return null;
    try {
      final File fJson =
          new File(getSettingsFileF(0).getParent() + "/cur_pos" + (is0 ? "0" : "") + ".json");
      if (!fJson.exists()) return null;
      return new Gson().fromJson(cur_pos, Bookmark.class);
    } catch (Exception e) {
    }
    return null;
  }

  public YndCloudSettings yndCloudSettings = new YndCloudSettings();

  public void saveYndCloudSettings(String json) {
    log.d("Starting save ynd_cloud_settings.json");
    Utils.saveStringToFileSafe(
        json, getSettingsFileExt("[DEFAULT]", 0).getParent() + "/ynd_cloud_settings.json");
  }

  public YndCloudSettings readYndCloudSettings() {
    log.d("Reading ynd_cloud_settings.json");
    String s =
        Utils.readFileToStringOrEmpty(
            getSettingsFileExt("[DEFAULT]", 0).getParent() + "/ynd_cloud_settings.json");
    if (StrUtils.isEmptyStr(s)) return null;
    try {
      final File fJson =
          new File(getSettingsFileExt("[DEFAULT]", 0).getParent() + "/ynd_cloud_settings.json");
      if (!fJson.exists()) return null;
      yndCloudSettings = new Gson().fromJson(s, YndCloudSettings.class);
      return yndCloudSettings;
    } catch (Exception e) {
    }
    return null;
  }

  public LingvoCloudSettings lingvoCloudSettings = new LingvoCloudSettings();

  public void saveLingvoCloudSettings(String json) {
    log.d("Starting save lingvo_cloud_settings.json");
    Utils.saveStringToFileSafe(
        json, getSettingsFileExt("[DEFAULT]", 0).getParent() + "/lingvo_cloud_settings.json");
  }

  public LingvoCloudSettings readLingvoCloudSettings() {
    log.d("Reading lingvo_cloud_settings.json");
    String s =
        Utils.readFileToStringOrEmpty(
            getSettingsFileExt("[DEFAULT]", 0).getParent() + "/lingvo_cloud_settings.json");
    if (StrUtils.isEmptyStr(s)) return null;
    try {
      final File fJson =
          new File(getSettingsFileExt("[DEFAULT]", 0).getParent() + "/lingvo_cloud_settings.json");
      if (!fJson.exists()) return null;
      lingvoCloudSettings = new Gson().fromJson(s, LingvoCloudSettings.class);
      return lingvoCloudSettings;
    } catch (Exception e) {
    }
    return null;
  }

  public DeeplCloudSettings deeplCloudSettings = new DeeplCloudSettings();

  public void saveDeeplCloudSettings(String json) {
    log.d("Starting save deepl_cloud_settings.json");
    Utils.saveStringToFileSafe(
        json, getSettingsFileExt("[DEFAULT]", 0).getParent() + "/deepl_cloud_settings.json");
  }

  public DeeplCloudSettings readDeeplCloudSettings() {
    log.d("Reading deepl_cloud_settings.json");
    String s =
        Utils.readFileToStringOrEmpty(
            getSettingsFileExt("[DEFAULT]", 0).getParent() + "/deepl_cloud_settings.json");
    if (StrUtils.isEmptyStr(s)) return null;
    try {
      final File fJson =
          new File(getSettingsFileExt("[DEFAULT]", 0).getParent() + "/deepl_cloud_settings.json");
      if (!fJson.exists()) return null;
      deeplCloudSettings = new Gson().fromJson(s, DeeplCloudSettings.class);
      return deeplCloudSettings;
    } catch (Exception e) {
    }
    return null;
  }

  public LitresCloudSettings litresCloudSettings = new LitresCloudSettings();

  public void saveLitresCloudSettings(String json) {
    log.d("Starting save litres_cloud_settings.json");
    Utils.saveStringToFileSafe(
        json, getSettingsFileExt("[DEFAULT]", 0).getParent() + "/litres_cloud_settings.json");
  }

  public LitresCloudSettings readLitresCloudSettings() {
    log.d("Reading litres_cloud_settings.json");
    String s =
        Utils.readFileToStringOrEmpty(
            getSettingsFileExt("[DEFAULT]", 0).getParent() + "/litres_cloud_settings.json");
    if (StrUtils.isEmptyStr(s)) return null;
    try {
      final File fJson =
          new File(getSettingsFileExt("[DEFAULT]", 0).getParent() + "/litres_cloud_settings.json");
      if (!fJson.exists()) return null;
      litresCloudSettings = new Gson().fromJson(s, LitresCloudSettings.class);
      return litresCloudSettings;
    } catch (Exception e) {
    }
    return null;
  }

  @TargetApi(26)
  public static final boolean addShortCut(
      Context context, Intent in_shortcut, Icon icon, String title) {
    boolean res = false;

    try {

      ShortcutManager shortcutManager = context.getSystemService(ShortcutManager.class);

      ShortcutInfo shortcut =
          new ShortcutInfo.Builder(context, "id" + Long.toString(System.currentTimeMillis()))
              .setShortLabel(title)
              .setLongLabel(title)
              .setIcon(icon)
              .setIntent(in_shortcut)
              .build();
      // ArrayList<ShortcutInfo> scList = new ArrayList<ShortcutInfo>();
      // scList.add(shortcut);

      shortcutManager.requestPinShortcut(shortcut, null);
      res = true;
      // res = shortcutManager.setDynamicShortcuts(Arrays.asList(shortcut));
    } catch (Exception e) {
      L.e("exception", e);
      res = false;
    }
    return res;
  }

  public boolean createBookShortcut(FileInfo item, Bitmap bmp) {
    return bookActions().createBookShortcut(item, bmp);
  }

  @TargetApi(25)
  public void createDynShortcuts() {
    try {
      if (DeviceInfo.getSDKLevel() >= 25) {
        ShortcutManager shortcutManager = getSystemService(ShortcutManager.class);

        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setPackage(FlavourConstants.MAIN_CLASS_NAME);
        intent.setType("text/plain");
        intent.putExtra(android.content.Intent.EXTRA_SUBJECT, FileInfo.RECENT_DIR_TAG);

        ShortcutInfo shortcut1 =
            new ShortcutInfo.Builder(this, "id_recent")
                .setShortLabel(this.getString(R.string.mi_book_recent_books))
                .setLongLabel(this.getString(R.string.mi_book_recent_books))
                .setIcon(
                    Icon.createWithResource(
                        getApplicationContext(),
                        Utils.resolveResourceIdByAttr(
                            this, R.attr.attr_icons8_book, R.drawable.icons8_book)
                        // R.drawable.cr3_browser_book_hc
                        ))
                .setIntent(intent)
                .build();

        intent = new Intent(Intent.ACTION_SEND);
        intent.setPackage(FlavourConstants.MAIN_CLASS_NAME);
        intent.setType("text/plain");
        intent.putExtra(android.content.Intent.EXTRA_SUBJECT, FileInfo.STATE_READING_TAG);

        ShortcutInfo shortcut2 =
            new ShortcutInfo.Builder(this, "id_reading")
                .setShortLabel(this.getString(R.string.folder_name_books_by_state_reading))
                .setLongLabel(this.getString(R.string.folder_name_books_by_state_reading))
                .setIcon(
                    Icon.createWithResource(
                        getApplicationContext(),
                        Utils.resolveResourceIdByAttr(
                            this, R.attr.attr_icons8_book, R.drawable.icons8_book)
                        // R.drawable.cr3_browser_book_hc
                        ))
                .setIntent(intent)
                .build();

        intent = new Intent(Intent.ACTION_SEND);
        intent.setPackage(FlavourConstants.MAIN_CLASS_NAME);
        intent.setType("text/plain");
        intent.putExtra(android.content.Intent.EXTRA_SUBJECT, FileInfo.STATE_TO_READ_TAG);

        ShortcutInfo shortcut3 =
            new ShortcutInfo.Builder(this, "id_to_read")
                .setShortLabel(this.getString(R.string.folder_name_books_by_state_to_read))
                .setLongLabel(this.getString(R.string.folder_name_books_by_state_to_read))
                .setIcon(
                    Icon.createWithResource(
                        getApplicationContext(),
                        // R.drawable.cr3_browser_book_hc
                        Utils.resolveResourceIdByAttr(
                            this, R.attr.attr_icons8_book, R.drawable.icons8_book)))
                .setIntent(intent)
                .build();

        intent = new Intent(Intent.ACTION_SEND);
        intent.setPackage(FlavourConstants.MAIN_CLASS_NAME);
        intent.setType("text/plain");
        intent.putExtra(android.content.Intent.EXTRA_SUBJECT, FileInfo.STATE_FINISHED_TAG);

        ShortcutInfo shortcut4 =
            new ShortcutInfo.Builder(this, "id_finished")
                .setShortLabel(this.getString(R.string.folder_name_books_by_state_finished))
                .setLongLabel(this.getString(R.string.folder_name_books_by_state_finished))
                .setIcon(
                    Icon.createWithResource(
                        getApplicationContext(),
                        Utils.resolveResourceIdByAttr(
                            this, R.attr.attr_icons8_book, R.drawable.icons8_book)
                        //		R.drawable.cr3_browser_book_hc
                        ))
                .setIntent(intent)
                .build();

        intent = new Intent(Intent.ACTION_SEND);
        intent.setPackage(FlavourConstants.MAIN_CLASS_NAME);
        intent.setType("text/plain");
        intent.putExtra(android.content.Intent.EXTRA_SUBJECT, FileInfo.ROOT_WINDOW_TAG);

        ShortcutInfo shortcut5 =
            new ShortcutInfo.Builder(this, "id_root_window")
                .setShortLabel(this.getString(R.string.main_window))
                .setLongLabel(this.getString(R.string.main_window))
                .setIcon(
                    Icon.createWithResource(
                        getApplicationContext(),
                        // R.drawable.cr3_browser_find_hc
                        Utils.resolveResourceIdByAttr(
                            this, R.attr.cr3_browser_folder_root_drawable, R.drawable.icons8_home)))
                .setIntent(intent)
                .build();

        shortcutManager.setDynamicShortcuts(
            Arrays.asList(shortcut1, shortcut2, shortcut3, /*shortcut4,*/ shortcut5));
      }
    } catch (Exception e) {

    }
  }

  public void createGeoListener() {
    geoLastData.createGeoListener(settings());
  }

  public boolean checkLocationPermission() {
    return geoLastData.checkLocationPermission(this);
  }

  public boolean isNetworkAvailable() {
    ConnectivityManager manager =
        (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
    NetworkInfo networkInfo = manager.getActiveNetworkInfo();
    boolean isAvailable = false;
    if (networkInfo != null && networkInfo.isConnectedOrConnecting()) {
      // Network is present and connected
      isAvailable = true;
    }
    return isAvailable;
  }

  //	public boolean initSDCV() {
  //		File f = new File(getSettingsFileF(0).getParent() + "/sdcv");
  //		if (!f.exists()) {
  //			InputStream targetStream = getResources().openRawResource(R.raw.sdcv);
  //			if (targetStream != null) {
  //				try {
  //					Utils.saveStreamToFile(targetStream, getSettingsFileF(0).getParent() + "/sdcv");
  //				} catch (Exception e) {
  //					return false;
  //				}
  //				return true;
  //			}
  //		}
  //		return false;
  //	}

  public void showInputDialog(
      final String title,
      final String prompt,
      final boolean isNumberEdit,
      final int minValue,
      final int maxValue,
      final int lastValue,
      final InputDialog.InputHandler handler) {
    BackgroundThread.instance()
        .executeGUI(() -> {
          final InputDialog dlg =
              new InputDialog(
                  this, title, prompt, isNumberEdit, minValue, maxValue, lastValue, handler);
          dlg.show();
        });
  }

  public void showFilterDialog() {
    showInputDialog(
        this.getString(R.string.mi_filter_option),
        this.getString(R.string.mi_filter_option),
        false,
        1,
        2,
        3,
        new InputDialog.InputHandler() {
          @Override
          public boolean validate(String s) {
            return true;
          }

          @Override
          public boolean validateNoCancel(String s) {
            return true;
          }

          @Override
          public void onOk(String s) {
            optionsFilter = s;
            showOptionsDialog(OptionsDialog.Mode.READER);
          }

          @Override
          public void onCancel() {}
        });
  }

  // Почему то не работает
  //	@Override
  //	public void onBackPressed() {
  //		if (DicToastView.curWindow != null) {
  //			Handler handler = new Handler();
  //			handler.postDelayed(DicToastView.handleDismiss, 100);
  //		} else {
  //			super.onBackPressed();
  //		}
  //	}

}
