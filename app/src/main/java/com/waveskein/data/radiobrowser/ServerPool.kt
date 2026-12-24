package com.waveskein.data.radiobrowser

import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import timber.log.Timber

/** Finds the directory servers and moves to the next one when a request fails. */
@Singleton
class ServerPool @Inject constructor(private val api: RadioBrowserApi) {
    private val mutex = Mutex()
    private var hosts: List<String> = emptyList()

    suspend fun <T> request(block: suspend (baseUrl: String) -> T): Result<T> {
        var last: Result<T> = Result.failure(IOException("No directory servers"))
        for (host in currentHosts().take(MAX_ATTEMPTS)) {
            last = attempt { block("https://$host") }
            if (last.isSuccess) return last
            Timber.w(last.exceptionOrNull(), "Directory server %s failed", host)
            moveToEnd(host)
        }
        return last
    }

    private suspend fun currentHosts(): List<String> = mutex.withLock {
        if (hosts.isEmpty()) hosts = discover()
        // The fallback list is not stored, so the next request looks for servers again.
        hosts.ifEmpty { FALLBACK_HOSTS.shuffled() }
    }

    private suspend fun moveToEnd(host: String) = mutex.withLock {
        if (host in hosts) hosts = hosts - host + host
    }

    private suspend fun discover(): List<String> = attempt { api.servers(DISCOVERY_URL) }
        .onFailure { Timber.w(it, "Server discovery failed") }
        .getOrDefault(emptyList())
        .map { it.name }
        .filter { it.endsWith(HOST_SUFFIX) }
        .distinct()
        .shuffled()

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

    private companion object {
        const val MAX_ATTEMPTS = 3
        const val HOST_SUFFIX = ".api.radio-browser.info"
        const val DISCOVERY_URL = "https://all.api.radio-browser.info/json/servers"
        val FALLBACK_HOSTS = listOf("de1", "de2", "fi1", "at1").map { it + HOST_SUFFIX }
    }
}
