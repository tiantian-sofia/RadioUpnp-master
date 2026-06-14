package com.watea.radio_upnp.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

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

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class RadioURLTest {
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

  // --- getStreamContentType ---

  @Test
  public void getStreamContentType_returnsContentType() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "audio/mpeg")
      .setBody("data"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/stream").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals("audio/mpeg", RadioURL.getStreamContentType(response));
    response.close();
  }

  @Test
  public void getStreamContentType_stripsParameters() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "audio/aac;charset=utf-8")
      .setBody("data"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/stream").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals("audio/aac", RadioURL.getStreamContentType(response));
    response.close();
  }

  @Test
  public void getStreamContentType_stripsMultipleParameters() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "audio/ogg;codecs=vorbis;bitrate=128")
      .setBody("data"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/stream").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals("audio/ogg", RadioURL.getStreamContentType(response));
    response.close();
  }

  @Test
  public void getStreamContentType_returnsNullWhenNoContentType() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setBody("data"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/stream").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertNull(RadioURL.getStreamContentType(response));
    response.close();
  }

  // --- getActualOkHttpResponse ---

  @Test
  public void getActualOkHttpResponse_sendsUserAgentHeader() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/test").url());
    Response response = radioURL.getActualOkHttpResponse("MyRadioApp/1.0");
    response.close();

    RecordedRequest request = mockWebServer.takeRequest();
    assertEquals("MyRadioApp/1.0", request.getHeader("User-Agent"));
  }

  @Test
  public void getActualOkHttpResponse_sendsAcceptEncodingIdentity() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/test").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");
    response.close();

    RecordedRequest request = mockWebServer.takeRequest();
    assertEquals("identity", request.getHeader("Accept-Encoding"));
  }

  @Test
  public void getActualOkHttpResponse_sendsCustomHeaders() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/test").url());
    Map<String, String> customHeaders = new HashMap<>();
    customHeaders.put("Icy-MetaData", "1");
    customHeaders.put("X-Custom", "value");
    Response response = radioURL.getActualOkHttpResponse("test-agent", customHeaders);
    response.close();

    RecordedRequest request = mockWebServer.takeRequest();
    assertEquals("1", request.getHeader("Icy-MetaData"));
    assertEquals("value", request.getHeader("X-Custom"));
    assertEquals("test-agent", request.getHeader("User-Agent"));
  }

  @Test
  public void getActualOkHttpResponse_returnsCorrectResponseCode() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/test").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals(200, response.code());
    response.close();
  }

  @Test
  public void getActualOkHttpResponse_returnsResponseBody() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setBody("stream-content"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/test").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertNotNull(response.body());
    assertEquals("stream-content", response.body().string());
    response.close();
  }

  @Test(expected = IOException.class)
  public void getActualOkHttpResponse_throwsIOExceptionWhenUrlIsNull() throws Exception {
    RadioURL radioURL = new RadioURL(null);
    radioURL.getActualOkHttpResponse("test-agent");
  }

  @Test(expected = IOException.class)
  public void getActualOkHttpResponse_throwsIOExceptionWhenUrlIsNull_withCustomHeaders() throws Exception {
    RadioURL radioURL = new RadioURL(null);
    radioURL.getActualOkHttpResponse("test-agent", new HashMap<>());
  }

  @Test
  public void getActualOkHttpResponse_followsRedirects() throws Exception {
    // First response is a redirect
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(302)
      .setHeader("Location", mockWebServer.url("/redirected").toString()));
    // Second response is the actual content
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setBody("redirected-content"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/original").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals(200, response.code());
    assertNotNull(response.body());
    assertEquals("redirected-content", response.body().string());
    response.close();
  }

  @Test
  public void getActualOkHttpResponse_handles404() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(404)
      .setBody("not found"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/missing").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals(404, response.code());
    response.close();
  }

  @Test
  public void getActualOkHttpResponse_requestsCorrectPath() throws Exception {
    mockWebServer.enqueue(new MockResponse().setResponseCode(200).setBody("ok"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/radio/stream.mp3").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");
    response.close();

    RecordedRequest request = mockWebServer.takeRequest();
    assertEquals("/radio/stream.mp3", request.getPath());
  }

  // --- getBitmap ---

  @Test
  public void getBitmap_returnsNullForNullUrl() {
    RadioURL radioURL = new RadioURL(null);
    assertNull(radioURL.getBitmap());
  }

  // --- Constructor ---

  @Test
  public void constructor_acceptsNullUrl() {
    RadioURL radioURL = new RadioURL(null);
    assertNotNull(radioURL);
  }

  @Test
  public void constructor_acceptsValidUrl() throws Exception {
    RadioURL radioURL = new RadioURL(new URL("http://example.com/stream"));
    assertNotNull(radioURL);
  }

  // --- getStreamContentType edge cases ---

  @Test
  public void getStreamContentType_handlesApplicationJson() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "application/json")
      .setBody("{}"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/api").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals("application/json", RadioURL.getStreamContentType(response));
    response.close();
  }

  @Test
  public void getStreamContentType_handlesPlaylistMimeType() throws Exception {
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "audio/x-mpegurl")
      .setBody("#EXTM3U"));

    RadioURL radioURL = new RadioURL(mockWebServer.url("/playlist.m3u").url());
    Response response = radioURL.getActualOkHttpResponse("test-agent");

    assertEquals("audio/x-mpegurl", RadioURL.getStreamContentType(response));
    response.close();
  }

  // --- iconSearch ---

  @Test
  public void iconSearch_returnsNullForInvalidUrl() throws Exception {
    // Server that returns non-HTML error
    mockWebServer.enqueue(new MockResponse().setResponseCode(500));
    Bitmap result = RadioURL.iconSearch(mockWebServer.url("/").url());
    // iconSearch catches exceptions and returns null
    assertNull(result);
  }

  @Test
  public void iconSearch_returnsNullForPageWithNoIcons() throws Exception {
    String html = "<html><head><title>No Icons</title></head><body></body></html>";
    mockWebServer.enqueue(new MockResponse()
      .setResponseCode(200)
      .setHeader("Content-Type", "text/html")
      .setBody(html));

    Bitmap result = RadioURL.iconSearch(mockWebServer.url("/").url());
    assertNull(result);
  }
}
