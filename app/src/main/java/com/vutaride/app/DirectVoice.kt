package com.vutaride.app

import android.annotation.SuppressLint
import android.media.*
import androidx.compose.runtime.*
import java.io.*
import java.net.*
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/** Foreground, single-peer voice session. All socket writes are serialized. */
object DirectVoice {
    var state by mutableStateOf("disconnected"); private set
    var message by mutableStateOf("Chưa có phiên thoại"); private set
    var talking by mutableStateOf(false); private set
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val pool = Executors.newCachedThreadPool()
    private val lock = Any()
    @Volatile private var generation = 0
    private var server: ServerSocket? = null
    private var socket: Socket? = null
    private var output: DataOutputStream? = null
    private var recorder: AudioRecord? = null
    private val speaking = AtomicBoolean(false)
    private const val PORT = 39871
    private const val RATE = 16000
    private fun update(g: Int, action: () -> Unit) { main.post { if (g == generation) action() } }
    fun close() {
        generation++
        stopRing()
        speaking.set(false); talking = false
        synchronized(lock) {
            try { recorder?.stop() } catch (_: Exception) {}
            try { socket?.close() } catch (_: Exception) {}
            try { server?.close() } catch (_: Exception) {}
            socket = null; server = null; output = null; recorder = null
        }
        state = "disconnected"; message = "Đã ngắt phiên thoại"
    }
    fun open(owner: Boolean, address: String?) {
        close()
        val g = generation
        state = "connecting"; message = "Đang mở kênh thoại…"
        pool.execute {
            try {
                val s = if (owner) {
                    val srv = ServerSocket()
                    srv.reuseAddress = true
                    srv.bind(InetSocketAddress(PORT))
                    synchronized(lock) { if (g != generation) { srv.close(); return@execute }; server = srv }
                    srv.accept().also { srv.close() }
                } else {
                    var connected: Socket? = null
                    repeat(12) {
                        if (g != generation) return@execute
                        if (connected == null) {
                            val candidate = Socket()
                            try { candidate.connect(InetSocketAddress(address ?: throw IOException("Thiếu địa chỉ nhóm"), PORT), 1500); connected = candidate }
                            catch (_: IOException) { try { candidate.close() } catch (_: Exception) {}; Thread.sleep(500) }
                        }
                    }
                    connected ?: throw IOException("Không mở được kênh thoại")
                }
                s.tcpNoDelay = true
                synchronized(lock) {
                    if (g != generation) { s.close(); return@execute }
                    socket = s; output = DataOutputStream(s.getOutputStream())
                }
                update(g) { state = "ready"; message = "Đã nối kênh thoại" }
                val input = DataInputStream(s.getInputStream())
                val min = AudioTrack.getMinBufferSize(RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
                val track = AudioTrack(AudioManager.STREAM_VOICE_CALL, RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 4096), AudioTrack.MODE_STREAM)
                try {
                    track.play()
                    while (g == generation) {
                        val size = input.readInt()
                        when {
                            size == -1 -> update(g) { state = "incoming"; message = "Có cuộc gọi đến"; ring(g) }
                            size == -2 -> update(g) { state = "call"; message = "Đang gọi thoại"; stopRing(); startMic() }
                            size == -4 -> update(g) { state = "ptt"; message = "Bộ đàm · Nhấn giữ để nói" }
                            size == -3 -> update(g) { stopMic(); stopRing(); state = "ready"; message = "Cuộc gọi đã kết thúc" }
                            size in 2..8192 && size % 2 == 0 -> {
                                val bytes = ByteArray(size); input.readFully(bytes)
                                // Audio is only played during an accepted call or PTT session.
                                if (state == "call" || state == "ptt") track.write(bytes, 0, size)
                            }
                            else -> throw IOException("Khung thoại không hợp lệ")
                        }
                    }
                } finally { try { track.stop() } catch (_: Exception) {}; track.release(); s.close() }
            } catch (e: Exception) {
                update(g) { close(); message = "Mất kênh thoại hoặc không mở được kênh. Hãy kết nối lại." }
            }
        }
    }
    private var ringtone: Ringtone? = null
    private fun ring(g: Int) {
        stopRing()
        try {
            val ctx = appContext ?: return
            ringtone = RingtoneManager.getRingtone(ctx, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE))
            if (android.os.Build.VERSION.SDK_INT >= 28) ringtone?.isLooping = true
            ringtone?.play()
        } catch (_: Exception) {}
    }
    var appContext: android.content.Context? = null
    private fun stopRing() { try { ringtone?.stop() } catch (_: Exception) {}; ringtone = null }
    private fun send(n: Int, bytes: ByteArray? = null) {
        synchronized(lock) {
            val out = output ?: return
            out.writeInt(n); if (bytes != null) out.write(bytes, 0, n); out.flush()
        }
    }
    fun call() {
        try { send(-1); state = "calling"; message = "Đang chờ bên kia nhận" } catch (_: Exception) { close() }
    }
    fun accept() {
        try { send(-2); stopRing(); state = "call"; message = "Đang gọi thoại"; startMic() } catch (_: Exception) { close() }
    }
    fun hangup() {
        try { send(-3) } catch (_: Exception) {}
        stopMic(); stopRing(); state = "ready"; message = "Đã kết thúc cuộc gọi"
    }
    fun pttMode() { try { send(-4); state = "ptt"; message = "Bộ đàm · Nhấn giữ để nói" } catch (_: Exception) { close() } }
    @SuppressLint("MissingPermission")
    fun startMic() {
        if (!speaking.compareAndSet(false, true)) return
        val g = generation
        talking = true
        pool.execute {
            var r: AudioRecord? = null
            try {
                val min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
                r = AudioRecord(MediaRecorder.AudioSource.VOICE_COMMUNICATION, RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 4096))
                synchronized(lock) { if (g != generation || !speaking.get()) return@execute; recorder = r }
                r.startRecording()
                val buf = ByteArray(640)
                while (g == generation && speaking.get()) {
                    val n = r.read(buf, 0, buf.size)
                    if (n > 0) send(n, buf) else if (n < 0) break
                }
            } catch (_: Exception) { update(g) { message = "Không dùng được micro. Kiểm tra quyền micro." } }
            finally {
                try { r?.stop() } catch (_: Exception) {}; r?.release()
                synchronized(lock) { if (recorder === r) recorder = null }
                update(g) { speaking.set(false); talking = false }
            }
        }
    }
    fun stopMic() {
        speaking.set(false); talking = false
        synchronized(lock) { try { recorder?.stop() } catch (_: Exception) {} }
    }
    fun dispose() { stopRing(); close() }
}
