// Fake de SharedPreferences para tests unitarios offline (sin Android ni red).
package com.jaureguialzo.turnoclase

import android.content.SharedPreferences

/**
 * Implementación mínima de [SharedPreferences] en memoria para tests unitarios.
 * Los cambios de `edit()` son efímeros hasta que se llama a `apply()`/`commit()`.
 */
class FakeSharedPreferences : SharedPreferences {

    private val storage = mutableMapOf<String, Any?>()
    private val listeners = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    override fun getAll(): Map<String, *> = storage.toMap()

    override fun getString(key: String, defValue: String?): String? =
        (storage[key] as? String) ?: defValue

    override fun getStringSet(key: String, defValues: MutableSet<String>?): MutableSet<String>? =
        (storage[key] as? MutableSet<String>) ?: defValues

    override fun getInt(key: String, defValue: Int): Int =
        (storage[key] as? Int) ?: defValue

    override fun getLong(key: String, defValue: Long): Long =
        (storage[key] as? Long) ?: defValue

    override fun getFloat(key: String, defValue: Float): Float =
        (storage[key] as? Float) ?: defValue

    override fun getBoolean(key: String, defValue: Boolean): Boolean =
        (storage[key] as? Boolean) ?: defValue

    override fun contains(key: String): Boolean = storage.containsKey(key)

    override fun edit(): SharedPreferences.Editor = EditorImpl()

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        listeners.add(listener)
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        listeners.remove(listener)
    }

    override fun toString(): String = "FakeSharedPreferences($storage)"

    private fun notifyListeners() {
        listeners.toList().forEach { listener -> listener.onSharedPreferenceChanged(this, null) }
    }

    private inner class EditorImpl : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clearRequested = false

        override fun putString(key: String, value: String?): SharedPreferences.Editor {
            pending[key] = value
            return this
        }

        override fun putStringSet(key: String, values: MutableSet<String>?): SharedPreferences.Editor {
            pending[key] = values
            return this
        }

        override fun putInt(key: String, value: Int): SharedPreferences.Editor {
            pending[key] = value
            return this
        }

        override fun putLong(key: String, value: Long): SharedPreferences.Editor {
            pending[key] = value
            return this
        }

        override fun putFloat(key: String, value: Float): SharedPreferences.Editor {
            pending[key] = value
            return this
        }

        override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor {
            pending[key] = value
            return this
        }

        override fun remove(key: String): SharedPreferences.Editor {
            pending[key] = null
            return this
        }

        override fun clear(): SharedPreferences.Editor {
            clearRequested = true
            return this
        }

        override fun apply() {
            if (clearRequested) storage.clear()
            pending.forEach { (k, v) ->
                if (v == null) storage.remove(k) else storage[k] = v
            }
            notifyListeners()
        }

        override fun commit(): Boolean {
            apply()
            return true
        }
    }
}
