package com.watea.radio_upnp.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;

import android.graphics.Bitmap;

import androidx.core.widget.NestedScrollView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;

import com.watea.radio_upnp.model.Radio;
import com.watea.radio_upnp.model.Radios;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.net.URL;

/**
 * Tests the drag-reorder and swipe-dismiss logic that underpins
 * {@link RadiosModifyAdapter}'s {@code ItemTouchHelper.Callback}.
 * <p>
 * The callback delegates to {@link Radios#swap(int, int)} for drag-reorder
 * and {@link Radios#remove(int)} for swipe-dismiss. We test those operations
 * directly on the live {@link Radios} instance that the adapter is bound to,
 * verifying both the data mutations and that the adapter's item count stays
 * consistent.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadiosModifyAdapterTest {

  private RadiosModifyAdapter adapter;
  private Radio radio1;
  private Radio radio2;
  private Radio radio3;

  private static Radio createRadio(String name, String urlSuffix) throws Exception {
    Bitmap icon = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
    return new Radio(name, icon, new URL("http://test.com/" + urlSuffix), null);
  }

  /**
   * Sets up the {@link Radios} singleton via reflection (its constructor is private)
   * and creates a {@link RadiosModifyAdapter} bound to it.
   */
  @Before
  public void setUp() throws Exception {
    // Reset the Radios singleton so each test starts clean
    Field radiosField = Radios.class.getDeclaredField("radios");
    radiosField.setAccessible(true);
    radiosField.set(null, null);

    Constructor<Radios> ctor = Radios.class.getDeclaredConstructor(android.content.Context.class);
    ctor.setAccessible(true);
    Radios radios = ctor.newInstance(ApplicationProvider.getApplicationContext());
    radiosField.set(null, radios);

    // Create the adapter (with empty Radios)
    RecyclerView recyclerView =
        new RecyclerView(ApplicationProvider.getApplicationContext());
    recyclerView.setLayoutManager(
        new LinearLayoutManager(ApplicationProvider.getApplicationContext()));
    NestedScrollView nestedScrollView =
        new NestedScrollView(ApplicationProvider.getApplicationContext());
    RadiosDisplayAdapter.Listener listener = mock(RadiosDisplayAdapter.Listener.class);
    adapter = new RadiosModifyAdapter(recyclerView, listener, nestedScrollView);

    // Add radios AFTER adapter creation so listener notifications fire correctly
    radio1 = createRadio("Alpha", "alpha");
    radio2 = createRadio("Bravo", "bravo");
    radio3 = createRadio("Charlie", "charlie");
    Radios.getInstance().add(radio1);
    Radios.getInstance().add(radio2);
    Radios.getInstance().add(radio3);
  }

  @After
  public void tearDown() throws Exception {
    Field radiosField = Radios.class.getDeclaredField("radios");
    radiosField.setAccessible(true);
    radiosField.set(null, null);
  }

  // --- adapter reflects Radios state ---

  @Test
  public void adapterItemCount_matchesRadiosSize() {
    assertEquals(3, adapter.getItemCount());
  }

  // --- swap (drag-reorder) ---

  @Test
  public void swap_firstAndSecond_reordersItems() {
    assertTrue(Radios.getInstance().swap(0, 1));

    assertSame(radio2, Radios.getInstance().get(0));
    assertSame(radio1, Radios.getInstance().get(1));
    assertSame(radio3, Radios.getInstance().get(2));
  }

  @Test
  public void swap_firstAndLast_reordersItems() {
    assertTrue(Radios.getInstance().swap(0, 2));

    assertSame(radio3, Radios.getInstance().get(0));
    assertSame(radio2, Radios.getInstance().get(1));
    assertSame(radio1, Radios.getInstance().get(2));
  }

  @Test
  public void swap_sameIndex_noChange() {
    assertTrue(Radios.getInstance().swap(1, 1));

    assertSame(radio1, Radios.getInstance().get(0));
    assertSame(radio2, Radios.getInstance().get(1));
    assertSame(radio3, Radios.getInstance().get(2));
  }

  @Test
  public void swap_outOfBounds_returnsFalse() {
    assertFalse(Radios.getInstance().swap(0, 5));
  }

  @Test
  public void swap_preservesSize() {
    Radios.getInstance().swap(0, 2);
    assertEquals(3, Radios.getInstance().size());
    assertEquals(3, adapter.getItemCount());
  }

  @Test
  public void swap_multipleSwaps_chainCorrectly() {
    // Move Alpha from 0 → 1 → 2 (bubble down)
    Radios.getInstance().swap(0, 1); // [B, A, C]
    Radios.getInstance().swap(1, 2); // [B, C, A]

    assertSame(radio2, Radios.getInstance().get(0));
    assertSame(radio3, Radios.getInstance().get(1));
    assertSame(radio1, Radios.getInstance().get(2));
  }

  // --- remove (swipe-dismiss) ---

  @Test
  public void remove_firstItem_decreasesCount() {
    Radios.getInstance().remove(0);

    assertEquals(2, Radios.getInstance().size());
    assertEquals(2, adapter.getItemCount());
  }

  @Test
  public void remove_firstItem_shiftsRemaining() {
    Radios.getInstance().remove(0);

    assertSame(radio2, Radios.getInstance().get(0));
    assertSame(radio3, Radios.getInstance().get(1));
  }

  @Test
  public void remove_middleItem() {
    Radios.getInstance().remove(1);

    assertEquals(2, Radios.getInstance().size());
    assertSame(radio1, Radios.getInstance().get(0));
    assertSame(radio3, Radios.getInstance().get(1));
  }

  @Test
  public void remove_lastItem() {
    Radios.getInstance().remove(2);

    assertEquals(2, Radios.getInstance().size());
    assertSame(radio1, Radios.getInstance().get(0));
    assertSame(radio2, Radios.getInstance().get(1));
  }

  @Test
  public void remove_allItems() {
    Radios.getInstance().remove(0);
    Radios.getInstance().remove(0);
    Radios.getInstance().remove(0);

    assertEquals(0, Radios.getInstance().size());
    assertEquals(0, adapter.getItemCount());
  }

  // --- swap then remove ---

  @Test
  public void swapThenRemove_worksCorrectly() {
    Radios.getInstance().swap(0, 2);    // [C, B, A]
    Radios.getInstance().remove(1);      // [C, A]

    assertEquals(2, Radios.getInstance().size());
    assertSame(radio3, Radios.getInstance().get(0));
    assertSame(radio1, Radios.getInstance().get(1));
  }
}
