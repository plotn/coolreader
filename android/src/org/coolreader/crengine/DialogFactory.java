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

import android.app.AlertDialog;
import org.coolreader.R;

/**
 * Simple confirmation / yes-no dialogs.
 *
 * <p>Moved out of BaseActivity (phase A5 of the refactoring); BaseActivity keeps thin delegates, so
 * all 34 call sites are unchanged.
 */
public class DialogFactory {

  public static void askConfirmation(
      BaseActivity activity, int questionResourceId, final Runnable action) {
    askConfirmation(activity, questionResourceId, action, null);
  }

  public static void askConfirmation(
      BaseActivity activity,
      int questionResourceId,
      final Runnable action,
      final Runnable cancelAction) {
    String question = activity.getString(questionResourceId);
    askConfirmation(activity, null, question, action, cancelAction);
  }

  public static void askConfirmation(
      BaseActivity activity,
      int titleResourceId,
      int questionResourceId,
      final Runnable action,
      final Runnable cancelAction) {
    String title = activity.getString(titleResourceId);
    String question = activity.getString(questionResourceId);
    askConfirmation(activity, title, question, action, cancelAction);
  }

  public static void askQuestion(
      BaseActivity activity,
      int titleResourceId,
      int questionResourceId,
      final Runnable yesAction,
      final Runnable noAction) {
    String title = activity.getString(titleResourceId);
    String question = activity.getString(questionResourceId);
    askQuestion(activity, title, question, yesAction, noAction);
  }

  public static void askConfirmation(
      BaseActivity activity,
      String title,
      String question,
      final Runnable action,
      final Runnable cancelAction) {
    AlertDialog.Builder dlg = new AlertDialog.Builder(activity);
    if (null != title) dlg.setTitle(title);
    dlg.setMessage(question);
    dlg.setPositiveButton(R.string.dlg_button_ok, (arg0, arg1) -> action.run());
    dlg.setNegativeButton(
        R.string.dlg_button_cancel,
        (arg0, arg1) -> {
          if (cancelAction != null) cancelAction.run();
        });
    AlertDialog adlg = dlg.show();
    activity.tintAlertDialog(adlg);
  }

  public static void askQuestion(
      BaseActivity activity,
      String title,
      String question,
      final Runnable yesAction,
      final Runnable noAction) {
    AlertDialog.Builder dlg = new AlertDialog.Builder(activity);
    if (null != title) dlg.setTitle(title);
    dlg.setMessage(question);
    dlg.setPositiveButton(R.string.dlg_button_yes, (arg0, arg1) -> yesAction.run());
    dlg.setNegativeButton(
        R.string.dlg_button_no,
        (arg0, arg1) -> {
          if (noAction != null) noAction.run();
        });
    AlertDialog adlg = dlg.show();
    activity.tintAlertDialog(adlg);
  }

  public static void askConfirmation(
      BaseActivity activity, String question, final Runnable action, final Runnable cancelAction) {
    AlertDialog.Builder dlg = new AlertDialog.Builder(activity);
    dlg.setMessage(question);
    dlg.setPositiveButton(R.string.dlg_button_ok, (arg0, arg1) -> action.run());
    dlg.setNegativeButton(
        R.string.dlg_button_cancel,
        (arg0, arg1) -> {
          if (cancelAction != null) cancelAction.run();
        });
    AlertDialog adlg = dlg.show();
    activity.tintAlertDialog(adlg);
  }

  public static void askConfirmation(
      BaseActivity activity, String question, final Runnable action) {
    AlertDialog.Builder dlg = new AlertDialog.Builder(activity);
    dlg.setTitle(question);
    dlg.setPositiveButton(R.string.dlg_button_ok, (arg0, arg1) -> action.run());
    dlg.setNegativeButton(
        R.string.dlg_button_cancel,
        (arg0, arg1) -> {
          // do nothing
        });
    AlertDialog adlg = dlg.show();
    activity.tintAlertDialog(adlg);
  }
}
