package com.hnesslink
import org.junit.Assert.*
import org.junit.Test
import java.math.BigInteger
import java.security.interfaces.*
import kotlin.random.Random
/** Plays the bike's side of the handshake, independently of the app's helpers where possible. */
class FakeBikeTest {
  private fun handshake(seed: Int) {
    val r = Random(seed); val kp = SabProtocol.generateRsaKeyPair()
    val f = SabProtocol.keyExchangeFrame(kp.public as RSAPublicKey)
    assertEquals(129, f.size); assertEquals(2, f[0].toInt())
    val n = BigInteger(1, f.copyOfRange(1, 129))
    val key = r.nextBytes(16)
    val plain = ByteArray(128); key.copyInto(plain, 110)
    SabProtocol.crc16Le(key).copyInto(plain, 126)
    val c = BigInteger(1, plain).modPow(BigInteger.valueOf(65537), n).toByteArray()
    val ct = ByteArray(128); val u = if (c.size > 128) c.copyOfRange(c.size-128, c.size) else c
    u.copyInto(ct, 128 - u.size)
    val got = SabProtocol.extractAesKey(SabProtocol.rsaRawDecrypt(kp.private as RSAPrivateKey, ct)!!)
    assertArrayEquals(key, got)
    val v = SabProtocol.validationFrame(got!!)
    assertArrayEquals(byteArrayOf(3, 0x40, 1), SabProtocol.aesEcbDecrypt(key, v.copyOfRange(2, v.size)))
    val resp = byteArrayOf(0,0) + SabProtocol.aesEcbEncrypt(key, byteArrayOf(1, 7, 0, 0, 0))
    assertEquals(7, SabProtocol.parseValidationResponse(resp, got)!!.counter)
    val stale = r.nextBytes(16)
    assertNull(SabProtocol.parseValidationResponse(resp, stale))
  }
  @Test fun handshakeAgainstFakeBike() { repeat(50) { handshake(it) } }
  @Test fun neverSendsFirmwareCommand() {
    assertNotEquals(Protocol.COMMAND_FIRMWARE_UPDATE.toByte(), Protocol.REPLAY_FRAME[0])
    assertTrue(SabProtocol.assignmentFrames(1).all { (it.bytes[0].toInt() and 255) in 1..3 })
  }
}
