#!/usr/bin/env bun
import { publishRelease } from "../../Scripts/releases/aurora-publisher.ts";
import { createHash } from "node:crypto";
import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { resolve, join } from "node:path";

const root = resolve(import.meta.dir, "..");

function readPropertiesVersion(path: string): string {
    const content = readFileSync(path, "utf-8");
    const m = content.match(/^elytesia\.versionName\s*=\s*(\d+\.\d+\.\d+)/m);
    if (!m) throw new Error("No se pudo leer versionName en " + path);
    return m[1];
}

function sha256(filePath: string): string {
    const buffer = readFileSync(filePath);
    return createHash("sha256").update(buffer).digest("hex");
}

function runCmdSync(cmd: string[], cwd = root): { stdout: string; stderr: string; code: number } {
    const res = Bun.spawnSync(cmd, { cwd, stdout: "pipe", stderr: "pipe" });
    return {
        stdout: res.stdout.toString().trim(),
        stderr: res.stderr.toString().trim(),
        code: res.exitCode ?? 0,
    };
}

const appVersion = readPropertiesVersion(join(root, "gradle.properties"));
const appName = "Ely-Tesia";
const repository = "biglexj/Ely-Tesia";

/** Opciones admitidas por cada acción. Una opción no admitida es un error, nunca se ignora en silencio. */
const ACTION_OPTIONS: Record<string, string[]> = {
    dev: ["--plan"],
    build: ["--plan"],
    check: ["--plan"],
    test: ["--plan"],
    release: ["--plan"],
    publish: ["--plan", "--check", "--yes"],
};

const help = `Ely-Tesia: mise <dev|build|check|test|release|publish> [opciones]
  dev [desktop|android]  Ejecutar en desarrollo (Desktop :composeApp:run o Android :composeApp:installDebug).
  build    Compilar ejecutable de escritorio (:composeApp:packageExe) sin instalador.
  check    Verificar la compilación de escritorio y Android sin empaquetar artefactos.
  test     Ejecutar las pruebas de todos los destinos (:composeApp:allTests).
  release  Generar instalador oficial Inno Setup en release/ sin publicar.
  publish  Publicar la release ya construida en GitHub Releases (exige --yes).
  --plan   Mostrar los comandos o el plan sin ejecutar acciones ni escribir.
  --check  Para publish: verificar requisitos locales en modo de solo lectura.
  --yes    Para publish: confirmar de forma explicita la publicacion remota.

Ejemplos:
  mise dev
  mise dev android
  mise dev android --plan
  mise dev --plan
  mise build --plan
  mise check
  mise test
  mise release --plan
  mise publish --plan
  mise publish --check
  mise publish --yes
`;

/** Valida las opciones received. Devuelve el conjunto de opciones presentes. */
function parseOptions(action: string, args: string[]): Set<string> {
    const allowed = ACTION_OPTIONS[action];
    const present = new Set<string>();
    for (const arg of args) {
        if (!arg.startsWith("-")) {
            throw new Error(`Argumento no reconocido para '${action}': ${arg}`);
        }
        if (!allowed.includes(arg)) {
            throw new Error(
                `Opción no admitida para '${action}': ${arg}. Opciones válidas: ${allowed.join(", ")}.`,
            );
        }
        present.add(arg);
    }
    return present;
}

function describeGradle(tasks: string[]): string {
    return ["cmd", "/c", "gradlew.bat", ...tasks].join(" ");
}

async function handlePublish(args: string[]): Promise<number> {
    const options = parseOptions("publish", args);
    const isPlan = options.has("--plan");
    const isCheck = options.has("--check");
    const isConfirmed = options.has("--yes");

    console.log(`\n=== Publicación: ${appName} v${appVersion} ===`);
    console.log(`Repositorio : ${repository}`);
    console.log("Canal       : GitHub Releases");

    const plan = [
        `1. Compilar los artefactos (instalador Windows y APK firmado) y calcular sus SHA-256.`,
        `2. Actualizar la version centralizada en gradle.properties y en UpdateChecker.`,
        `3. Crear el commit de release, la etiqueta ${"v" + appVersion} y enviarlos a origin.`,
        `4. Crear la GitHub Release "${appName} ${appVersion}" con los artefactos y RELEASE_MESSAGE.md.`,
    ];

    if (isPlan) {
        console.log("\n[Plan de publicación]");
        plan.forEach((line) => console.log(line));
        console.log("\n(--plan completado: no se realizaron cambios ni consultas de red)");
        return 0;
    }

    if (isCheck) {
        console.log("\n[Comprobación de preparación (--check)]");
        let hasErrors = false;

        // 1. Git status
        const gitStatus = runCmdSync(["git", "status", "--porcelain"]);
        if (gitStatus.stdout) {
            console.warn("⚠️  Aviso: El repositorio tiene cambios locales sin confirmar.");
        } else {
            console.log("✅ Árbol Git limpio.");
        }

        // 2. Git tag
        const tagCheck = runCmdSync(["git", "tag", "-l", `v${appVersion}`]);
        if (tagCheck.stdout.includes(`v${appVersion}`)) {
            console.warn(`⚠️  El tag v${appVersion} ya existe localmente.`);
        } else {
            console.log(`✅ Tag v${appVersion} libre localmente.`);
        }

        // 3. Artefactos en release/
        const releaseDir = join(root, "release");
        let foundInstaller: string | null = null;
        if (existsSync(releaseDir)) {
            const files = readdirSync(releaseDir);
            foundInstaller = files.find((f) => f.startsWith("ElyTesia-Setup") && f.endsWith(".exe")) ?? null;
        }

        if (foundInstaller) {
            const fullPath = join(releaseDir, foundInstaller);
            const st = statSync(fullPath);
            const hash = sha256(fullPath);
            console.log(`✅ Instalador presente: ${foundInstaller} (${(st.size / 1024 / 1024).toFixed(2)} MB)`);
            console.log(`   SHA-256: ${hash}`);
        } else {
            console.warn(`❌ Instalador no encontrado en release/ElyTesia-Setup-*.exe. Ejecuta 'mise release' antes de publicar.`);
            hasErrors = true;
        }

        // 4. Notas de versión
        const notesPath = join(root, "RELEASE_MESSAGE.md");
        if (existsSync(notesPath)) {
            console.log("✅ RELEASE_MESSAGE.md presente.");
        } else {
            console.warn("⚠️  RELEASE_MESSAGE.md no encontrado en la raíz.");
        }

        console.log("\n(--check completado: modo de solo lectura, sin escrituras ni red)");
        return hasErrors ? 1 : 0;
    }

    if (!isConfirmed) {
        console.error("\n❌ Publicación no ejecutada: falta la confirmación explícita.");
        console.error("   Revisa el plan y confirma con 'mise publish --yes'.");
        plan.forEach((line) => console.error("   " + line));
        return 1;
    }

    const psArgs = [
        "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass",
        "-File", "./scripts/build-release.ps1", "-BuildInno",
    ];
    console.log(`\nPublicación autorizada.\nDirectorio: ${root}\nComando: ${psArgs.join(" ")}\n`);
    const child = Bun.spawn(psArgs, { cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit" });
    return (await child.exited) ?? 0;
}

export async function main(args = Bun.argv.slice(2)): Promise<number> {
    const [action, ...rest] = args;
    if (!action || action === "--help" || rest.includes("--help")) {
        console.log(help);
        return 0;
    }

    if (!ACTION_OPTIONS[action]) {
        console.error(`Acción desconocida: ${action}.`);
        console.error(help);
        return 1;
    }


    if (action === "dev") {
        let target: "desktop" | "android" = "desktop";
        const optionArgs: string[] = [];
        for (const arg of rest) {
            if (arg.startsWith("-")) {
                optionArgs.push(arg);
            } else if ((arg === "desktop" || arg === "android") && target === "desktop" && optionArgs.length === 0) {
                target = arg;
            } else if (arg === "desktop" || arg === "android") {
                target = arg;
            } else {
                throw new Error(`Argumento no reconocido para 'dev': ${arg}. Destinos válidos: desktop, android.`);
            }
        }
        const devOptions = parseOptions("dev", optionArgs);
        const devIsPlan = devOptions.has("--plan");
        const gradleTask = target === "android" ? ":composeApp:installDebug" : ":composeApp:run";
        const cmd = ["cmd", "/c", "gradlew.bat", gradleTask];
        console.log(`dev ${appName} (${target})\nDirectorio: ${root}\nComando: ${cmd.join(" ")}`);
        if (devIsPlan) return 0;
        const child = Bun.spawn(cmd, { cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit" });
        return (await child.exited) ?? 0;
    }

    const options = parseOptions(action, rest);
    const isPlan = options.has("--plan");

    if (action === "build") {
        const cmd = ["cmd", "/c", "gradlew.bat", ":composeApp:packageExe"];
        console.log(`build ${appName}\nDirectorio: ${root}\nComando: ${cmd.join(" ")}`);
        if (isPlan) return 0;

        console.log("\n==> Compilando ejecutable de escritorio Compose Multiplatform...");
        const child = Bun.spawn(cmd, { cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit" });
        return (await child.exited) ?? 0;
    }

    if (action === "check") {
        const tasks = [":composeApp:compileKotlinDesktop", ":composeApp:compileDebugKotlinAndroid"];
        console.log(`check ${appName}\nDirectorio: ${root}\nComando: ${describeGradle(tasks)}`);
        if (isPlan) return 0;

        console.log("\n==> Verificando la compilación de escritorio y Android...");
        const child = Bun.spawn(["cmd", "/c", "gradlew.bat", ...tasks], {
            cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit",
        });
        return (await child.exited) ?? 0;
    }

    if (action === "test") {
        const cmd = ["cmd", "/c", "gradlew.bat", ":composeApp:allTests"];
        console.log(`test ${appName}\nDirectorio: ${root}\nComando: ${cmd.join(" ")}`);
        if (isPlan) return 0;

        console.log("\n==> Ejecutando las pruebas de todos los destinos...");
        const child = Bun.spawn(cmd, { cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit" });
        return (await child.exited) ?? 0;
    }

    if (action === "release") {
        const psArgs = ["powershell","-NoProfile","-ExecutionPolicy","Bypass","-File","./scripts/build-release.ps1","-LocalOnly","-BuildInno"];
        console.log(`release ${appName}\nDirectorio: ${root}\nComando: ${psArgs.join(" ")}`);
        if (isPlan) return 0;

        const child = Bun.spawn(psArgs, { cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit" });
        return (await child.exited) ?? 0;
    }

    if (action === "publish") {
        return publishRelease({
            slug: "ely-tesia",
            appName: "Ely-Tesia",
            repository: "biglexj/Ely-Tesia",
            version: appVersion,
            versionCode: 110,
            projectRoot: root,
            primaryAssetPattern: new RegExp(`^ElyTesia-Setup-${appVersion}\\.exe$`, "i"),
            additionalAssetPatterns: [/\.apk$/i, /^SHA256SUMS\.txt$/i],
            build: async (isPlan) => {
                const psArgs = ["powershell","-NoProfile","-ExecutionPolicy","Bypass","-File","./scripts/build-release.ps1","-LocalOnly","-BuildInno"];
                if (isPlan) return 0;
                const child = Bun.spawn(psArgs, { cwd: root, stdin: "inherit", stdout: "inherit", stderr: "inherit" });
                return (await child.exited) ?? 0;
            }
        }, rest);
    }

    throw new Error(`Acción desconocida: ${action}. Usa mise dev, mise build, mise check, mise test, mise release o mise publish.`);
}

if (import.meta.main) {
    const args = process.env.MISE_TASK_NAME
        ? [process.env.MISE_TASK_NAME, ...Bun.argv.slice(2)]
        : Bun.argv.slice(2);
    try {
        process.exit(await main(args));
    } catch (err: any) {
        console.error(err?.message ?? err);
        process.exit(1);
    }
}
