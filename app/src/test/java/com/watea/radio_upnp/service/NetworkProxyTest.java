package com.watea.radio_upnp.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class NetworkProxyTest {
  private ConnectivityManager mockConnectivityManager;
  private Network mockNetwork;
  private NetworkCapabilities mockCapabilities;
  private LinkProperties mockLinkProperties;
  private NetworkProxy networkProxy;

  @Before
  public void setUp() {
    Context context = mock(Context.class);
    mockConnectivityManager = mock(ConnectivityManager.class);
    mockNetwork = mock(Network.class);
    mockCapabilities = mock(NetworkCapabilities.class);
    mockLinkProperties = mock(LinkProperties.class);
    when(context.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(mockConnectivityManager);
    networkProxy = new NetworkProxy(context);
  }

  private void setupActiveNetwork() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
  }

  // --- isOnWifi ---

  @Test
  public void isOnWifi_whenOnWifi_returnsTrue() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    assertTrue(networkProxy.isOnWifi());
  }

  @Test
  public void isOnWifi_whenNotOnWifi_returnsFalse() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(false);
    assertFalse(networkProxy.isOnWifi());
  }

  @Test
  public void isOnWifi_whenNoActiveNetwork_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);
    assertFalse(networkProxy.isOnWifi());
  }

  @Test
  public void isOnWifi_whenNullCapabilities_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(null);
    assertFalse(networkProxy.isOnWifi());
  }

  // --- isDeviceOnline ---

  @Test
  public void isDeviceOnline_whenOnWifi_returnsTrue() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    assertTrue(networkProxy.isDeviceOnline());
  }

  @Test
  public void isDeviceOnline_whenOnCellular_returnsTrue() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(false);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)).thenReturn(true);
    assertTrue(networkProxy.isDeviceOnline());
  }

  @Test
  public void isDeviceOnline_whenOnBothWifiAndCellular_returnsTrue() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)).thenReturn(true);
    assertTrue(networkProxy.isDeviceOnline());
  }

  @Test
  public void isDeviceOnline_whenOffline_returnsFalse() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(anyInt())).thenReturn(false);
    assertFalse(networkProxy.isDeviceOnline());
  }

  @Test
  public void isDeviceOnline_whenNoActiveNetwork_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);
    assertFalse(networkProxy.isDeviceOnline());
  }

  // --- getWifiIpAddress ---

  @Test
  public void getWifiIpAddress_whenNotOnWifi_returnsNull() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(false);
    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_whenNoCapabilities_returnsNull() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(null);
    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_whenNoLinkProperties_returnsNull() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(null);
    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_returnsIpv4SiteLocalAddress() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress ipv4 = InetAddress.getByName("192.168.1.100");
    when(linkAddress.getAddress()).thenReturn(ipv4);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    assertEquals("192.168.1.100", networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_prefersIpv4OverIpv6() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    // IPv6 address first, then IPv4
    LinkAddress ipv6LinkAddr = mock(LinkAddress.class);
    InetAddress ipv6 = InetAddress.getByName("2001:db8::1");
    when(ipv6LinkAddr.getAddress()).thenReturn(ipv6);

    LinkAddress ipv4LinkAddr = mock(LinkAddress.class);
    InetAddress ipv4 = InetAddress.getByName("10.0.0.5");
    when(ipv4LinkAddr.getAddress()).thenReturn(ipv4);

    when(mockLinkProperties.getLinkAddresses()).thenReturn(Arrays.asList(ipv6LinkAddr, ipv4LinkAddr));

    // Should return IPv4 even though IPv6 came first
    assertEquals("10.0.0.5", networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_returnsIpv6Fallback_whenNoIpv4() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress ipv6 = InetAddress.getByName("2001:db8::1");
    when(linkAddress.getAddress()).thenReturn(ipv6);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    String result = networkProxy.getWifiIpAddress();
    assertNotNull(result);
    assertTrue("Expected IPv6 address but got: " + result, result.contains("2001:db8"));
    // getHostAddress() may expand IPv6, e.g. "2001:db8:0:0:0:0:0:1"
    assertFalse("Should not contain zone ID", result.contains("%"));
  }

  @Test
  public void getWifiIpAddress_skipsLoopbackAddress() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress loopback = InetAddress.getByName("127.0.0.1");
    when(linkAddress.getAddress()).thenReturn(loopback);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_skipsLinkLocalAddress() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress linkLocal = InetAddress.getByName("169.254.1.1");
    when(linkAddress.getAddress()).thenReturn(linkLocal);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_skipsMulticastAddress() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress multicast = InetAddress.getByName("224.0.0.1");
    when(linkAddress.getAddress()).thenReturn(multicast);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_skipsAnyLocalAddress() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress anyLocal = InetAddress.getByName("0.0.0.0");
    when(linkAddress.getAddress()).thenReturn(anyLocal);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_returnsNullForEmptyAddressList() {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.emptyList());

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_skipsNonSiteLocalIpv4() throws Exception {
    setupActiveNetwork();
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
    when(mockConnectivityManager.getLinkProperties(any())).thenReturn(mockLinkProperties);

    // Public IPv4 address (not site-local)
    LinkAddress linkAddress = mock(LinkAddress.class);
    InetAddress publicIpv4 = InetAddress.getByName("8.8.8.8");
    when(linkAddress.getAddress()).thenReturn(publicIpv4);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(Collections.singletonList(linkAddress));

    // Public IPv4 is not site-local and not Inet6Address, so null
    assertNull(networkProxy.getWifiIpAddress());
  }

  // --- null ConnectivityManager ---

  @Test
  public void allMethods_handleNullConnectivityManager() {
    Context context = mock(Context.class);
    when(context.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(null);
    NetworkProxy proxyWithNullCm = new NetworkProxy(context);

    assertFalse(proxyWithNullCm.isOnWifi());
    assertFalse(proxyWithNullCm.isDeviceOnline());
    assertNull(proxyWithNullCm.getWifiIpAddress());
  }
}
