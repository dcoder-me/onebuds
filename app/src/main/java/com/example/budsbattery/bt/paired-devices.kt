package com.example.budsbattery.bt

private val BUDS_NAME_HINTS = listOf("realme", "buds")

/** A paired Bluetooth device, by name and MAC address. */
data class PairedDevice(val name: String, val address: String)

/**
 * Tells whether a device name looks like earbuds, so buds win over a car kit or speaker.
 *
 * @param name - device name from Bluetooth
 * @returns true when the name contains "realme" or "buds"
 */
fun looksLikeBuds(name: String): Boolean = BUDS_NAME_HINTS.any { hint -> name.contains(hint, ignoreCase = true) }

/**
 * Picks the main buds from every connected audio device.
 *
 * @description Audio sharing keeps two headsets connected, and the first buds-like name used to win, so the sync
 * could lock onto a friend's buds. The linked buds come first; the name rule is only the fallback.
 * @param devices - connected audio devices, in any order
 * @param preferred - MAC address of the linked buds, or null before setup
 * @returns the linked buds if connected, else the first buds-like name, else the first device; null when none
 */
fun pickBuds(devices: List<PairedDevice>, preferred: String?): PairedDevice? =
    devices.firstOrNull { it.address.equals(preferred, ignoreCase = true) }
        ?: devices.firstOrNull { looksLikeBuds(it.name) }
        ?: devices.firstOrNull()

/**
 * Lists the connected audio devices other than the main buds, such as a second pair during audio sharing.
 *
 * @param devices - connected audio devices
 * @param main - the main buds, or null when none
 * @returns every device whose address differs from the main buds, in the given order
 */
fun otherDevices(devices: List<PairedDevice>, main: PairedDevice?): List<PairedDevice> =
    devices.filterNot { it.address.equals(main?.address, ignoreCase = true) }

/**
 * Picks where the sync goes after the tracked buds drop their Bluetooth link.
 *
 * @description True wireless buds can hand the link to the other earbud, which has its own address but the same
 * name. A different name is another headset (for example a second pair during audio sharing), never a handover.
 * @param tracked - the buds being synced
 * @param connected - devices still connected on an audio profile
 * @returns the tracked buds if still there, else the same-named earbud that took over, else null (the buds left)
 */
fun linkMoveTarget(tracked: PairedDevice, connected: List<PairedDevice>): PairedDevice? =
    connected.firstOrNull { it.address.equals(tracked.address, ignoreCase = true) }
        ?: connected.firstOrNull { it.name.equals(tracked.name, ignoreCase = true) }
