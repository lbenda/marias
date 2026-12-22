import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";
const root = fileURLToPath(new URL("../", import.meta.url));
if (!process.env.npm_execpath) throw Error("Run npm run init");
for (const args of [
  ["ci", "--no-audit"],
  ["--prefix", "ui/web", "ci", "--no-audit"],
  ["run", "verify"],
]) {
  execFileSync(process.execPath, [process.env.npm_execpath, ...args], {
    cwd: root,
    stdio: "inherit",
  });
}
