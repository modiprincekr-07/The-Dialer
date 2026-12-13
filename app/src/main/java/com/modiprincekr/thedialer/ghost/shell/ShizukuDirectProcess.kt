package com.modiprincekr.thedialer.ghost.shell

import android.os.ParcelFileDescriptor
import moe.shizuku.server.IRemoteProcess
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.InputStream
import java.util.concurrent.Callable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Future
import java.util.concurrent.TimeUnit

/**
 * Fallback executor running directly via Shizuku's remote process API when the bound UserService
 * cannot start quickly on some OEM builds or Android 17+ preview kernels.
 */
object ShizukuDirectProcess {

    interface Handle {
        val stdout: InputStream
        val stderr: InputStream
        fun closeStdin()
        fun waitFor(timeoutMs: Long): Boolean
        fun exitValue(): Int
        fun destroy()
    }

    fun run(command: String): CommandResult {
        val binder = Shizuku.getBinder() ?: throw IllegalStateException(ERROR_NO_BINDER)
        val process = IShizukuService.Stub.asInterface(binder)
            .newProcess(arrayOf(UserService.SHELL_COMMAND, UserService.SHELL_ARGUMENT, command), null, null)
            ?: throw IllegalStateException(ERROR_NOT_STARTED)
        return collect(command, RemoteHandle(process))
    }

    fun collect(command: String, handle: Handle, timeoutMs: Long = UserService.COMMAND_TIMEOUT_MS): CommandResult {
        handle.closeStdin()
        val stderr = readAsync(handle.stderr)
        val stdout = readAsync(handle.stdout)
        val exitCode = if (handle.waitFor(timeoutMs)) {
            handle.exitValue()
        } else {
            handle.destroy()
            UserService.EXIT_PROCESS_KILLED
        }
        return CommandResult(command, stdout.await(), stderr.await(), exitCode)
    }

    private fun readAsync(stream: InputStream): Future<String> =
        STREAM_READERS.submit(Callable { stream.bufferedReader().use { it.readText() } })

    private fun Future<String>.await(): String = try {
        get(STREAM_GRACE_MS, TimeUnit.MILLISECONDS)
    } catch (_: Exception) {
        cancel(true)
        ""
    }

    private class RemoteHandle(private val process: IRemoteProcess) : Handle {
        override val stdout: InputStream = ParcelFileDescriptor.AutoCloseInputStream(process.inputStream)
        override val stderr: InputStream = ParcelFileDescriptor.AutoCloseInputStream(process.errorStream)

        override fun closeStdin() {
            try {
                process.outputStream?.close()
            } catch (_: Exception) {
            }
        }

        override fun waitFor(timeoutMs: Long): Boolean = process.waitForTimeout(timeoutMs, TimeUnit.MILLISECONDS.name)
        override fun exitValue(): Int = process.exitValue()
        override fun destroy() = process.destroy()
    }

    private const val STREAM_GRACE_MS = 2_000L
    private const val ERROR_NO_BINDER = "Shizuku is not ready"
    private const val ERROR_NOT_STARTED = "Shizuku could not start the command"

    private val STREAM_READERS: ExecutorService = Executors.newCachedThreadPool { runnable ->
        Thread(runnable).apply { isDaemon = true }
    }
}
