package com.watea.radio_upnp.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.test.core.app.ApplicationProvider;

import com.watea.radio_upnp.model.Radio;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.net.URL;
import java.util.Set;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadiosSearchAdapterTest {

  private RadiosSearchAdapter adapter;

  private static Radio createRadio(String name) throws Exception {
    Bitmap icon = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888);
    URL url = new URL("http://test.com/" + name.toLowerCase().replace(" ", "-"));
    return new Radio(name, icon, url, null);
  }

  @Before
  public void setUp() {
    RecyclerView recyclerView =
        new RecyclerView(ApplicationProvider.getApplicationContext());
    recyclerView.setLayoutManager(
        new LinearLayoutManager(ApplicationProvider.getApplicationContext()));
    adapter = new RadiosSearchAdapter(recyclerView);
  }

  // --- initial state ---

  @Test
  public void initialState_emptyList() {
    assertEquals(0, adapter.getItemCount());
  }

  @Test
  public void initialState_emptySelection() {
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  // --- add ---

  @Test
  public void add_increasesItemCount() throws Exception {
    adapter.add(createRadio("Alpha"));
    assertEquals(1, adapter.getItemCount());
  }

  @Test
  public void add_multipleItems() throws Exception {
    adapter.add(createRadio("Alpha"));
    adapter.add(createRadio("Bravo"));
    adapter.add(createRadio("Charlie"));
    assertEquals(3, adapter.getItemCount());
  }

  @Test
  public void add_doesNotAutoSelect() throws Exception {
    adapter.add(createRadio("Alpha"));
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  // --- selectAll ---

  @Test
  public void selectAll_selectsAllRadios() throws Exception {
    Radio alpha = createRadio("Alpha");
    Radio bravo = createRadio("Bravo");
    adapter.add(alpha);
    adapter.add(bravo);

    adapter.selectAll();

    Set<Radio> selected = adapter.getSelectedRadios();
    assertEquals(2, selected.size());
    assertTrue(selected.contains(alpha));
    assertTrue(selected.contains(bravo));
  }

  @Test
  public void selectAll_onEmpty_noSelection() {
    adapter.selectAll();
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  @Test
  public void selectAll_afterAdd_includesNewItem() throws Exception {
    Radio alpha = createRadio("Alpha");
    adapter.add(alpha);
    adapter.selectAll();

    Radio bravo = createRadio("Bravo");
    adapter.add(bravo);
    adapter.selectAll();

    Set<Radio> selected = adapter.getSelectedRadios();
    assertEquals(2, selected.size());
    assertTrue(selected.contains(bravo));
  }

  // --- getSelectedRadios ---

  @Test
  public void getSelectedRadios_returnsMutableSet() throws Exception {
    Radio alpha = createRadio("Alpha");
    adapter.add(alpha);
    adapter.selectAll();

    Set<Radio> selected = adapter.getSelectedRadios();
    assertEquals(1, selected.size());
  }

  // --- clear ---

  @Test
  public void clear_removesAllItems() throws Exception {
    adapter.add(createRadio("Alpha"));
    adapter.add(createRadio("Bravo"));
    adapter.clear();
    assertEquals(0, adapter.getItemCount());
  }

  @Test
  public void clear_removesAllSelections() throws Exception {
    Radio alpha = createRadio("Alpha");
    Radio bravo = createRadio("Bravo");
    adapter.add(alpha);
    adapter.add(bravo);
    adapter.selectAll();
    assertEquals(2, adapter.getSelectedRadios().size());

    adapter.clear();
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  @Test
  public void clear_thenAdd_worksCorrectly() throws Exception {
    adapter.add(createRadio("Alpha"));
    adapter.clear();
    adapter.add(createRadio("Bravo"));
    assertEquals(1, adapter.getItemCount());
  }

  // --- selectAll then clear cycle ---

  @Test
  public void selectAllThenClear_resetsCompletely() throws Exception {
    adapter.add(createRadio("Alpha"));
    adapter.add(createRadio("Bravo"));
    adapter.selectAll();
    adapter.clear();

    assertEquals(0, adapter.getItemCount());
    assertTrue(adapter.getSelectedRadios().isEmpty());
  }

  // --- selection independence from list ---

  @Test
  public void selectAll_thenAddMore_newItemNotSelected() throws Exception {
    Radio alpha = createRadio("Alpha");
    adapter.add(alpha);
    adapter.selectAll();

    Radio bravo = createRadio("Bravo");
    adapter.add(bravo);

    Set<Radio> selected = adapter.getSelectedRadios();
    assertTrue(selected.contains(alpha));
    assertFalse(selected.contains(bravo));
  }
}
