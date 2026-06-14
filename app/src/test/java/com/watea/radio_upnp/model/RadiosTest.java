package com.watea.radio_upnp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.json.JSONArray;
import org.json.JSONException;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadiosTest {

  private Context context;
  private Radios radios;
  private String testBase64Icon;

  @Before
  public void setUp() throws Exception {
    context = ApplicationProvider.getApplicationContext();

    // Reset static state
    Field radiosField = Radios.class.getDeclaredField("radios");
    radiosField.setAccessible(true);
    radiosField.set(null, null);

    Field lastIdField = Radio.class.getDeclaredField("lastId");
    lastIdField.setAccessible(true);
    lastIdField.setInt(null, -1);

    Field backwardField = Radio.class.getDeclaredField("isBackwardCompatible");
    backwardField.setAccessible(true);
    backwardField.setBoolean(null, false);

    // Create a Radios instance via reflection (private constructor)
    Constructor<Radios> ctor = Radios.class.getDeclaredConstructor(Context.class);
    ctor.setAccessible(true);
    radios = ctor.newInstance(context);

    testBase64Icon = Radio.DUMMY_RADIO.getJSONObject().getString("icon");
  }

  // ---------- Helpers ----------

  private Radio makeRadio(String name, String urlStr) throws Exception {
    return new Radio(name, testBase64Icon, new URL(urlStr), null);
  }

  private Radio makeRadio(String name, String urlStr, String webPageUrlStr) throws Exception {
    URL webPageUrl = (webPageUrlStr == null) ? null : new URL(webPageUrlStr);
    return new Radio(name, testBase64Icon, new URL(urlStr), webPageUrl);
  }

  private Radio makeRadioPreferred(String name, String urlStr, boolean preferred) throws Exception {
    Radio radio = makeRadio(name, urlStr);
    radio.setIsPreferred(preferred);
    return radio;
  }

  private void invokeRead(InputStream is) throws Exception {
    Method readMethod = Radios.class.getDeclaredMethod("read", InputStream.class);
    readMethod.setAccessible(true);
    readMethod.invoke(radios, is);
    ShadowLooper.idleMainLooper();
  }

  private void invokeReadCsv(InputStream is) throws Exception {
    Method readCsvMethod = Radios.class.getDeclaredMethod("readCsv", InputStream.class);
    readCsvMethod.setAccessible(true);
    readCsvMethod.invoke(radios, is);
    ShadowLooper.idleMainLooper();
  }

  private InputStream toStream(String content) {
    return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
  }

  private String writeToString(List<Radio> snapshot, String type) throws Exception {
    ByteArrayOutputStream baos = new ByteArrayOutputStream();
    Radios.write(snapshot, baos, type);
    return baos.toString(StandardCharsets.UTF_8.name());
  }

  // ================================================================
  // write() JSON output
  // ================================================================

  @Test
  public void writeJson_emptyList_producesEmptyArray() throws Exception {
    String json = writeToString(new ArrayList<>(), Radios.MIME_JSON);
    assertEquals("[]", json);
  }

  @Test
  public void writeJson_singleItem_validJsonArray() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("Single", "http://a.com/stream"));
    String json = writeToString(list, Radios.MIME_JSON);

    JSONArray arr = new JSONArray(json);
    assertEquals(1, arr.length());
    assertEquals("Single", arr.getJSONObject(0).getString("name"));
  }

  @Test
  public void writeJson_multipleItems_validJsonArray() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("First", "http://a.com/1"));
    list.add(makeRadio("Second", "http://b.com/2"));
    list.add(makeRadio("Third", "http://c.com/3"));
    String json = writeToString(list, Radios.MIME_JSON);

    JSONArray arr = new JSONArray(json);
    assertEquals(3, arr.length());
    assertEquals("First", arr.getJSONObject(0).getString("name"));
    assertEquals("Second", arr.getJSONObject(1).getString("name"));
    assertEquals("Third", arr.getJSONObject(2).getString("name"));
  }

  @Test
  public void writeJson_specialCharsEscaped() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("Radio \"Best\" & <FM>", "http://a.com/stream"));
    String json = writeToString(list, Radios.MIME_JSON);

    JSONArray arr = new JSONArray(json);
    assertEquals("Radio \"Best\" & <FM>", arr.getJSONObject(0).getString("name"));
  }

  @Test
  public void writeJson_unicodePreserved() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("\u4e2d\u6587\u7535\u53f0", "http://a.com/stream"));
    String json = writeToString(list, Radios.MIME_JSON);

    JSONArray arr = new JSONArray(json);
    assertEquals("\u4e2d\u6587\u7535\u53f0", arr.getJSONObject(0).getString("name"));
  }

  @Test
  public void writeJson_allFieldsPresent() throws Exception {
    List<Radio> list = new ArrayList<>();
    Radio r = new Radio("10", "Full", null, testBase64Icon,
        new URL("http://a.com"), new URL("http://b.com"), "audio/aac", 128, true);
    list.add(r);
    String json = writeToString(list, Radios.MIME_JSON);

    JSONArray arr = new JSONArray(json);
    var obj = arr.getJSONObject(0);
    assertTrue(obj.has("id"));
    assertTrue(obj.has("name"));
    assertTrue(obj.has("icon"));
    assertTrue(obj.has("url"));
    assertTrue(obj.has("web_page_url"));
    assertTrue(obj.has("mime"));
    assertTrue(obj.has("quality"));
    assertTrue(obj.has("is_preferred"));
  }

  // ================================================================
  // write() CSV output
  // ================================================================

  @Test
  public void writeCsv_emptyList_headerOnly() throws Exception {
    String csv = writeToString(new ArrayList<>(), Radios.MIME_CSV);
    assertEquals(Radio.EXPORT_HEAD + "\n", csv);
  }

  @Test
  public void writeCsv_singleItem() throws Exception {
    List<Radio> list = new ArrayList<>();
    Radio r = makeRadio("CSVRadio", "http://a.com/stream");
    list.add(r);
    String csv = writeToString(list, Radios.MIME_CSV);

    String[] lines = csv.split("\n");
    assertEquals(2, lines.length);
    assertEquals(Radio.EXPORT_HEAD, lines[0]);
    assertTrue(lines[1].startsWith("CSVRadio;"));
  }

  @Test
  public void writeCsv_multipleItems() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("A", "http://a.com"));
    list.add(makeRadio("B", "http://b.com"));
    list.add(makeRadio("C", "http://c.com"));
    String csv = writeToString(list, Radios.MIME_CSV);

    String[] lines = csv.split("\n");
    assertEquals(4, lines.length); // header + 3 items
  }

  @Test
  public void writeCsv_fieldOrderMatchesExportHead() throws Exception {
    List<Radio> list = new ArrayList<>();
    Radio r = makeRadio("TestOrder", "http://test.com", "http://web.com");
    r.setIsPreferred(true);
    list.add(r);
    String csv = writeToString(list, Radios.MIME_CSV);

    String[] lines = csv.split("\n");
    assertEquals("TestOrder;http://test.com;http://web.com;true;", lines[1]);
  }

  // ================================================================
  // write() unknown MIME type
  // ================================================================

  @Test
  public void writeUnknownMime_producesEmptyOutput() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("Radio", "http://a.com"));
    String output = writeToString(list, "text/plain");
    assertEquals("", output);
  }

  // ================================================================
  // read() JSON
  // ================================================================

  @Test
  public void readJson_singleRadio() throws Exception {
    Radio r = makeRadio("ReadTest", "http://a.com/stream");
    String json = writeToString(List.of(r), Radios.MIME_JSON);

    invokeRead(toStream(json));
    assertEquals(1, radios.size());
    assertEquals("ReadTest", radios.get(0).getName());
  }

  @Test
  public void readJson_multipleRadios() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("R1", "http://a.com"));
    list.add(makeRadio("R2", "http://b.com"));
    list.add(makeRadio("R3", "http://c.com"));
    String json = writeToString(list, Radios.MIME_JSON);

    invokeRead(toStream(json));
    assertEquals(3, radios.size());
  }

  @Test
  public void readJson_duplicateUrlDeduplicated() throws Exception {
    List<Radio> list = new ArrayList<>();
    list.add(makeRadio("Original", "http://same.com/stream"));
    list.add(makeRadio("Duplicate", "http://same.com/stream"));
    String json = writeToString(list, Radios.MIME_JSON);

    invokeRead(toStream(json));
    assertEquals(1, radios.size());
    assertEquals("Original", radios.get(0).getName());
  }

  @Test
  public void readJson_emptyArray() throws Exception {
    invokeRead(toStream("[]"));
    assertEquals(0, radios.size());
  }

  @Test
  public void readJson_malformedJsonHandledGracefully() throws Exception {
    Method readMethod = Radios.class.getDeclaredMethod("read", InputStream.class);
    readMethod.setAccessible(true);
    // Gson throws JsonSyntaxException (RuntimeException) on malformed JSON,
    // which propagates as InvocationTargetException via reflection
    try {
      readMethod.invoke(radios, toStream("{not valid json"));
    } catch (Exception e) {
      // Expected: malformed JSON causes an exception
    }
    ShadowLooper.idleMainLooper();
    assertEquals(0, radios.size());
  }

  @Test
  public void readJson_invalidUrlItemSkipped() throws Exception {
    // Manually construct JSON with an invalid URL
    String json = "[{\"id\":\"1\",\"name\":\"Bad\",\"icon\":\"" + testBase64Icon +
        "\",\"url\":\"not-a-url\",\"web_page_url\":\"\",\"mime\":\"\",\"quality\":-1,\"is_preferred\":false}," +
        "{\"id\":\"2\",\"name\":\"Good\",\"icon\":\"" + testBase64Icon +
        "\",\"url\":\"http://good.com\",\"web_page_url\":\"\",\"mime\":\"\",\"quality\":-1,\"is_preferred\":false}]";

    invokeRead(toStream(json));
    // The bad URL item should be skipped, the good one added
    assertEquals(1, radios.size());
    assertEquals("Good", radios.get(0).getName());
  }

  @Test
  public void readJson_missingFieldItemSkipped() throws Exception {
    // Missing "name" field
    String json = "[{\"id\":\"1\",\"icon\":\"" + testBase64Icon +
        "\",\"url\":\"http://a.com\",\"web_page_url\":\"\",\"mime\":\"\",\"quality\":-1,\"is_preferred\":false}," +
        "{\"id\":\"2\",\"name\":\"Valid\",\"icon\":\"" + testBase64Icon +
        "\",\"url\":\"http://b.com\",\"web_page_url\":\"\",\"mime\":\"\",\"quality\":-1,\"is_preferred\":false}]";

    invokeRead(toStream(json));
    assertEquals(1, radios.size());
    assertEquals("Valid", radios.get(0).getName());
  }

  @Test
  public void readJson_unicodePreserved() throws Exception {
    Radio r = makeRadio("\u65e5\u672c\u306e\u30e9\u30b8\u30aa", "http://jp.com");
    String json = writeToString(List.of(r), Radios.MIME_JSON);

    invokeRead(toStream(json));
    assertEquals(1, radios.size());
    assertEquals("\u65e5\u672c\u306e\u30e9\u30b8\u30aa", radios.get(0).getName());
  }

  @Test
  public void readJson_isPreferredPreserved() throws Exception {
    Radio r = makeRadioPreferred("Pref", "http://pref.com", true);
    String json = writeToString(List.of(r), Radios.MIME_JSON);

    invokeRead(toStream(json));
    assertTrue(radios.get(0).isPreferred());
  }

  // ================================================================
  // Full JSON write-then-read round-trip
  // ================================================================

  @Test
  public void jsonWriteReadRoundTrip_multipleRadios() throws Exception {
    List<Radio> originals = new ArrayList<>();
    originals.add(makeRadio("Alpha", "http://alpha.com", "http://alpha-web.com"));
    originals.add(makeRadioPreferred("Beta", "http://beta.com", true));
    originals.add(makeRadio("Gamma", "http://gamma.com"));

    String json = writeToString(originals, Radios.MIME_JSON);
    invokeRead(toStream(json));

    assertEquals(3, radios.size());
    assertEquals("Alpha", radios.get(0).getName());
    assertNotNull(radios.get(0).getWebPageURL());
    assertEquals("Beta", radios.get(1).getName());
    assertTrue(radios.get(1).isPreferred());
    assertEquals("Gamma", radios.get(2).getName());
  }

  @Test
  public void jsonWriteReadRoundTrip_specialChars() throws Exception {
    List<Radio> originals = new ArrayList<>();
    originals.add(makeRadio("Radio \"Quotes\" & <Tags>", "http://special.com"));
    originals.add(makeRadio("Back\\slash\tTab", "http://escape.com"));

    String json = writeToString(originals, Radios.MIME_JSON);
    invokeRead(toStream(json));

    assertEquals(2, radios.size());
    assertEquals("Radio \"Quotes\" & <Tags>", radios.get(0).getName());
    assertEquals("Back\\slash\tTab", radios.get(1).getName());
  }

  @Test
  public void jsonWriteReadRoundTrip_emptyCollection() throws Exception {
    String json = writeToString(new ArrayList<>(), Radios.MIME_JSON);
    invokeRead(toStream(json));
    assertEquals(0, radios.size());
  }

  @Test
  public void jsonWriteReadRoundTrip_complexUrls() throws Exception {
    List<Radio> originals = new ArrayList<>();
    originals.add(makeRadio("Port", "http://a.com:8080/stream"));
    originals.add(makeRadio("Query", "http://b.com/stream?key=val&a=b"));
    originals.add(makeRadio("UserInfo", "http://user:pass@c.com/live"));

    String json = writeToString(originals, Radios.MIME_JSON);
    invokeRead(toStream(json));

    assertEquals(3, radios.size());
    assertEquals("http://a.com:8080/stream", radios.get(0).getURL().toString());
    assertEquals("http://b.com/stream?key=val&a=b", radios.get(1).getURL().toString());
    assertEquals("http://user:pass@c.com/live", radios.get(2).getURL().toString());
  }

  @Test
  public void jsonWriteReadRoundTrip_webPageUrlPreserved() throws Exception {
    List<Radio> originals = new ArrayList<>();
    originals.add(makeRadio("WithWeb", "http://stream.com", "http://webpage.com"));
    originals.add(makeRadio("WithoutWeb", "http://stream2.com"));

    String json = writeToString(originals, Radios.MIME_JSON);
    invokeRead(toStream(json));

    assertEquals(2, radios.size());
    assertNotNull(radios.get(0).getWebPageURL());
    assertEquals("http://webpage.com", radios.get(0).getWebPageURL().toString());
    assertNull(radios.get(1).getWebPageURL());
  }

  // ================================================================
  // readCsv()
  // ================================================================

  @Test
  public void readCsv_singleRadio() throws Exception {
    String csv = Radio.EXPORT_HEAD + "\n" + "CsvRadio;http://csv.com;;false;\n";
    invokeReadCsv(toStream(csv));
    assertEquals(1, radios.size());
    assertEquals("CsvRadio", radios.get(0).getName());
  }

  @Test
  public void readCsv_multipleRadios() throws Exception {
    String csv = Radio.EXPORT_HEAD + "\n" +
        "R1;http://a.com;;false;\n" +
        "R2;http://b.com;;true;\n" +
        "R3;http://c.com;http://c-web.com;false;\n";
    invokeReadCsv(toStream(csv));
    assertEquals(3, radios.size());
  }

  @Test
  public void readCsv_headerSkipped() throws Exception {
    // First line is always skipped as header
    String csv = "this;is;the;header\nRadio;http://a.com;;false;\n";
    invokeReadCsv(toStream(csv));
    assertEquals(1, radios.size());
    assertEquals("Radio", radios.get(0).getName());
  }

  @Test
  public void readCsv_malformedLinesSkipped() throws Exception {
    String csv = Radio.EXPORT_HEAD + "\n" +
        "Good;http://good.com;;false;\n" +
        "BadTooFewFields;only-two\n" +
        "AlsoGood;http://also.com;;true;\n";
    invokeReadCsv(toStream(csv));
    assertEquals(2, radios.size());
    assertEquals("Good", radios.get(0).getName());
    assertEquals("AlsoGood", radios.get(1).getName());
  }

  @Test
  public void readCsv_emptyBody() throws Exception {
    String csv = Radio.EXPORT_HEAD + "\n";
    invokeReadCsv(toStream(csv));
    assertEquals(0, radios.size());
  }

  @Test
  public void readCsv_isPreferredPreserved() throws Exception {
    String csv = Radio.EXPORT_HEAD + "\nPref;http://a.com;;true;\n";
    invokeReadCsv(toStream(csv));
    assertTrue(radios.get(0).isPreferred());
  }

  // ================================================================
  // CSV write-then-read round-trip
  // ================================================================

  @Test
  public void csvWriteReadRoundTrip_fieldsPreserved() throws Exception {
    List<Radio> originals = new ArrayList<>();
    Radio r = makeRadio("RoundTrip FM", "http://rt.com/stream", "http://rt-web.com");
    r.setIsPreferred(true);
    originals.add(r);

    String csv = writeToString(originals, Radios.MIME_CSV);
    invokeReadCsv(toStream(csv));

    assertEquals(1, radios.size());
    assertEquals("RoundTrip FM", radios.get(0).getName());
    assertEquals("http://rt.com/stream", radios.get(0).getURL().toString());
    assertEquals("http://rt-web.com", radios.get(0).getWebPageURL().toString());
    assertTrue(radios.get(0).isPreferred());
  }

  @Test
  public void csvWriteReadRoundTrip_multipleRadios() throws Exception {
    List<Radio> originals = new ArrayList<>();
    originals.add(makeRadio("Alpha", "http://a.com"));
    originals.add(makeRadio("Beta", "http://b.com", "http://bweb.com"));
    originals.add(makeRadioPreferred("Gamma", "http://c.com", true));

    String csv = writeToString(originals, Radios.MIME_CSV);
    invokeReadCsv(toStream(csv));

    assertEquals(3, radios.size());
    assertEquals("Alpha", radios.get(0).getName());
    assertEquals("Beta", radios.get(1).getName());
    assertNotNull(radios.get(1).getWebPageURL());
    assertTrue(radios.get(2).isPreferred());
  }

  // ================================================================
  // Large collections
  // ================================================================

  @Test
  public void jsonLargeCollection_100items() throws Exception {
    List<Radio> list = new ArrayList<>();
    for (int i = 0; i < 100; i++) {
      list.add(makeRadio("Radio" + i, "http://r" + i + ".com/stream"));
    }
    String json = writeToString(list, Radios.MIME_JSON);

    JSONArray arr = new JSONArray(json);
    assertEquals(100, arr.length());
  }

  @Test
  public void jsonLargeCollection_writeReadRoundTrip50() throws Exception {
    List<Radio> originals = new ArrayList<>();
    for (int i = 0; i < 50; i++) {
      originals.add(makeRadio("Station" + i, "http://s" + i + ".com"));
    }
    String json = writeToString(originals, Radios.MIME_JSON);
    invokeRead(toStream(json));

    assertEquals(50, radios.size());
    for (int i = 0; i < 50; i++) {
      assertEquals("Station" + i, radios.get(i).getName());
    }
  }

  // ================================================================
  // MIME constants
  // ================================================================

  @Test
  public void mimeConstants_correctValues() {
    assertEquals("application/json", Radios.MIME_JSON);
    assertEquals("text/csv", Radios.MIME_CSV);
  }

  // ================================================================
  // Gson interop (Gson parses int as double)
  // ================================================================

  @Test
  public void gsonInterop_intParsedAsDouble_survivesRoundTrip() throws Exception {
    // When Gson parses JSON, integers become doubles.
    // Verify this doesn't break the Radio constructor that expects getInt("quality")
    Radio r = new Radio("5", "GsonTest", null, testBase64Icon,
        new URL("http://gson.com"), null, "audio/mpeg", 192, false);
    String json = writeToString(List.of(r), Radios.MIME_JSON);

    // read() uses Gson internally
    invokeRead(toStream(json));
    assertEquals(1, radios.size());
    assertEquals("GsonTest", radios.get(0).getName());
  }

  @Test
  public void gsonInterop_gsonParsesOrgJsonOutput() throws Exception {
    // Verify Gson can parse what org.json produces
    Radio r = makeRadio("Interop", "http://interop.com");
    String orgJsonOutput = "[" + r.getJSONObject().toString() + "]";

    invokeRead(toStream(orgJsonOutput));
    assertEquals(1, radios.size());
    assertEquals("Interop", radios.get(0).getName());
  }

  // ================================================================
  // Lookup methods
  // ================================================================

  @Test
  public void getRadioFromId_found() throws Exception {
    Radio r = makeRadio("IdLookup", "http://id.com");
    radios.add(r);
    String id = r.getId();

    Radio found = radios.getRadioFromId(id);
    assertNotNull(found);
    assertEquals("IdLookup", found.getName());
  }

  @Test
  public void getRadioFromId_notFound() throws Exception {
    radios.add(makeRadio("Other", "http://other.com"));
    assertNull(radios.getRadioFromId("99999"));
  }

  @Test
  public void getRadioFromURL_found() throws Exception {
    radios.add(makeRadio("UrlLookup", "http://lookup.com/stream"));
    Radio found = radios.getRadioFromURL("http://lookup.com/stream");
    assertNotNull(found);
    assertEquals("UrlLookup", found.getName());
  }

  @Test
  public void getRadioFromURL_notFound() throws Exception {
    radios.add(makeRadio("Other", "http://other.com"));
    assertNull(radios.getRadioFromURL("http://nonexistent.com"));
  }

  @Test
  public void getRadioFromName_exactMatch() throws Exception {
    radios.add(makeRadio("Exact Name", "http://exact.com"));
    Radio found = radios.getRadioFromName("Exact Name");
    assertNotNull(found);
    assertEquals("Exact Name", found.getName());
  }

  @Test
  public void getRadioFromName_caseInsensitive() throws Exception {
    radios.add(makeRadio("Mixed Case Radio", "http://case.com"));
    Radio found = radios.getRadioFromName("mixed case radio");
    assertNotNull(found);
    assertEquals("Mixed Case Radio", found.getName());
  }

  @Test
  public void getRadioFromName_substringMatch() throws Exception {
    radios.add(makeRadio("Classic Rock FM 101.5", "http://rock.com"));
    Radio found = radios.getRadioFromName("Rock FM");
    assertNotNull(found);
    assertEquals("Classic Rock FM 101.5", found.getName());
  }

  @Test
  public void getRadioFromName_trimmed() throws Exception {
    radios.add(makeRadio("Trimmed Radio", "http://trim.com"));
    Radio found = radios.getRadioFromName("  Trimmed Radio  ");
    assertNotNull(found);
    assertEquals("Trimmed Radio", found.getName());
  }

  @Test
  public void getRadioFromName_notFound() throws Exception {
    radios.add(makeRadio("Something", "http://some.com"));
    assertNull(radios.getRadioFromName("Nonexistent"));
  }

  @Test
  public void getRadioFromName_prefersExactOverSubstring() throws Exception {
    radios.add(makeRadio("Rock FM", "http://rockfm.com"));
    radios.add(makeRadio("Classic Rock FM 101.5", "http://classicrock.com"));

    // "Rock FM" should match the exact entry, not the substring
    Radio found = radios.getRadioFromName("Rock FM");
    assertNotNull(found);
    assertEquals("Rock FM", found.getName());
  }

  // ================================================================
  // swap()
  // ================================================================

  @Test
  public void swap_validIndices() throws Exception {
    radios.add(makeRadio("First", "http://first.com"));
    radios.add(makeRadio("Second", "http://second.com"));

    boolean result = radios.swap(0, 1);
    assertTrue(result);
    assertEquals("Second", radios.get(0).getName());
    assertEquals("First", radios.get(1).getName());
  }

  @Test
  public void swap_sameIndex() throws Exception {
    radios.add(makeRadio("Only", "http://only.com"));
    boolean result = radios.swap(0, 0);
    assertTrue(result);
    assertEquals("Only", radios.get(0).getName());
  }

  @Test
  public void swap_outOfBoundsFrom() throws Exception {
    radios.add(makeRadio("One", "http://one.com"));
    boolean result = radios.swap(5, 0);
    assertFalse(result);
  }

  @Test
  public void swap_outOfBoundsTo() throws Exception {
    radios.add(makeRadio("One", "http://one.com"));
    boolean result = radios.swap(0, 5);
    assertFalse(result);
  }

  @Test
  public void swap_bothOutOfBounds() throws Exception {
    radios.add(makeRadio("One", "http://one.com"));
    boolean result = radios.swap(10, 20);
    assertFalse(result);
  }

  // ================================================================
  // add / remove / modify
  // ================================================================

  @Test
  public void add_increasesSize() throws Exception {
    assertEquals(0, radios.size());
    radios.add(makeRadio("Added", "http://add.com"));
    assertEquals(1, radios.size());
  }

  @Test
  public void remove_byIndex() throws Exception {
    radios.add(makeRadio("ToRemove", "http://remove.com"));
    assertEquals(1, radios.size());
    radios.remove(0);
    assertEquals(0, radios.size());
  }

  @Test
  public void remove_byObject() throws Exception {
    Radio r = makeRadio("ToRemove", "http://remove.com");
    radios.add(r);
    assertEquals(1, radios.size());
    radios.remove(r);
    assertEquals(0, radios.size());
  }

  @Test
  public void addAll_bulkAdd() throws Exception {
    List<Radio> batch = new ArrayList<>();
    batch.add(makeRadio("Batch1", "http://b1.com"));
    batch.add(makeRadio("Batch2", "http://b2.com"));
    radios.addAll(batch);
    assertEquals(2, radios.size());
  }

  @Test
  public void modify_replacesExisting() throws Exception {
    Radio r = makeRadio("Original", "http://orig.com");
    radios.add(r);
    r.setName("Modified");
    boolean result = radios.modify(r);
    assertTrue(result);
    assertEquals("Modified", radios.get(0).getName());
  }

  // ================================================================
  // getActuallySelectedRadios / preferred filter
  // ================================================================

  @Test
  public void getActuallySelectedRadios_allWhenNotPreferred() throws Exception {
    // Set the static isPreferred flag directly via reflection
    Field isPrefField = Radios.class.getDeclaredField("isPreferred");
    isPrefField.setAccessible(true);
    isPrefField.setBoolean(null, false);

    radios.add(makeRadioPreferred("Pref", "http://pref.com", true));
    radios.add(makeRadioPreferred("NotPref", "http://notpref.com", false));

    // When global preferred is off, returns all
    List<Radio> selected = radios.getActuallySelectedRadios();
    assertEquals(2, selected.size());
  }

  @Test
  public void getActuallySelectedRadios_onlyPreferredWhenFiltered() throws Exception {
    radios.add(makeRadioPreferred("Pref1", "http://pref1.com", true));
    radios.add(makeRadioPreferred("NotPref", "http://notpref.com", false));
    radios.add(makeRadioPreferred("Pref2", "http://pref2.com", true));

    // Use reflection to set the static isPreferred flag
    Field isPrefField = Radios.class.getDeclaredField("isPreferred");
    isPrefField.setAccessible(true);
    isPrefField.setBoolean(null, true);

    List<Radio> selected = radios.getActuallySelectedRadios();
    assertEquals(2, selected.size());
    assertEquals("Pref1", selected.get(0).getName());
    assertEquals("Pref2", selected.get(1).getName());

    // Reset
    isPrefField.setBoolean(null, false);
  }

  // ================================================================
  // getRadioFrom (circular navigation)
  // ================================================================

  @Test
  public void getRadioFrom_nextWrapsAround() throws Exception {
    Radio r1 = makeRadio("First", "http://first.com");
    Radio r2 = makeRadio("Second", "http://second.com");
    Radio r3 = makeRadio("Third", "http://third.com");
    radios.add(r1);
    radios.add(r2);
    radios.add(r3);

    assertEquals(r2, radios.getRadioFrom(r1, 1));
    assertEquals(r3, radios.getRadioFrom(r2, 1));
    assertEquals(r1, radios.getRadioFrom(r3, 1)); // wraps
  }

  @Test
  public void getRadioFrom_prevWrapsAround() throws Exception {
    Radio r1 = makeRadio("First", "http://first.com");
    Radio r2 = makeRadio("Second", "http://second.com");
    radios.add(r1);
    radios.add(r2);

    assertEquals(r1, radios.getRadioFrom(r2, -1));
    assertEquals(r2, radios.getRadioFrom(r1, -1)); // wraps
  }

  @Test
  public void getRadioFrom_singleElement() throws Exception {
    Radio r = makeRadio("Only", "http://only.com");
    radios.add(r);

    assertEquals(r, radios.getRadioFrom(r, 1));
    assertEquals(r, radios.getRadioFrom(r, -1));
  }

  @Test
  public void getRadioFrom_notInList() throws Exception {
    radios.add(makeRadio("InList", "http://inlist.com"));
    Radio notInList = makeRadio("NotInList", "http://notinlist.com");

    assertNull(radios.getRadioFrom(notInList, 1));
  }
}
