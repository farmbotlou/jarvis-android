package com.farmbotlou.chessai

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * UCI bridge for the official Stockfish 19 Android ARM64 executable.
 * The engine is bundled in jniLibs and extracted by Android into nativeLibraryDir.
 */
object StockfishEngine {
    private val lock = Any()
    private var process: Process? = null
    private var writer: BufferedWriter? = null
    private var reader: BufferedReader? = null

    suspend fun bestMove(context: Context, fen: String): String = withContext(Dispatchers.IO) {
        synchronized(lock) {
            startIfNeeded(context)
            send("position fen $fen")
            send("go movetime 4000")
            var answer: String? = null
            while (true) {
                val line = reader?.readLine() ?: throw IllegalStateException("Stockfish stopped unexpectedly.")
                if (line.startsWith("bestmove ")) {
                    answer = line.split(Regex("\\s+")).getOrNull(1)
                    break
                }
            }
            answer?.takeIf { it.isNotBlank() && it != "(none)" && it != "0000" }
                ?: throw IllegalStateException("Stockfish did not return a legal move.")
        }
    }

    private fun startIfNeeded(context: Context) {
        if (process?.isAlive == true && writer != null && reader != null) return

        val binary = File(context.applicationInfo.nativeLibraryDir, "libstockfish.so")
        if (!binary.exists()) {
            throw IllegalStateException("Stockfish binary is missing. Re-run the Chess AI GitHub Actions build.")
        }
        binary.setExecutable(true, true)

        val started = ProcessBuilder(binary.absolutePath)
            .directory(context.applicationInfo.nativeLibraryDir.let(::File))
            .redirectErrorStream(true)
            .start()

        process = started
        writer = BufferedWriter(OutputStreamWriter(started.outputStream))
        reader = BufferedReader(InputStreamReader(started.inputStream))

        send("uci")
        waitFor("uciok")
        send("setoption name Threads value 2")
        send("setoption name Hash value 128")
        send("isready")
        waitFor("readyok")
    }

    private fun send(command: String) {
        val out = writer ?: throw IllegalStateException("Stockfish input is unavailable.")
        out.write(command)
        out.newLine()
        out.flush()
    }

    private fun waitFor(expected: String) {
        while (true) {
            val line = reader?.readLine() ?: throw IllegalStateException("Stockfish closed during startup.")
            if (line.trim() == expected) return
        }
    }

    fun stop() {
        synchronized(lock) {
            try {
                writer?.write("quit")
                writer?.newLine()
                writer?.flush()
            } catch (_: Exception) {
            }
            process?.destroy()
            process = null
            writer = null
            reader = null
        }
    }
}
