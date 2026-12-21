package com.david.xit

import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.system.exitProcess

class RemoteFileService : IRemoteFileService.Stub() {
    override fun destroy() {
        exitProcess(0)
    }

    override fun copyFile(srcPath: String, dstPath: String): Boolean {
        return try {
            val src = File(srcPath)
            val dst = File(dstPath)
            if (!src.exists()) return false
            dst.parentFile?.mkdirs()
            FileInputStream(src).use { input ->
                FileOutputStream(dst).use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
