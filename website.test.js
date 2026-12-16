const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const vm = require("node:vm");

test("kifaf_couture_atelier.html has valid structure, live-state sentinel, and valid inline JS", () => {
  const html = fs.readFileSync("./app/src/main/assets/kifaf_couture_atelier.html", "utf8");
  assert.ok(html.includes("<!DOCTYPE html>"), "Missing DOCTYPE in atelier HTML");
  assert.ok(html.includes("<!-- __KIFAF_LIVE_STATE__ -->"), "Missing live state sentinel");
  assert.ok(html.includes("</html>"), "Missing closing </html> tag");

  const scriptRegex = /<script(?![^>]*\bsrc=)[^>]*>([\s\S]*?)<\/script>/gi;
  let match;
  let scriptCount = 0;
  while ((match = scriptRegex.exec(html)) !== null) {
    scriptCount++;
    const code = match[1].trim();
    if (code.length > 0) {
      assert.doesNotThrow(() => new vm.Script(code), `Syntax error in atelier inline script #${scriptCount}`);
    }
  }
  assert.ok(scriptCount >= 1, "Expected at least one inline script in kifaf_couture_atelier.html");
});

test("SuperAdminWebExporter.kt website template has required DOM controls, XSS-safe rendering, and valid JS", () => {
  const kt = fs.readFileSync("./app/src/main/java/com/example/cloud/SuperAdminWebExporter.kt", "utf8");
  const startMarker = 'return """<!DOCTYPE html>';
  const endMarker = '</html>"""';
  const startIdx = kt.indexOf(startMarker);
  const endIdx = kt.indexOf(endMarker, startIdx);
  assert.ok(startIdx !== -1 && endIdx !== -1, "Could not locate HTML template in SuperAdminWebExporter.kt");

  let html = kt.slice(startIdx + 'return """'.length, endIdx + "</html>".length);
  html = html
    .replaceAll("${'$'}", "$")
    .replaceAll("$SUPER_ADMIN_EMAIL", "mubachuballa@gmail.com")
    .replaceAll("$DEFAULT_KIFAF_COMPANY_CODE", "KIFAF-2026")
    .replaceAll("$projectId", "gen-lang-client-0818289865")
    .replaceAll("$authDomain", "gen-lang-client-0818289865.firebaseapp.com")
    .replaceAll("$databaseId", "test-db-id")
    .replaceAll("$apiKey", "test-api-key");

  assert.ok(html.startsWith("<!DOCTYPE html>"));
  assert.ok(html.includes("mubachuballa@gmail.com"));
  assert.ok(!html.includes("tr.innerHTML"), "Must use safe DOM textContent rather than tr.innerHTML");

  const requiredIds = [
    "loginBtn",
    "logoutBtn",
    "statusMsg",
    "lockedView",
    "adminView",
    "stTotal",
    "stActive",
    "stTrial",
    "stSuspended",
    "fName",
    "fNameAr",
    "fCode",
    "fEmail",
    "fPhone",
    "fTrn",
    "fAddr",
    "fPlan",
    "fWebhook",
    "createBtn",
    "companyRows",
  ];
  for (const id of requiredIds) {
    assert.ok(html.includes(`id="${id}"`), `Missing element id="${id}" in Super Admin website`);
  }

  const modMatch = /<script type="module">([\s\S]*?)<\/script>/i.exec(html);
  assert.ok(modMatch, "Missing module script in Super Admin website");
  const scriptWithoutImports = modMatch[1].replace(/^\s*import\s+.*?;\s*$/gm, "");
  assert.doesNotThrow(
    () => new vm.Script(scriptWithoutImports),
    "JavaScript syntax error in Super Admin website module script"
  );
});
