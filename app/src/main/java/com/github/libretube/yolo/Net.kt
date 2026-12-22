package com.github.libretube.yolo

import com.github.libretube.api.USER_AGENT
import com.github.libretube.helpers.PreferenceHelper
import java.io.IOException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import okhttp3.ConnectionPool
import okhttp3.Dns
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.dnsoverhttps.DnsOverHttps

/**
 * The single network stack of the app.
 *
 * Every client is derived from [client], so all of them share one connection pool (no repeated TLS
 * handshakes) and all of them respect the proxy and DNS-over-HTTPS settings.
 */
object Net {
    enum class ProxyMode { OFF, TOR, SOCKS, HTTP }

    enum class DohProvider(val url: String, vararg val bootstrap: String) {
        CLOUDFLARE("https://cloudflare-dns.com/dns-query", "1.1.1.1", "1.0.0.1"),
        QUAD9("https://dns.quad9.net/dns-query", "9.9.9.9", "149.112.112.112"),
        MULLVAD("https://dns.mullvad.net/dns-query", "194.242.2.2"),
        ADGUARD("https://dns.adguard-dns.com/dns-query", "94.140.14.14", "94.140.15.15")
    }

    /**
     * Translate the settings to a proxy.
     *
     * Invalid settings throw instead of falling back to a direct connection: silently leaking the
     * IP address of the user would be worse than not loading anything.
     */
    fun resolveProxy(mode: ProxyMode, host: String, port: String): Proxy = when (mode) {
        ProxyMode.OFF -> Proxy.NO_PROXY
        ProxyMode.TOR ->
            Proxy(Proxy.Type.SOCKS, InetSocketAddress.createUnresolved("127.0.0.1", 9050))

        else -> {
            val parsedPort = port.trim().toIntOrNull()?.takeIf { it in 1..65535 }
            if (host.isBlank() || parsedPort == null) throw IOException("Invalid proxy settings")

            val type = if (mode == ProxyMode.HTTP) Proxy.Type.HTTP else Proxy.Type.SOCKS
            // `InetSocketAddress(host, port)` resolves the address of the proxy itself, which is
            // fine, the names of the visited hosts are always resolved by the proxy
            Proxy(type, InetSocketAddress.createUnresolved(host.trim(), parsedPort))
        }
    }

    private fun currentProxy() = resolveProxy(
        runCatching {
            ProxyMode.valueOf(PreferenceHelper.getString(YoloPrefs.PROXY_MODE, "off").uppercase())
        }.getOrDefault(ProxyMode.OFF),
        PreferenceHelper.getString(YoloPrefs.PROXY_HOST, "127.0.0.1"),
        PreferenceHelper.getString(YoloPrefs.PROXY_PORT, "1080")
    ).let {
        val address = it.address() as? InetSocketAddress ?: return@let it
        // a literal or local address is resolved without any network request
        Proxy(it.type(), InetSocketAddress(address.hostString, address.port))
    }

    private val proxySelector = object : ProxySelector() {
        override fun select(uri: URI?): List<Proxy> = listOf(
            try {
                currentProxy()
            } catch (_: IOException) {
                // unreachable on purpose, see [resolveProxy]
                Proxy(Proxy.Type.SOCKS, InetSocketAddress("127.0.0.1", 1))
            }
        )

        override fun connectFailed(uri: URI?, sa: SocketAddress?, ioe: IOException?) = Unit
    }

    private val dohResolvers = mutableMapOf<DohProvider, DnsOverHttps>()

    private val dns = object : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            val setting = PreferenceHelper.getString(YoloPrefs.DOH, "off")
            val provider = DohProvider.entries.firstOrNull { it.name.equals(setting, true) }
                ?: return Dns.SYSTEM.lookup(hostname)

            val resolver = synchronized(dohResolvers) {
                dohResolvers.getOrPut(provider) { buildResolver(provider) }
            }
            return resolver.lookup(hostname)
                .ifEmpty { throw UnknownHostException(hostname) }
        }
    }

    private val base by lazy {
        OkHttpClient.Builder()
            .proxySelector(proxySelector)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .addInterceptor { chain ->
                // the default user agent would tell every server that this isn't a browser
                val request = chain.request()
                chain.proceed(
                    if (request.header("User-Agent") != null) request
                    else request.newBuilder().header("User-Agent", USER_AGENT).build()
                )
            }
            .build()
    }

    val client: OkHttpClient by lazy { base.newBuilder().dns(dns).build() }

    private fun buildResolver(provider: DohProvider) = DnsOverHttps.Builder()
        .client(base)
        .url(provider.url.toHttpUrl())
        .bootstrapDnsHosts(provider.bootstrap.map { InetAddress.getByName(it) })
        .build()

    /** Also cover code that doesn't use OkHttp, must be called before any request is made. */
    fun install() = ProxySelector.setDefault(proxySelector)

    /** Drop open connections, so that changed settings apply immediately. */
    fun onSettingsChanged() {
        Thread { base.connectionPool.evictAll() }.start()
    }
}
