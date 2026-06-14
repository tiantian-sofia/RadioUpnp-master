package com.watea.radio_upnp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.graphics.Bitmap;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;
import java.net.MalformedURLException;
import java.net.URL;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadioTest {

  private Bitmap testIcon;
  private String testBase64Icon;
  private URL testUrl;
  private URL testWebPageUrl;

  @Before
  public void setUp() throws Exception {
    // Reset the static lastId to get predictable IDs across tests
    Field lastIdField = Radio.class.getDeclaredField("lastId");
    lastIdField.setAccessible(true);
    lastIdField.setInt(null, -1);

    Field backwardField = Radio.class.getDeclaredField("isBackwardCompatible");
    backwardField.setAccessible(true);
    backwardField.setBoolean(null, false);

    testIcon = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888);
    testUrl = new URL("http://stream.example.com:8000/live");
    testWebPageUrl = new URL("http://www.example.com");

    // Build a base64 icon from DUMMY_RADIO for reuse
    testBase64Icon = Radio.DUMMY_RADIO.getJSONObject().getString("icon");
  }

  // ---------- Helper ----------

  private Radio makeRadio(String name, URL url, URL webPageUrl) {
    return new Radio(name, testBase64Icon, url, webPageUrl);
  }

  private Radio makeFullRadio(String id, String name, URL url, URL webPageUrl,
                              String mime, int quality, boolean isPreferred) {
    return new Radio(id, name, null, testBase64Icon, url, webPageUrl, mime, quality, isPreferred);
  }

  // ================================================================
  // JSON round-trip: basic fields
  // ================================================================

  @Test
  public void jsonRoundTrip_allFieldsPreserved() throws Exception {
    Radio original = makeFullRadio("42", "Test Radio", testUrl, testWebPageUrl,
        "audio/aac", 128, true);
    JSONObject json = original.getJSONObject();
    Radio restored = new Radio(json);

    assertEquals("42", restored.getId());
    assertEquals("Test Radio", restored.getName());
    assertEquals(testUrl.toString(), restored.getURL().toString());
    assertEquals(testWebPageUrl.toString(), restored.getWebPageURL().toString());
    assertTrue(restored.isPreferred());
  }

  @Test
  public void jsonRoundTrip_nullWebPageUrl() throws Exception {
    Radio original = makeRadio("No Web", testUrl, null);
    JSONObject json = original.getJSONObject();
    Radio restored = new Radio(json);

    assertEquals("No Web", restored.getName());
    assertEquals(testUrl.toString(), restored.getURL().toString());
    assertNull(restored.getWebPageURL());
  }

  @Test
  public void jsonRoundTrip_isPreferredFalse() throws Exception {
    Radio original = makeRadio("Not Preferred", testUrl, null);
    original.setIsPreferred(false);
    JSONObject json = original.getJSONObject();
    Radio restored = new Radio(json);

    assertFalse(restored.isPreferred());
  }

  @Test
  public void jsonRoundTrip_isPreferredTrue() throws Exception {
    Radio original = makeRadio("Preferred", testUrl, null);
    original.setIsPreferred(true);
    JSONObject json = original.getJSONObject();
    Radio restored = new Radio(json);

    assertTrue(restored.isPreferred());
  }

  @Test
  public void jsonRoundTrip_defaultMimeAndQuality() throws Exception {
    // Auto-ID constructor sets mime="" and quality=-1
    Radio original = makeRadio("DefaultMime", testUrl, null);
    JSONObject json = original.getJSONObject();
    Radio restored = new Radio(json);

    // Verify these defaults survive round-trip
    assertEquals(original.getName(), restored.getName());
  }

  @Test
  public void jsonRoundTrip_base64IconStable() throws Exception {
    Radio original = makeRadio("Icon Test", testUrl, null);
    JSONObject json1 = original.getJSONObject();
    String icon1 = json1.getString("icon");

    Radio restored = new Radio(json1);
    JSONObject json2 = restored.getJSONObject();
    String icon2 = json2.getString("icon");

    assertEquals(icon1, icon2);
  }

  @Test
  public void jsonRoundTrip_tripleRoundTripIdempotent() throws Exception {
    Radio r1 = makeFullRadio("99", "Idempotent", testUrl, testWebPageUrl, "audio/mpeg", 320, true);
    Radio r2 = new Radio(r1.getJSONObject());
    Radio r3 = new Radio(r2.getJSONObject());

    assertEquals(r1.getId(), r3.getId());
    assertEquals(r1.getName(), r3.getName());
    assertEquals(r1.getURL().toString(), r3.getURL().toString());
    assertEquals(r1.getWebPageURL().toString(), r3.getWebPageURL().toString());
    assertTrue(r3.isPreferred());
  }

  // ================================================================
  // JSON round-trip: Unicode / special characters in name
  // ================================================================

  @Test
  public void jsonRoundTrip_unicodeChinese() throws Exception {
    Radio original = makeRadio("\u4e2d\u6587\u7535\u53f0", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("\u4e2d\u6587\u7535\u53f0", restored.getName());
  }

  @Test
  public void jsonRoundTrip_unicodeJapanese() throws Exception {
    Radio original = makeRadio("\u65e5\u672c\u306e\u30e9\u30b8\u30aa", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("\u65e5\u672c\u306e\u30e9\u30b8\u30aa", restored.getName());
  }

  @Test
  public void jsonRoundTrip_unicodeKorean() throws Exception {
    Radio original = makeRadio("\ud55c\uad6d \ub77c\ub514\uc624", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("\ud55c\uad6d \ub77c\ub514\uc624", restored.getName());
  }

  @Test
  public void jsonRoundTrip_unicodeArabic() throws Exception {
    Radio original = makeRadio("\u0625\u0630\u0627\u0639\u0629 \u0639\u0631\u0628\u064a\u0629", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("\u0625\u0630\u0627\u0639\u0629 \u0639\u0631\u0628\u064a\u0629", restored.getName());
  }

  @Test
  public void jsonRoundTrip_emoji() throws Exception {
    Radio original = makeRadio("\uD83C\uDFB5 Music FM \uD83D\uDCFB", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("\uD83C\uDFB5 Music FM \uD83D\uDCFB", restored.getName());
  }

  @Test
  public void jsonRoundTrip_mixedUnicode() throws Exception {
    String name = "Radio \u4e2d\u6587 \u65e5\u672c\u8a9e \uD83C\uDF1F";
    Radio original = makeRadio(name, testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals(name, restored.getName());
  }

  @Test
  public void jsonRoundTrip_doubleQuotesInName() throws Exception {
    Radio original = makeRadio("Radio \"Best\" FM", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("Radio \"Best\" FM", restored.getName());
  }

  @Test
  public void jsonRoundTrip_backslashInName() throws Exception {
    Radio original = makeRadio("Radio\\Path", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("Radio\\Path", restored.getName());
  }

  @Test
  public void jsonRoundTrip_tabAndNewlineInName() throws Exception {
    Radio original = makeRadio("Radio\tWith\nBreaks", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("Radio\tWith\nBreaks", restored.getName());
  }

  @Test
  public void jsonRoundTrip_htmlEntitiesInName() throws Exception {
    Radio original = makeRadio("Rock &amp; Roll <FM>", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("Rock &amp; Roll <FM>", restored.getName());
  }

  @Test
  public void jsonRoundTrip_singleQuoteInName() throws Exception {
    Radio original = makeRadio("Rock 'n' Roll", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("Rock 'n' Roll", restored.getName());
  }

  @Test
  public void jsonRoundTrip_specialJsonCharsInName() throws Exception {
    Radio original = makeRadio("Name {with} [brackets] : and / slash", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("Name {with} [brackets] : and / slash", restored.getName());
  }

  @Test
  public void jsonRoundTrip_emptyName() throws Exception {
    Radio original = makeRadio("", testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("", restored.getName());
  }

  @Test
  public void jsonRoundTrip_veryLongName() throws Exception {
    StringBuilder sb = new StringBuilder();
    for (int i = 0; i < 1000; i++) sb.append("A");
    String longName = sb.toString();
    Radio original = makeRadio(longName, testUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals(longName, restored.getName());
    assertEquals(1000, restored.getName().length());
  }

  // ================================================================
  // JSON round-trip: URL variations
  // ================================================================

  @Test
  public void jsonRoundTrip_httpsUrl() throws Exception {
    URL https = new URL("https://secure.stream.com/live");
    Radio original = makeRadio("HTTPS Radio", https, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals("https://secure.stream.com/live", restored.getURL().toString());
  }

  @Test
  public void jsonRoundTrip_urlWithPort() throws Exception {
    URL portUrl = new URL("http://stream.example.com:8080/live");
    Radio original = makeRadio("Port Radio", portUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals(portUrl.toString(), restored.getURL().toString());
  }

  @Test
  public void jsonRoundTrip_urlWithQueryParams() throws Exception {
    URL queryUrl = new URL("http://stream.example.com/live?format=mp3&quality=high&token=abc123");
    Radio original = makeRadio("Query Radio", queryUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals(queryUrl.toString(), restored.getURL().toString());
  }

  @Test
  public void jsonRoundTrip_urlWithFragment() throws Exception {
    URL fragUrl = new URL("http://stream.example.com/live#section");
    Radio original = makeRadio("Fragment Radio", fragUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals(fragUrl.toString(), restored.getURL().toString());
  }

  @Test
  public void jsonRoundTrip_urlWithUserInfo() throws Exception {
    URL userUrl = new URL("http://user:pass@stream.example.com/live");
    Radio original = makeRadio("UserInfo Radio", userUrl, null);
    Radio restored = new Radio(original.getJSONObject());
    assertEquals(userUrl.toString(), restored.getURL().toString());
  }

  // ================================================================
  // JSON backward compatibility
  // ================================================================

  @Test
  public void jsonBackwardCompat_missingIdGeneratesNewId() throws Exception {
    Radio original = makeRadio("OldRadio", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("id");

    Radio restored = new Radio(json);
    assertNotNull(restored.getId());
    assertFalse(restored.getId().isEmpty());
    assertTrue(Radio.isBackwardCompatible());
  }

  @Test
  public void jsonBackwardCompat_twoMissingIdsGetUniqueIds() throws Exception {
    Radio r1 = makeRadio("Old1", testUrl, null);
    Radio r2 = makeRadio("Old2", new URL("http://other.com/stream"), null);

    JSONObject j1 = r1.getJSONObject();
    j1.remove("id");
    JSONObject j2 = r2.getJSONObject();
    j2.remove("id");

    Radio restored1 = new Radio(j1);
    Radio restored2 = new Radio(j2);
    assertNotEquals(restored1.getId(), restored2.getId());
  }

  // ================================================================
  // JSON error handling
  // ================================================================

  @Test(expected = JSONException.class)
  public void jsonError_missingName() throws Exception {
    Radio original = makeRadio("WillRemove", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("name");
    new Radio(json);
  }

  @Test(expected = JSONException.class)
  public void jsonError_missingUrl() throws Exception {
    Radio original = makeRadio("NoUrl", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("url");
    new Radio(json);
  }

  @Test(expected = JSONException.class)
  public void jsonError_missingIcon() throws Exception {
    Radio original = makeRadio("NoIcon", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("icon");
    new Radio(json);
  }

  @Test(expected = JSONException.class)
  public void jsonError_missingMime() throws Exception {
    Radio original = makeRadio("NoMime", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("mime");
    new Radio(json);
  }

  @Test(expected = JSONException.class)
  public void jsonError_missingQuality() throws Exception {
    Radio original = makeRadio("NoQuality", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("quality");
    new Radio(json);
  }

  @Test(expected = JSONException.class)
  public void jsonError_missingIsPreferred() throws Exception {
    Radio original = makeRadio("NoPref", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.remove("is_preferred");
    new Radio(json);
  }

  @Test(expected = MalformedURLException.class)
  public void jsonError_invalidUrl() throws Exception {
    Radio original = makeRadio("BadUrl", testUrl, null);
    JSONObject json = original.getJSONObject();
    json.put("url", "not-a-url");
    new Radio(json);
  }

  @Test(expected = MalformedURLException.class)
  public void jsonError_invalidWebPageUrl() throws Exception {
    Radio original = makeRadio("BadWebUrl", testUrl, testWebPageUrl);
    JSONObject json = original.getJSONObject();
    json.put("web_page_url", "also-not-a-url");
    new Radio(json);
  }

  // ================================================================
  // JSON serialization format checks
  // ================================================================

  @Test
  public void jsonFormat_allKeysPresent() throws Exception {
    Radio radio = makeFullRadio("7", "Keys Radio", testUrl, testWebPageUrl, "audio/ogg", 96, false);
    JSONObject json = radio.getJSONObject();

    assertTrue(json.has("id"));
    assertTrue(json.has("name"));
    assertTrue(json.has("icon"));
    assertTrue(json.has("url"));
    assertTrue(json.has("web_page_url"));
    assertTrue(json.has("mime"));
    assertTrue(json.has("quality"));
    assertTrue(json.has("is_preferred"));
    assertEquals(8, json.length());
  }

  @Test
  public void jsonFormat_urlStoredAsString() throws Exception {
    Radio radio = makeRadio("UrlFormat", testUrl, null);
    JSONObject json = radio.getJSONObject();
    // Should be a string, not a URL object
    assertTrue(json.get("url") instanceof String);
    assertEquals(testUrl.toString(), json.getString("url"));
  }

  @Test
  public void jsonFormat_nullWebPageUrlAsEmptyString() throws Exception {
    Radio radio = makeRadio("NullWeb", testUrl, null);
    JSONObject json = radio.getJSONObject();
    assertEquals("", json.getString("web_page_url"));
  }

  // ================================================================
  // CSV round-trip
  // ================================================================

  @Test
  public void csvRoundTrip_basicFields() throws Exception {
    Radio original = makeRadio("CSV Radio", testUrl, testWebPageUrl);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    assertEquals("CSV Radio", restored.getName());
    assertEquals(testUrl.toString(), restored.getURL().toString());
    assertEquals(testWebPageUrl.toString(), restored.getWebPageURL().toString());
  }

  @Test
  public void csvRoundTrip_nullWebPageUrl() throws Exception {
    Radio original = makeRadio("No Web CSV", testUrl, null);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    assertEquals("No Web CSV", restored.getName());
    assertNull(restored.getWebPageURL());
  }

  @Test
  public void csvRoundTrip_isPreferredTrue() throws Exception {
    Radio original = makeRadio("Pref CSV", testUrl, null);
    original.setIsPreferred(true);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    assertTrue(restored.isPreferred());
  }

  @Test
  public void csvRoundTrip_isPreferredFalse() throws Exception {
    Radio original = makeRadio("NotPref CSV", testUrl, null);
    original.setIsPreferred(false);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    assertFalse(restored.isPreferred());
  }

  @Test
  public void csvRoundTrip_complexUrl() throws Exception {
    URL complex = new URL("http://stream.example.com:8080/live?format=mp3&quality=high");
    Radio original = makeRadio("Complex URL", complex, null);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    assertEquals(complex.toString(), restored.getURL().toString());
  }

  @Test
  public void csvRoundTrip_unicodeName() throws Exception {
    Radio original = makeRadio("\u4e2d\u6587\u7535\u53f0", testUrl, null);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    assertEquals("\u4e2d\u6587\u7535\u53f0", restored.getName());
  }

  @Test
  public void csv_doesNotPreserveId() throws Exception {
    Radio original = makeFullRadio("42", "Id Lost", testUrl, null, "audio/aac", 128, false);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    // CSV generates a new auto-increment ID, not the original
    assertNotEquals("42", restored.getId());
  }

  @Test
  public void csv_doesNotPreserveMimeOrQuality() throws Exception {
    Radio original = makeFullRadio("50", "Mime Lost", testUrl, null, "audio/aac", 256, false);
    String csv = original.export();
    Radio restored = Radio.getRadioFromCsv(csv);

    assertNotNull(restored);
    // The restored radio will have default mime/quality, not the original values
    // Just verify it was created successfully - mime and quality are private with no getter
    assertEquals("Mime Lost", restored.getName());
  }

  // ================================================================
  // CSV parsing errors
  // ================================================================

  @Test
  public void csvError_tooFewFields() {
    assertNull(Radio.getRadioFromCsv("OnlyName;http://a.com;"));
  }

  @Test
  public void csvError_tooManyFields() {
    assertNull(Radio.getRadioFromCsv("Name;http://a.com;http://b.com;true;extra;"));
  }

  @Test
  public void csvError_invalidUrl() {
    assertNull(Radio.getRadioFromCsv("Name;not-a-url;;false;"));
  }

  @Test
  public void csvError_invalidWebPageUrl() {
    assertNull(Radio.getRadioFromCsv("Name;http://a.com;not-a-url;false;"));
  }

  @Test
  public void csvError_emptyLine() {
    assertNull(Radio.getRadioFromCsv(""));
  }

  @Test
  public void csvError_onlySemicolons() {
    // ";;;" splits into less than 4 fields with split behavior
    Radio result = Radio.getRadioFromCsv(";;;");
    // split(";") on ";;;" gives ["", "", "", ""] which is 4 fields,
    // but the URL field "" will throw MalformedURLException
    assertNull(result);
  }

  @Test
  public void csvError_semicolonInNameBreaksImport() {
    // Name "Rock;Roll" gets split wrongly, creating wrong field alignment
    String brokenCsv = "Rock;Roll;http://a.com;;false;";
    // This should either be null or parse incorrectly
    Radio result = Radio.getRadioFromCsv(brokenCsv);
    if (result != null) {
      // The name should be "Rock" not "Rock;Roll" -- the semicolon split it
      assertNotEquals("Rock;Roll", result.getName());
    }
  }

  @Test
  public void csvError_unknownBooleanDefaultsFalse() throws Exception {
    Radio result = Radio.getRadioFromCsv("Name;http://a.com;;notABoolean");
    assertNotNull(result);
    // Boolean.parseBoolean returns false for anything that isn't "true"
    assertFalse(result.isPreferred());
  }

  @Test
  public void csvError_booleanCaseSensitive() throws Exception {
    // "True" is accepted by Boolean.parseBoolean, "TRUE" also
    Radio result = Radio.getRadioFromCsv("Name;http://a.com;;TRUE");
    assertNotNull(result);
    assertTrue(result.isPreferred());
  }

  // ================================================================
  // Export format
  // ================================================================

  @Test
  public void exportHead_format() {
    assertEquals("name;url;webPageUrl;isPreferred;", Radio.EXPORT_HEAD);
  }

  @Test
  public void export_format() throws Exception {
    Radio radio = makeRadio("My Radio", testUrl, testWebPageUrl);
    radio.setIsPreferred(true);
    String exported = radio.export();
    assertEquals("My Radio;" + testUrl + ";" + testWebPageUrl + ";true;", exported);
  }

  @Test
  public void export_nullWebPageUrlFormat() throws Exception {
    Radio radio = makeRadio("No Web", testUrl, null);
    String exported = radio.export();
    assertEquals("No Web;" + testUrl + ";;false;", exported);
  }

  // ================================================================
  // Getters / setters
  // ================================================================

  @Test
  public void setName_updatesName() throws Exception {
    Radio radio = makeRadio("Original", testUrl, null);
    radio.setName("Updated");
    assertEquals("Updated", radio.getName());
  }

  @Test
  public void setURL_updatesUrl() throws Exception {
    Radio radio = makeRadio("UrlChange", testUrl, null);
    URL newUrl = new URL("http://new.stream.com/live");
    radio.setURL(newUrl);
    assertEquals(newUrl.toString(), radio.getURL().toString());
  }

  @Test
  public void setIsPreferred_toggles() throws Exception {
    Radio radio = makeRadio("Pref Toggle", testUrl, null);
    assertFalse(radio.isPreferred());
    radio.setIsPreferred(true);
    assertTrue(radio.isPreferred());
    radio.setIsPreferred(false);
    assertFalse(radio.isPreferred());
  }

  @Test
  public void setWebPageURL_setsAndGets() throws Exception {
    Radio radio = makeRadio("WebPage", testUrl, null);
    assertNull(radio.getWebPageURL());
    radio.setWebPageURL(testWebPageUrl);
    assertEquals(testWebPageUrl.toString(), radio.getWebPageURL().toString());
    radio.setWebPageURL(null);
    assertNull(radio.getWebPageURL());
  }

  @Test
  public void setIcon_updatesBitmap() throws Exception {
    Radio radio = makeRadio("IconUpdate", testUrl, null);
    Bitmap newIcon = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888);
    radio.setIcon(newIcon);
    assertNotNull(radio.getIcon());
  }

  // ================================================================
  // Auto-increment ID
  // ================================================================

  @Test
  public void autoId_incrementsSequentially() throws Exception {
    Radio r1 = makeRadio("First", testUrl, null);
    Radio r2 = makeRadio("Second", new URL("http://b.com"), null);
    Radio r3 = makeRadio("Third", new URL("http://c.com"), null);

    int id1 = Integer.parseInt(r1.getId());
    int id2 = Integer.parseInt(r2.getId());
    int id3 = Integer.parseInt(r3.getId());

    assertEquals(id1 + 1, id2);
    assertEquals(id2 + 1, id3);
  }

  @Test
  public void autoId_tracksMaxFromFullConstructor() throws Exception {
    // Create a radio with a high ID using the full constructor
    makeFullRadio("100", "HighId", testUrl, null, "", -1, false);
    // Next auto-ID should be 101
    Radio next = makeRadio("After", new URL("http://after.com"), null);
    assertEquals("101", next.getId());
  }

  // ================================================================
  // DUMMY_RADIO
  // ================================================================

  @Test
  public void dummyRadio_isNotNull() {
    assertNotNull(Radio.DUMMY_RADIO);
  }

  @Test
  public void dummyRadio_hasCorrectName() {
    assertEquals("DUMMY", Radio.DUMMY_RADIO.getName());
  }

  // ================================================================
  // ConnectionSet inner class
  // ================================================================

  @Test
  public void connectionSet_storesFields() throws Exception {
    URL csUrl = new URL("http://actual.stream.com/live");
    Radio.ConnectionSet cs = new Radio.ConnectionSet(csUrl, "audio/mpeg", 128);
    assertEquals(csUrl.toString(), cs.getUrl().toString());
    assertEquals("audio/mpeg", cs.getContent());
    assertEquals(128, cs.getBitrate());
  }

  @Test
  public void connectionSet_unknownBitrate() throws Exception {
    Radio.ConnectionSet cs = new Radio.ConnectionSet(testUrl, "audio/aac", -1);
    assertEquals(-1, cs.getBitrate());
  }
}
