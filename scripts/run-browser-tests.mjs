import fs from "node:fs";
import http from "node:http";
import path from "node:path";
import { chromium } from "playwright";

const rootDir = path.resolve("target/browser-test");
const cssDir = path.resolve("public/css");

const mimeTypes = {
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".map": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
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
      const url = req.url || "/";
      if (url.split("?")[0] === "/favicon.ico") {
        res.writeHead(204).end();
        return;
      }
      const primary = safePath(rootDir, url);
      const fallback = url.startsWith("/css/")
        ? safePath(cssDir, url.slice(4))
        : null;
      const full =
        primary && fs.existsSync(primary)
          ? primary
          : fallback;
      if (!full) {
        console.error(`404: ${url}`);
        res.writeHead(404).end("Not found");
        return;
      }
      fs.readFile(full, (err, data) => {
        if (err) {
          console.error(`404: ${url}`);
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

function parseFilterArg() {
  const idx = process.argv.indexOf("--ns");
  return idx >= 0 && process.argv[idx + 1] ? process.argv[idx + 1] : null;
}

function parseSummary(text) {
  const shadowMatch = text.match(
    /(\d+)\s+tests?\s*·\s*(\d+)\s+passed\s*·\s*(\d+)\s+failed\s*·\s*(\d+)\s+assertions?/i,
  );
  if (shadowMatch) {
    return {
      tests: Number(shadowMatch[1]),
      assertions: Number(shadowMatch[4]),
      failures: Number(shadowMatch[3]),
      errors: 0,
    };
  }
  const ranMatch = text.match(
    /Ran\s+(\d+)\s+tests?\s+containing\s+(\d+)\s+assertions?/i,
  );
  const failMatch = text.match(/(\d+)\s+failures?,\s*(\d+)\s+errors?/i);
  if (!ranMatch || !failMatch) return null;
  return {
    tests: Number(ranMatch[1]),
    assertions: Number(ranMatch[2]),
    failures: Number(failMatch[1]),
    errors: Number(failMatch[2]),
  };
}

async function run() {
  const filter = parseFilterArg();
  const { server, url } = await startServer();
  const executablePath = resolveExecutable();
  const browser = await chromium.launch({
    headless: true,
    ...(executablePath ? { executablePath } : {}),
  });
  const errors = [];
  const logs = [];
  try {
    const page = await browser.newPage();
    page.on("pageerror", (e) => errors.push(`pageerror: ${e.message}`));
    page.on("console", (msg) => {
      logs.push(msg.text());
      if (msg.type() === "error") errors.push(`console.error: ${msg.text()}`);
    });
    const target = filter
      ? `${url}/?filter=${encodeURIComponent(filter)}`
      : `${url}/`;
    await page.goto(target, { waitUntil: "domcontentloaded" });
    await page.waitForFunction(
      () => {
        const txt = document.body.innerText || "";
        return (
          (/last run\s+\d+/i.test(txt) &&
            /\d+\s+tests?\s*·\s*\d+\s+passed/i.test(txt)) ||
          /Ran\s+\d+\s+tests?/i.test(txt)
        );
      },
      { timeout: 15000 },
    );
    const bodyText = await page.evaluate(() => document.body.innerText);
    const summary = parseSummary(bodyText) || parseSummary(logs.join("\n"));
    if (!summary) {
      throw new Error(`Could not parse test summary:\n${bodyText}`);
    }
    console.log(
      `Browser tests: ${summary.tests} tests, ${summary.assertions} assertions, ` +
        `${summary.failures} failures, ${summary.errors} errors`,
    );
    if (errors.length > 0) {
      console.error(errors.join("\n"));
      process.exitCode = 1;
    }
    if (summary.tests === 0 || summary.failures > 0 || summary.errors > 0) {
      console.error(bodyText);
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
