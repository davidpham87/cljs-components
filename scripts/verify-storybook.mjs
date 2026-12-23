import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { chromium } from "playwright";

const rootDir = path.resolve("target/storybook-static");

const mimeTypes = {
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".mjs": "application/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".woff2": "font/woff2",
};

function safePath(base, urlPath) {
  const clean = (urlPath || "/").split("?")[0];
  const rel = clean === "/" ? "index.html" : clean.replace(/^\/+/, "");
  const full = path.resolve(base, rel);
  return full === base || full.startsWith(base + path.sep) ? full : null;
}

function startServer() {
  return new Promise((resolve, reject) => {
    const server = http.createServer((req, res) => {
      if ((req.url || "/").split("?")[0] === "/favicon.ico") {
        res.writeHead(204).end();
        return;
      }
      const full = safePath(rootDir, req.url || "/");
      if (!full) {
        res.writeHead(403).end("Forbidden");
        return;
      }
      fs.readFile(full, (err, data) => {
        if (err) {
          console.error(`404: ${req.url}`);
          res.writeHead(404).end("Not found");
          return;
        }
        const ext = path.extname(full);
        res.writeHead(200, {
          "Content-Type": mimeTypes[ext] || "application/octet-stream",
        });
        res.end(data);
      });
    });
    server.on("error", reject);
    server.listen(0, "127.0.0.1", () => {
      const addr = server.address();
      resolve({ server, url: `http://127.0.0.1:${addr.port}` });
    });
  });
}

function resolveExecutable() {
  const envExe = process.env.PLAYWRIGHT_CHROMIUM_EXECUTABLE_PATH;
  if (envExe && fs.existsSync(envExe)) return envExe;
  const defaultExe = chromium.executablePath();
  if (defaultExe && fs.existsSync(defaultExe)) return defaultExe;
  if (fs.existsSync("/usr/bin/google-chrome")) return "/usr/bin/google-chrome";
  return undefined;
}

async function run() {
  const { server, url } = await startServer();
  const executablePath = resolveExecutable();
  const browser = await chromium.launch({
    headless: true,
    ...(executablePath ? { executablePath } : {}),
  });
  const errors = [];
  try {
    const page = await browser.newPage();
    page.on("pageerror", (e) => errors.push(`pageerror: ${e.message}`));
    page.on("console", (msg) => {
      if (msg.type() === "error") errors.push(`console.error: ${msg.text()}`);
    });
    const checks = [
      { id: "foundation-theme-skins--skin-comparison", sel: '[data-slot="root"]', min: 3 },
      { id: "foundation-theme-skins--all-palettes-grid", sel: "article", min: 12 },
      { id: "foundation-theme-skins--custom-skin-registration", sel: '[data-slot="root"]', min: 1 },
      { id: "actions-buttons--buttons-and-badges", sel: "button", min: 4 },
      { id: "actions-buttons--actions-skin-parity", sel: "button", min: 3 },
      { id: "inputs-text-inputs--skin-parity-comparison", sel: '[data-slot="root"]', min: 3 },
      { id: "inputs-text-inputs--text-field-all-types", sel: "input", min: 3 },
      { id: "inputs-code-editor--code-input-edn", sel: '[data-slot="root"]', min: 1 },
      { id: "inputs-code-editor--code-input-diagnostics", sel: '[data-slot="diagnostics"]', min: 1 },
      { id: "inputs-form-controls--select-and-form", sel: "select", min: 1 },
      { id: "inputs-form-controls--controls-skin-parity", sel: 'input[type="range"]', min: 3 },
      { id: "inputs-state-sync-demo--state-sync-demo", sel: "#sb-sync-rf-input", min: 1 },
      { id: "inputs-state-sync-demo--async-buffer-demo", sel: "button", min: 2 },
      { id: "navigation-tabs-nav-tabs--tabs-and-nav-tabs", sel: '[role="tab"][aria-selected="true"]', min: 1 },
      { id: "navigation-tabs-nav-tabs--tabs-skin-parity", sel: '[role="tablist"]', min: 3 },
      { id: "navigation-sidebar--sidebar", sel: "nav", min: 1 },
      { id: "navigation-top-bar-drawer--top-bar-and-drawer", sel: 'header[data-slot="root"]', min: 1 },
      { id: "layout-containers-headers--layout-primitives", sel: '[data-slot="grid"]', min: 1 },
      { id: "layout-split-view--split-view", sel: '[data-slot="pane"]', min: 2 },
      { id: "layout-fullscreen-overlay--fullscreen-overlay", sel: '[data-stage-mode="normal"]', min: 1 },
      { id: "overlays-modal-dialog--modal-dialog", sel: 'dialog[data-slot="dialog"]', min: 1, state: "attached" },
      { id: "feedback-alerts-progress--feedback-skin-parity", sel: '[data-slot="root"]', min: 9 },
      { id: "data-display-cards-table--cards-and-collapsible", sel: '[data-slot="root"]', min: 2 },
      { id: "data-display-cards-table--sortable-table", sel: 'th[aria-sort="ascending"]', min: 1 },
      { id: "data-display-code-edn-inspector--data-display-and-code", sel: '[data-token="keyword"]', min: 1 },
      { id: "data-display-code-edn-inspector--edn-inspector-types", sel: '[data-slot="root"]', min: 1 },
      { id: "workbench-live-playground--dogfood-workbench", sel: '[data-token="keyword"]', min: 1 },
    ];
    for (const c of checks) {
      const storyUrl = `${url}/iframe.html?id=${c.id}&viewMode=story`;
      await page.goto(storyUrl, { waitUntil: "domcontentloaded" });
      await page.waitForSelector(c.sel, {
        timeout: 15000,
        ...(c.state ? { state: c.state } : {}),
      });
      const count = await page.locator(c.sel).count();
      const text = (await page.locator("body").innerText()).trim();
      console.log(`Story ${c.id}: ${count} ${c.sel} nodes, ${text.length} chars`);
      if (count < c.min) {
        throw new Error(`Unexpected render for ${c.id}: count=${count}`);
      }
    }
    if (errors.length > 0) {
      console.error(errors.join("\n"));
      process.exitCode = 1;
    }
  } finally {
    await browser.close();
    await new Promise((res) => server.close(res));
  }
}

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
