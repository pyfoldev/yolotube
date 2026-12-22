package com.github.libretube.yolo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Proxy

class ProxyTest {
    @Test
    fun `tor uses the local socks port`() {
        val proxy = Net.resolveProxy(Net.ProxyMode.TOR, "ignored", "ignored")
        val address = proxy.address() as InetSocketAddress
        assertEquals(Proxy.Type.SOCKS, proxy.type())
        assertEquals("127.0.0.1" to 9050, address.hostString to address.port)
    }

    @Test
    fun `invalid settings never fall back to a direct connection`() {
        listOf("" to "1080", "host" to "", "host" to "0", "host" to "70000", "host" to "abc")
            .forEach { (host, port) ->
                assertThrows(IOException::class.java) {
                    Net.resolveProxy(Net.ProxyMode.SOCKS, host, port)
                }
            }
    }

    @Test
    fun `no proxy when turned off`() =
        assertEquals(Proxy.NO_PROXY, Net.resolveProxy(Net.ProxyMode.OFF, "", ""))
}
