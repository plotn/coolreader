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
package org.coolreader.onyx;

import com.onyx.android.sdk.readerutils.data.BookBean;
import com.onyx.android.sdk.readerutils.data.OnyxLibraryManager;

import org.coolreader.CoolReader;
import org.coolreader.crengine.BookInfo;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.DocumentFormat;
import org.coolreader.crengine.FileInfo;

public class OnyxLibrary {

	private static String lastSavedPath = "";
	private static float lastSavedPercent = 0.0f;

	private static BookBean setBookBeanFromFileInfo(BookBean bb, Bookmark bmk, BookInfo bi) {
		FileInfo fi = bi.getFileInfo();
		BookBean book = bb;
		if (book == null)
			book = BookBean.createFromFile(fi.getBasePath());
		else {
			if (book.getNativeAbsolutePath() == null)
				book = BookBean.createFromFile(fi.getBasePath());
		}
		book.setTitle(fi.title);
		book.setName(fi.getFilename());
		book.setPublisher(fi.publisher);
		book.setLanguage(fi.language);
		book.setISBN(fi.publisbn);
		book.setDescription(fi.annotation);
		book.setType(DocumentFormat.nameEndWithExt(fi.getBasePath()));
		float perc = ((float) bmk.getPercent()) / 10000.0f;
		book.setProgress(perc);
		book.setAuthors(fi.getAuthors().split("\\|"));
		//book.setCoverUrl("");
		if (fi.getReadingState() == FileInfo.STATE_FINISHED || perc >= 0.999f)
			book.setReadingStatus(BookBean.ReadingStatus.FINISHED);
		else if (fi.getReadingState() == FileInfo.STATE_READING || perc > 0.0f)
			book.setReadingStatus(BookBean.ReadingStatus.READING);
		else book.setReadingStatus(BookBean.ReadingStatus.NEW);
		book.setSize(fi.size);
		//book.setCustomExtra("customExtra");
		//Update when open book
		book.updateLastAccess();
		return book;
	}

	public static boolean saveBookInfo(CoolReader activity, Bookmark bmk, BookInfo bi) {
		boolean res = false;
		float perc = ((float) bmk.getPercent()) / 10000.0f;
		if (
			(Math.abs(lastSavedPercent - perc) > 0.01f) ||
			(!lastSavedPath.equals(bi.getFileInfo().getBasePath()))
		) {
			BookBean bb = OnyxLibraryManager.getInstance().findBookByPath(activity, bi.getFileInfo().getBasePath());
			bb = setBookBeanFromFileInfo(bb, bmk, bi);
			if (bb.hasValidId())
				res = OnyxLibraryManager.getInstance().updateBook(activity, bb);
			else
				res = OnyxLibraryManager.getInstance().insertBook(activity, bb);
			if (res) {
				lastSavedPath = bi.getFileInfo().getBasePath();
				lastSavedPercent = bb.getProgress();
			}
			return res;
		} else return true;
	}

}
