package com.example

import com.example.data.CloudSyncService
import com.example.data.DEFAULT_WEBHOOK_URL
import com.example.data.OrderStatus
import org.junit.Assert.*
import org.junit.Test

/**
 * Local unit tests executing on the host JVM.
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun defaultWebhookUrl_isAppsScriptExec() {
    assertTrue(DEFAULT_WEBHOOK_URL.startsWith("https://script.google.com/macros/s/"))
    assertTrue(DEFAULT_WEBHOOK_URL.endsWith("/exec"))
  }

  @Test
  fun appsScriptTemplate_containsHandlers() {
    val script = CloudSyncService.GOOGLE_APPS_SCRIPT_TEMPLATE
    assertTrue(script.contains("function doGet()"))
    assertTrue(script.contains("function doPost(e)"))
    assertTrue(script.contains("LockService.getScriptLock()"))
  }

  @Test
  fun orderStatusRank_progressesMonotonically() {
    assertTrue(OrderStatus.rank(OrderStatus.IN_CUTTING) < OrderStatus.rank(OrderStatus.IN_STITCHING))
    assertTrue(OrderStatus.rank(OrderStatus.IN_STITCHING) < OrderStatus.rank(OrderStatus.READY_FOR_DISPATCH))
    assertTrue(OrderStatus.rank(OrderStatus.READY_FOR_DISPATCH) < OrderStatus.rank(OrderStatus.DELIVERED))
    assertTrue(OrderStatus.rank(OrderStatus.DELIVERED) < OrderStatus.rank(OrderStatus.REFUNDED))
  }
}
