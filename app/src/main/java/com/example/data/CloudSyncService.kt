package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class CloudSyncService {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    // Google Apps Script Web Apps handle text/plain cleanly without CORS/content-type issues
    private val textPlainMediaType = "text/plain; charset=utf-8".toMediaType()

    private fun validateWebhookUrl(rawUrl: String): String {
        val url = rawUrl.trim()
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "Invalid Google Sheets Webhook URL"
        }
        require(!url.contains("docs.google.com/spreadsheets", ignoreCase = true)) {
            "Paste the Apps Script Web App URL (script.google.com/.../exec), not the Spreadsheet link"
        }
        return url
    }

    private fun extractHtmlErrorMessage(finalUrl: String, body: String): String {
        if (finalUrl.contains("accounts.google.com", ignoreCase = true) ||
            body.contains("ServiceLogin", ignoreCase = true) ||
            body.contains("Sign in", ignoreCase = true)
        ) {
            return "Apps Script requires public access — redeploy Web App with 'Who has access: Anyone'"
        }
        val exceptionMatch = Regex("Exception:[^<\\n]{3,160}").find(body)?.value?.trim()
        if (!exceptionMatch.isNullOrBlank()) {
            return "Apps Script error: $exceptionMatch"
        }
        val titleMatch = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(body)?.groupValues?.getOrNull(1)?.replace(Regex("\\s+"), " ")?.trim()
        return if (!titleMatch.isNullOrBlank()) {
            "Apps Script returned HTML ($titleMatch) — check Web App deployment"
        } else {
            "Apps Script returned HTML instead of JSON — check Web App URL & 'Anyone' access"
        }
    }

    private fun validateScriptJsonError(raw: String) {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return
        val obj = runCatching { JSONObject(trimmed) }.getOrNull() ?: return
        val okFlag = if (obj.has("ok")) obj.optBoolean("ok", true) else true
        val successFlag = if (obj.has("success")) obj.optBoolean("success", true) else true
        val statusStr = obj.optString("status").trim().lowercase()
        val errMsg = obj.optString("error").trim()
            .ifBlank { obj.optString("message").takeIf { statusStr == "error" || !okFlag || !successFlag }.orEmpty().trim() }
        if (!okFlag || !successFlag || statusStr == "error" || errMsg.isNotEmpty()) {
            throw IllegalStateException(errMsg.ifBlank { "Google Apps Script reported an error" })
        }
    }

    suspend fun postPayload(webhookUrl: String, payload: JSONObject): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = validateWebhookUrl(webhookUrl)
                val body = payload.toString().toRequestBody(textPlainMediaType)
                val req = Request.Builder()
                    .url(url)
                    .post(body)
                    .header("Accept", "application/json, text/plain, */*")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val finalUrl = resp.request.url.toString()
                    val raw = resp.body?.string().orEmpty().trim()
                    if (!resp.isSuccessful && resp.code !in 300..399) {
                        throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                    }
                    if (finalUrl.contains("accounts.google.com", ignoreCase = true) ||
                        raw.startsWith("<!DOCTYPE", ignoreCase = true) ||
                        raw.startsWith("<html", ignoreCase = true)
                    ) {
                        throw IllegalStateException(extractHtmlErrorMessage(finalUrl, raw))
                    }
                    validateScriptJsonError(raw)
                }
            }
        }

    suspend fun fetchRows(webhookUrl: String): Result<List<JSONObject>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = validateWebhookUrl(webhookUrl)
                val req = Request.Builder()
                    .url(url)
                    .get()
                    .header("Accept", "application/json, text/plain, */*")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val finalUrl = resp.request.url.toString()
                    val raw = resp.body?.string().orEmpty().trim()
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}: ${resp.message}")
                    }
                    if (finalUrl.contains("accounts.google.com", ignoreCase = true) ||
                        raw.startsWith("<!DOCTYPE", ignoreCase = true) ||
                        raw.startsWith("<html", ignoreCase = true)
                    ) {
                        throw IllegalStateException(extractHtmlErrorMessage(finalUrl, raw))
                    }
                    if (raw.isEmpty()) return@runCatching emptyList()
                    val arr: JSONArray = when {
                        raw.startsWith("[") -> JSONArray(raw)
                        raw.startsWith("{") -> {
                            validateScriptJsonError(raw)
                            val obj = JSONObject(raw)
                            obj.optJSONArray("orders")
                                ?: obj.optJSONArray("rows")
                                ?: obj.optJSONArray("data")
                                ?: obj.optJSONArray("items")
                                ?: obj.optJSONArray("records")
                                ?: JSONArray()
                        }
                        else -> throw IllegalStateException("Unexpected cloud response format")
                    }
                    buildList {
                        for (i in 0 until arr.length()) {
                            arr.optJSONObject(i)?.let { add(it) }
                        }
                    }
                }
            }
        }

    suspend fun testConnection(webhookUrl: String): Result<Int> =
        fetchRows(webhookUrl).map { it.size }

    companion object {
        const val GOOGLE_APPS_SCRIPT_TEMPLATE = """// KIFAF COUTURE ATELIER — Google Sheets Two-Way Sync Script
// 1. Open your Google Sheet -> Extensions -> Apps Script
// 2. Paste this code into Code.gs and Save
// 3. Click Deploy -> New deployment -> Web app
//    - Execute as: Me
//    - Who has access: Anyone
// 4. Copy the Web App URL (ending in /exec) into KIFAF Settings

const SHEET_NAME = 'KIFAF_Sync_Data';
const HEADERS = ['RefKey', 'Type', 'UpdatedAt', 'CustomerOrTitle', 'Mobile', 'Status', 'Total', 'PayloadJSON'];

function getSyncSheet_() {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  let sh = ss.getSheetByName(SHEET_NAME);
  if (!sh) {
    sh = ss.insertSheet(SHEET_NAME);
    sh.appendRow(HEADERS);
    sh.setFrozenRows(1);
  } else if (sh.getLastRow() === 0) {
    sh.appendRow(HEADERS);
    sh.setFrozenRows(1);
  }
  return sh;
}

function jsonOut_(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function normKey_(v) {
  return String(v || '').replace(/^#/, '').trim().toUpperCase();
}

function doGet() {
  try {
    const sh = getSyncSheet_();
    const values = sh.getDataRange().getValues();
    if (values.length <= 1) return jsonOut_([]);
    const out = [];
    for (let i = 1; i < values.length; i++) {
      const row = values[i];
      const rawJson = String(row[7] || '').trim();
      if (!rawJson) continue;
      try {
        const obj = JSON.parse(rawJson);
        // Allow manual Status edits directly in Google Sheets column F
        const sheetStatus = String(row[5] || '').trim();
        if (sheetStatus && (obj.type === 'BESPOKE_ORDER' || obj.invoiceNo)) {
          obj.status = sheetStatus;
        }
        out.push(obj);
      } catch (_) {}
    }
    return jsonOut_(out.reverse()); // Newest first
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err && err.message ? err.message : err) });
  }
}

function doPost(e) {
  const lock = LockService.getScriptLock();
  try {
    lock.waitLock(15000);
    const raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    const data = JSON.parse(raw);
    const type = String(data.type || '').trim().toUpperCase();
    if (!type || type === 'PING') return jsonOut_({ ok: true });

    const sh = getSyncSheet_();
    const nowIso = new Date().toISOString();
    const refId = normKey_(data.invoiceNo || data.receiptNo || data.billId || data.expenseId || data.id);

    // Build readable columns
    const label = data.customerName || data.title || data.staffName || data.senderName || '';
    const mobile = data.mobile || data.phone || '';
    const status = data.status || '';
    const total = data.grossTotal || data.amount || data.totalAmount || '';

    const values = sh.getDataRange().getValues();

    // Update existing Bespoke Order / POS Sale / Expense row in-place by RefKey + primary Type
    const primaryType = (type === 'STATUS_UPDATE' || type === 'DELIVERY_SETTLED' || type === 'ORDER_REFUNDED')
      ? 'BESPOKE_ORDER'
      : (type === 'POS_REFUNDED' ? 'POS_SALE' : type);

    if (refId && (primaryType === 'BESPOKE_ORDER' || primaryType === 'POS_SALE' || primaryType === 'EXPENSE')) {
      for (let i = 1; i < values.length; i++) {
        if (normKey_(values[i][0]) === refId && String(values[i][1]).toUpperCase() === primaryType) {
          let merged = data;
          if (type !== primaryType) {
            try {
              const prev = JSON.parse(String(values[i][7] || '{}'));
              merged = Object.assign({}, prev, data, { type: primaryType });
            } catch (_) {}
          }
          const jsonStr = JSON.stringify(merged);
          if (jsonStr.length > 49500) {
            return jsonOut_({ ok: false, error: 'Payload exceeds 50,000 char cell limit' });
          }
          sh.getRange(i + 1, 1, 1, 8).setValues([[
            refId,
            primaryType,
            nowIso,
            merged.customerName || merged.title || label,
            merged.mobile || mobile,
            merged.status || status,
            merged.grossTotal || merged.amount || total,
            jsonStr
          ]]);
          return jsonOut_({ ok: true, updated: true });
        }
      }
    }

    // If deleted, remove primary row if present and keep a BILL_DELETED / EXPENSE_DELETED tombstone
    if ((type === 'BILL_DELETED' || type === 'EXPENSE_DELETED') && refId) {
      for (let i = values.length - 1; i >= 1; i--) {
        const rowType = String(values[i][1]).toUpperCase();
        if (normKey_(values[i][0]) === refId && (rowType === 'BESPOKE_ORDER' || rowType === 'POS_SALE' || rowType === 'EXPENSE')) {
          sh.deleteRow(i + 1);
        }
      }
    }

    const payloadStr = JSON.stringify(data);
    if (payloadStr.length > 49500) {
      return jsonOut_({ ok: false, error: 'Payload exceeds 50,000 char cell limit' });
    }
    sh.appendRow([refId || (type + '_' + Date.now()), type, nowIso, label, mobile, status, total, payloadStr]);
    return jsonOut_({ ok: true });
  } catch (err) {
    return jsonOut_({ ok: false, error: String(err && err.message ? err.message : err) });
  } finally {
    try { lock.releaseLock(); } catch (_) {}
  }
}"""
    }
}
