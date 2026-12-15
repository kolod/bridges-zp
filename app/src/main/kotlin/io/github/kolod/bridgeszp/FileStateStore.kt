package io.github.kolod.bridgeszp

import android.util.AtomicFile
import java.io.File

/** The whole state in one small JSON file, replaced atomically on every save. */
class FileStateStore(file: File) : StateStore {
    private val atomicFile = AtomicFile(file)

    override fun load(): StoredState = try {
        TrafficRules.json.decodeFromString(StoredState.serializer(), atomicFile.readFully().toString(Charsets.UTF_8))
    } catch (_: Exception) {
        // Missing on the first start; unreadable after a format change: start from scratch.
        StoredState()
    }

    override fun save(state: StoredState) {
        val bytes = TrafficRules.json.encodeToString(StoredState.serializer(), state).toByteArray(Charsets.UTF_8)
        val out = atomicFile.startWrite()
        try {
            out.write(bytes)
            atomicFile.finishWrite(out)
        } catch (e: Exception) {
            atomicFile.failWrite(out)
            throw e
        }
    }
}
