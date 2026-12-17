package org.vpinball.app

import android.content.Context
import android.hardware.input.InputManager
import android.view.InputDevice

/**
 * Stores and applies Android gamepad -> VPinball key mappings.
 *
 * Mappings are persisted in the "VPinballSettings" SharedPreferences file so they survive
 * app restarts. The mapping is applied by translating Android key events in VPinballActivity
 * before they reach the Compose UI.
 */
object GamepadMapping {
    private const val PREFS = "VPinballSettings"
    private const val KEY_PREFIX = "gamepad.key."

    /**
     * Returns a map of Android keycode -> VPinball key name for all stored mappings.
     * Keys are Android key codes (KEYCODE_BUTTON_A, KEYCODE_DPAD_UP, etc.)
     * Values are VPinball key names (e.g. "LeftFlipper", "RightFlipper", "PlungerKey", etc.)
     */
    fun loadMappings(context: Context): Map<Int, String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val result = mutableMapOf<Int, String>()
        for (key in prefs.all.keys) {
            if (key.startsWith(KEY_PREFIX)) {
                val androidKeyCode = key.removePrefix(KEY_PREFIX).toIntOrNull()
                val vpinballKey = prefs.getString(key, null)
                if (androidKeyCode != null && vpinballKey != null) {
                    result[androidKeyCode] = vpinballKey
                }
            }
        }
        return result
    }

    /** Saves a single mapping: androidKeyCode -> vpinballKey. */
    fun saveMapping(context: Context, androidKeyCode: Int, vpinballKey: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PREFIX + androidKeyCode, vpinballKey)
            .apply()
    }

    /** Removes a single mapping. */
    fun removeMapping(context: Context, androidKeyCode: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .remove(KEY_PREFIX + androidKeyCode)
            .apply()
    }

    /**
     * Translates an Android KeyEvent using the stored mappings.
     * Returns a new KeyEvent with the VPinball keycode if a mapping exists, or the original event.
     */
    fun translateKeyEvent(context: Context, event: android.view.KeyEvent): android.view.KeyEvent {
        val mappings = loadMappings(context)
        val vpinballKey = mappings[event.keyCode] ?: return event
        val vpinballKeyCode = vpinballKeyToAndroidKeyCode(vpinballKey)
        if (vpinballKeyCode == null || vpinballKeyCode == event.keyCode) return event
        val now = android.os.SystemClock.uptimeMillis()
        val translated = android.view.KeyEvent(event.action, vpinballKeyCode)
        // Can't set eventTime/downTime on a KeyEvent after construction, so just return the translated event.
        return translated
    }

    /** Maps a VPinball key name (e.g. "LeftFlipper") to an Android keycode (e.g. KEYCODE_Z). */
    private fun vpinballKeyToAndroidKeyCode(vpinballKey: String): Int? {
        return when (vpinballKey.lowercase()) {
            "leftflipper" -> android.view.KeyEvent.KEYCODE_Z
            "rightflipper" -> android.view.KeyEvent.KEYCODE_SLASH
            "plunger" -> android.view.KeyEvent.KEYCODE_ENTER
            "start" -> android.view.KeyEvent.KEYCODE_SPACE
            "escape" -> android.view.KeyEvent.KEYCODE_ESCAPE
            "nudge" -> android.view.KeyEvent.KEYCODE_N
            "tilt" -> android.view.KeyEvent.KEYCODE_T
            else -> null
        }
    }

    /** Lists all connected gamepad/joystick devices for the settings UI. */
    fun listGamepads(context: Context): List<InputDevice> {
        val mgr = context.getSystemService(Context.INPUT_SERVICE) as InputManager
        val ids = mgr.inputDeviceIds.map { it as Int }
        return ids.mapNotNull { id ->
            mgr.getInputDevice(id)?.takeIf { dev ->
                dev.sources and (InputDevice.SOURCE_GAMEPAD or InputDevice.SOURCE_JOYSTICK) != 0
            }
        }
    }
}
