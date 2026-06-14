package com.watea.radio_upnp.adapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Color;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class ColorContrastCheckerTest {

  // --- hasSufficientContrast ---

  @Test
  public void blackOnWhite_sufficientContrast() {
    // Contrast ratio = 21:1, well above 4.5 threshold
    assertTrue(ColorContrastChecker.hasSufficientContrast(Color.BLACK, Color.WHITE));
  }

  @Test
  public void whiteOnBlack_sufficientContrast() {
    assertTrue(ColorContrastChecker.hasSufficientContrast(Color.WHITE, Color.BLACK));
  }

  @Test
  public void sameColor_insufficientContrast() {
    // Contrast ratio = 1:1
    assertFalse(ColorContrastChecker.hasSufficientContrast(Color.RED, Color.RED));
  }

  @Test
  public void blackOnBlack_insufficientContrast() {
    assertFalse(ColorContrastChecker.hasSufficientContrast(Color.BLACK, Color.BLACK));
  }

  @Test
  public void whiteOnWhite_insufficientContrast() {
    assertFalse(ColorContrastChecker.hasSufficientContrast(Color.WHITE, Color.WHITE));
  }

  @Test
  public void wcagAABoundaryPass() {
    // #767676 on white: contrast ratio ~4.54, just above AA threshold (4.5)
    int gray = Color.rgb(0x76, 0x76, 0x76);
    assertTrue(ColorContrastChecker.hasSufficientContrast(gray, Color.WHITE));
  }

  @Test
  public void wcagAABoundaryFail() {
    // #777777 on white: contrast ratio ~4.48, just below AA threshold (4.5)
    int gray = Color.rgb(0x77, 0x77, 0x77);
    assertFalse(ColorContrastChecker.hasSufficientContrast(gray, Color.WHITE));
  }

  @Test
  public void darkBlueOnWhite_sufficientContrast() {
    int darkBlue = Color.rgb(0, 0, 0xAA);
    assertTrue(ColorContrastChecker.hasSufficientContrast(darkBlue, Color.WHITE));
  }

  @Test
  public void yellowOnWhite_insufficientContrast() {
    // Yellow has very high luminance, similar to white
    assertFalse(ColorContrastChecker.hasSufficientContrast(Color.YELLOW, Color.WHITE));
  }

  @Test
  public void contrastIsSymmetric() {
    int color1 = Color.rgb(100, 50, 200);
    int color2 = Color.rgb(200, 220, 100);
    boolean forward = ColorContrastChecker.hasSufficientContrast(color1, color2);
    boolean reverse = ColorContrastChecker.hasSufficientContrast(color2, color1);
    assertTrue("Contrast check must be symmetric", forward == reverse);
  }

  @Test
  public void darkRedOnBlack_insufficientContrast() {
    // Dark red #330000 on black: both very dark, low contrast
    int darkRed = Color.rgb(0x33, 0, 0);
    assertFalse(ColorContrastChecker.hasSufficientContrast(darkRed, Color.BLACK));
  }

  @Test
  public void lightGrayOnDarkGray_sufficientContrast() {
    // #E0E0E0 on #333333: should have good contrast
    int lightGray = Color.rgb(0xE0, 0xE0, 0xE0);
    int darkGray = Color.rgb(0x33, 0x33, 0x33);
    assertTrue(ColorContrastChecker.hasSufficientContrast(lightGray, darkGray));
  }

  // --- isMoreThanHalfTransparent ---

  @Test
  public void fullyTransparent_isMoreThanHalf() {
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(Color.TRANSPARENT));
  }

  @Test
  public void fullyOpaque_isNotMoreThanHalf() {
    // Color.BLACK = 0xFF000000, alpha = 255
    assertFalse(ColorContrastChecker.isMoreThanHalfTransparent(Color.BLACK));
  }

  @Test
  public void alpha127_isMoreThanHalf() {
    int color = Color.argb(127, 255, 0, 0);
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(color));
  }

  @Test
  public void alpha128_isNotMoreThanHalf() {
    // Boundary: 128 is NOT less than 128
    int color = Color.argb(128, 255, 0, 0);
    assertFalse(ColorContrastChecker.isMoreThanHalfTransparent(color));
  }

  @Test
  public void alpha0_isMoreThanHalf() {
    int color = Color.argb(0, 100, 100, 100);
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(color));
  }

  @Test
  public void alpha255_isNotMoreThanHalf() {
    int color = Color.argb(255, 100, 100, 100);
    assertFalse(ColorContrastChecker.isMoreThanHalfTransparent(color));
  }

  @Test
  public void alpha1_isMoreThanHalf() {
    int color = Color.argb(1, 0, 0, 0);
    assertTrue(ColorContrastChecker.isMoreThanHalfTransparent(color));
  }
}
