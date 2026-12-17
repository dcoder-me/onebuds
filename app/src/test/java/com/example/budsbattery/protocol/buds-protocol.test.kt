package com.example.budsbattery.protocol

import com.example.budsbattery.data.BatteryLevel
import com.example.budsbattery.data.BatteryReading
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun hex(text: String): ByteArray = text.split(" ").map { it.toInt(16).toByte() }.toByteArray()

private val batteryRequest = hex("AA 07 00 00 06 01 00 00 00")

class BudsProtocolTest {

    @Test
    fun `battery request has the documented bytes`() {
        assertArrayEquals(batteryRequest, encodeBatteryRequest(seq = 0))
    }

    @Test
    fun `parses left, right and case with charging flag`() {
        val frame = hex("AA 0F 00 00 06 81 00 08 00 00 03 01 50 02 CB 03 3C")

        assertEquals(
            BatteryFrameResult.Reading(
                BatteryReading(
                    left = BatteryLevel(80, charging = false),
                    right = BatteryLevel(75, charging = true),
                    case = BatteryLevel(60, charging = false),
                ),
            ),
            parseBatteryFrame(frame),
        )
    }

    @Test
    fun `parses a battery push the buds send on their own`() {
        // Command 0x0204, payload: type 01 (battery) | count | index/level pairs
        val frame = hex("AA 0F 00 00 04 02 00 08 00 01 03 01 50 02 CB 03 3C")

        assertEquals(
            BatteryFrameResult.Reading(
                BatteryReading(BatteryLevel(80, false), BatteryLevel(75, true), BatteryLevel(60, false)),
            ),
            parseBatteryFrame(frame),
        )
    }

    @Test
    fun `status request has the documented bytes`() {
        assertArrayEquals(hex("AA 07 00 00 09 01 00 00 00"), encodeStatusRequest(seq = 0))
    }

    @Test
    fun `status reply says a bud sits in the case`() {
        // Left (01) = in case (00), right (02) = out of ear (01)
        val frame = hex("AA 0D 00 00 09 81 00 06 00 00 02 01 00 02 01")

        assertEquals(BatteryFrameResult.Placement(budInCase = true, leftInCase = true, rightInCase = false), parseBatteryFrame(frame))
    }

    @Test
    fun `status push says both buds are out of the case`() {
        // Left = out of ear (01), right = ready (03)
        val frame = hex("AA 0D 00 00 04 02 00 06 00 02 02 01 01 02 03")

        assertEquals(BatteryFrameResult.Placement(budInCase = false, leftInCase = false, rightInCase = false), parseBatteryFrame(frame))
    }

    @Test
    fun `a status naming only one bud leaves the other unknown`() {
        // Right (02) = in case (00); left not mentioned
        val frame = hex("AA 0B 00 00 04 02 00 04 00 02 01 02 00")

        assertEquals(BatteryFrameResult.Placement(budInCase = true, leftInCase = null, rightInCase = true), parseBatteryFrame(frame))
    }

    @Test
    fun `ignores pushes that are not battery, status or noise`() {
        val frame = hex("AA 0B 00 00 04 02 00 04 00 05 01 01 00")

        assertEquals(BatteryFrameResult.Ignored, parseBatteryFrame(frame))
    }

    @Test
    fun `accepts the realme header marker 0x0004`() {
        val frame = hex("AA 0F 04 00 06 81 00 08 00 00 03 01 50 02 CB 03 3C")

        assertTrue(parseBatteryFrame(frame) is BatteryFrameResult.Reading)
    }

    @Test
    fun `empty case reads as unknown, not 0 percent`() {
        val frame = hex("AA 0F 00 00 06 81 00 08 00 00 03 01 50 02 CB 03 00")

        val result = parseBatteryFrame(frame) as BatteryFrameResult.Reading

        assertNull(result.reading.case)
    }

    @Test
    fun `level above 100 reads as unknown`() {
        val frame = hex("AA 0B 00 00 06 81 00 04 00 00 02 01 7F")

        val result = parseBatteryFrame(frame) as BatteryFrameResult.Reading

        assertNull(result.reading.left)
    }

    @Test
    fun `absent slot 0xFF is skipped and the other bud is kept`() {
        val frame = hex("AA 0D 00 00 06 81 00 06 00 00 02 FF 00 02 4B")

        val result = parseBatteryFrame(frame) as BatteryFrameResult.Reading

        assertNull(result.reading.left)
        assertEquals(BatteryLevel(75, charging = false), result.reading.right)
    }

    @Test
    fun `unknown battery index is rejected`() {
        val frame = hex("AA 0B 00 00 06 81 00 04 00 00 01 09 50")

        assertTrue(parseBatteryFrame(frame) is BatteryFrameResult.Rejected)
    }

    @Test
    fun `parses a battery push sent with the 0x08 flag, as logged from a T310`() {
        // Right 100, left 100, case 70; the 08 flag rides on every push the buds send on their own
        val frame = hex("AA 0F 08 00 04 02 07 08 00 01 03 02 64 01 64 03 46")

        assertEquals(
            BatteryFrameResult.Reading(
                BatteryReading(BatteryLevel(100, false), BatteryLevel(100, false), BatteryLevel(70, false)),
            ),
            parseBatteryFrame(frame),
        )
    }

    @Test
    fun `fragment of a split message is rejected`() {
        // Control bits 0-1 = 01 (first fragment); a fragment index byte follows the header
        val frame = hex("AA 08 01 00 00 06 81 00 00 00")

        assertTrue(parseBatteryFrame(frame) is BatteryFrameResult.Rejected)
    }

    @Test
    fun `non-zero second header byte is rejected`() {
        val frame = hex("AA 07 00 01 06 81 00 00 00")

        assertTrue(parseBatteryFrame(frame) is BatteryFrameResult.Rejected)
    }

    @Test
    fun `truncated frame is rejected`() {
        val frame = hex("AA 0F 00 00 06 81 00 08 00 00 03 01 50")

        assertTrue(parseBatteryFrame(frame) is BatteryFrameResult.Rejected)
    }

    @Test
    fun `other commands are ignored`() {
        val subscriptionAck = hex("AA 07 00 00 05 82 00 00 00")

        assertEquals(BatteryFrameResult.Ignored, parseBatteryFrame(subscriptionAck))
    }

    @Test
    fun `splits two complete frames and keeps the partial third`() {
        val split = splitFrames(batteryRequest + batteryRequest + hex("AA 0F 00"))

        assertEquals(2, split.frames.size)
        assertArrayEquals(hex("AA 0F 00"), split.leftover)
    }

    @Test
    fun `drops junk bytes before the preamble`() {
        val split = splitFrames(hex("00 11") + batteryRequest)

        assertEquals(1, split.frames.size)
        assertEquals(0, split.leftover.size)
    }

    @Test
    fun `leb128 round-trips a two-byte number`() {
        assertArrayEquals(hex("AC 02"), encodeLeb128(300))
        assertEquals(Leb128(value = 300, size = 2), decodeLeb128(hex("AC 02"), start = 0))
    }

    @Test
    fun `leb128 returns null when the number is cut short`() {
        assertNull(decodeLeb128(hex("AC"), start = 0))
    }
}
