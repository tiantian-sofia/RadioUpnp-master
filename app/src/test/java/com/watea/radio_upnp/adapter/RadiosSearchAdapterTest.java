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

import android.app.Activity;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.watea.radio_upnp.model.Radio;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.net.MalformedURLException;
import java.net.URL;
import java.util.Set;

/**
 * Unit tests for {@link RadiosSearchAdapter}.
 *
 * <p>Covers the adapter's data-management and multi-selection logic:
 * add, clear, alphabetical sorting, select-all, and individual selection toggling.</p>
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class RadiosSearchAdapterTest {

  private RadiosSearchAdapter adapter;

  @Before
  public void setUp() {
    Activity activity = Robolectric.buildActivity(AppCompatActivity.class).setup().get();
    RecyclerView recyclerView = new RecyclerView(activity);
    adapter = new RadiosSearchAdapter(recyclerView);
  }

  // ---------------------------------------------------------------------------
  // Helper
  // ---------------------------------------------------------------------------

  private static Radio createRadio(String name) {
    try {
      return new Radio(name, Radio.DUMMY_RADIO.getIcon(), new URL("http://test/" + name), null);
    } catch (MalformedURLException e) {
      throw new RuntimeException(e);
    }
  }

  // ---------------------------------------------------------------------------
  // Initial state
  // ---------------------------------------------------------------------------

  @Test
  public void initiallyEmpty() {
    assertEquals(0, adapter.getItemCount());
    assertNotNull(adapter.getSelectedRadios());
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  // ---------------------------------------------------------------------------
  // add()
  // ---------------------------------------------------------------------------

  @Test
  public void add_increasesCount() {
    adapter.add(createRadio("Radio1"));
    assertEquals(1, adapter.getItemCount());
    adapter.add(createRadio("Radio2"));
    assertEquals(2, adapter.getItemCount());
  }

  @Test
  public void add_sortsAlphabetically() {
    adapter.add(createRadio("Charlie"));
    adapter.add(createRadio("Alpha"));
    adapter.add(createRadio("Bravo"));

    assertEquals(3, adapter.getItemCount());
    assertEquals("Alpha", adapter.getRadios().get(0).getName());
    assertEquals("Bravo", adapter.getRadios().get(1).getName());
    assertEquals("Charlie", adapter.getRadios().get(2).getName());
  }

  @Test
  public void add_singleElement_isSorted() {
    adapter.add(createRadio("Only"));
    assertEquals(1, adapter.getItemCount());
    assertEquals("Only", adapter.getRadios().get(0).getName());
  }

  // ---------------------------------------------------------------------------
  // clear()
  // ---------------------------------------------------------------------------

  @Test
  public void clear_emptiesListAndSelection() {
    Radio radio1 = createRadio("Radio1");
    Radio radio2 = createRadio("Radio2");
    adapter.add(radio1);
    adapter.add(radio2);
    adapter.getSelectedRadios().add(radio1);

    adapter.clear();

    assertEquals(0, adapter.getItemCount());
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  @Test
  public void clear_onEmptyAdapter_isNoOp() {
    adapter.clear();
    assertEquals(0, adapter.getItemCount());
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  // ---------------------------------------------------------------------------
  // Selection
  // ---------------------------------------------------------------------------

  @Test
  public void selectAll_selectsAllRadios() {
    Radio radio1 = createRadio("Radio1");
    Radio radio2 = createRadio("Radio2");
    Radio radio3 = createRadio("Radio3");
    adapter.add(radio1);
    adapter.add(radio2);
    adapter.add(radio3);

    adapter.selectAll();

    Set<Radio> selected = adapter.getSelectedRadios();
    assertEquals(3, selected.size());
    assertTrue(selected.contains(radio1));
    assertTrue(selected.contains(radio2));
    assertTrue(selected.contains(radio3));
  }

  @Test
  public void selectAll_onEmpty_isNoOp() {
    adapter.selectAll();
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  @Test
  public void selectAll_whenSomeAlreadySelected_addsRemaining() {
    Radio radio1 = createRadio("Radio1");
    Radio radio2 = createRadio("Radio2");
    adapter.add(radio1);
    adapter.add(radio2);
    adapter.getSelectedRadios().add(radio1);

    adapter.selectAll();

    assertEquals(2, adapter.getSelectedRadios().size());
  }

  @Test
  public void selectedRadios_addAndRemove() {
    Radio radio = createRadio("Radio");
    adapter.add(radio);

    Set<Radio> selected = adapter.getSelectedRadios();
    assertTrue(selected.add(radio));
    assertTrue(selected.contains(radio));

    selected.remove(radio);
    assertFalse(selected.contains(radio));
  }

  @Test
  public void selectedRadios_survivesAddButNotClear() {
    Radio radio1 = createRadio("Radio1");
    adapter.add(radio1);
    adapter.getSelectedRadios().add(radio1);
    assertEquals(1, adapter.getSelectedRadios().size());

    // Adding more radios does not affect selection
    Radio radio2 = createRadio("Radio2");
    adapter.add(radio2);
    assertEquals(1, adapter.getSelectedRadios().size());
    assertTrue(adapter.getSelectedRadios().contains(radio1));

    // Clear wipes both list and selection
    adapter.clear();
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }
}
