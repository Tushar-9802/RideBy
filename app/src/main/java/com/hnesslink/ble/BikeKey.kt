package com.hnesslink.ble

/**
 * Raw byte values the bike sends on Data.Buttons (Honda SAB function values,
 * confirmed on a real CB350 H'ness).
 *
 *   0x01 = Up    (Honda function PREVIOUS)
 *   0x02 = Down  (Honda function NEXT)
 *   0x03 = Back
 *   0x04 = Enter / Select
 *   0x09 = long press left, buttons now control the phone (RoadSync MODE_SAB)
 *   0x0A = buttons back to the bike's own display (RoadSync MODE_HU)
 */
object BikeKeyCode {
    const val UP = 0x01
    const val DOWN = 0x02
    const val BACK = 0x03
    const val ENTER = 0x04
}

/** UI side of the bike keys. The ViewModel implements this. */
interface BikeKeyHandler {
    /** True when Up/Down act at once, without waiting for a second press. */
    fun wantsImmediateUpDown(): Boolean

    /** True while Enter/Back must reach the screen even during a call or message (camera recording). */
    fun holdsEnterBack(): Boolean

    /** Enter or Back. Return true when the screen consumed the key. */
    fun onKey(code: Int): Boolean

    /** Single press of Up or Down after the double-press window. Return true when consumed. */
    fun onUpDownSingle(code: Int): Boolean

    /** Double press of Up or Down. Return true when the screen consumed it. */
    fun onUpDownDouble(code: Int): Boolean

    /** Long press left: the bike switched its buttons to the phone (0x09). */
    fun onPhoneMode()

    /** Up or Down when [wantsImmediateUpDown] is true (every screen except Music and Camera). */
    fun onUpDownImmediate(code: Int): Boolean
}
