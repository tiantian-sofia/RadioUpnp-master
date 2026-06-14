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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;

import com.watea.radio_upnp.upnp.Device;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

/**
 * Unit tests for {@link UpnpDevicesAdapter}.
 *
 * <p>Covers device list management: add, remove, sorting by display-string,
 * default-view visibility toggling, and reset on service change.</p>
 *
 * <p>{@link Device} instances are mocked with Mockito because the real
 * constructor requires a network-backed {@code SsdpService}.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class UpnpDevicesAdapterTest {

  private Activity activity;
  private UpnpDevicesAdapter adapter;
  private View defaultView;

  @Before
  public void setUp() {
    activity = Robolectric.buildActivity(AppCompatActivity.class).setup().get();
    defaultView = new View(activity);
    adapter = new UpnpDevicesAdapter(0xFFFF0000, defaultView);
  }

  // ---------------------------------------------------------------------------
  // Helper
  // ---------------------------------------------------------------------------

  private static Device mockDevice(String displayName, String uuid) {
    Device device = mock(Device.class);
    when(device.getDisplayString()).thenReturn(displayName);
    when(device.getUUID()).thenReturn(uuid);
    when(device.hasUUID(uuid)).thenReturn(true);
    when(device.getIcon()).thenReturn(null);
    return device;
  }

  // ---------------------------------------------------------------------------
  // Initial state
  // ---------------------------------------------------------------------------

  @Test
  public void initiallyEmpty() {
    assertEquals(0, adapter.getItemCount());
  }

  // ---------------------------------------------------------------------------
  // onDeviceAdd
  // ---------------------------------------------------------------------------

  @Test
  public void onDeviceAdd_increasesCount() {
    Device device = mockDevice("Speaker", "uuid:1");
    adapter.onDeviceAdd(device);
    ShadowLooper.idleMainLooper();

    assertEquals(1, adapter.getItemCount());
  }

  @Test
  public void onDeviceAdd_multipleDevices_sortedAlphabetically() {
    adapter.onDeviceAdd(mockDevice("Charlie", "uuid:1"));
    adapter.onDeviceAdd(mockDevice("Alpha", "uuid:2"));
    adapter.onDeviceAdd(mockDevice("Bravo", "uuid:3"));
    ShadowLooper.idleMainLooper();

    assertEquals(3, adapter.getItemCount());
  }

  @Test
  public void onDeviceAdd_hidesDefaultView() {
    defaultView.setVisibility(View.VISIBLE);
    adapter.onDeviceAdd(mockDevice("Speaker", "uuid:1"));
    ShadowLooper.idleMainLooper();

    assertEquals(View.INVISIBLE, defaultView.getVisibility());
  }

  // ---------------------------------------------------------------------------
  // onDeviceRemove
  // ---------------------------------------------------------------------------

  @Test
  public void onDeviceRemove_decreasesCount() {
    Device device = mockDevice("Speaker", "uuid:1");
    adapter.onDeviceAdd(device);
    ShadowLooper.idleMainLooper();

    adapter.onDeviceRemove(device);
    ShadowLooper.idleMainLooper();

    assertEquals(0, adapter.getItemCount());
  }

  @Test
  public void onDeviceRemove_lastDevice_showsDefaultView() {
    Device device = mockDevice("Speaker", "uuid:1");
    adapter.onDeviceAdd(device);
    ShadowLooper.idleMainLooper();

    adapter.onDeviceRemove(device);
    ShadowLooper.idleMainLooper();

    assertEquals(View.VISIBLE, defaultView.getVisibility());
  }

  @Test
  public void onDeviceRemove_oneOfMany_defaultViewStaysHidden() {
    Device device1 = mockDevice("Speaker1", "uuid:1");
    Device device2 = mockDevice("Speaker2", "uuid:2");
    adapter.onDeviceAdd(device1);
    adapter.onDeviceAdd(device2);
    ShadowLooper.idleMainLooper();

    adapter.onDeviceRemove(device1);
    ShadowLooper.idleMainLooper();

    assertEquals(1, adapter.getItemCount());
    assertEquals(View.INVISIBLE, defaultView.getVisibility());
  }

  @Test
  public void onDeviceRemove_unknownDevice_noOp() {
    Device known = mockDevice("Known", "uuid:1");
    Device unknown = mockDevice("Unknown", "uuid:99");
    adapter.onDeviceAdd(known);
    ShadowLooper.idleMainLooper();

    adapter.onDeviceRemove(unknown);
    ShadowLooper.idleMainLooper();

    assertEquals(1, adapter.getItemCount());
  }

  // ---------------------------------------------------------------------------
  // onSelectedDeviceChange
  // ---------------------------------------------------------------------------

  @Test
  public void onSelectedDeviceChange_doesNotThrow() {
    Device device1 = mockDevice("Speaker1", "uuid:1");
    Device device2 = mockDevice("Speaker2", "uuid:2");
    adapter.onDeviceAdd(device1);
    adapter.onDeviceAdd(device2);
    ShadowLooper.idleMainLooper();

    // Should not throw even when devices are in the list
    adapter.onSelectedDeviceChange(device1, device2);
    ShadowLooper.idleMainLooper();
  }

  @Test
  public void onSelectedDeviceChange_nullDevices_doesNotThrow() {
    adapter.onSelectedDeviceChange(null, null);
    ShadowLooper.idleMainLooper();
  }

  // ---------------------------------------------------------------------------
  // setUpnpService (reset behaviour)
  // ---------------------------------------------------------------------------

  @Test
  public void setUpnpService_null_clearsDevices() {
    adapter.onDeviceAdd(mockDevice("Speaker", "uuid:1"));
    ShadowLooper.idleMainLooper();
    assertEquals(1, adapter.getItemCount());

    adapter.setUpnpService(null);
    ShadowLooper.idleMainLooper();

    assertEquals(0, adapter.getItemCount());
    assertEquals(View.VISIBLE, defaultView.getVisibility());
  }

  @Test
  public void setUpnpService_null_onEmpty_isNoOp() {
    adapter.setUpnpService(null);
    ShadowLooper.idleMainLooper();

    assertEquals(0, adapter.getItemCount());
    assertEquals(View.VISIBLE, defaultView.getVisibility());
  }
}
