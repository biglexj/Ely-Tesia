---
trigger: always_on
---

# Estructura de carpetas — Ely-Tesia

Regla puente. La organización general de proyectos vive en Core y **no se replica aquí**:

- [Organización de proyectos y carpetas](../../../Docs/global/architecture/project-structure.md).
- [Estructura de archivos de la plantilla de proyecto](../../../Docs/templates/project/folder_structure.md).

Este archivo conserva el árbol **real** de Ely-Tesia y la convención de nombres del
repositorio. El detalle de arquitectura, las carpetas de trabajo y los límites de tamaño
de archivo están en [docs/architecture.md](../../docs/architecture.md).

## Árbol real del repositorio

```text
Ely-Tesia/                          # Raíz del repositorio
├── .agents/rules/                  # Puente a Core + contratos locales del agente
├── assets/                         # Recursos de marca (iconos y derivados)
├── composeApp/                     # Módulo principal KMP / Compose
│   └── src/
│       ├── commonMain/kotlin/
│       │   ├── features/           # Lógica por dominio
│       │   │   ├── difficulty/     # Clasificación y análisis de dificultad
│       │   │   ├── handmode/       # Práctica por mano independiente
│       │   │   ├── library/        # Gestión y persistencia de canciones MIDI
│       │   │   ├── player/         # Motor y lógica determinista de reproducción
│       │   │   ├── shell/          # Contenedores principales y navegación adaptativa
│       │   │   └── theme/          # Sistema de diseño, tokens dinámicos y paletas
│       │   └── shared/             # Componentes transversales usados en 2+ features
│       │       └── components/     # Átomos UI compartidos (ElyBadge, ElyButton, ElyCard, ElyToast)
│       ├── commonMain/kotlin/update/  # Comprobación y descarga de actualizaciones
│       ├── desktopMain/kotlin/     # Implementación de plataforma Windows Desktop JVM
│       └── androidMain/kotlin/     # Implementación de plataforma Android
├── docs/                           # Documentación funcional del proyecto
│   ├── screenshots/                 # Capturas usadas en README
│   └── themes/                      # Esquema, reglas y ejemplos de temas
├── gradle/                         # Wrapper y catálogo de versiones
├── midi_demos/                     # MIDIs de demostración generados por la aplicación
├── packaging/                      # Plantillas de Inno Setup, MSIX histórico y manifiestos WinGet
├── process/                        # Planificación, tareas, validación y aprobación
│   ├── active/                     # Procesos actualmente en ejecución
│   ├── completed/                  # Procesos validados y aprobados, por año
│   ├── archive/                    # Procesos cancelados o cerrados incompletos
│   └── templates/                  # Moldes locales (PLAN, TASKS, VALIDATION, APPROVAL)
├── release/                        # Artefactos generados (ignorado por Git)
├── scripts/                        # Implementación de las tareas
│   ├── mise-task.ts                # Despachador único de Mise
│   ├── build-release.ps1           # Pipeline canónico de release
│   ├── ReleaseTools.ps1            # Utilidades de release y preflight
│   ├── setup-android-signing.ps1   # Generación de la identidad de firma Android
│   ├── build-msix.ps1              # Generador MSIX histórico (no usado en el pipeline vigente)
│   └── packaging/Build-Installer.ps1  # Instalador EXE de Inno Setup
├── temp/                           # Temporales de trabajo (ignorado por Git)
├── scratch/                        # Scripts utilitarios de mantenimiento (ignorado por Git)
├── test/                           # Scripts de prueba temporales (ignorado por Git)
├── build.gradle.kts                # Alias de tareas del stack
├── mise.toml                       # Interfaz de comandos (Mise)
├── package.json                    # Alias de conveniencia que delegan en Mise
├── build-release.ps1               # Lanzador de la raíz que redirige a scripts/build-release.ps1
├── dev.bat                         # Lanzador de arranque con doble clic
├── gradlew / gradlew.bat           # Wrappers técnicos del stack (se conservan)
├── gradle.properties               # Fuente única de versión (elytesia.versionName / versionCode)
├── LICENSE, NOTICE.md, README.md
├── ROADMAP.md, RELEASE_NOTES.md, RELEASE_MESSAGE.md
└── keystore.properties             # Credenciales de firma Android (ignorado por Git, nunca se borra)
```

## Reglas de nomenclatura

| Elemento | Convención | Ejemplo |
|---|---|---|
| Carpetas de feature | `PascalCase` o `camelCase` según stack | `player/`, `LibraryFeature/` |
| Archivos de componente | `PascalCase` + sufijo de tipo | `MusicScreen.kt`, `SongCard.kt` |
| Archivos de ruta/página | `kebab-case` o `PascalCase` según stack | `PlayerScreen.kt`, `index.kt` |
| Modelos / Data classes | `PascalCase` | `Song`, `MidiTrack` |
| Constantes | `SCREAMING_SNAKE_CASE` | `MAX_RETRY_COUNT` |
| Variables / funciones | `camelCase` | `loadSongs()`, `isPlaying` |

## Reglas estructurales obligatorias

**Permitido**

- Crear subcomponentes dentro de la carpeta de su feature.
- Crear componentes en `shared/` solo si los usan **2 o más** features distintas.
- Usar `test/` en la raíz para scripts temporales de prueba.
- Usar `scratch/` en la raíz para scripts de mantenimiento, organizados en subcategorías.

**Prohibido**

- Crear carpetas `scratch/` o `test/` dentro de `composeApp/src/` o de cualquier carpeta de código fuente.
- Colocar lógica de negocio directamente en la raíz de `src/` sin una carpeta de feature.
- Duplicar componentes: si ya existen en `shared/`, se importan; no se copian.
- Añadir modelos o tipos dentro de carpetas de UI sin separación.
- Crear carpetas de nombres genéricos (`utils/`, `helpers/`, `misc/`) en la raíz sin categoría clara.
- Dejar archivos de código sueltos en la raíz de `src/` sin pertenecer a una carpeta semántica.
