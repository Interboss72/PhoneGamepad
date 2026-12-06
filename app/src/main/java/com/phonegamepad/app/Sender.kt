package com.phonegamepad.app

import java.net.InetSocketAddress
import java.net.Socket

class Sender(private val host: String, private val port: Int) {
    @Volatile var state: String = "0 0 0 0 0\n"
    @Volatile private var running = true
    var onStatus: (String) -> Unit = {}

    fun start() {
        Thread {
            while (running) {
                try {
                    onStatus("Подключение к $host:$port ...")
                    val s = Socket()
                    s.tcpNoDelay = true
                    s.connect(InetSocketAddress(host, port), 3000)
                    onStatus("Подключено: $host:$port")
                    val out = s.getOutputStream()
                    while (running) {
                        out.write(state.toByteArray())
                        out.flush()
                        Thread.sleep(8)
                    }
                    s.close()
                } catch (e: Exception) {
                    onStatus("Нет связи, повтор... (${e.javaClass.simpleName})")
                    try { Thread.sleep(1500) } catch (_: InterruptedException) {}
                }
            }
        }.also { it.isDaemon = true }.start()
    }

    fun stop() { running = false }
}
