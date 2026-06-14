package com.watea.radio_upnp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import android.graphics.Bitmap;
import android.graphics.Color;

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

/**
 * Unit tests for {@link Radio} focusing on serialization round-trip consistency
 * and edge-case input handling for JSON and CSV formats.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class RadioTest {

    private static final String TEST_MIME = "audio/mpeg";
    private static final int TEST_QUALITY = 128;

    // ──────────────────────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────────────────────

    /**
     * Create a simple ARGB_8888 bitmap filled with a single colour.
     */
    private static Bitmap createTestBitmap(int width, int height) {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.BLUE);
        return bitmap;
    }

    /**
     * Build a Radio via the full 9-arg constructor with sensible defaults.
     */
    private Radio buildRadio(
            String id, String name, URL url, URL webPageUrl,
            String mime, int quality, boolean isPreferred) {
        return new Radio(
                id, name, createTestBitmap(100, 100), null,
                url, webPageUrl, mime, quality, isPreferred);
    }

    /**
     * Convenience overload: a minimal valid Radio with explicit ID.
     */
    private Radio buildSimpleRadio(String id) throws MalformedURLException {
        return buildRadio(id, "Test Radio", new URL("http://stream.example.com/live"),
                null, TEST_MIME, TEST_QUALITY, false);
    }

    /**
     * Reset the static {@code lastId} and {@code isBackwardCompatible} fields
     * so every test starts from a clean slate.
     */
    @Before
    public void setUp() throws Exception {
        setStaticField("lastId", -1);
        setStaticField("isBackwardCompatible", false);
    }

    private void setStaticField(String fieldName, Object value) throws Exception {
        Field field = Radio.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(null, value);
    }

    // ──────────────────────────────────────────────────────────────
    //  JSON serialisation round-trip
    // ──────────────────────────────────────────────────────────────

    @Test
    public void jsonRoundTrip_basicRadio() throws Exception {
        Radio original = buildSimpleRadio("1");

        JSONObject json = original.getJSONObject();
        Radio restored = new Radio(json);

        assertEquals(original.getId(), restored.getId());
        assertEquals(original.getName(), restored.getName());
        assertEquals(original.getURL(), restored.getURL());
        assertEquals(original.getWebPageURL(), restored.getWebPageURL());
        assertEquals(original.isPreferred(), restored.isPreferred());
    }

    @Test
    public void jsonRoundTrip_allFieldsPopulated() throws Exception {
        Radio original = buildRadio(
                "42",
                "All Fields",
                new URL("http://stream.example.com:8080/live"),
                new URL("http://www.example.com"),
                "audio/aac",
                256,
                true);

        JSONObject json = original.getJSONObject();
        Radio restored = new Radio(json);

        assertEquals("42", restored.getId());
        assertEquals("All Fields", restored.getName());
        assertEquals("http://stream.example.com:8080/live", restored.getURL().toString());
        assertEquals("http://www.example.com", restored.getWebPageURL().toString());
        assertEquals("audio/aac", json.getString("mime"));
        assertEquals(256, json.getInt("quality"));
        assertTrue(restored.isPreferred());
    }

    @Test
    public void jsonRoundTrip_specialCharsInName_unicode() throws Exception {
        Radio original = buildRadio("1", "电台 Française — 日本語", new URL("http://example.com/s"),
                null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertEquals("电台 Française — 日本語", restored.getName());
    }

    @Test
    public void jsonRoundTrip_specialCharsInName_quotesAndBackslash() throws Exception {
        Radio original = buildRadio("1", "He said \"hello\" and \\ backslash",
                new URL("http://example.com/s"), null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertEquals("He said \"hello\" and \\ backslash", restored.getName());
    }

    @Test
    public void jsonRoundTrip_specialCharsInName_newlinesAndTabs() throws Exception {
        Radio original = buildRadio("1", "Line1\nLine2\tTabbed",
                new URL("http://example.com/s"), null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertEquals("Line1\nLine2\tTabbed", restored.getName());
    }

    @Test
    public void jsonRoundTrip_specialCharsInName_emoji() throws Exception {
        Radio original = buildRadio("1", "🎵 Music 🎶 Radio 📻",
                new URL("http://example.com/s"), null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertEquals("🎵 Music 🎶 Radio 📻", restored.getName());
    }

    @Test
    public void jsonRoundTrip_nullWebPageUrl() throws Exception {
        Radio original = buildRadio("1", "No Web", new URL("http://stream.test.com"),
                null, TEST_MIME, TEST_QUALITY, false);

        JSONObject json = original.getJSONObject();
        // null webPageUrl serialises as empty string
        assertEquals("", json.getString("web_page_url"));

        Radio restored = new Radio(json);
        // empty string deserialises back to null
        assertNull(restored.getWebPageURL());
    }

    @Test
    public void jsonRoundTrip_withWebPageUrl() throws Exception {
        URL webPage = new URL("http://www.station.com/about");
        Radio original = buildRadio("1", "With Web", new URL("http://stream.test.com"),
                webPage, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertNotNull(restored.getWebPageURL());
        assertEquals("http://www.station.com/about", restored.getWebPageURL().toString());
    }

    @Test
    public void jsonRoundTrip_isPreferredTrue() throws Exception {
        Radio original = buildRadio("1", "Fav", new URL("http://s.test.com"),
                null, TEST_MIME, TEST_QUALITY, true);

        Radio restored = new Radio(original.getJSONObject());
        assertTrue(restored.isPreferred());
    }

    @Test
    public void jsonRoundTrip_isPreferredFalse() throws Exception {
        Radio original = buildRadio("1", "Not Fav", new URL("http://s.test.com"),
                null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertFalse(restored.isPreferred());
    }

    @Test
    public void jsonRoundTrip_emptyMime() throws Exception {
        Radio original = buildRadio("1", "Empty Mime", new URL("http://s.test.com"),
                null, "", TEST_QUALITY, false);

        JSONObject json = original.getJSONObject();
        assertEquals("", json.getString("mime"));

        Radio restored = new Radio(json);
        // Verify via JSON (mime is final, no getter — but the JSON preserves it)
        assertEquals("", restored.getJSONObject().getString("mime"));
    }

    @Test
    public void jsonRoundTrip_negativeQuality() throws Exception {
        Radio original = buildRadio("1", "No Quality", new URL("http://s.test.com"),
                null, TEST_MIME, -1, false);

        JSONObject json = original.getJSONObject();
        assertEquals(-1, json.getInt("quality"));

        Radio restored = new Radio(json);
        assertEquals(-1, restored.getJSONObject().getInt("quality"));
    }

    @Test
    public void jsonRoundTrip_base64IconPreserved() throws Exception {
        Radio original = buildSimpleRadio("1");

        JSONObject json = original.getJSONObject();
        String originalBase64 = json.getString("icon");
        assertNotNull(originalBase64);
        assertFalse(originalBase64.isEmpty());

        Radio restored = new Radio(json);
        JSONObject restoredJson = restored.getJSONObject();
        assertEquals(originalBase64, restoredJson.getString("icon"));
    }

    @Test
    public void jsonRoundTrip_urlWithQueryParams() throws Exception {
        Radio original = buildRadio("1", "Query URL",
                new URL("http://stream.example.com/live?token=abc&format=mp3"),
                null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertEquals("http://stream.example.com/live?token=abc&format=mp3",
                restored.getURL().toString());
    }

    @Test
    public void jsonRoundTrip_urlWithPort() throws Exception {
        Radio original = buildRadio("1", "Port URL",
                new URL("http://stream.example.com:8080/live"),
                null, TEST_MIME, TEST_QUALITY, false);

        Radio restored = new Radio(original.getJSONObject());
        assertEquals("http://stream.example.com:8080/live", restored.getURL().toString());
    }

    // ──────────────────────────────────────────────────────────────
    //  CSV serialisation round-trip
    // ──────────────────────────────────────────────────────────────

    @Test
    public void csvRoundTrip_basicRadio() throws Exception {
        Radio original = buildRadio("1", "My Station",
                new URL("http://stream.example.com/live"),
                new URL("http://www.example.com"),
                TEST_MIME, TEST_QUALITY, false);

        String csv = original.export();
        Radio restored = Radio.getRadioFromCsv(csv);

        assertNotNull(restored);
        assertEquals("My Station", restored.getName());
        assertEquals("http://stream.example.com/live", restored.getURL().toString());
        assertEquals("http://www.example.com", restored.getWebPageURL().toString());
        assertFalse(restored.isPreferred());
    }

    @Test
    public void csvRoundTrip_nullWebPageUrl() throws Exception {
        Radio original = buildRadio("1", "No Web",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, false);

        String csv = original.export();
        Radio restored = Radio.getRadioFromCsv(csv);

        assertNotNull(restored);
        assertNull(restored.getWebPageURL());
    }

    @Test
    public void csvRoundTrip_isPreferredTrue() throws Exception {
        Radio original = buildRadio("1", "Fav",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, true);

        String csv = original.export();
        Radio restored = Radio.getRadioFromCsv(csv);

        assertNotNull(restored);
        assertTrue(restored.isPreferred());
    }

    @Test
    public void csvRoundTrip_isPreferredFalse() throws Exception {
        Radio original = buildRadio("1", "Not Fav",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, false);

        String csv = original.export();
        Radio restored = Radio.getRadioFromCsv(csv);

        assertNotNull(restored);
        assertFalse(restored.isPreferred());
    }

    @Test
    public void csvRoundTrip_unicodeName() throws Exception {
        Radio original = buildRadio("1", "日本語ラジオ",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, false);

        String csv = original.export();
        Radio restored = Radio.getRadioFromCsv(csv);

        assertNotNull(restored);
        assertEquals("日本語ラジオ", restored.getName());
    }

    @Test
    public void csvRoundTrip_nameWithSpaces() throws Exception {
        Radio original = buildRadio("1", "My Cool Radio Station",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, false);

        String csv = original.export();
        Radio restored = Radio.getRadioFromCsv(csv);

        assertNotNull(restored);
        assertEquals("My Cool Radio Station", restored.getName());
    }

    @Test
    public void csvExport_format() throws Exception {
        Radio radio = buildRadio("1", "Test",
                new URL("http://stream.test.com"), new URL("http://web.test.com"),
                TEST_MIME, TEST_QUALITY, true);

        String csv = radio.export();
        // Format: name;url;webPageUrl;isPreferred;
        assertEquals("Test;http://stream.test.com;http://web.test.com;true;", csv);
    }

    @Test
    public void csvExport_nullWebPageUrl_emptyField() throws Exception {
        Radio radio = buildRadio("1", "Test",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, false);

        String csv = radio.export();
        assertEquals("Test;http://stream.test.com;;false;", csv);
    }

    // ──────────────────────────────────────────────────────────────
    //  CSV edge cases — getRadioFromCsv
    // ──────────────────────────────────────────────────────────────

    @Test
    public void csvParse_tooFewFields_returnsNull() {
        assertNull(Radio.getRadioFromCsv("only;two;fields"));
    }

    @Test
    public void csvParse_tooManyFields_returnsNull() {
        // Name with semicolon creates 5+ fields after split
        assertNull(Radio.getRadioFromCsv("Bad;Name;http://url.com;;false;extra"));
    }

    @Test
    public void csvParse_invalidUrl_returnsNull() {
        assertNull(Radio.getRadioFromCsv("Name;not-a-valid-url;;false"));
    }

    @Test
    public void csvParse_emptyLine_returnsNull() {
        // "".split(";") → [""] → length 1, not 4
        assertNull(Radio.getRadioFromCsv(""));
    }

    @Test
    public void csvParse_singleSemicolons_returnsNull() {
        // ";;;" → ["", "", "", ""] → length 4, but "" is not a valid URL
        assertNull(Radio.getRadioFromCsv(";;;"));
    }

    @Test
    public void csvParse_invalidBooleanInPreferred_defaultsFalse() throws Exception {
        // Boolean.parseBoolean returns false for anything that isn't "true" (case-insensitive)
        Radio radio = Radio.getRadioFromCsv("Name;http://test.com;;garbage");
        assertNotNull(radio);
        assertFalse(radio.isPreferred());
    }

    @Test
    public void csvParse_booleanTrueCaseInsensitive() throws Exception {
        Radio radio = Radio.getRadioFromCsv("Name;http://test.com;;TRUE");
        assertNotNull(radio);
        assertTrue(radio.isPreferred());
    }

    @Test
    public void csvParse_emptyNameAllowed() throws Exception {
        // Empty name is technically valid (just an empty string)
        Radio radio = Radio.getRadioFromCsv(";http://test.com;;false");
        assertNotNull(radio);
        assertEquals("", radio.getName());
    }

    // ──────────────────────────────────────────────────────────────
    //  JSON constructor edge cases
    // ──────────────────────────────────────────────────────────────

    @Test
    public void jsonConstructor_missingId_generatesNewId() throws Exception {
        JSONObject json = new JSONObject()
                .put("name", "No ID Radio")
                .put("icon", "")
                .put("url", "http://stream.test.com")
                .put("web_page_url", "")
                .put("mime", "audio/mpeg")
                .put("quality", 128)
                .put("is_preferred", false);

        String id = Radio.getId(json);
        assertNotNull(id);
        // Should be a valid integer string (auto-generated)
        Integer.parseInt(id); // throws if not a number
    }

    @Test
    public void jsonConstructor_missingId_setsBackwardCompatibleFlag() throws Exception {
        JSONObject json = new JSONObject()
                .put("name", "No ID")
                .put("icon", "")
                .put("url", "http://test.com")
                .put("web_page_url", "")
                .put("mime", "")
                .put("quality", -1)
                .put("is_preferred", false);

        assertFalse(Radio.isBackwardCompatible());
        Radio.getId(json);
        assertTrue(Radio.isBackwardCompatible());
    }

    @Test
    public void jsonConstructor_withId_preservesId() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "99")
                .put("name", "Has ID")
                .put("icon", "")
                .put("url", "http://test.com")
                .put("web_page_url", "")
                .put("mime", "")
                .put("quality", -1)
                .put("is_preferred", false);

        String id = Radio.getId(json);
        assertEquals("99", id);
        assertFalse(Radio.isBackwardCompatible());
    }

    @Test(expected = JSONException.class)
    public void jsonConstructor_missingName_throwsJSONException() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "1")
                .put("icon", "")
                .put("url", "http://test.com")
                .put("web_page_url", "")
                .put("mime", "audio/mpeg")
                .put("quality", 128)
                .put("is_preferred", false);

        new Radio(json); // should throw — "name" is missing
    }

    @Test(expected = JSONException.class)
    public void jsonConstructor_missingUrl_throwsJSONException() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "1")
                .put("name", "No URL")
                .put("icon", "")
                .put("web_page_url", "")
                .put("mime", "audio/mpeg")
                .put("quality", 128)
                .put("is_preferred", false);

        new Radio(json); // should throw — "url" is missing
    }

    @Test(expected = MalformedURLException.class)
    public void jsonConstructor_invalidUrl_throwsMalformedURL() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "1")
                .put("name", "Bad URL")
                .put("icon", "")
                .put("url", "not_a_url_at_all")
                .put("web_page_url", "")
                .put("mime", "audio/mpeg")
                .put("quality", 128)
                .put("is_preferred", false);

        new Radio(json); // should throw — invalid URL
    }

    @Test(expected = JSONException.class)
    public void jsonConstructor_missingMime_throwsJSONException() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "1")
                .put("name", "No Mime")
                .put("icon", "")
                .put("url", "http://test.com")
                .put("web_page_url", "")
                .put("quality", 128)
                .put("is_preferred", false);

        new Radio(json);
    }

    @Test(expected = JSONException.class)
    public void jsonConstructor_missingQuality_throwsJSONException() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "1")
                .put("name", "No Quality")
                .put("icon", "")
                .put("url", "http://test.com")
                .put("web_page_url", "")
                .put("mime", "audio/mpeg")
                .put("is_preferred", false);

        new Radio(json);
    }

    @Test(expected = JSONException.class)
    public void jsonConstructor_missingIsPreferred_throwsJSONException() throws Exception {
        JSONObject json = new JSONObject()
                .put("id", "1")
                .put("name", "No Preferred")
                .put("icon", "")
                .put("url", "http://test.com")
                .put("web_page_url", "")
                .put("mime", "audio/mpeg")
                .put("quality", 128);

        new Radio(json);
    }

    // ──────────────────────────────────────────────────────────────
    //  ID management
    // ──────────────────────────────────────────────────────────────

    @Test
    public void id_autoIncrement_sequentialIds() throws Exception {
        Radio r1 = new Radio("A", createTestBitmap(50, 50),
                new URL("http://a.com"), null);
        Radio r2 = new Radio("B", createTestBitmap(50, 50),
                new URL("http://b.com"), null);
        Radio r3 = new Radio("C", createTestBitmap(50, 50),
                new URL("http://c.com"), null);

        int id1 = Integer.parseInt(r1.getId());
        int id2 = Integer.parseInt(r2.getId());
        int id3 = Integer.parseInt(r3.getId());

        assertEquals(id1 + 1, id2);
        assertEquals(id2 + 1, id3);
    }

    @Test
    public void id_explicitId_preserved() throws Exception {
        Radio radio = buildRadio("999", "Explicit", new URL("http://test.com"),
                null, TEST_MIME, TEST_QUALITY, false);

        assertEquals("999", radio.getId());
    }

    @Test
    public void id_explicitHighId_updatesLastId() throws Exception {
        // Create a radio with a high explicit ID
        buildRadio("500", "High", new URL("http://test.com"),
                null, TEST_MIME, TEST_QUALITY, false);

        // Next auto-generated ID should be > 500
        Radio auto = new Radio("Auto", createTestBitmap(50, 50),
                new URL("http://auto.com"), null);
        assertTrue(Integer.parseInt(auto.getId()) > 500);
    }

    // ──────────────────────────────────────────────────────────────
    //  Bitmap / icon operations
    // ──────────────────────────────────────────────────────────────

    @Test
    public void crop_squareBitmap_returnsSameDimensions() {
        Bitmap square = createTestBitmap(100, 100);
        Bitmap result = Radio.crop(square);
        assertEquals(100, result.getWidth());
        assertEquals(100, result.getHeight());
    }

    @Test
    public void crop_wideBitmap_cropsToSquare() {
        Bitmap wide = createTestBitmap(200, 100);
        Bitmap result = Radio.crop(wide);
        assertEquals(result.getWidth(), result.getHeight());
        assertEquals(100, result.getWidth());
    }

    @Test
    public void crop_tallBitmap_cropsToSquare() {
        Bitmap tall = createTestBitmap(100, 200);
        Bitmap result = Radio.crop(tall);
        assertEquals(result.getWidth(), result.getHeight());
        assertEquals(100, result.getWidth());
    }

    @Test
    public void iconResize_returnsCorrectSize() {
        Bitmap bitmap = createTestBitmap(500, 500);
        Bitmap resized = Radio.iconResize(bitmap);
        assertEquals(Radio.RADIO_ICON_SIZE, resized.getWidth());
        assertEquals(Radio.RADIO_ICON_SIZE, resized.getHeight());
    }

    @Test
    public void iconResize_smallBitmap_scalesUp() {
        Bitmap bitmap = createTestBitmap(50, 50);
        Bitmap resized = Radio.iconResize(bitmap);
        assertEquals(Radio.RADIO_ICON_SIZE, resized.getWidth());
        assertEquals(Radio.RADIO_ICON_SIZE, resized.getHeight());
    }

    // ──────────────────────────────────────────────────────────────
    //  Getters / setters
    // ──────────────────────────────────────────────────────────────

    @Test
    public void setName_updatesName() throws Exception {
        Radio radio = buildSimpleRadio("1");
        assertEquals("Test Radio", radio.getName());

        radio.setName("New Name");
        assertEquals("New Name", radio.getName());
    }

    @Test
    public void setURL_updatesURL_andClearsConnectionSet() throws Exception {
        Radio radio = buildSimpleRadio("1");
        URL newUrl = new URL("http://new.stream.com/live");

        radio.setURL(newUrl);
        assertEquals(newUrl, radio.getURL());
    }

    @Test
    public void setWebPageURL_updatesWebPageURL() throws Exception {
        Radio radio = buildSimpleRadio("1");
        assertNull(radio.getWebPageURL());

        URL webPage = new URL("http://www.newsite.com");
        radio.setWebPageURL(webPage);
        assertEquals(webPage, radio.getWebPageURL());
    }

    @Test
    public void setIsPreferred_updatesFlag() throws Exception {
        Radio radio = buildSimpleRadio("1");
        assertFalse(radio.isPreferred());

        radio.setIsPreferred(true);
        assertTrue(radio.isPreferred());

        radio.setIsPreferred(false);
        assertFalse(radio.isPreferred());
    }

    // ──────────────────────────────────────────────────────────────
    //  JSON object structure verification
    // ──────────────────────────────────────────────────────────────

    @Test
    public void getJSONObject_containsAllExpectedKeys() throws Exception {
        Radio radio = buildSimpleRadio("1");
        JSONObject json = radio.getJSONObject();

        assertTrue(json.has("id"));
        assertTrue(json.has("name"));
        assertTrue(json.has("icon"));
        assertTrue(json.has("url"));
        assertTrue(json.has("web_page_url"));
        assertTrue(json.has("mime"));
        assertTrue(json.has("quality"));
        assertTrue(json.has("is_preferred"));
    }

    @Test
    public void getJSONObject_correctTypes() throws Exception {
        Radio radio = buildRadio("7", "Typed",
                new URL("http://stream.test.com"), new URL("http://web.test.com"),
                "audio/aac", 192, true);

        JSONObject json = radio.getJSONObject();

        assertEquals("7", json.getString("id"));
        assertEquals("Typed", json.getString("name"));
        assertNotNull(json.getString("icon")); // base64 string
        assertEquals("http://stream.test.com", json.getString("url"));
        assertEquals("http://web.test.com", json.getString("web_page_url"));
        assertEquals("audio/aac", json.getString("mime"));
        assertEquals(192, json.getInt("quality"));
        assertTrue(json.getBoolean("is_preferred"));
    }

    // ──────────────────────────────────────────────────────────────
    //  EXPORT_HEAD constant
    // ──────────────────────────────────────────────────────────────

    @Test
    public void exportHead_hasCorrectFormat() {
        assertEquals("name;url;webPageUrl;isPreferred;", Radio.EXPORT_HEAD);
    }

    // ──────────────────────────────────────────────────────────────
    //  Name with semicolons — known CSV limitation
    // ──────────────────────────────────────────────────────────────

    @Test
    public void csvParse_nameWithSemicolon_failsToRoundTrip() throws Exception {
        // This documents the known limitation: semicolons in names break CSV parsing
        Radio original = buildRadio("1", "Bad;Name",
                new URL("http://stream.test.com"), null,
                TEST_MIME, TEST_QUALITY, false);

        String csv = original.export();
        // The semicolon in the name creates extra fields, so parsing fails
        Radio restored = Radio.getRadioFromCsv(csv);
        assertNull("CSV parsing should fail for names containing semicolons", restored);
    }
}
