package com.securevault.app.security

import java.io.File
import java.io.RandomAccessFile
import kotlin.random.Random

object SecureDelete {

    fun secureDelete(file: File) {
        if (!file.exists()) return

        try {
            val length = file.length()
            val randomAccessFile = RandomAccessFile(file, "rws")

            val randomData = ByteArray(1024)
            var bytesWritten = 0L

            while (bytesWritten < length) {
                Random.nextBytes(randomData)
                randomAccessFile.write(randomData)
                bytesWritten += randomData.size
            }

            randomAccessFile.close()
            file.delete()

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}