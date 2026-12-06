package com.shifttv.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val store = SourceStore(app)

    var sources by mutableStateOf(store.load())
        private set
    var screen by mutableStateOf(Screen.SOURCES)
        private set
    var loading by mutableStateOf(false)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var channels by mutableStateOf<List<Channel>>(emptyList())
        private set
    var activeName by mutableStateOf("")
        private set
    var playing by mutableStateOf<Channel?>(null)
        private set
    var lastPlayedId by mutableStateOf<String?>(null)
        private set

    private var playlist: List<Channel> = emptyList()

    fun clearMessage() {
        message = null
    }

    fun save(source: Source, onDone: () -> Unit) {
        viewModelScope.launch {
            loading = true
            try {
                var note = "Saved"
                if (source.type == SourceType.XTREAM) {
                    val info = withContext(Dispatchers.IO) { XtreamApi.login(source) }
                    note = "Connected: $info"
                }
                sources = sources.filterNot { it.id == source.id } + source
                store.save(sources)
                message = note
                onDone()
            } catch (e: Exception) {
                message = describe(e)
            } finally {
                loading = false
            }
        }
    }

    fun remove(id: String) {
        sources = sources.filterNot { it.id == id }
        store.save(sources)
    }

    fun open(source: Source) {
        viewModelScope.launch {
            loading = true
            try {
                val list = withContext(Dispatchers.IO) {
                    when (source.type) {
                        SourceType.M3U -> M3uParser.parse(Http.get(source.url))
                        SourceType.XTREAM -> XtreamApi.liveChannels(source)
                    }
                }
                if (list.isEmpty()) {
                    message = "No channels found in this source"
                } else {
                    channels = list
                    activeName = source.name
                    lastPlayedId = null
                    screen = Screen.CHANNELS
                }
            } catch (e: Exception) {
                message = describe(e)
            } finally {
                loading = false
            }
        }
    }

    fun play(channel: Channel, list: List<Channel>) {
        playlist = list
        playing = channel
        lastPlayedId = channel.id
        screen = Screen.PLAYER
    }

    fun step(delta: Int) {
        val current = playing ?: return
        if (playlist.isEmpty()) return
        val i = playlist.indexOfFirst { it.id == current.id }.let { if (it < 0) 0 else it }
        val next = playlist[(i + delta).mod(playlist.size)]
        playing = next
        lastPlayedId = next.id
    }

    fun back() {
        when (screen) {
            Screen.PLAYER -> {
                playing = null
                screen = Screen.CHANNELS
            }
            Screen.CHANNELS -> {
                channels = emptyList()
                screen = Screen.SOURCES
            }
            Screen.SOURCES -> Unit
        }
    }

    private fun describe(e: Exception): String = when (e) {
        is JSONException -> "The server's reply isn't in the expected format"
        is UnknownHostException -> "Can't reach the server. Check the address and your connection"
        is SocketTimeoutException -> "The server took too long to answer"
        else -> e.message ?: e.javaClass.simpleName
    }
}
