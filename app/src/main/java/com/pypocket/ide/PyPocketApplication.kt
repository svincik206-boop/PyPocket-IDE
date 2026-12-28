package com.pypocket.ide

import android.app.Application
import com.chaquo.python.Python
import com.chaquo.python.android.AndroidPlatform
import com.pypocket.ide.data.FileRepository
import com.pypocket.ide.data.SettingsRepository
import com.pypocket.ide.python.PythonEngine

class PyPocketApplication : Application() {

    lateinit var fileRepository: FileRepository
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var pythonEngine: PythonEngine
        private set

    override fun onCreate() {
        super.onCreate()
        if (!Python.isStarted()) {
            Python.start(AndroidPlatform(this))
        }
        settingsRepository = SettingsRepository(this)
        fileRepository = FileRepository(this)
        pythonEngine = PythonEngine(this)
    }
}
