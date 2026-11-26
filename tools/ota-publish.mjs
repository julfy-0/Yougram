#!/usr/bin/env node
/**
 * Публикация сборки Yougram в OTA через GitHub Releases (julfy-0/Yougram). Нужны Node 18+ и GitHub CLI (`gh auth login`).
 *
 *   node tools/ota-publish.mjs <app.apk> [--notes файл|"текст"] [--banner banner.png]
 *                              [--rollout 1..100] [--manifest-only] [--repo owner/repo] [--dry-run]
 *
 * Версию, versionCode и пакет берёт из самого APK (aapt2 из Android SDK), канал — из суффикса версии:
 * «1.4.4-b2» → бета №2, «1.4.4-r» или «1.4.4» → релиз.
 *
 * Что появится на GitHub (тег = v<версия>-r / v<версия>-b<N>):
 *   релиз:  Yougram-v1.4.4-r.apk  + Update-v1.4.4-r.json
 *   бета:   Yougram-v1.4.4-b2.apk + Update-v1.4.4-b2.json   (помечается как pre-release)
 * Порядок: APK и баннер → Update-*.json последним, чтобы клиенты не видели недозагруженную сборку.
 *
 * --manifest-only: не заливать APK заново (например, поменять rollout или заметки): обновляется только Update-*.json.
 */
import { createHash } from "node:crypto";
import { createReadStream, existsSync, readFileSync, readdirSync, statSync, writeFileSync, mkdtempSync } from "node:fs";
import { execFileSync } from "node:child_process";
import { tmpdir } from "node:os";
import { copyFileSync, mkdirSync } from "node:fs";
import { extname, join, resolve } from "node:path";

const PACKAGE = "app.yougram";
const DEFAULT_REPO = "julfy-0/Yougram";
const win = process.platform === "win32";

function parseArgs(argv) {
  const o = { repo: DEFAULT_REPO, rollout: 100, manifestOnly: false, dryRun: false };
  const rest = [];
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    const next = () => argv[++i] ?? die(`после ${a} нужно значение`);
    if (a === "--notes") o.notes = next();
    else if (a === "--banner") o.banner = next();
    else if (a === "--rollout") o.rollout = parseInt(next(), 10);
    else if (a === "--repo") o.repo = next();
    else if (a === "--manifest-only") o.manifestOnly = true;
    else if (a === "--dry-run") o.dryRun = true;
    else if (a.startsWith("--")) die(`неизвестный флаг ${a}`);
    else rest.push(a);
  }
  o.apk = rest[0];
  return o;
}

function die(msg) {
  console.error(`ota-publish: ${msg}`);
  process.exit(1);
}

function findAapt2() {
  const roots = new Set([process.env.ANDROID_HOME, process.env.ANDROID_SDK_ROOT].filter(Boolean));
  try {
    const lp = readFileSync(resolve("local.properties"), "utf8");
    const m = lp.match(/^sdk\.dir=(.+)$/m);
    if (m) roots.add(m[1].trim().replace(/\\:/g, ":").replace(/\\\\/g, "\\"));
  } catch {}
  const exe = win ? "aapt2.exe" : "aapt2";
  for (const root of roots) {
    const bt = join(root, "build-tools");
    if (!existsSync(bt)) continue;
    const versions = readdirSync(bt).sort((a, b) => b.localeCompare(a, undefined, { numeric: true }));
    for (const v of versions) {
      const p = join(bt, v, exe);
      if (existsSync(p)) return p;
    }
  }
  return exe; // вдруг лежит в PATH
}

function readBadging(apk) {
  let out;
  try {
    out = execFileSync(findAapt2(), ["dump", "badging", apk], { encoding: "utf8", maxBuffer: 64 * 1024 * 1024 });
  } catch {
    die("не удалось запустить aapt2 (Android SDK → build-tools). Задайте ANDROID_HOME или sdk.dir в local.properties.");
  }
  const m = out.match(/package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'/);
  if (!m) die("в выводе aapt2 нет информации о пакете — это точно APK?");
  return { pkg: m[1], versionCode: parseInt(m[2], 10), versionName: m[3] };
}

async function sha256(file) {
  const h = createHash("sha256");
  for await (const chunk of createReadStream(file)) h.update(chunk);
  return h.digest("hex");
}

function gh(args, { allowFail = false } = {}) {
  try {
    return execFileSync("gh", args, { encoding: "utf8", stdio: ["ignore", "pipe", "inherit"], shell: win });
  } catch (e) {
    if (allowFail) return null;
    die("не удалось выполнить gh " + args.slice(0, 2).join(" ") + " (установлен ли GitHub CLI и выполнен ли `gh auth login`?)");
  }
}

function notesFrom(arg) {
  if (!arg) return "";
  return (existsSync(arg) ? readFileSync(arg, "utf8") : arg).replace(/\r\n/g, "\n").trim();
}

const o = parseArgs(process.argv.slice(2));
if (!o.apk) die("укажите путь к APK:  node tools/ota-publish.mjs app-release.apk --notes notes.txt");
if (!existsSync(o.apk)) die(`файл не найден: ${o.apk}`);
if (!(o.rollout >= 1 && o.rollout <= 100)) die("--rollout: число от 1 до 100");

const { pkg, versionCode, versionName: fullName } = readBadging(o.apk);
if (pkg !== PACKAGE) die(`пакет ${pkg}, ожидается ${PACKAGE}`);

// «1.4.4-b2» → beta 2, «1.4.4-r» / «1.4.4» → release
const bm = fullName.match(/^(.*?)-b(\d+)$/);
const beta = bm ? parseInt(bm[2], 10) : 0;
const base = bm ? bm[1] : fullName.replace(/-r$/, "");
const channel = beta > 0 ? "beta" : "release";

const size = statSync(o.apk).size;
const hash = await sha256(o.apk);

const tag = beta > 0 ? `v${base}-b${beta}` : `v${base}-r`;

let bannerFile = null;
if (o.banner) {
  if (!existsSync(o.banner)) die(`баннер не найден: ${o.banner}`);
  bannerFile = o.banner;
}

const manifest = {
  versionName: base,
  versionCode,
  beta,
  notes: notesFrom(o.notes),
  size,
  sha256: hash,
  banner: Boolean(bannerFile),
  rollout: o.rollout,
  publishedAt: new Date().toISOString(),
};

console.log(`Канал: ${channel} · ${fullName} (код ${versionCode}) · ${(size / 1048576).toFixed(1)} МБ · rollout ${o.rollout}%`);
console.log(`Тег ${tag} в ${o.repo}`);
console.log(`sha256 ${hash}`);

// Файлы под теми именами, которые ждёт приложение.
const dir = mkdtempSync(join(tmpdir(), "ota-"));
const apkOut = join(dir, `Yougram-${tag}.apk`);
const jsonOut = join(dir, `Update-${tag}.json`);
copyFileSync(o.apk, apkOut);
writeFileSync(jsonOut, JSON.stringify(manifest, null, 2));
let bannerOut = null;
if (bannerFile) {
  bannerOut = join(dir, `Banner-${tag}${extname(bannerFile).toLowerCase() || ".png"}`);
  copyFileSync(bannerFile, bannerOut);
}

const exists = gh(["release", "view", tag, "--repo", o.repo], { allowFail: true }) !== null;
const files = o.manifestOnly ? [] : [apkOut];
if (bannerOut) files.push(bannerOut);
console.log(exists ? `Релиз ${tag} уже есть — дополняю файлы.` : `Создаю релиз ${tag}.`);
for (const f of [...files, jsonOut]) console.log(`→ ${f.split(/[\\/]/).pop()}`);

if (!o.dryRun) {
  if (!exists) {
    const create = ["release", "create", tag, "--repo", o.repo, "--title", `Yougram ${fullName}`,
      "--notes", manifest.notes || `Yougram ${fullName}`];
    if (beta > 0) create.push("--prerelease");
    create.push(...files);
    gh(create);
  } else if (files.length) {
    gh(["release", "upload", tag, "--repo", o.repo, "--clobber", ...files]);
  }
  gh(["release", "upload", tag, "--repo", o.repo, "--clobber", jsonOut]); // последним
}
console.log(o.dryRun ? "Готово (dry-run, ничего не записано)." : `Готово: ${fullName} опубликована в канале ${channel}.`);
