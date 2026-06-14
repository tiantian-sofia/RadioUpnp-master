package com.watea.radio_upnp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Color;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Field;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Unit tests for {@link Radios} — focuses on the static {@code write()} method
 * that handles JSON and CSV export, and verifies full serialisation round-trips.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class RadiosTest {

    // ──────────────────────────────────────────────────────────────
    //  Helpers
    // ──────────────────────────────────────────────────────────────

    private static Bitmap createTestBitmap(int size) {
        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        bitmap.eraseColor(Color.RED);
        return bitmap;
    }

    private Radio makeRadio(String id, String name, String url, String webPageUrl,
                            boolean isPreferred) throws Exception {
        return new Radio(id, name, createTestBitmap(100), null,
                new URL(url),
                webPageUrl != null ? new URL(webPageUrl) : null,
                "audio/mpeg", 128, isPreferred);
    }

    /** Convenience: radio with minimal fields. */
    private Radio makeRadio(String id, String name) throws Exception {
        return makeRadio(id, name, "http://stream.example.com/" + id, null, false);
    }

    /** Write a list of radios to a byte array in the given format. */
    private byte[] writeToList(List<Radio> list, String mime) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Radios.write(list, baos, mime);
        return baos.toByteArray();
    }

    @Before
    public void setUp() throws Exception {
        Field field = Radio.class.getDeclaredField("lastId");
        field.setAccessible(true);
        field.set(null, -1);
    }

    // ──────────────────────────────────────────────────────────────
    //  JSON export — structure tests
    // ──────────────────────────────────────────────────────────────

    @Test
    public void writeJson_emptyList_producesEmptyArray() throws Exception {
        byte[] bytes = writeToList(Collections.emptyList(), Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        assertEquals("[]", json);

        // Verify it's valid JSON
        JSONArray array = new JSONArray(json);
        assertEquals(0, array.length());
    }

    @Test
    public void writeJson_singleRadio_validJson() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "Solo"));

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        JSONArray array = new JSONArray(json);
        assertEquals(1, array.length());

        JSONObject obj = array.getJSONObject(0);
        assertEquals("1", obj.getString("id"));
        assertEquals("Solo", obj.getString("name"));
        assertEquals("http://stream.example.com/1", obj.getString("url"));
    }

    @Test
    public void writeJson_multipleRadios_validJsonArray() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "First"));
        list.add(makeRadio("2", "Second"));
        list.add(makeRadio("3", "Third"));

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        JSONArray array = new JSONArray(json);
        assertEquals(3, array.length());
        assertEquals("First", array.getJSONObject(0).getString("name"));
        assertEquals("Second", array.getJSONObject(1).getString("name"));
        assertEquals("Third", array.getJSONObject(2).getString("name"));
    }

    @Test
    public void writeJson_specialCharsInName_validJson() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "日本語 — \"quotes\" & <brackets>",
                "http://stream.example.com/1", null, false));

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        // Must be valid JSON despite special characters
        JSONArray array = new JSONArray(json);
        assertEquals(1, array.length());
        assertEquals("日本語 — \"quotes\" & <brackets>",
                array.getJSONObject(0).getString("name"));
    }

    @Test
    public void writeJson_emojiInName_validJson() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "🎵 Music 📻"));

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        JSONArray array = new JSONArray(json);
        assertEquals("🎵 Music 📻", array.getJSONObject(0).getString("name"));
    }

    @Test
    public void writeJson_newlinesInName_validJson() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "Line1\nLine2\rLine3"));

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        JSONArray array = new JSONArray(json);
        assertEquals("Line1\nLine2\rLine3", array.getJSONObject(0).getString("name"));
    }

    @Test
    public void writeJson_startsWithBracket_endsWithBracket() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "Test"));

        byte[] bytes = writeToList(list, Radios.MIME_JSON);

        assertEquals('[', (char) bytes[0]);
        assertEquals(']', (char) bytes[bytes.length - 1]);
    }

    // ──────────────────────────────────────────────────────────────
    //  CSV export — structure tests
    // ──────────────────────────────────────────────────────────────

    @Test
    public void writeCsv_emptyList_headerOnly() throws Exception {
        byte[] bytes = writeToList(Collections.emptyList(), Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        // Should contain just the header line followed by newline
        assertEquals(Radio.EXPORT_HEAD + "\n", csv);
    }

    @Test
    public void writeCsv_singleRadio_headerPlusOneLine() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "Solo"));

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        String[] lines = csv.split("\n");
        assertEquals(2, lines.length); // header + 1 data line
        assertEquals(Radio.EXPORT_HEAD, lines[0]);
    }

    @Test
    public void writeCsv_multipleRadios_correctLineCount() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "A"));
        list.add(makeRadio("2", "B"));
        list.add(makeRadio("3", "C"));

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        String[] lines = csv.split("\n");
        assertEquals(4, lines.length); // header + 3 data lines
    }

    @Test
    public void writeCsv_specialCharsInName_preserved() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "Café Radio"));

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        String[] lines = csv.split("\n");
        assertEquals(2, lines.length);
        assertTrue(lines[1].startsWith("Café Radio;"));
    }

    @Test
    public void writeCsv_headerMatchesConstant() throws Exception {
        List<Radio> list = new ArrayList<>();
        list.add(makeRadio("1", "Test"));

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);

        String[] lines = csv.split("\n");
        assertEquals(Radio.EXPORT_HEAD, lines[0]);
    }

    // ──────────────────────────────────────────────────────────────
    //  JSON round-trip: write → parse back
    // ──────────────────────────────────────────────────────────────

    @Test
    public void jsonRoundTrip_singleRadio() throws Exception {
        Radio original = makeRadio("5", "Round Trip",
                "http://stream.example.com/live", "http://www.example.com", true);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        assertEquals(1, array.length());

        Radio restored = new Radio(array.getJSONObject(0));
        assertEquals("5", restored.getId());
        assertEquals("Round Trip", restored.getName());
        assertEquals("http://stream.example.com/live", restored.getURL().toString());
        assertEquals("http://www.example.com", restored.getWebPageURL().toString());
        assertTrue(restored.isPreferred());
    }

    @Test
    public void jsonRoundTrip_multipleRadios() throws Exception {
        List<Radio> originals = new ArrayList<>();
        originals.add(makeRadio("10", "Alpha", "http://alpha.com/stream", null, false));
        originals.add(makeRadio("20", "Beta", "http://beta.com/stream",
                "http://beta.com", true));
        originals.add(makeRadio("30", "Gamma", "http://gamma.com:8080/live", null, false));

        byte[] bytes = writeToList(originals, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        assertEquals(3, array.length());

        for (int i = 0; i < originals.size(); i++) {
            Radio restored = new Radio(array.getJSONObject(i));
            assertEquals(originals.get(i).getId(), restored.getId());
            assertEquals(originals.get(i).getName(), restored.getName());
            assertEquals(originals.get(i).getURL().toString(), restored.getURL().toString());
        }
    }

    @Test
    public void jsonRoundTrip_specialCharacters() throws Exception {
        Radio original = makeRadio("1", "Ünïcödé — \"special\" & <chars>",
                "http://stream.example.com/path?q=1&lang=fr", null, false);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        Radio restored = new Radio(array.getJSONObject(0));

        assertEquals("Ünïcödé — \"special\" & <chars>", restored.getName());
        assertEquals("http://stream.example.com/path?q=1&lang=fr",
                restored.getURL().toString());
    }

    @Test
    public void jsonRoundTrip_emptyCollection() throws Exception {
        byte[] bytes = writeToList(Collections.emptyList(), Radios.MIME_JSON);
        String json = new String(bytes, StandardCharsets.UTF_8);

        JSONArray array = new JSONArray(json);
        assertEquals(0, array.length());
    }

    @Test
    public void jsonRoundTrip_nullWebPageUrl_preservedAsNull() throws Exception {
        Radio original = makeRadio("1", "No Web",
                "http://stream.test.com", null, false);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        Radio restored = new Radio(array.getJSONObject(0));

        assertNull(restored.getWebPageURL());
    }

    @Test
    public void jsonRoundTrip_withWebPageUrl_preserved() throws Exception {
        Radio original = makeRadio("1", "With Web",
                "http://stream.test.com", "http://www.station.com", false);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        Radio restored = new Radio(array.getJSONObject(0));

        assertNotNull(restored.getWebPageURL());
        assertEquals("http://www.station.com", restored.getWebPageURL().toString());
    }

    @Test
    public void jsonRoundTrip_base64IconConsistent() throws Exception {
        Radio original = makeRadio("1", "Icon Test");

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));

        String originalIcon = array.getJSONObject(0).getString("icon");
        assertNotNull(originalIcon);
        assertFalse(originalIcon.isEmpty());

        // Parse and re-serialize — icon should be identical
        Radio restored = new Radio(array.getJSONObject(0));
        JSONObject restoredJson = restored.getJSONObject();
        assertEquals(originalIcon, restoredJson.getString("icon"));
    }

    // ──────────────────────────────────────────────────────────────
    //  CSV round-trip: write → parse back line-by-line
    // ──────────────────────────────────────────────────────────────

    @Test
    public void csvRoundTrip_singleRadio() throws Exception {
        Radio original = makeRadio("1", "CSV Test",
                "http://stream.test.com/live", "http://www.test.com", true);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = csv.split("\n");

        assertEquals(2, lines.length); // header + data
        Radio restored = Radio.getRadioFromCsv(lines[1]);

        assertNotNull(restored);
        assertEquals("CSV Test", restored.getName());
        assertEquals("http://stream.test.com/live", restored.getURL().toString());
        assertEquals("http://www.test.com", restored.getWebPageURL().toString());
        assertTrue(restored.isPreferred());
    }

    @Test
    public void csvRoundTrip_multipleRadios() throws Exception {
        List<Radio> originals = new ArrayList<>();
        originals.add(makeRadio("1", "First", "http://first.com/stream", null, false));
        originals.add(makeRadio("2", "Second", "http://second.com/stream",
                "http://second.com", true));
        originals.add(makeRadio("3", "Third", "http://third.com/stream", null, false));

        byte[] bytes = writeToList(originals, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = csv.split("\n");

        assertEquals(4, lines.length); // header + 3 data lines
        for (int i = 0; i < originals.size(); i++) {
            Radio restored = Radio.getRadioFromCsv(lines[i + 1]);
            assertNotNull("Radio at line " + (i + 1) + " should not be null", restored);
            assertEquals(originals.get(i).getName(), restored.getName());
            assertEquals(originals.get(i).getURL().toString(), restored.getURL().toString());
            assertEquals(originals.get(i).isPreferred(), restored.isPreferred());
        }
    }

    @Test
    public void csvRoundTrip_unicodeName() throws Exception {
        Radio original = makeRadio("1", "Café München 日本語",
                "http://stream.test.com", null, false);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = csv.split("\n");

        Radio restored = Radio.getRadioFromCsv(lines[1]);
        assertNotNull(restored);
        assertEquals("Café München 日本語", restored.getName());
    }

    @Test
    public void csvRoundTrip_nullWebPageUrl() throws Exception {
        Radio original = makeRadio("1", "No Web",
                "http://stream.test.com", null, false);

        List<Radio> list = new ArrayList<>();
        list.add(original);

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = csv.split("\n");

        Radio restored = Radio.getRadioFromCsv(lines[1]);
        assertNotNull(restored);
        assertNull(restored.getWebPageURL());
    }

    // ──────────────────────────────────────────────────────────────
    //  CSV export — edge case: semicolons in name
    // ──────────────────────────────────────────────────────────────

    @Test
    public void csvWrite_nameWithSemicolon_producesUnparseableLine() throws Exception {
        // Documents the limitation: semicolons in names break CSV structure
        Radio radio = makeRadio("1", "Bad;Name",
                "http://stream.test.com", null, false);

        List<Radio> list = new ArrayList<>();
        list.add(radio);

        byte[] bytes = writeToList(list, Radios.MIME_CSV);
        String csv = new String(bytes, StandardCharsets.UTF_8);
        String[] lines = csv.split("\n");

        // The data line has too many fields due to semicolon in name
        Radio restored = Radio.getRadioFromCsv(lines[1]);
        assertNull("CSV round-trip should fail for names with semicolons", restored);
    }

    // ──────────────────────────────────────────────────────────────
    //  Deduplication scenario (simulates import logic)
    // ──────────────────────────────────────────────────────────────

    @Test
    public void jsonImport_duplicateUrls_canBeDetected() throws Exception {
        // Two radios with the same URL but different names
        Radio r1 = makeRadio("1", "First", "http://same.url.com/stream", null, false);
        Radio r2 = makeRadio("2", "Duplicate", "http://same.url.com/stream", null, true);

        List<Radio> list = new ArrayList<>();
        list.add(r1);
        list.add(r2);

        byte[] bytes = writeToList(list, Radios.MIME_JSON);
        JSONArray array = new JSONArray(new String(bytes, StandardCharsets.UTF_8));

        // Both are in the JSON (write doesn't deduplicate)
        assertEquals(2, array.length());

        // But the read() method deduplicates by URL — simulate that logic
        List<String> seenUrls = new ArrayList<>();
        int added = 0;
        for (int i = 0; i < array.length(); i++) {
            Radio restored = new Radio(array.getJSONObject(i));
            String url = restored.getURL().toString();
            if (!seenUrls.contains(url)) {
                seenUrls.add(url);
                added++;
            }
        }
        assertEquals("Duplicate URL should be detected", 1, added);
    }

    // ──────────────────────────────────────────────────────────────
    //  MIME type constants
    // ──────────────────────────────────────────────────────────────

    @Test
    public void mimeConstants_areCorrect() {
        assertEquals("application/json", Radios.MIME_JSON);
        assertEquals("text/csv", Radios.MIME_CSV);
    }
}
