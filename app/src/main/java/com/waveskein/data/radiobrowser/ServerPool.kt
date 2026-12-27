package com.waveskein.data.radiobrowser

import com.waveskein.data.ApplicationScope
import java.io.IOException
import java.net.HttpURLConnection.HTTP_CLIENT_TIMEOUT
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import timber.log.Timber

/**
 * Chooses the directory server. An internet provider may block a server or slow it down in the middle of an answer,
 * so servers are compared by complete answers to real requests and not by a separate short check.
 */
@Singleton
class ServerPool @Inject constructor(
    private val api: RadioBrowserApi,
    private val store: ServerListStore,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private val mutex = Mutex()
    private var hosts: List<String> = emptyList()
    private var isListFresh = false
    private var refresh: Job? = null

    /**
     * Asks the last working server. The next one joins after a failure, or when there is no complete answer in
     * [raceDelay]. The first complete answer wins and the other requests are cancelled. Null means no race.
     */
    suspend fun <T> request(raceDelay: Duration?, block: suspend (baseUrl: String) -> T): Result<T> {
        val outcome = race(currentHosts().take(MAX_ATTEMPTS), raceDelay, block)
        // The request itself is wrong, which says nothing bad about the server.
        if (!outcome.result.isRejected()) remember(outcome)
        return outcome.result
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun <T> race(
        candidates: List<String>,
        raceDelay: Duration?,
        block: suspend (baseUrl: String) -> T,
    ): Outcome<T> = coroutineScope {
        val answers = Channel<Pair<String, Result<T>>>(Channel.UNLIMITED)
        val waiting = ArrayDeque(candidates)
        val asked = mutableListOf<String>()
        var answered = 0

        fun askNext() {
            val host = waiting.removeFirst()
            asked += host
            launch { answers.send(host to attempt { block("https://$host") }) }
        }

        askNext()
        var outcome: Outcome<T>? = null
        while (outcome == null) {
            val answer = select {
                answers.onReceive { it }
                if (raceDelay != null && waiting.isNotEmpty()) onTimeout(raceDelay) { null }
            }
            if (answer != null) {
                val (host, result) = answer
                answered++
                result.onFailure { Timber.w(it, "Directory server %s failed", host) }
                if (result.isSuccess || result.isRejected() || answered == candidates.size) {
                    outcome = Outcome(result, asked, winner = host.takeIf { result.isSuccess })
                }
            }
            if (outcome == null && waiting.isNotEmpty()) askNext()
        }
        coroutineContext.cancelChildren()
        outcome
    }

    private suspend fun currentHosts(): List<String> = mutex.withLock {
        if (hosts.isEmpty()) {
            hosts = store.read().filter { it.endsWith(HOST_SUFFIX) }.ifEmpty { BUILT_IN_HOSTS.shuffled() }
        }
        hosts
    }

    /** Puts the winner first and the servers that lost to it last. */
    private suspend fun remember(outcome: Outcome<*>) = mutex.withLock {
        val losers = outcome.asked - setOfNotNull(outcome.winner)
        val ordered = listOfNotNull(outcome.winner) + (hosts - outcome.asked.toSet()) + losers
        val isChanged = ordered != hosts
        hosts = ordered
        // Without a network all servers fail, and that must not replace the saved order.
        if (isChanged && outcome.winner != null) scope.launch { mutex.withLock { store.save(hosts) } }
        if (!isListFresh && refresh?.isActive != true) {
            refresh = scope.launch { refreshList(outcome.winner ?: COMMON_HOST) }
        }
    }

    /** Runs in the background, so that nobody waits for the list. */
    private suspend fun refreshList(source: String) {
        val found = attempt { api.servers("https://$source/json/servers") }
            .onFailure { Timber.w(it, "Could not refresh directory servers") }
            .getOrDefault(emptyList())
            .map { it.name }
            .filter { it.endsWith(HOST_SUFFIX) }
            .distinct()
        if (found.isEmpty()) return
        mutex.withLock {
            // The directory may leave out a server that works, so the built-in ones stay in reserve.
            val known = found.shuffled() + BUILT_IN_HOSTS
            hosts = (hosts + known).distinct().filter { it in known }
            isListFresh = true
            store.save(hosts)
        }
    }

    /** Unlike runCatching, does not catch cancellation and programming errors. */
    private suspend fun <T> attempt(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: HttpException) {
        Result.failure(e)
    } catch (e: SerializationException) {
        Result.failure(e)
    }

    /** True when every server would refuse the request in the same way. */
    private fun Result<*>.isRejected(): Boolean {
        val code = (exceptionOrNull() as? HttpException)?.code() ?: return false
        return code in CLIENT_ERRORS && code !in SERVER_REFUSALS
    }

    private class Outcome<T>(val result: Result<T>, val asked: List<String>, val winner: String?)

    private companion object {
        const val MAX_ATTEMPTS = 3
        const val HOST_SUFFIX = ".api.radio-browser.info"
        const val COMMON_HOST = "all$HOST_SUFFIX"

        /** Independent servers. Other names, such as de2, may lead to one of them. */
        val BUILT_IN_HOSTS = listOf("de1", "fi1", "at1").map { it + HOST_SUFFIX }
        val CLIENT_ERRORS = 400..499

        /** Too many requests, and unavailable for legal reasons. */
        val SERVER_REFUSALS = setOf(HTTP_FORBIDDEN, HTTP_CLIENT_TIMEOUT, 429, 451)
    }
}
