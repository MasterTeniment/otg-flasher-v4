package com.otgflashtool.app.shizuku

import android.content.Context
import android.os.Build
import android.os.Process
import androidx.annotation.Keep
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

class ShizukuShellUserService : IShizukuShellService.Stub {

    @Keep
    constructor()

    @Keep
    constructor(@Suppress("UNUSED_PARAMETER") context: Context)

    override fun destroy() {
        exitProcess(0)
    }

    override fun getUid(): Int = Process.myUid()

    override fun runShell(script: String, timeoutSec: Long): String {
        val process = ProcessBuilder("sh", "-c", script)
            .redirectErrorStream(false)
            .start()
        return try {
            val finished = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                process.waitFor(timeoutSec.coerceAtLeast(1L), TimeUnit.SECONDS)
            } else {
                process.waitFor()
                true
            }
            if (!finished) {
                process.destroy()
                "__EXIT=-1\n__OUT=\n__ERR_MARK__Timeout waiting for Shizuku shell (${timeoutSec}s)"
            } else {
                val out = process.inputStream.bufferedReader(Charsets.UTF_8).readText()
                val err = process.errorStream.bufferedReader(Charsets.UTF_8).readText()
                "__EXIT=${process.exitValue()}\n__OUT=$out\n__ERR_MARK__$err"
            }
        } catch (t: Throwable) {
            runCatching { process.destroy() }
            "__EXIT=-1\n__OUT=\n__ERR_MARK__${t.message ?: t::class.java.simpleName}"
        }
    }
}
