package io.pigkin.localmodel.engine.litert

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatServerAuthTest {
  @Test
  fun `a matching bearer matches`() {
    assertTrue(bearerMatches("key", "key"))
  }

  @Test
  fun `a different bearer does not match`() {
    assertFalse(bearerMatches("key", "other"))
  }

  @Test
  fun `a missing bearer does not match`() {
    assertFalse(bearerMatches(null, "key"))
  }

  @Test
  fun `an empty bearer matches an empty key`() {
    assertTrue(bearerMatches("", ""))
  }

  @Test
  fun `bearers of different lengths do not match`() {
    assertFalse(bearerMatches("key", "key-longer"))
    assertFalse(bearerMatches("key-longer", "key"))
  }
}
