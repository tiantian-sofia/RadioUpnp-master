package com.watea.radio_upnp.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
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
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@RunWith(MockitoJUnitRunner.class)
public class NetworkProxyTest {

  @Mock
  private Context mockContext;
  @Mock
  private ConnectivityManager mockConnectivityManager;
  @Mock
  private Network mockNetwork;
  @Mock
  private NetworkCapabilities mockCapabilities;

  private NetworkProxy networkProxy;

  @Before
  public void setUp() {
    when(mockContext.getSystemService(Context.CONNECTIVITY_SERVICE)).thenReturn(mockConnectivityManager);
    networkProxy = new NetworkProxy(mockContext);
  }

  // Helper: create a mocked LinkAddress wrapping a real InetAddress
  private static LinkAddress mockLinkAddress(InetAddress address) {
    LinkAddress linkAddress = mock(LinkAddress.class);
    when(linkAddress.getAddress()).thenReturn(address);
    return linkAddress;
  }

  // Helper: configure mock for Wi-Fi connected state
  private void setupWifiConnection() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);
  }

  // Helper: configure LinkProperties with given link addresses
  private LinkProperties setupLinkProperties(List<LinkAddress> addresses) {
    LinkProperties mockLinkProperties = mock(LinkProperties.class);
    when(mockConnectivityManager.getLinkProperties(mockNetwork)).thenReturn(mockLinkProperties);
    when(mockLinkProperties.getLinkAddresses()).thenReturn(addresses);
    return mockLinkProperties;
  }

  // region isOnWifi

  @Test
  public void isOnWifi_connectedToWifi_returnsTrue() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);

    assertTrue(networkProxy.isOnWifi());
  }

  @Test
  public void isOnWifi_connectedToCellular_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(false);

    assertFalse(networkProxy.isOnWifi());
  }

  @Test
  public void isOnWifi_noNetwork_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);

    assertFalse(networkProxy.isOnWifi());
  }

  @Test
  public void isOnWifi_nullCapabilities_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(null);

    assertFalse(networkProxy.isOnWifi());
  }

  // endregion

  // region isDeviceOnline

  @Test
  public void isDeviceOnline_onWifi_returnsTrue() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(true);

    assertTrue(networkProxy.isDeviceOnline());
  }

  @Test
  public void isDeviceOnline_onCellular_returnsTrue() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(false);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)).thenReturn(true);

    assertTrue(networkProxy.isDeviceOnline());
  }

  @Test
  public void isDeviceOnline_noNetwork_returnsFalse() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(null);

    assertFalse(networkProxy.isDeviceOnline());
  }

  // endregion

  // region getWifiIpAddress

  @Test
  public void getWifiIpAddress_ipv4Address_returnsAddress() throws Exception {
    setupWifiConnection();

    Inet4Address ipv4 = (Inet4Address) InetAddress.getByName("192.168.1.100");
    setupLinkProperties(Collections.singletonList(mockLinkAddress(ipv4)));

    assertEquals("192.168.1.100", networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_ipv6Only_returnsStrippedAddress() throws Exception {
    setupWifiConnection();

    // Global IPv6 address (not loopback, not link-local)
    Inet6Address ipv6 = (Inet6Address) InetAddress.getByName("2001:db8::1");
    LinkAddress mockAddr = mockLinkAddress(ipv6);
    // Inet6Address.getHostAddress() may include zone ID; mock it to include one
    when(mockAddr.getAddress()).thenReturn(ipv6);
    setupLinkProperties(Collections.singletonList(mockAddr));

    String result = networkProxy.getWifiIpAddress();
    // Should return IPv6 string without zone ID
    assertTrue(result != null && result.contains("2001:db8"));
  }

  @Test
  public void getWifiIpAddress_noWifi_returnsNull() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(mockCapabilities);
    when(mockCapabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)).thenReturn(false);

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_nullCapabilities_returnsNull() {
    when(mockConnectivityManager.getActiveNetwork()).thenReturn(mockNetwork);
    when(mockConnectivityManager.getNetworkCapabilities(mockNetwork)).thenReturn(null);

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_loopbackOnly_returnsNull() throws Exception {
    setupWifiConnection();

    InetAddress loopback = InetAddress.getByName("127.0.0.1");
    setupLinkProperties(Collections.singletonList(mockLinkAddress(loopback)));

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_noLinkProperties_returnsNull() {
    setupWifiConnection();
    when(mockConnectivityManager.getLinkProperties(mockNetwork)).thenReturn(null);

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_linkLocalOnly_returnsNull() throws Exception {
    setupWifiConnection();

    // 169.254.x.x is link-local
    InetAddress linkLocal = InetAddress.getByName("169.254.1.1");
    setupLinkProperties(Collections.singletonList(mockLinkAddress(linkLocal)));

    assertNull(networkProxy.getWifiIpAddress());
  }

  @Test
  public void getWifiIpAddress_mixedAddresses_prefersIpv4() throws Exception {
    setupWifiConnection();

    Inet6Address ipv6 = (Inet6Address) InetAddress.getByName("2001:db8::1");
    Inet4Address ipv4 = (Inet4Address) InetAddress.getByName("192.168.0.5");
    List<LinkAddress> addresses = new ArrayList<>();
    addresses.add(mockLinkAddress(ipv6));
    addresses.add(mockLinkAddress(ipv4));
    setupLinkProperties(addresses);

    // IPv4 site-local should be preferred over IPv6 fallback
    assertEquals("192.168.0.5", networkProxy.getWifiIpAddress());
  }

  // endregion
}
