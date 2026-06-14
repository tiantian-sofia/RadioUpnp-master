package com.watea.radio_upnp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.graphics.Bitmap;
import android.util.Base64;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okio.Buffer;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class RadioURLTest {

  // Minimal valid 1x1 PNG (Base64-encoded)
  private static final String PNG_1x1_BASE64 =
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8DwHwAFBQIAX8jx0gAAAABJRU5ErkJggg==";

  private MockWebServer mockWebServer;

  @Before
  public void setUp() throws IOException {
    mockWebServer = new MockWebServer();
    mockWebServer.start();
  }

  @After
  public void tearDown() throws IOException {
    mockWebServer.shutdown();
  }

  private static byte[] decodePng(String base64) {
    return Base64.decode(base64, Base64.DEFAULT);
  }

  // Helper: create a MockResponse with Connection: close to prevent keep-alive issues
  private static MockResponse closeAfterResponse(MockResponse response) {
    return response.setHeader("Connection", "close");
  }

  // region getStreamContentType

  @Test
  public void getStreamContentType_withMimeTypeAndCharset_returnsBaseType() {
    try (Response response = buildResponse(200, "audio/mpeg; charset=utf-8")) {
      assertEquals("audio/mpeg", RadioURL.getStreamContentType(response));
    }
  }

  @Test
  public void getStreamContentType_noContentType_returnsNull() {
    try (Response response = buildResponse(200, null)) {
      assertNull(RadioURL.getStreamContentType(response));
    }
  }

  @Test
  public void getStreamContentType_plainType_returnsSame() {
    try (Response response = buildResponse(200, "audio/aac")) {
      assertEquals("audio/aac", RadioURL.getStreamContentType(response));
    }
  }

  @Test
  public void getStreamContentType_withMultipleSemicolons_returnsFirstSegment() {
    try (Response response = buildResponse(200, "text/html; charset=utf-8; boundary=something")) {
      assertEquals("text/html", RadioURL.getStreamContentType(response));
    }
  }

  // endregion

  // region getActualOkHttpResponse

  @Test
  public void getActualOkHttpResponse_validUrl_returnsResponse() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("OK"));

    URL url = mockWebServer.url("/stream").url();
    RadioURL radioURL = new RadioURL(url);

    try (Response response = radioURL.getActualOkHttpResponse("TestAgent/1.0")) {
      assertEquals(200, response.code());
    }

    RecordedRequest request = mockWebServer.takeRequest();
    assertEquals("TestAgent/1.0", request.getHeader("User-Agent"));
    assertEquals("identity", request.getHeader("Accept-Encoding"));
  }

  @Test
  public void getActualOkHttpResponse_withRequestProperties_sendsHeaders() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("OK"));

    URL url = mockWebServer.url("/stream").url();
    RadioURL radioURL = new RadioURL(url);

    Map<String, String> headers = new HashMap<>();
    headers.put("Icy-MetaData", "1");
    headers.put("X-Custom", "value");

    try (Response response = radioURL.getActualOkHttpResponse("TestAgent/1.0", headers)) {
      assertEquals(200, response.code());
    }

    RecordedRequest request = mockWebServer.takeRequest();
    assertEquals("1", request.getHeader("Icy-MetaData"));
    assertEquals("value", request.getHeader("X-Custom"));
  }

  @Test(expected = IOException.class)
  public void getActualOkHttpResponse_nullUrl_throwsIOException() throws IOException {
    RadioURL radioURL = new RadioURL(null);
    radioURL.getActualOkHttpResponse("TestAgent/1.0");
  }

  @Test
  public void getActualOkHttpResponse_redirect_followsRedirect() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(301)
      .setHeader("Location", mockWebServer.url("/final").toString()));
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setBody("Final content"));

    URL url = mockWebServer.url("/redirect").url();
    RadioURL radioURL = new RadioURL(url);

    try (Response response = radioURL.getActualOkHttpResponse("TestAgent/1.0")) {
      assertEquals(200, response.code());
    }

    assertEquals(2, mockWebServer.getRequestCount());
  }

  @Test
  public void getActualOkHttpResponse_serverError_returnsErrorResponse() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(500).setBody("Error"));

    URL url = mockWebServer.url("/stream").url();
    RadioURL radioURL = new RadioURL(url);

    try (Response response = radioURL.getActualOkHttpResponse("TestAgent/1.0")) {
      assertEquals(500, response.code());
    }
  }

  // endregion

  // region getBitmap

  @Test
  public void getBitmap_nullUrl_returnsNull() {
    RadioURL radioURL = new RadioURL(null);
    assertNull(radioURL.getBitmap());
  }

  @Test
  public void getBitmap_validImage_returnsBitmap() throws Exception {
    byte[] pngBytes = decodePng(PNG_1x1_BASE64);

    mockWebServer.enqueue(closeAfterResponse(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "image/png")
      .setBody(new Buffer().write(pngBytes))));

    URL url = mockWebServer.url("/icon.png").url();
    RadioURL radioURL = new RadioURL(url);

    Bitmap bitmap = radioURL.getBitmap();
    assertNotNull(bitmap);
  }

  @Test
  public void getBitmap_invalidUrl_returnsNull() throws Exception {
    URL url = new URL("http://127.0.0.1:1/nonexistent.png");
    RadioURL radioURL = new RadioURL(url);

    Bitmap bitmap = radioURL.getBitmap();
    assertNull(bitmap);
  }

  // endregion

  // region iconSearch

  @Test
  public void iconSearch_pageWithIconLink_returnsBitmap() throws Exception {
    final byte[] pngBytes = decodePng(PNG_1x1_BASE64);

    // Use a Dispatcher to route requests by path — avoids HttpURLConnection keep-alive ordering issues
    mockWebServer.setDispatcher(new Dispatcher() {
      @Override
      public MockResponse dispatch(RecordedRequest request) {
        String path = request.getPath();
        if ("/page".equals(path)) {
          String iconUrl = mockWebServer.url("/favicon.png").toString();
          String html = "<html><head>" +
            "<link rel=\"icon\" href=\"" + iconUrl + "\">" +
            "</head><body></body></html>";
          return closeAfterResponse(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "text/html")
            .setBody(html));
        } else if ("/favicon.png".equals(path)) {
          return closeAfterResponse(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "image/png")
            .setBody(new Buffer().write(pngBytes)));
        }
        return new MockResponse().setResponseCode(404);
      }
    });

    URL pageUrl = mockWebServer.url("/page").url();
    Bitmap result = RadioURL.iconSearch(pageUrl);
    assertNotNull(result);
  }

  @Test
  public void iconSearch_pageWithNoIcons_returnsNull() throws Exception {
    mockWebServer.setDispatcher(new Dispatcher() {
      @Override
      public MockResponse dispatch(RecordedRequest request) {
        String html = "<html><head><title>No icons here</title></head><body></body></html>";
        return closeAfterResponse(new MockResponse()
          .setResponseCode(200)
          .setHeader("Content-Type", "text/html")
          .setBody(html));
      }
    });

    URL pageUrl = mockWebServer.url("/page").url();
    Bitmap result = RadioURL.iconSearch(pageUrl);
    assertNull(result);
  }

  @Test
  public void iconSearch_pageWithMultipleIconLinks_returnsNonNull() throws Exception {
    final byte[] pngBytes = decodePng(PNG_1x1_BASE64);

    mockWebServer.setDispatcher(new Dispatcher() {
      @Override
      public MockResponse dispatch(RecordedRequest request) {
        String path = request.getPath();
        if ("/page".equals(path)) {
          String smallIconUrl = mockWebServer.url("/small.png").toString();
          String largeIconUrl = mockWebServer.url("/large.png").toString();
          String html = "<html><head>" +
            "<link rel=\"icon\" href=\"" + smallIconUrl + "\">" +
            "<link rel=\"icon\" href=\"" + largeIconUrl + "\">" +
            "</head><body></body></html>";
          return closeAfterResponse(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "text/html")
            .setBody(html));
        } else if ("/small.png".equals(path) || "/large.png".equals(path)) {
          return closeAfterResponse(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "image/png")
            .setBody(new Buffer().write(pngBytes)));
        }
        return new MockResponse().setResponseCode(404);
      }
    });

    URL pageUrl = mockWebServer.url("/page").url();
    Bitmap result = RadioURL.iconSearch(pageUrl);
    assertNotNull(result);
  }

  @Test
  public void iconSearch_pageWithRegexMatch_returnsBitmap() throws Exception {
    final byte[] pngBytes = decodePng(PNG_1x1_BASE64);

    mockWebServer.setDispatcher(new Dispatcher() {
      @Override
      public MockResponse dispatch(RecordedRequest request) {
        String path = request.getPath();
        if ("/page".equals(path)) {
          String iconUrl = mockWebServer.url("/images/logo.png").toString();
          // Icon URL embedded in a meta tag within <head>, found by ICON_PATTERN regex
          String html = "<html><head>" +
            "<meta property=\"og:image\" content=\"" + iconUrl + "\">" +
            "</head><body></body></html>";
          return closeAfterResponse(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "text/html")
            .setBody(html));
        } else if ("/images/logo.png".equals(path)) {
          return closeAfterResponse(new MockResponse()
            .setResponseCode(200)
            .setHeader("Content-Type", "image/png")
            .setBody(new Buffer().write(pngBytes)));
        }
        return new MockResponse().setResponseCode(404);
      }
    });

    URL pageUrl = mockWebServer.url("/page").url();
    Bitmap result = RadioURL.iconSearch(pageUrl);
    assertNotNull(result);
  }

  @Test
  public void iconSearch_invalidPageUrl_returnsNull() throws Exception {
    mockWebServer.setDispatcher(new Dispatcher() {
      @Override
      public MockResponse dispatch(RecordedRequest request) {
        return new MockResponse().setResponseCode(404).setBody("Not Found");
      }
    });

    URL pageUrl = mockWebServer.url("/nonexistent").url();
    Bitmap result = RadioURL.iconSearch(pageUrl);
    assertNull(result);
  }

  // endregion

  // region null URL constructor

  @Test
  public void constructor_nullUrl_doesNotThrow() {
    RadioURL radioURL = new RadioURL(null);
    assertNull(radioURL.getBitmap());
  }

  // endregion

  // region helpers

  private static Response buildResponse(int code, String contentType) {
    Request request = new Request.Builder()
      .url("http://localhost/test")
      .build();
    Response.Builder builder = new Response.Builder()
      .request(request)
      .protocol(Protocol.HTTP_1_1)
      .code(code)
      .message("OK");
    if (contentType != null) {
      builder.header("Content-Type", contentType);
    }
    builder.body(ResponseBody.create("", null));
    return builder.build();
  }

  // endregion
}
