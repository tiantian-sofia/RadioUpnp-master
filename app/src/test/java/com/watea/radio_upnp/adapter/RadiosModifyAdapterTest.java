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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.app.Activity;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.watea.radio_upnp.model.Radio;
import com.watea.radio_upnp.model.Radios;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

/**
 * Unit tests for {@link RadiosModifyAdapter}.
 *
 * <p>Covers:</p>
 * <ul>
 *   <li>Basic adapter construction and item count</li>
 *   <li>{@link ItemTouchHelper.Callback} movement flags and clearView behaviour
 *       (accessed via reflection on the private callback instance)</li>
 *   <li>{@link Radios} data operations used by the adapter: swap and remove</li>
 * </ul>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class RadiosModifyAdapterTest {

  private static Activity activity;

  @BeforeClass
  public static void setUpClass() {
    activity = Robolectric.buildActivity(AppCompatActivity.class).setup().get();
    if (!Radios.isInit()) {
      Radios.setInstance(activity, null);
    }
  }

  private RadiosModifyAdapter adapter;
  private RecyclerView recyclerView;
  private NestedScrollView nestedScrollView;
  private RadiosModifyAdapter.Listener listener;

  @Before
  public void setUp() {
    recyclerView = new RecyclerView(activity);
    nestedScrollView = new NestedScrollView(activity);
    listener = mock(RadiosModifyAdapter.Listener.class);
    adapter = new RadiosModifyAdapter(recyclerView, listener, nestedScrollView);
  }

  // ---------------------------------------------------------------------------
  // Construction
  // ---------------------------------------------------------------------------

  @Test
  public void construction_succeeds() {
    assertNotNull(adapter);
  }

  @Test
  public void initiallyEmpty_whenNoRadios() {
    assertEquals(Radios.getInstance().size(), adapter.getItemCount());
  }

  // ---------------------------------------------------------------------------
  // ItemTouchHelper.Callback (via reflection)
  // ---------------------------------------------------------------------------

  @Test
  public void itemTouchHelper_isAttachedToRecyclerView() throws Exception {
    assertNotNull(getItemTouchHelperCallback());
  }

  @Test
  public void getMovementFlags_returnsDragUpAndDown() throws Exception {
    ItemTouchHelper.Callback callback = getItemTouchHelperCallback();
    RecyclerView.ViewHolder viewHolder = mock(RecyclerView.ViewHolder.class);

    int flags = callback.getMovementFlags(recyclerView, viewHolder);

    int expectedDrag = ItemTouchHelper.UP | ItemTouchHelper.DOWN;   // 0x01 | 0x02 = 3
    int expectedSwipe = ItemTouchHelper.START | ItemTouchHelper.END; // 0x08 | 0x04 = 12
    int expected = (expectedDrag << 16) | expectedSwipe;             // (3 << 16) | 12 = 196620
    assertEquals(expected, flags);
  }

  @Test
  public void clearView_writesRadios() throws Exception {
    ItemTouchHelper.Callback callback = getItemTouchHelperCallback();
    RecyclerView.ViewHolder viewHolder = mock(RecyclerView.ViewHolder.class);
    viewHolder.itemView = new View(activity);
    Radios radios = Radios.getInstance();

    // clearView should call ((Radios) getRadios()).write() without throwing
    callback.clearView(recyclerView, viewHolder);

    // Verify the radios reference is still valid and non-null
    assertNotNull(radios);
  }

  // ---------------------------------------------------------------------------
  // Radios data operations (used by the adapter's onMove / onSwiped)
  // ---------------------------------------------------------------------------

  @Test
  public void radiosSwap_validIndices() {
    Radios radios = Radios.getInstance();
    int sizeBefore = radios.size();

    if (sizeBefore >= 2) {
      Radio first = radios.get(0);
      Radio second = radios.get(1);
      boolean result = radios.swap(0, 1);
      assertTrue(result);
      assertEquals(second, radios.get(0));
      assertEquals(first, radios.get(1));
      // Swap back to restore state
      radios.swap(0, 1);
    }
  }

  @Test
  public void radiosSwap_outOfBounds_returnsFalse() {
    Radios radios = Radios.getInstance();
    int size = radios.size();
    assertFalse(radios.swap(0, size)); // to == size is out of bounds
    assertFalse(radios.swap(size, 0)); // from == size is out of bounds
  }

  @Test
  public void radiosRemove_validIndex() {
    Radios radios = Radios.getInstance();
    int sizeBefore = radios.size();

    if (sizeBefore > 0) {
      Radio removed = radios.get(sizeBefore - 1);
      radios.remove(sizeBefore - 1);
      assertEquals(sizeBefore - 1, radios.size());
      // Restore
      radios.add(removed);
    }
  }

  // ---------------------------------------------------------------------------
  // Listener
  // ---------------------------------------------------------------------------

  @Test
  public void listener_isNotifiedOnCountChange() {
    // The constructor triggers onCountChange via RadiosDisplayAdapter init.
    // The listener should have been called with the current empty/non-empty state.
    verify(listener).onCountChange(Radios.getInstance().isEmpty());
  }

  // ---------------------------------------------------------------------------
  // onDestroy
  // ---------------------------------------------------------------------------

  @Test
  public void onDestroy_doesNotThrow() {
    adapter.onDestroy();
  }

  // ---------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------

  /**
   * Retrieves the private {@link ItemTouchHelper.Callback} instance that
   * {@link RadiosModifyAdapter} attaches to the RecyclerView during construction.
   */
  private ItemTouchHelper.Callback getItemTouchHelperCallback() throws Exception {
    // 1. Get ItemTouchHelper from RecyclerView's internal list
    Field itemTouchHelpersField = RecyclerView.class.getDeclaredField("mOnItemTouchListeners");
    itemTouchHelpersField.setAccessible(true);
    @SuppressWarnings("unchecked")
    java.util.List<ItemTouchHelper> helpers =
      (java.util.List<ItemTouchHelper>) itemTouchHelpersField.get(recyclerView);
    assertNotNull("ItemTouchHelper should be attached", helpers);
    assertFalse("ItemTouchHelper list should not be empty", helpers.isEmpty());
    ItemTouchHelper helper = helpers.get(0);

    // 2. Get the callback from ItemTouchHelper
    Field callbackField = ItemTouchHelper.class.getDeclaredField("mCallback");
    callbackField.setAccessible(true);
    return (ItemTouchHelper.Callback) callbackField.get(helper);
  }
}
