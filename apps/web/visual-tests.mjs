// Compares each story with its baseline. With `--update`, writes the baselines instead.
// Vitest runs here and only the browser runs in Docker, so every machine renders the same images.
import { execFileSync, spawn } from "node:child_process";
import { randomUUID } from "node:crypto";
import { once } from "node:events";
import { globSync, readFileSync, rmSync } from "node:fs";
import { createRequire } from "node:module";
import { basename, dirname, join } from "node:path";
import { createInterface } from "node:readline";
import { startVitest } from "vitest/node";

const update = process.argv.includes("--update");

process.chdir(import.meta.dirname);
const browser = await startBrowser();
try {
  // vite.config.ts adds the project `visual` when this is set.
  process.env.VISUAL_TESTS_BROWSER = browser.url;
  const vitest = await startVitest([], {
    project: ["visual"],
    run: true,
    // Without `none`, a missing baseline would be written and pass the next local run.
    update: update ? "all" : "none",
  });
  // A file that fails to load reports no stories, so all its baselines would look unused.
  if (!process.exitCode) handleUnusedBaselines(vitest);
} finally {
  await browser.stop();
}

/** Starts Playwright's server in a container that never outlives this process. */
async function startBrowser() {
  // Client and server need the same version, so the container runs the installed Playwright.
  const playwright = createRequire(import.meta.url).resolve("playwright/package.json");
  const core = createRequire(playwright).resolve("playwright-core/package.json");
  const { version } = JSON.parse(readFileSync(core, "utf8"));

  const id = randomUUID();
  const name = `poligent-visual-tests-${id}`;
  const container = spawn(
    "docker",
    [
      ...["run", "--rm", "--init", "--interactive", "--name", name],
      // The arm64 image renders differently, so Macs run this one too.
      ...["--platform", "linux/amd64"],
      ...["--publish", "127.0.0.1::3000"],
      ...["--volume", `${dirname(core)}:/playwright:ro`],
      ...["--user", "pwuser"],
      `mcr.microsoft.com/playwright:v${version}-noble`,
      // The server exits when its stdin closes, which also happens when this process is killed.
      // Node only notices that while something reads stdin.
      ...["node", "--import", "data:text/javascript,process.stdin.resume()"],
      ...["/playwright/cli.js", "run-server", "--host", "0.0.0.0", "--port", "3000"],
      // Other programs on this machine can't guess the path.
      ...["--path", `/${id}`],
    ],
    { stdio: ["pipe", "pipe", "inherit"] },
  );
  // Rejects when there is no docker command.
  const exited = once(container, "close").catch(() => {});

  for await (const line of createInterface({ input: container.stdout })) {
    if (!line.startsWith("Listening on")) continue;
    const address = execFileSync("docker", ["port", name, "3000"], { encoding: "utf8" }).trim();
    return {
      url: `ws://${address}/${id}`,
      stop: () => {
        container.stdin.end();
        return exited;
      },
    };
  }
  await exited;
  console.error("Visual tests need Docker for their browser. Check that Docker is running.");
  process.exit(1);
}

/** Baselines without a story fail the run. An update deletes them. */
function handleUnusedBaselines(vitest) {
  const used = new Set(
    vitest.state.getTestModules().flatMap(({ moduleId, children }) =>
      [...children.allTests()].map((test) => {
        // Vitest turns the `--` of a story ID into `-`.
        const file = `${test.meta().storyId.replaceAll("--", "-")}.png`;
        return join(dirname(moduleId), "__screenshots__", basename(moduleId), file);
      }),
    ),
  );
  const unused = globSync(join(import.meta.dirname, "src/**/__screenshots__/**/*.png")).filter(
    (file) => !used.has(file),
  );
  if (unused.length === 0) return;

  if (update) {
    for (const file of unused) rmSync(file);
    console.log(`Deleted baselines without a story:\n${unused.join("\n")}`);
  } else {
    console.error(`Baselines without a story:\n${unused.join("\n")}`);
    process.exitCode = 1;
  }
}
