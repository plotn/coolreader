package org.coolreader.readerview;

import org.coolreader.CoolReader;
import org.coolreader.R;
import org.coolreader.crengine.BackgroundThread;
import org.coolreader.crengine.BaseActivity;
import org.coolreader.crengine.Bookmark;
import org.coolreader.crengine.DeviceInfo;
import org.coolreader.crengine.FileInfo;
import org.coolreader.crengine.GotoPageDialog;
import org.coolreader.crengine.PositionProperties;
import org.coolreader.crengine.ReaderCommand;
import org.coolreader.utils.StrUtils;

/**
 * Page and position navigation: go-to page/position/percent, the go-to-page
 * dialog and reading position queries.
 *
 * Phase C2a of the refactoring; ReaderView keeps public delegates because the
 * TOC, search and TTS dialogs call them directly.
 */
public class PageNavigator {

	private final ReaderView rv;
	private final CoolReader mActivity;

	public PageNavigator(ReaderView rv) {
		this.rv = rv;
		this.mActivity = rv.getActivity();
	}

	public void pageDown(final int param, final Runnable onFinishHandler) {
		boolean eink;
		if (rv.isBookLoaded()) {
			rv.checkCalendarStats();
			final FileInfo fileInfo = rv.mBookInfo.getFileInfo();
			if (fileInfo != null) {
				PositionProperties currpos = rv.doc.getPositionProps(null, true);
				if (null != currpos) {
					fileInfo.lastTimeSaved = System.currentTimeMillis();
					fileInfo.lastPageSet = currpos.pageNumber;
					ReadingStat rs = new ReadingStat();
					rs.pageNumber = currpos.pageNumber;
					rs.pageCount = rv.doc.getPageCount();
					rs.pageSymbolCount = StrUtils.getNonEmptyStr(rv.doc.getPageText(false, currpos.pageNumber-1),true).length();
					rs.readingBeginTS = fileInfo.lastTimeSaved;
					rs.readingEndTS = 0;
					rs.speedKoef = 0.0;
					fileInfo.stats.add(rs);
					while (fileInfo.stats.size()>100) fileInfo.stats.remove(0);
					for (ReadingStat rs1: fileInfo.stats) {
						if ((rs1.pageNumber == rs.pageNumber - 1) && (rs1.readingEndTS == 0)) {
							rs1.readingEndTS = System.currentTimeMillis();
							if (rs1.pageSymbolCount > 0)
								rs1.speedKoef = ((double)(rs1.readingEndTS - rs1.readingBeginTS)) / ((double) rs1.pageSymbolCount);
						}
					}
				}
			}
			eink = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
			if (((param == 1) && (!eink) && (rv.pageFlipAnimationMode != ReaderView.PAGE_ANIMATION_NONE)))
				rv.animatePageFlip(1, onFinishHandler);
			else {
				if ((mActivity.getScreenBlackpageInterval() != 0) &&
						(rv.curBlackpageInterval >= mActivity.getScreenBlackpageInterval() - 1)) {
					rv.curBlackpageInterval = 0;
					rv.bookView.draw(false, true);
					BackgroundThread.instance().postGUI(() -> {
						//drawPage();
						rv.doEngineCommand(ReaderCommand.DCMD_PAGEDOWN, param, onFinishHandler);
					}, rv.blackpageDuration);
				} else {
					if (mActivity.getScreenBlackpageInterval() != 0) rv.curBlackpageInterval++;
					rv.doEngineCommand(ReaderCommand.DCMD_PAGEDOWN, param, onFinishHandler);
				}
			}
		}
		rv.setTimeLeft();
	}

	public void pageUp(final int param, final Runnable onFinishHandler) {
		boolean eink;
		if (rv.isBookLoaded()) {
			eink = DeviceInfo.isEinkScreen(BaseActivity.getScreenForceEink());
			if (((param == 1) && (!eink) && (rv.pageFlipAnimationMode != ReaderView.PAGE_ANIMATION_NONE)))
				rv.animatePageFlip(-1, onFinishHandler);
			else {
				if ((mActivity.getScreenBlackpageInterval() != 0) &&
						(rv.curBlackpageInterval >= mActivity.getScreenBlackpageInterval() - 1)) {
					rv.curBlackpageInterval = 0;
					rv.bookView.draw(false, true);
					BackgroundThread.instance().postGUI(() -> {
						//drawPage();
						rv.doEngineCommand(ReaderCommand.DCMD_PAGEUP, param, onFinishHandler);
					}, rv.blackpageDuration);
				} else {
					if (mActivity.getScreenBlackpageInterval() != 0) rv.curBlackpageInterval++;
					rv.doEngineCommand(ReaderCommand.DCMD_PAGEUP, param, onFinishHandler);
				}
			}
		}
		rv.setTimeLeft();
	}

	public void goToPosition(int position) {
		BackgroundThread.ensureGUI();
		rv.doEngineCommand(ReaderCommand.DCMD_GO_POS, position);
	}

	public void goToPage(int pageNumber) {
		BackgroundThread.ensureGUI();
		rv.doEngineCommand(ReaderCommand.DCMD_GO_PAGE, pageNumber-1);
		rv.setTimeLeft();
	}

	public void goToPercent(final int percent) {
		BackgroundThread.ensureGUI();
		if (percent >= 0 && percent <= 100)
			rv.post( new Task() {
				public void work() {
					PositionProperties pos = rv.doc.getPositionProps(null, true);
					if (pos != null && pos.pageCount > 0) {
						int pageNumber = pos.pageCount * percent / 100;
						rv.doCommandFromBackgroundThread(ReaderCommand.DCMD_GO_PAGE, pageNumber);
					}
				}
			});
		rv.setTimeLeft();
	}

	public void showGoToPageDialog(final String title, final String prompt, final boolean isNumberEdit, final int minValue, final int maxValue, final int lastValue, final GotoPageDialog.GotoPageHandler handler) {
		BackgroundThread.instance().executeGUI(() -> {
			final GotoPageDialog dlg = new GotoPageDialog(mActivity, title, prompt, isNumberEdit, minValue, maxValue, lastValue, handler);
			dlg.show();
		});
	}

	public void showGoToPageDialog() {
		getCurrentPositionProperties((props, positionText) -> {
			if (props == null)
				return;
			String pos = mActivity.getString(R.string.dlg_goto_current_position) + " " + positionText;
			String prompt = mActivity.getString(R.string.dlg_goto_input_value);
			showGoToPageDialog(mActivity.getString(R.string.mi_goto_page), pos + "\n" + prompt, true,
					1, props.pageCount, props.pageNumber,
					new GotoPageDialog.GotoPageHandler() {
						int val = 0;
						@Override
						public boolean validate(String s, boolean isPercent) {
							if (isPercent) {
								try {
									val = Integer.parseInt(s);
								} catch (Exception e) {
									val = 0;
								}
								return val>=0;
							} else {
								try {
									val = Integer.parseInt(s);
								} catch (Exception e) {
									val = 0;
								}
								return val > 0 && val <= props.pageCount;
							}
						}
						@Override
						public void onOk(String s, boolean isPercent) {
							if (isPercent) {
								if (val>=0 && val<=100)
									goToPercent(val);
							} else
								goToPage(val);
						}
						@Override
						public void onOkPage(String s) {
							goToPage(val);
						}
						@Override
						public void onCancel() {
						}
					});
		});
	}

	public void getCurrentPositionProperties(final ReaderView.PositionPropertiesCallback callback) {
		BackgroundThread.instance().postBackground(() -> {
			final Bookmark bmk = (rv.doc != null) ? rv.doc.getCurrentPageBookmarkNoRender() : null;
			final PositionProperties props = (bmk != null) ? rv.doc.getPositionProps(bmk.getStartPos(), true) : null;
			BackgroundThread.instance().postBackground(() -> {
				String posText = null;
				if (props != null) {
					int percent = (int)(10000 * (long)props.y / props.fullHeight);
					String percentText = "" + (percent/100) + "." + (percent%10) + "%";
					posText = "" + props.pageNumber + " / " + props.pageCount + " (" + percentText + ")";
				}
				callback.onPositionProperties(props, posText);
			});
		});
	}

	public Bookmark getCurrentPositionBookmark() {
		if (!rv.mOpened)
			return null;
		Bookmark bmk = rv.doc.getCurrentPageBookmarkNoRender();
		if (bmk != null) {
			bmk.setTimeStamp(System.currentTimeMillis());
			bmk.setType(Bookmark.TYPE_LAST_POSITION);
			if (rv.mBookInfo != null)
				rv.mBookInfo.setLastPosition(bmk);
		}
		return bmk;
	}
}
