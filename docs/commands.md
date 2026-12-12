# Comandos, tareas y lanzadores de Ely-Tesia

La interfaz de comandos del proyecto es **Mise**. Los scripts de PowerShell, Gradle y
npm son la implementación de esas tareas, no la interfaz preferida. El contrato vive en
el [Estándar de Comandos mediante Mise](../../Docs/global/architecture/mise-command-standard.md)
y en el [Estándar Global de Scripts y Alias](../../Docs/global/architecture/command-scripts-standard.md).

## Tareas canónicas

Todas están declaradas en [`mise.toml`](../mise.toml) y se despachan desde
[`scripts/mise-task.ts`](../scripts/mise-task.ts).

| Tarea | Qué hace | ¿Publica? |
|---|---|---|
| `mise dev` | Ejecuta la aplicación de escritorio (`:composeApp:run`). Con `mise dev android` compila e instala en el dispositivo Android conectado (`:composeApp:installDebug`). | No |
| `mise build` | Compila el ejecutable de escritorio (`:composeApp:packageExe`), sin instalador. | No |
| `mise check` | Verificación de compilación de los dos destinos (`:composeApp:compileKotlinDesktop` y `:composeApp:compileDebugKotlinAndroid`), sin empaquetar. | No |
| `mise test` | Suite de pruebas de todos los destinos (`:composeApp:allTests`). | No |
| `mise release` | Genera los artefactos de distribución en `release/` (instalador EXE de Inno Setup + APK firmado). | No |
| `mise publish` | Publica la release ya construida en GitHub Releases. | **Sí**, solo con confirmación explícita |

### Opciones de solo lectura

- `--plan` — válido en `dev`, `build`, `check`, `test` y `release`. Muestra el comando o
  el plan **sin ejecutar acciones, sin escribir archivos y sin consultar la red**.
  Ejemplo: `mise release --plan`.
- `--check` — válido en `publish`. Verifica requisitos locales y remotos en **modo de
  solo lectura**: árbol de Git, tag disponible, artefactos presentes en `release/` con su
  SHA-256 y presencia de `RELEASE_MESSAGE.md`. No publica, no instala y no escribe.
  Ejemplo: `mise publish --check`.

### Publicación explícita

`mise publish` no publica nada por defecto: muestra exactamente qué ejecutaría y exige
confirmación explícita (`--yes`). Sin esa confirmación la tarea termina con código de
salida `1` y no modifica el remoto. La publicación real ejecuta
`scripts/build-release.ps1` (commit de release, tag, `push` y GitHub Release) y exige
árbol limpio y artefactos ya construidos.

## Lanzadores de la raíz

| Lanzador | Papel | Estado |
|---|---|---|
| `build-release.ps1` | Lanzador de conveniencia con doble clic en PowerShell. Traduce la sintaxis intuitiva (`local`, `-LocalOnly`, versión) y **redirige a `scripts/build-release.ps1`**, que es la implementación canónica. No contiene lógica propia. | Se conserva |
| `dev.bat` | Lanzador de arranque con doble clic en Windows. Fija la raíz, entra en ella y ejecuta `:composeApp:run` mediante el wrapper técnico `gradlew.bat`. | Se conserva |
| `gradlew` / `gradlew.bat` | Wrappers técnicos exigidos por el stack Gradle. | Se conservan siempre |

Los lanzadores de la raíz no son una segunda fuente de verdad: delegan en `scripts/` o en
el wrapper del stack. Para el trabajo cotidiano se usan las tareas de Mise.

## Alias de conveniencia (`package.json`)

[`package.json`](../package.json) es un puente para quien usa `npm`/`bun`. Todos sus
scripts delegan en las tareas de Mise o en tareas nativas de Gradle; ninguno reimplementa
el pipeline de release.

| Alias | Equivalente |
|---|---|
| `npm run dev` | `mise dev` |
| `npm run build` | `mise build` |
| `npm run check` | `mise check` |
| `npm run test` | `mise test` |
| `npm run release` / `release:local` | `mise release` |
| `npm run release:publish` | `mise publish` |
| `npm run dev:android` | `mise dev android` (`:composeApp:installDebug`; requiere dispositivo conectado) |

## Tareas nativas de Gradle

[`build.gradle.kts`](../build.gradle.kts) registra alias del stack para quien ya trabaja
con Gradle:

- `.\gradlew dev` — ejecuta la aplicación de escritorio.
- `.\gradlew devAndroid` — compila e instala en el dispositivo Android conectado.
- `.\gradlew check` / `.\gradlew test` — verificación de compilación y pruebas.
- `.\gradlew releaseLocal` — prepara los artefactos en `release/` sin publicar.
- `.\gradlew releasePublish` — pipeline completo de publicación.

## Scripts de soporte

| Script | Función |
|---|---|
| `scripts/build-release.ps1` | Implementación canónica del pipeline de release (versión, build, empaquetado, SHA-256, tag y GitHub Release). |
| `scripts/ReleaseTools.ps1` | Utilidades compartidas: JDK 17, `Invoke-Checked`, preflight de Git/GitHub y hashes. |
| `scripts/packaging/Build-Installer.ps1` | Genera el instalador EXE de Inno Setup y el manifiesto WinGet con el hash real. |
| `scripts/setup-android-signing.ps1` | Genera **una sola vez** la identidad de firma Android. No sobrescribe una configuración existente ni borra material de firma. |
| `scripts/build-msix.ps1` | Generador MSIX **histórico**: el formato MSIX está descartado como distribución oficial. Se conserva sin usar en el pipeline vigente. |

Ningún script contiene rutas absolutas al disco local: la raíz se resuelve desde la
ubicación del propio script.

## Firma Android

La primera vez, antes de la primera release Android:

```powershell
.\scripts\setup-android-signing.ps1
```

Guarda una copia privada conjunta de `signing/elytesia-release.jks` y
`keystore.properties`. Ambos están ignorados por Git y perderlos impediría publicar
actualizaciones compatibles. El script se niega a ejecutarse si ya existe una
configuración: nunca reemplaza ni elimina material de firma.
