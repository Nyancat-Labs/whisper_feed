package com.saulhdev.feeder

import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.file.Files
import java.security.KeyStore
import java.util.concurrent.CopyOnWriteArrayList
import javax.net.ssl.KeyManagerFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import kotlin.concurrent.thread

/** What a site was asked. Header names are in lower case. */
data class Asked(
    val secure: Boolean,
    val host: String,
    val method: String,
    val path: String,
    val headers: Map<String, String>,
    val body: String,
)

/** What it answers. */
class Answer(
    val code: Int = 200,
    val body: String = "",
    val headers: Map<String, String> = emptyMap(),
)

/**
 * The whole web, on this machine: every site a test asks for, over https and
 * plain http alike, answered by one function.
 *
 * The app's own clients refuse a server on this machine (it is a private
 * address) and only speak https, so a plain test server can't stand in for a
 * site. This is a proxy instead: the JVM's proxy settings send every request
 * here, and it answers for whatever host was asked, with a certificate made
 * for the run. The addresses are the ones set aside for documentation,
 * 203.0.113.1 to .40, and example.org with a few names under it.
 *
 * Close it, or every later test in the same JVM goes through it.
 */
class FakeWeb(private val answer: (Asked) -> Answer) : Closeable {
    val asked = CopyOnWriteArrayList<Asked>()
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val before = HashMap<String, String?>()

    init {
        set("javax.net.ssl.trustStore", trusted.path)
        set("javax.net.ssl.trustStorePassword", PASS)
        set("javax.net.ssl.trustStoreType", "PKCS12")
        for (scheme in listOf("http", "https")) {
            set("$scheme.proxyHost", "127.0.0.1")
            set("$scheme.proxyPort", "${server.localPort}")
        }
        set("http.nonProxyHosts", "127.0.0.1|localhost")
        thread(isDaemon = true) {
            while (!server.isClosed) {
                val socket = runCatching { server.accept() }.getOrNull() ?: break
                thread(isDaemon = true) { runCatching { socket.use(::serve) } }
            }
        }
    }

    private fun set(key: String, value: String) {
        before[key] = System.getProperty(key)
        System.setProperty(key, value)
    }

    private fun serve(socket: Socket) {
        val input = socket.getInputStream()
        val first = line(input)
        if (!first.startsWith("CONNECT ")) {
            reply(socket, input, first, false, first.split(' ')[1].removePrefix("http://").substringBefore('/'))
            return
        }
        while (line(input).isNotEmpty()) Unit
        socket.getOutputStream().apply { write("HTTP/1.1 200 OK\r\n\r\n".toByteArray()); flush() }
        val tls = context.socketFactory.createSocket(socket, null, socket.port, true) as SSLSocket
        tls.useClientMode = false
        tls.startHandshake()
        val inside = tls.inputStream
        tls.use { reply(it, inside, line(inside), true, first.split(' ')[1].substringBeforeLast(':')) }
    }

    private fun reply(socket: Socket, input: InputStream, first: String, secure: Boolean, host: String) {
        if (first.isEmpty()) return
        val (method, target) = first.split(' ')
        val headers = buildMap {
            while (true) {
                val header = line(input)
                if (header.isEmpty()) break
                put(header.substringBefore(':').trim().lowercase(), header.substringAfter(':').trim())
            }
        }
        val body = ByteArray(headers["content-length"]?.toInt() ?: 0)
        var at = 0
        while (at < body.size) at += input.read(body, at, body.size - at)
        val path = if (target.startsWith("http://")) "/" + target.removePrefix("http://").substringAfter('/', "") else target
        val request = Asked(secure, host, method, path, headers, body.decodeToString())
        asked += request
        val answered = answer(request)
        val bytes = answered.body.toByteArray()
        val head = "HTTP/1.1 ${answered.code} X\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n" +
                answered.headers.entries.joinToString("") { "${it.key}: ${it.value}\r\n" } + "\r\n"
        socket.getOutputStream().apply {
            write(head.toByteArray())
            if (method != "HEAD") write(bytes)
            flush()
        }
    }

    private fun line(input: InputStream): String {
        val bytes = ByteArrayOutputStream()
        while (true) {
            val c = input.read()
            if (c < 0 || c == '\n'.code) break
            if (c != '\r'.code) bytes.write(c)
        }
        return bytes.toString("UTF-8")
    }

    override fun close() {
        server.close()
        before.forEach { (key, value) ->
            if (value == null) System.clearProperty(key) else System.setProperty(key, value)
        }
    }

    private companion object {
        const val PASS = "changeit"
        val NAMES = listOf("example.org", "www.example.org", "api.open-meteo.com", "geocoding-api.open-meteo.com")

        val dir: File by lazy { Files.createTempDirectory("fakeweb").toFile().apply { deleteOnExit() } }

        /** Its certificate, made by the JDK's own keytool: once for each JVM. */
        val keys: KeyStore by lazy {
            val file = File(dir, "keys.p12").apply { deleteOnExit() }
            val made = ProcessBuilder(
                File(System.getProperty("java.home"), "bin/keytool").path,
                "-genkeypair", "-alias", "web", "-keyalg", "RSA", "-keysize", "2048", "-validity", "30",
                "-storetype", "PKCS12", "-keystore", file.path, "-storepass", PASS, "-keypass", PASS,
                "-dname", "CN=fakeweb",
                "-ext", "SAN=" + ((1..40).map { "ip:203.0.113.$it" } + NAMES.map { "dns:$it" }).joinToString(","),
                "-ext", "BC=ca:true",
            ).redirectErrorStream(true).start()
            val said = made.inputStream.bufferedReader().readText()
            check(made.waitFor() == 0) { said }
            KeyStore.getInstance("PKCS12").apply { file.inputStream().use { load(it, PASS.toCharArray()) } }
        }

        val trusted: File by lazy {
            File(dir, "trusted.p12").apply {
                deleteOnExit()
                val store = KeyStore.getInstance("PKCS12")
                store.load(null, null)
                store.setCertificateEntry("web", keys.getCertificate("web"))
                outputStream().use { store.store(it, PASS.toCharArray()) }
            }
        }

        val context: SSLContext by lazy {
            val managers = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm())
            managers.init(keys, PASS.toCharArray())
            SSLContext.getInstance("TLS").apply { init(managers.keyManagers, null, null) }
        }
    }
}
