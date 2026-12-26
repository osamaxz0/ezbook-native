package io.github.osamaxz0.ezbooknative

import android.app.Application
import io.github.osamaxz0.ezbooknative.core.Debug
import io.github.osamaxz0.ezbooknative.core.NetState
import io.github.osamaxz0.ezbooknative.data.db.LedgerDb

class EbApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Debug.install(this)
        NetState.register(this)
        // 0.99.0: move local-ledger/offline photos and the local avatar out of
        // cacheDir before any screen can read or write them. One prefs read
        // once done; the work itself is a handful of renames + two UPDATEs.
        io.github.osamaxz0.ezbooknative.core.StorageMigration.runIfNeeded(this)
        // The ledger mirror is opened by the first synchronous read
        // (`LedgerRepo.monthOrDisk` paints a screen's first frame during
        // composition). Opening SQLite — file, WAL, schema check — costs a few
        // milliseconds that should never land inside a frame, so pay it here on
        // a throwaway thread while the UI is still starting up. Deliberately
        // silent: a failure here must not stop the app (the repo degrades to
        // "nothing cached" and refetches).
        val app = this
        Thread({
            runCatching { LedgerDb.get(app).dao().accountCount() }
        }, "ledger-mirror-warm").apply { isDaemon = true }.start()
    }
}
