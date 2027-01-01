package com.bimob.app.core.nativebridge

import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class RenderGeometryBufferDecodeTest {
 private fun buffer(magic:String,version:Int,wallRecord:FloatArray):ByteArray {
  val id="branch".toByteArray(Charsets.UTF_8)
  val b=ByteBuffer.allocate(32+wallRecord.size*4+4+id.size).order(ByteOrder.LITTLE_ENDIAN)
  b.put(magic.toByteArray(Charsets.US_ASCII));b.putInt(version);b.putLong(9L)
  b.putInt(1);b.putInt(0);b.putInt(0);b.putInt(0)
  wallRecord.forEach { b.putFloat(it) };b.putInt(id.size);b.put(id)
  return b.array()
 }
 @Test fun decodesBgr2AxisSeparatelyFromRenderedWallPayload(){
  val raw=floatArrayOf(1f,2f,3f,4f,5f,6f,7f,8f,0f,2.7f,10f,11f,12f,13f)
  val decoded=RenderGeometryBuffer.decode(buffer("BGR2",2,raw))
  assertEquals(2,decoded.formatVersion);assertEquals(9L,decoded.revision)
  assertArrayEquals(raw.copyOfRange(0,10),decoded.walls,0f)
  assertArrayEquals(floatArrayOf(10f,11f,12f,13f),decoded.wallAxes,0f)
 }
 @Test fun legacyBgr1StillDecodesWithNoExplicitAxes(){
  val raw=floatArrayOf(1f,2f,3f,4f,5f,6f,7f,8f,0f,2.7f)
  val decoded=RenderGeometryBuffer.decode(buffer("BGR1",1,raw))
  assertEquals(1,decoded.formatVersion);assertArrayEquals(raw,decoded.walls,0f)
  assertEquals(0,decoded.wallAxes.size)
 }
}
