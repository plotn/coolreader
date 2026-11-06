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
package org.coolreader.cloud.dropbox;

import android.os.AsyncTask;
import com.dropbox.core.DbxException;
import com.dropbox.core.v2.DbxClientV2;
import com.dropbox.core.v2.files.ListFolderResult;
import com.dropbox.core.v2.files.Metadata;
import com.dropbox.core.v2.files.SearchMatch;
import com.dropbox.core.v2.files.SearchResult;
import java.util.ArrayList;
import java.util.List;
import org.coolreader.crengine.L;
import org.coolreader.utils.StrUtils;

/**
 * Async task to list items in a folder
 * https://www.programcreek.com/java-api-examples/?api=com.dropbox.core.v2.files.FileMetadata
 */
class DBXListFolderTask extends AsyncTask<String, Void, List<Metadata>> {

  private final DbxClientV2 mDbxClient;
  private final Callback mCallback;
  private Exception mException;
  private String mFolder;
  private String mFindStr;

  public interface Callback {
    void onDataLoaded(List<Metadata> result, String folder, String findStr);

    void onError(Exception e);
  }

  public DBXListFolderTask(DbxClientV2 dbxClient, Callback callback) {
    mDbxClient = dbxClient;
    mCallback = callback;
  }

  @Override
  protected void onPostExecute(List<Metadata> result) {
    super.onPostExecute(result);

    if (mException != null) {
      mCallback.onError(mException);
    } else {
      mCallback.onDataLoaded(result, mFolder, mFindStr);
    }
  }

  @Override
  protected List<Metadata> doInBackground(String... params) {
    try {
      mFolder = params[0];
      mFindStr = params[1];
      if (mFolder.equals("root")) mFolder = "";
      mFolder = mFolder.replace("\\", "/");
      L.d(String.valueOf("DBX: mFolder = " + mFolder));
      if ((StrUtils.isEmptyStr(mFolder)) && (StrUtils.isEmptyStr(mFindStr))) {
        return mDbxClient.files().listFolder("").getEntries();
      } else {
        ListFolderResult result = null;
        SearchResult sres = null;
        if (StrUtils.isEmptyStr(mFindStr)) {
          result = mDbxClient.files().listFolderBuilder(mFolder).start();
          ArrayList<Metadata> al = new ArrayList<Metadata>();
          for (Metadata md : result.getEntries()) al.add(md);
          if (result.getHasMore()) {
            result = mDbxClient.files().listFolderContinue(result.getCursor());
            for (Metadata md : result.getEntries()) al.add(md);
          }
          L.d(String.valueOf("DBX: mFolder = " + mFolder));
          return result.getEntries();
        } else {
          sres = mDbxClient.files().search(mFolder, mFindStr);
          L.d(String.valueOf("DBX: mFolder = " + mFolder + "; mFindStr = " + mFindStr));
          ArrayList<Metadata> al = new ArrayList<Metadata>();
          for (SearchMatch sm : sres.getMatches()) al.add(sm.getMetadata());
          return al;
        }
        //                if(result.getHasMore()){
        //                    result = mDbxClient.files().listFolderContinue(result.getCursor());
        //                }

      }
    } catch (DbxException e) {
      mException = e;
    }
    return null;
  }
}
