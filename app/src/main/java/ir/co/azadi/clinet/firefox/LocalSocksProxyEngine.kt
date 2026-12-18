package ir.co.azadi.clinet.firefox

import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.FilterOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

/**
 * Real local SOCKS5 + HTTP CONNECT proxy engine inspired by Arman VPN Core:
 * - Listens on 127.0.0.1:<port> (default 10808)
 * - Supports Mozilla Fastly HTTPS CONNECT tunnel (with Guardian ProxyPass)
 * - Supports Direct + TLS Record Fragmentation (ClientHello splitting) to evade SNI DPI
 * - Supports Upstream SOCKS5 relay chaining
 * - Supports Encrypted DNS-over-HTTPS (DoH) host resolution
 */
object LocalSocksProxyEngine {
    private val running = AtomicBoolean(false)
    private val activeConns = AtomicInteger(0)
    private val totalConns = AtomicLong(0L)
    private val bytesRelayed = AtomicLong(0L)

    @Volatile private var serverSocket: ServerSocket? = null
    @Volatile private var executor: ExecutorService? = null
    @Volatile private var currentPort: Int = 10808
    @Volatile private var currentMode: UpstreamTransportMode = UpstreamTransportMode.DIRECT_TLS_FRAGMENT
    @Volatile private var mozillaHost: String = ""
    @Volatile private var mozillaPort: Int = 443
    @Volatile private var proxyPassToken: String = ""
    @Volatile private var upstreamSocksHost: String = ""
    @Volatile private var upstreamSocksPort: Int = 1080
    @Volatile private var upstreamSocksUser: String = ""
    @Volatile private var upstreamSocksPass: String = ""
    @Volatile private var dohUrl: String = "https://1.1.1.1/dns-query"
    @Volatile private var tlsFragmentSize: Int = 40
    @Volatile private var tlsFragmentDelayMs: Long = 12L
    @Volatile private var lastError: String? = null
    @Volatile private var activeServerLabel: String = ""

    private val logs = Collections.synchronizedList(ArrayList<String>())
    private val dohCache = ConcurrentHashMap<String, Pair<String, Long>>()

    fun start(
        port: Int = 10808,
        mode: UpstreamTransportMode,
        mozillaServer: MozillaVpnServer? = null,
        proxyPassJwt: String = "",
        upstreamHost: String = "",
        upstreamPort: Int = 1080,
        upstreamUser: String = "",
        upstreamPass: String = "",
        dohEndpoint: String = "https://1.1.1.1/dns-query",
        fragmentChunkSize: Int = 40,
        fragmentDelayMs: Long = 12L
    ) {
        stop()

        if (mode == UpstreamTransportMode.MOZILLA_FASTLY) {
            if (mozillaServer == null) {
                throw IllegalArgumentException("ابتدا یک سرور موزیلا انتخاب کنید")
            }
            if (proxyPassJwt.isBlank()) {
                throw IllegalArgumentException("برای تونل موزیلا ابتدا توکن ProxyPass / حساب فایرفاکس را ثبت کنید")
            }
        }
        if (mode == UpstreamTransportMode.UPSTREAM_SOCKS5 && (upstreamHost.isBlank() || upstreamPort !in 1..65535)) {
            throw IllegalArgumentException("آدرس یا پورت پروکسی SOCKS5 بالادستی معتبر نیست")
        }

        currentPort = port.coerceIn(1024, 65535)
        currentMode = mode
        mozillaHost = mozillaServer?.hostname.orEmpty()
        mozillaPort = mozillaServer?.port ?: 443
        proxyPassToken = proxyPassJwt.trim()
        upstreamSocksHost = upstreamHost.trim()
        upstreamSocksPort = upstreamPort
        upstreamSocksUser = upstreamUser.trim()
        upstreamSocksPass = upstreamPass
        dohUrl = dohEndpoint.ifBlank { "https://1.1.1.1/dns-query" }
        tlsFragmentSize = fragmentChunkSize.coerceIn(8, 256)
        tlsFragmentDelayMs = fragmentDelayMs.coerceIn(0L, 100L)
        lastError = null
        activeServerLabel = when (mode) {
            UpstreamTransportMode.MOZILLA_FASTLY -> "${mozillaServer?.countryCode} • $mozillaHost:$mozillaPort"
            UpstreamTransportMode.UPSTREAM_SOCKS5 -> "SOCKS5 $upstreamSocksHost:$upstreamSocksPort"
            UpstreamTransportMode.DIRECT_TLS_FRAGMENT -> "TLS Fragment (${tlsFragmentSize}B)"
        }

        val ss = ServerSocket()
        ss.reuseAddress = true
        ss.bind(InetSocketAddress(InetAddress.getByName("127.0.0.1"), currentPort))
        serverSocket = ss
        val pool = Executors.newCachedThreadPool()
        executor = pool
        running.set(true)
        addLog("پروکسی محلی روی 127.0.0.1:$currentPort با حالت $activeServerLabel راه‌اندازی شد")

        pool.execute {
            while (running.get() && !ss.isClosed) {
                try {
                    val client = ss.accept()
                    totalConns.incrementAndGet()
                    pool.execute { handleClient(client) }
                } catch (e: Exception) {
                    if (running.get()) {
                        lastError = e.message
                        addLog("خطای پذیرش اتصال: ${e.message}")
                    }
                }
            }
        }
    }

    fun stop() {
        running.set(false)
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching { executor?.shutdownNow() }
        executor = null
        activeConns.set(0)
        addLog("پروکسی محلی متوقف شد")
    }

    fun snapshot(): LocalProxyRuntimeStats = LocalProxyRuntimeStats(
        running = running.get(),
        listenHost = "127.0.0.1",
        listenPort = currentPort,
        activeConnections = activeConns.get(),
        totalConnections = totalConns.get(),
        bytesRelayed = bytesRelayed.get(),
        mode = currentMode,
        activeServerLabel = activeServerLabel,
        lastError = lastError,
        logs = synchronized(logs) { logs.toList() }
    )

    private fun handleClient(client: Socket) {
        activeConns.incrementAndGet()
        client.soTimeout = 30_000
        try {
            val input = BufferedInputStream(client.getInputStream())
            val output = client.getOutputStream()
            input.mark(4)
            val firstByte = input.read()
            if (firstByte == -1) return
            input.reset()

            if (firstByte == 0x05) {
                handleSocks5(client, input, output)
            } else {
                handleHttpConnect(client, input, output)
            }
        } catch (_: Exception) {
            // Connection closed cleanly or timed out
        } finally {
            activeConns.decrementAndGet()
            runCatching { client.close() }
        }
    }

    private fun handleSocks5(client: Socket, input: InputStream, output: OutputStream) {
        val ver = input.read()
        val nMethods = input.read()
        if (ver != 0x05 || nMethods <= 0) return
        val methods = ByteArray(nMethods)
        readFully(input, methods)
        // Accept NO AUTH (0x00)
        output.write(byteArrayOf(0x05, 0x00))
        output.flush()

        val reqHead = ByteArray(4)
        readFully(input, reqHead)
        val cmd = reqHead[1].toInt() and 0xFF
        val atyp = reqHead[3].toInt() and 0xFF
        if (cmd != 0x01) { // Only TCP CONNECT
            output.write(byteArrayOf(0x05, 0x07, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
            output.flush()
            return
        }

        val destHost: String = when (atyp) {
            0x01 -> {
                val ip = ByteArray(4)
                readFully(input, ip)
                InetAddress.getByAddress(ip).hostAddress.orEmpty()
            }
            0x03 -> {
                val len = input.read()
                val domainBytes = ByteArray(len)
                readFully(input, domainBytes)
                String(domainBytes, StandardCharsets.US_ASCII)
            }
            0x04 -> {
                val ip6 = ByteArray(16)
                readFully(input, ip6)
                InetAddress.getByAddress(ip6).hostAddress.orEmpty()
            }
            else -> return
        }
        val portBytes = ByteArray(2)
        readFully(input, portBytes)
        val destPort = ((portBytes[0].toInt() and 0xFF) shl 8) or (portBytes[1].toInt() and 0xFF)

        val upstream = try {
            openUpstreamTunnel(destHost, destPort)
        } catch (e: Exception) {
            lastError = e.message
            addLog("عدم اتصال به $destHost:$destPort (${e.message})")
            output.write(byteArrayOf(0x05, 0x05, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
            output.flush()
            return
        }

        output.write(byteArrayOf(0x05, 0x00, 0x00, 0x01, 0, 0, 0, 0, 0, 0))
        output.flush()
        client.soTimeout = 0
        bridgeStreams(client, input, output, upstream)
    }

    private fun handleHttpConnect(client: Socket, input: InputStream, output: OutputStream) {
        val line = readAsciiLine(input) ?: return
        val parts = line.split(' ')
        if (parts.size < 2 || !parts[0].equals("CONNECT", ignoreCase = true)) {
            output.write("HTTP/1.1 405 Method Not Allowed\r\n\r\n".toByteArray(StandardCharsets.US_ASCII))
            output.flush()
            return
        }
        while (true) {
            val header = readAsciiLine(input) ?: break
            if (header.isEmpty()) break
        }
        val hp = parts[1]
        val colon = hp.lastIndexOf(':')
        val host = if (colon > 0) hp.substring(0, colon) else hp
        val port = if (colon > 0) hp.substring(colon + 1).toIntOrNull() ?: 443 else 443

        val upstream = try {
            openUpstreamTunnel(host, port)
        } catch (e: Exception) {
            lastError = e.message
            output.write("HTTP/1.1 502 Bad Gateway\r\n\r\n".toByteArray(StandardCharsets.US_ASCII))
            output.flush()
            return
        }

        output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray(StandardCharsets.US_ASCII))
        output.flush()
        client.soTimeout = 0
        bridgeStreams(client, input, output, upstream)
    }

    private fun openUpstreamTunnel(destHost: String, destPort: Int): TunnelStream {
        return when (currentMode) {
            UpstreamTransportMode.MOZILLA_FASTLY -> openMozillaFastlyConnect(destHost, destPort)
            UpstreamTransportMode.UPSTREAM_SOCKS5 -> openUpstreamSocks5(destHost, destPort)
            UpstreamTransportMode.DIRECT_TLS_FRAGMENT -> openDirectWithTlsFragment(destHost, destPort)
        }
    }

    private fun openMozillaFastlyConnect(destHost: String, destPort: Int): TunnelStream {
        val resolvedRelayIp = resolveViaDohIfDomain(mozillaHost) ?: mozillaHost
        val rawSocket = Socket()
        rawSocket.connect(InetSocketAddress(resolvedRelayIp, mozillaPort), 10_000)
        val sslFactory = SSLSocketFactory.getDefault() as SSLSocketFactory
        val sslSocket = sslFactory.createSocket(rawSocket, mozillaHost, mozillaPort, true) as SSLSocket
        sslSocket.startHandshake()

        val out = sslSocket.outputStream
        val authority = "$destHost:$destPort"
        val req = "CONNECT $authority HTTP/1.1\r\n" +
            "Host: $authority\r\n" +
            "Proxy-Authorization: Bearer $proxyPassToken\r\n" +
            "User-Agent: Mozilla/5.0 (Android 14; Mobile; rv:132.0) Gecko/132.0 Firefox/132.0\r\n\r\n"
        out.write(req.toByteArray(StandardCharsets.US_ASCII))
        out.flush()

        val inStream = BufferedInputStream(sslSocket.inputStream)
        val statusLine = readAsciiLine(inStream) ?: throw IOException("پاسخی از تونل موزیلا دریافت نشد")
        val statusCode = statusLine.split(' ').getOrNull(1)?.toIntOrNull() ?: 0
        while (true) {
            val h = readAsciiLine(inStream) ?: break
            if (h.isEmpty()) break
        }
        if (statusCode !in 200..299) {
            sslSocket.close()
            throw IOException("رد اتصال در موزیلا: $statusLine")
        }
        return TunnelStream(sslSocket, inStream, out)
    }

    private fun openUpstreamSocks5(destHost: String, destPort: Int): TunnelStream {
        val socket = Socket()
        socket.connect(InetSocketAddress(upstreamSocksHost, upstreamSocksPort), 10_000)
        val inStream = BufferedInputStream(socket.inputStream)
        val out = socket.outputStream
        val useAuth = upstreamSocksUser.isNotEmpty()
        if (useAuth) {
            out.write(byteArrayOf(0x05, 0x02, 0x00, 0x02))
        } else {
            out.write(byteArrayOf(0x05, 0x01, 0x00))
        }
        out.flush()

        val ver = inStream.read()
        val method = inStream.read()
        if (ver != 0x05 || (method != 0x00 && method != 0x02)) {
            socket.close()
            throw IOException("پاسخ نامعتبر از پروکسی بالادستی")
        }
        if (method == 0x02) {
            val uBytes = upstreamSocksUser.toByteArray(StandardCharsets.UTF_8)
            val pBytes = upstreamSocksPass.toByteArray(StandardCharsets.UTF_8)
            val authPacket = ByteArray(3 + uBytes.size + pBytes.size)
            authPacket[0] = 0x01
            authPacket[1] = uBytes.size.toByte()
            System.arraycopy(uBytes, 0, authPacket, 2, uBytes.size)
            authPacket[2 + uBytes.size] = pBytes.size.toByte()
            System.arraycopy(pBytes, 0, authPacket, 3 + uBytes.size, pBytes.size)
            out.write(authPacket)
            out.flush()
            val authVer = inStream.read()
            val authStatus = inStream.read()
            if (authVer != 0x01 || authStatus != 0x00) {
                socket.close()
                throw IOException("احراز هویت پروکسی بالادستی ناموفق بود")
            }
        }

        val hostBytes = destHost.toByteArray(StandardCharsets.US_ASCII)
        val req = ByteArray(7 + hostBytes.size)
        req[0] = 0x05
        req[1] = 0x01
        req[2] = 0x00
        req[3] = 0x03
        req[4] = hostBytes.size.toByte()
        System.arraycopy(hostBytes, 0, req, 5, hostBytes.size)
        req[5 + hostBytes.size] = ((destPort ushr 8) and 0xFF).toByte()
        req[6 + hostBytes.size] = (destPort and 0xFF).toByte()
        out.write(req)
        out.flush()

        val rep = ByteArray(4)
        readFully(inStream, rep)
        if (rep[1].toInt() != 0x00) {
            socket.close()
            throw IOException("اتصال SOCKS5 بالادستی ناموفق: کد ${rep[1].toInt() and 0xFF}")
        }
        when (rep[3].toInt() and 0xFF) {
            0x01 -> readFully(inStream, ByteArray(6))
            0x03 -> {
                val len = inStream.read()
                readFully(inStream, ByteArray(len + 2))
            }
            0x04 -> readFully(inStream, ByteArray(18))
        }
        return TunnelStream(socket, inStream, out)
    }

    private fun openDirectWithTlsFragment(destHost: String, destPort: Int): TunnelStream {
        val targetIp = resolveViaDohIfDomain(destHost) ?: destHost
        val socket = Socket()
        socket.tcpNoDelay = true
        socket.connect(InetSocketAddress(targetIp, destPort), 10_000)
        val inStream = BufferedInputStream(socket.inputStream)
        val fragmentingOut = TlsFragmentingOutputStream(socket.outputStream, tlsFragmentSize, tlsFragmentDelayMs)
        return TunnelStream(socket, inStream, fragmentingOut)
    }

    private fun resolveViaDohIfDomain(host: String): String? {
        if (host.matches(Regex("^[0-9.]+$")) || host.contains(':')) return host
        val now = System.currentTimeMillis()
        dohCache[host]?.let { (ip, exp) ->
            if (now < exp) return ip
        }
        return runCatching {
            val encoded = URLEncoder.encode(host, "UTF-8")
            val sep = if (dohUrl.contains("?")) "&" else "?"
            val queryUrl = "$dohUrl${sep}name=$encoded&type=A"
            val conn = (URL(queryUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
                setRequestProperty("Accept", "application/dns-json")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.use { it.readBytes().toString(StandardCharsets.UTF_8) }
                val answers = JSONObject(body).optJSONArray("Answer") ?: return null
                for (i in 0 until answers.length()) {
                    val ans = answers.optJSONObject(i) ?: continue
                    if (ans.optInt("type") == 1) {
                        val ip = ans.optString("data").trim()
                        if (ip.isNotEmpty()) {
                            dohCache[host] = ip to (now + 120_000L)
                            return ip
                        }
                    }
                }
                null
            } finally {
                conn.disconnect()
            }
        }.getOrNull()
    }

    private fun bridgeStreams(
        client: Socket,
        clientIn: InputStream,
        clientOut: OutputStream,
        upstream: TunnelStream
    ) {
        val t1 = Thread {
            copyStream(clientIn, upstream.output)
            runCatching { upstream.socket.shutdownOutput() }
        }.apply { isDaemon = true; start() }

        copyStream(upstream.input, clientOut)
        runCatching { client.shutdownOutput() }
        runCatching { t1.join(1500) }
        runCatching { upstream.socket.close() }
    }

    private fun copyStream(input: InputStream, output: OutputStream) {
        val buf = ByteArray(16_384)
        try {
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                output.write(buf, 0, n)
                output.flush()
                bytesRelayed.addAndGet(n.toLong())
            }
        } catch (_: Exception) {
        }
    }

    private fun readFully(input: InputStream, target: ByteArray) {
        var offset = 0
        while (offset < target.size) {
            val n = input.read(target, offset, target.size - offset)
            if (n < 0) throw IOException("EOF")
            offset += n
        }
    }

    private fun readAsciiLine(input: InputStream): String? {
        val buf = ByteArrayOutputStream()
        while (true) {
            val b = input.read()
            if (b == -1) return if (buf.size() == 0) null else String(buf.toByteArray(), StandardCharsets.US_ASCII)
            if (b == '\n'.code) break
            if (b != '\r'.code) buf.write(b)
            if (buf.size() > 8192) throw IOException("Header line too long")
        }
        return String(buf.toByteArray(), StandardCharsets.US_ASCII)
    }

    private fun addLog(message: String) {
        synchronized(logs) {
            logs.add(message)
            if (logs.size > 40) logs.removeAt(0)
        }
    }

    private data class TunnelStream(
        val socket: Socket,
        val input: InputStream,
        val output: OutputStream
    )

    private class TlsFragmentingOutputStream(
        out: OutputStream,
        private val chunkSize: Int,
        private val delayMs: Long
    ) : FilterOutputStream(out) {
        private var fragmentedFirstTlsHello = false

        override fun write(b: ByteArray, off: Int, len: Int) {
            // Split the initial TLS ClientHello (0x16 0x03 ...) into small TCP writes to evade SNI DPI.
            if (!fragmentedFirstTlsHello && len > chunkSize &&
                (b[off].toInt() and 0xFF) == 0x16 && (b[off + 1].toInt() and 0xFF) == 0x03
            ) {
                fragmentedFirstTlsHello = true
                var pos = off
                val end = off + len
                while (pos < end) {
                    val step = minOf(chunkSize, end - pos)
                    out.write(b, pos, step)
                    out.flush()
                    pos += step
                    if (delayMs > 0L && pos < end) {
                        runCatching { Thread.sleep(delayMs) }
                    }
                }
                return
            }
            out.write(b, off, len)
        }

        override fun write(b: Int) {
            out.write(b)
        }
    }
}
