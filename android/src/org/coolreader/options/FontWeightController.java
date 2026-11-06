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
package org.coolreader.options;

import java.util.ArrayList;
import org.coolreader.R;
import org.coolreader.crengine.Engine;

/**
 * Font weight choices: combines native font weights with synthetic ones and localizes the weight
 * names.
 *
 * <p>Phase OD1 of the OptionsDialog refactoring.
 */
public class FontWeightController {

  private final OptionsDialog od;
  private int[] mSynthWeights;

  public FontWeightController(OptionsDialog od) {
    this.od = od;
    mSynthWeights = Engine.getAvailableSynthFontWeight();
    if (null == mSynthWeights) mSynthWeights = new int[] {};
  }

  private String getWeightName(int weight) {
    String name = "";
    switch (weight) {
      case 100:
        name = od.getString(R.string.font_weight_thin);
        break;
      case 200:
        name = od.getString(R.string.font_weight_extralight);
        break;
      case 300:
        name = od.getString(R.string.font_weight_light);
        break;
      case 350:
        name = od.getString(R.string.font_weight_book);
        break;
      case 400:
        name = od.getString(R.string.font_weight_regular);
        break;
      case 500:
        name = od.getString(R.string.font_weight_medium);
        break;
      case 600:
        name = od.getString(R.string.font_weight_semibold);
        break;
      case 700:
        name = od.getString(R.string.font_weight_bold);
        break;
      case 800:
        name = od.getString(R.string.font_weight_extrabold);
        break;
      case 900:
        name = od.getString(R.string.font_weight_black);
        break;
      case 950:
        name = od.getString(R.string.font_weight_extrablack);
        break;
    }
    return name;
  }

  void updateFontWeightValues(ListOption option, String faceName) {
    // get available weight for font faceName
    int[] nativeWeights = Engine.getAvailableFontWeight(faceName);
    if (null == nativeWeights || 0 == nativeWeights.length) {
      // invalid font
      option.clear();
      return;
    }
    ArrayList<Integer> nativeWeightsArray = new ArrayList<>(); // for search
    for (int w : nativeWeights) nativeWeightsArray.add(w);
    // combine with synthetic weights
    ArrayList<Integer> weights = new ArrayList<>();
    int synth_idx = 0;
    int i, j;
    int weight = 0, prev_weight = 0;
    for (i = 0; i < nativeWeights.length; i++) {
      weight = nativeWeights[i];
      for (j = synth_idx; j < mSynthWeights.length; j++) {
        int synth_weight = mSynthWeights[j];
        if (synth_weight < weight) {
          if (synth_weight > prev_weight) weights.add(synth_weight);
        } else break;
      }
      synth_idx = j;
      weights.add(weight);
      prev_weight = weight;
    }
    for (j = synth_idx; j < mSynthWeights.length; j++) {
      if (mSynthWeights[j] > weight) weights.add(mSynthWeights[j]);
    }
    // fill items
    option.clear();
    for (i = 0; i < weights.size(); i++) {
      weight = weights.get(i);
      String label = String.valueOf(weight);
      String descr = getWeightName(weight);
      if (!nativeWeightsArray.contains(weight)) {
        if (descr.length() > 0) descr += ", " + od.getString(R.string.font_weight_fake);
        else descr = od.getString(R.string.font_weight_fake);
      }
      // if (descr.length() > 0)
      //	label += " (" + descr + ")"; - better put it to addinfo
      option.add(weight, label, descr);
    }
    // enable/disable font hinting option
    // int base_weight = mProperties.getInt(PROP_FONT_BASE_WEIGHT, 400);
    // mFontHintingOption.setEnabled(nativeWeightsArray.contains(base_weight));
  }
}
