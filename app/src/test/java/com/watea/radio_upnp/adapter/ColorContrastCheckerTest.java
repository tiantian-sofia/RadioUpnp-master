/*
 * Copyright (c) 2018-2026. Stephane Treuchot
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights to
 * use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies
 * of the Software, and to permit persons to whom the Software is furnished to
 * do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES
 * OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT
 * HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY,
 * WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
 * OTHER DEALINGS IN THE SOFTWARE.
 */

package com.watea.radio_upnp.adapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Color;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * Unit tests for {@link ColorContrastChecker}.
 *
 * <p>Uses Robolectric because {@link ColorContrastChecker#isMoreThanHalfTransparent(int)}
 * delegates to {@link android.graphics.Color#alpha(int)}.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class ColorContrastCheckerTest {

  // ---------------------------------------------------------------------------
  // hasSufficientContrast
  // ---------------------------------------------------------------------------

  @Test
  public void blackAndWhite_hasSufficientContrast() {
    assertTrue(ColorContrastChecker.hasSufficientContrast(
      Color.BLACK, Color.WHITE)); // ratio ≈ 21.0
  }

  @Test
  public void whiteAndBlack_hasSufficientContrast() {
    assertTrue(ColorContrastChecker.hasSufficientContrast(
      Color.WHITE, Color.BLACK));
  }

  @Test
  public void sameColor_doesNotHaveSufficientContrast() {
    assertFalse(ColorContrastChecker.hasSufficientContrast(
      Color.RED, Color.RED)); // ratio = 1.0
  }

  @Test
  public void similarColors_doesNotHaveSufficientContrast() {
    // Two very similar grays: (128,128,128) vs (138,138,138) → ratio ≈ 1.2
    assertFalse(ColorContrastChecker.hasSufficientContrast(
      Color.rgb(128, 128, 128),
      Color.rgb(138, 138, 138)));
  }

  @Test
  public void whiteAndDarkGray_hasSufficientContrast() {
    // White vs dark gray (50,50,50): ratio ≈ 12.3
    assertTrue(ColorContrastChecker.hasSufficientContrast(
      Color.WHITE, Color.rgb(50, 50, 50)));
  }

  @Test
  public void blackAndYellow_hasSufficientContrast() {
    // Black (luminance 0) vs Yellow (luminance ≈ 0.9278): ratio ≈ 19.6
    assertTrue(ColorContrastChecker.hasSufficientContrast(
      Color.BLACK, Color.YELLOW));
  }

  @Test
  public void blackAndDarkBlue_doesNotHaveSufficientContrast() {
    // Black (luminance 0) vs dark blue (0,0,100): luminance ≈ 0.0304, ratio ≈ 1.63
    assertFalse(ColorContrastChecker.hasSufficientContrast(
      Color.BLACK, Color.rgb(0, 0, 100)));
  }

  @Test
  public void whiteAndMediumBlue_hasSufficientContrast() {
    // White vs medium blue (0,0,180): luminance ≈ 0.1248, ratio ≈ 5.72
    assertTrue(ColorContrastChecker.hasSufficientContrast(
      Color.WHITE, Color.rgb(0, 0, 180)));
  }

  @Test
  public void contrastExactlyAtThreshold_returnsTrue() {
    // Construct two colors with a contrast ratio very close to 4.5.
    // White (L=1.0) vs (118,118,118): L ≈ 0.1795, ratio ≈ (1.05/0.2295) ≈ 4.575
    assertTrue(ColorContrastChecker.hasSufficientContrast(
      Color.WHITE, Color.rgb(118, 118, 118)));
  }

  @Test
  public void contrastJustBelowThreshold_returnsFalse() {
    // White (L=1.0) vs (119,119,119): L ≈ 0.1834, ratio ≈ (1.05/0.2334) ≈ 4.499
    assertFalse(ColorContrastChecker.hasSufficientContrast(
      Color.WHITE, Color.rgb(119, 119, 119)));
  }

  @Test
  public void alphaIsIgnored_onlyRgbMatters() {
    // hasSufficientContrast extracts R/G/B via bit shifts and ignores alpha.
    // Same RGB, different alpha → same luminance → ratio = 1.0
    assertFalse(ColorContrastChecker.hasSufficientContrast(
      Color.argb(255, 100, 100, 100),
      Color.argb(50, 100, 100, 100)));
  }

  // ---------------------------------------------------------------------------
  // isMoreThanHalfTransparent
  // ---------------------------------------------------------------------------

  @Test
  public void fullyOpaque_isNotMoreThanHalfTransparent() {
    assertFalse(ColorContrastChecker.isMoreThanHalfTransparent(
      Color.argb(255, 0, 0, 0)));
  }

  @Test
  public void alphaExactly128_isNotMoreThanHalfTransparent() {
    // 128 is NOT < 128 → false (boundary)
    assertFalse(ColorContrastChecker.isMoreThanHalfTransparent(
      Color.argb(128, 0, 0, 0)));
  }

  @Test
  public void alpha127_isMoreThanHalfTransparent() {
    // 127 < 128 → true
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(
      Color.argb(127, 0, 0, 0)));
  }

  @Test
  public void fullyTransparent_isMoreThanHalfTransparent() {
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(
      Color.argb(0, 255, 255, 255)));
  }

  @Test
  public void alphaOne_isMoreThanHalfTransparent() {
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(
      Color.argb(1, 100, 200, 50)));
  }

  @Test
  public void alpha200_isNotMoreThanHalfTransparent() {
    assertFalse(ColorContrastChecker.isMoreThanHalfTransparent(
      Color.argb(200, 0, 128, 255)));
  }
}
