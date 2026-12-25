package com.saulhdev.feeder

import android.content.SharedPreferences
import com.saulhdev.feeder.data.content.AccountCipher
import com.saulhdev.feeder.data.content.LegacyAccountStore
import com.saulhdev.feeder.data.content.SyncAccount
import com.saulhdev.feeder.manager.sync.greader.GoogleReaderState
import com.saulhdev.feeder.manager.sync.service.GoogleReaderService
import com.saulhdev.feeder.manager.sync.service.SyncOutcome
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.junit.After
import java.io.Closeable
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/** An article a [ReaderServer] has: [id] is the server's own. */
class ServerItem(val feed: Int, val name: String, val id: Long, val daysAgo: Long = 0) {
    val link = "https://203.0.113.$feed/$name"
}

/** A feed it has, by default the one [WithSites.siteFeed] makes. */
class ServerFeed(
    val id: Int,
    val title: String = "Source $id",
    val url: String = "https://203.0.113.$id/feed",
    val site: String = "https://203.0.113.$id/",
)

/**
 * A sync server on this machine, answering the Google Reader API as FreshRSS
 * does. Change what it has between two syncs by setting it.
 */
class ReaderServer : Closeable {
    @Volatile var feeds = listOf<ServerFeed>()
    @Volatile var items = listOf<ServerItem>()
    /** The ids still unread there; every other item is read. */
    @Volatile var unread = setOf<Long>()
    @Volatile var starred = setOf<Long>()
    /** Whether it can say which articles are read; otherwise that list is empty. */
    @Volatile var listsRead = true
    /** Whether it says when it took an article in. */
    @Volatile var tellsWhen = true
    /** The status every request gets instead of an answer, or 0. */
    @Volatile var refuse = 0
    /** Called with each request's path before it is answered. */
    @Volatile var before: (String) -> Unit = {}

    /** Every request, and the body of each that sent one. */
    val asked = CopyOnWriteArrayList<String>()
    val sent = CopyOnWriteArrayList<String>()

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val address: String get() = "http://127.0.0.1:${server.address.port}/api/greader.php"

    init {
        server.createContext("/", ::answer)
        server.executor = Executors.newCachedThreadPool()
        server.start()
    }

    private fun answer(ex: HttpExchange) {
        val query = fields(ex.requestURI.rawQuery.orEmpty())
        val path = URLDecoder.decode(ex.requestURI.rawPath, "UTF-8").substringAfter("/api/greader.php/")
        val form = ex.requestBody.readBytes().decodeToString()
        asked += path + "?" + ex.requestURI.rawQuery.orEmpty()
        if (ex.requestMethod == "POST") sent += "$path $form"
        before(path)
        if (refuse != 0) {
            ex.sendResponseHeaders(refuse, -1)
            ex.close()
            return
        }
        val since = query.firstOrNull { it.first == "ot" }?.second?.toLong()?.times(1000) ?: 0L
        val body = when {
            path == "accounts/ClientLogin" -> "SID=x\nAuth=reader/new\n"
            path.endsWith("api/0/token") -> "tok"
            path.endsWith("subscription/list") -> """{"subscriptions":[${feeds.joinToString(",") {
                """{"id":"feed/${it.id}","title":"${it.title}","url":"${it.url}","htmlUrl":"${it.site}","iconUrl":"","categories":[]}"""
            }}]}"""
            path.endsWith("stream/items/ids") -> ids(query, since)
            path.endsWith("stream/items/contents") -> {
                val wanted = fields(form).filter { it.first == "i" }.map { it.second.toLong() }
                contents(items.filter { it.id in wanted })
            }
            "stream/contents/" in path -> {
                val only = path.substringAfter("stream/contents/").takeIf { it.startsWith("feed/") }?.removePrefix("feed/")?.toInt()
                contents(items.filter { (only == null || only == it.feed) && takenIn(it) >= since })
            }
            path.endsWith("edit-tag") -> "OK".also { edited(fields(form)) }
            else -> "OK"
        }.toByteArray()
        ex.sendResponseHeaders(200, body.size.toLong())
        ex.responseBody.use { it.write(body) }
    }

    private fun edited(form: List<Pair<String, String>>) {
        val ids = form.filter { it.first == "i" }.mapTo(HashSet()) { it.second.toLong() }
        for ((what, tag) in form) when (what + " " + tag.substringAfterLast('/')) {
            "a read" -> unread = unread - ids
            "r read" -> unread = unread + ids
            "a starred" -> starred = starred + ids
            "r starred" -> starred = starred - ids
        }
    }

    private fun ids(query: List<Pair<String, String>>, since: Long): String {
        val stream = query.firstOrNull { it.first == "s" }?.second.orEmpty()
        val without = query.filter { it.first == "xt" }.map { it.second.substringAfterLast('/') }
        val some = items.filter { takenIn(it) >= since }.filter {
            when (stream.substringAfterLast('/')) {
                "starred" -> it.id in starred
                "read" -> listsRead && it.id !in unread
                else -> true
            } && !("read" in without && it.id !in unread)
        }
        return """{"itemRefs":[${some.joinToString(",") { """{"id":"${it.id}"}""" }}]}"""
    }

    private fun contents(some: List<ServerItem>) = """{"items":[${some.joinToString(",") {
        """{"id":"tag:google.com,2005:reader/item/${"%016x".format(it.id)}",${if (tellsWhen) """"crawlTimeMsec":"${takenIn(it)}",""" else ""}""" +
                """"published":${takenIn(it) / 1000},"title":"${it.name}","alternate":[{"href":"${it.link}"}],""" +
                """"canonical":[{"href":"${it.link}"}],"summary":{"content":"Words ${it.name}"},"origin":{"streamId":"feed/${it.feed}"}}"""
    }}]}"""

    private fun takenIn(item: ServerItem) = System.currentTimeMillis() - item.daysAgo * 86_400_000L - 60_000L

    private fun fields(text: String) = text.split('&').filter { '=' in it }.map {
        URLDecoder.decode(it.substringBefore('='), "UTF-8") to URLDecoder.decode(it.substringAfter('='), "UTF-8")
    }

    override fun close() = server.stop(0)
}

/** The app's data with sites that answer and a sync server to sign in to. */
abstract class WithServer : WithSites() {
    private val servers = mutableListOf<ReaderServer>()

    /** Seals nothing: the Keystore is a phone's. */
    private object Open : AccountCipher {
        override fun seal(plain: String, name: String) = plain
        override fun open(sealed: String, name: String) = sealed
        override fun forget() = Unit
    }

    private inner class NoneBefore : LegacyAccountStore {
        override fun open(): SharedPreferences = context.getSharedPreferences("none", 0)
        override fun forgetKey() = Unit
    }

    /** The account as the app finds it when it starts. */
    protected fun account() = SyncAccount(context, Open, NoneBefore())

    @After
    fun closeServers() {
        servers.forEach { it.close() }
        GoogleReaderState.clear(context)
        account().signOut()
    }

    protected fun server(vararg feeds: Int): ReaderServer =
        ReaderServer().also { servers += it; it.feeds = feeds.map(::ServerFeed) }

    protected fun signedIn(to: ReaderServer, user: String = "reader", token: String = "token") =
        account().apply { signIn(to.address, user, token) }

    protected fun sync(account: SyncAccount, background: Boolean = false): SyncOutcome = runBlocking {
        GoogleReaderService(context, account, get(), get())
            .sync(forceNetwork = true, retryRefused = false, trace = null, background = background)
    }
}
