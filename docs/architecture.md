# Arquitectura local de Ely-Tesia

Este documento recoge la arquitectura y las convenciones **exclusivas de Ely-Tesia**.
Los criterios compartidos del ecosistema se consultan en la
[Documentación Core](../../Docs/README.md); aquí solo se conserva lo que no es
normativo en Core.

## Estructura del repositorio

```text
Ely-Tesia/
├── .agents/rules/          # Puente a Core + contratos locales del agente
├── composeApp/             # Módulo KMP / Compose Multiplatform
│   └── src/
│       ├── commonMain/kotlin/
│       │   ├── features/   # Lógica por dominio (difficulty, handmode, library, player, shell, theme)
│       │   └── shared/     # Componentes transversales (ElyBadge, ElyButton, ElyCard, ElyToast)
│       ├── desktopMain/    # Implementación Windows Desktop JVM
│       └── androidMain/    # Implementación Android
├── docs/                   # Documentación funcional del producto
├── packaging/              # Plantillas de Inno Setup, manifiesto MSIX histórico y manifiestos WinGet
├── process/                # Planificación, tareas, validación y aprobación
├── release/                # Artefactos generados (ignorado por Git)
├── scripts/                # Implementación de tareas: release, empaquetado, firma, Mise
├── gradle/                 # Wrapper y catálogo de versiones
├── mise.toml               # Interfaz de comandos (Mise)
├── package.json            # Alias de conveniencia que delegan en Mise
└── build-release.ps1       # Lanzador de la raíz que redirige a scripts/build-release.ps1
```

### Reglas estructurales

- Crear subcomponentes dentro de la carpeta de su feature.
- Los componentes compartidos por **dos o más** features viven en `shared/components/`. No se duplican.
- Los modelos y clases de datos no se colocan dentro de carpetas de UI sin separación.
- No se crean carpetas genéricas (`utils/`, `helpers/`, `misc/`) en la raíz sin categoría clara.
- `scratch/` y `test/` solo en la raíz del repositorio, nunca dentro de `composeApp/src/`.

## Límite de crecimiento de archivos

Es una buena práctica evitar que un archivo supere las **800-900 líneas**. El máximo
permitido es **1000-1200 líneas** (excepcionalmente hasta 1220). Por encima de ese
umbral el archivo es deuda técnica activa: se propone su división en subcomponentes y
se registra como tarea de refactorización en el [ROADMAP](../ROADMAP.md).

## Carpetas de trabajo

| Carpeta | Uso | Estado en Git |
|---|---|---|
| `temp/` | Archivos temporales de trabajo, borradores y tareas puntuales | Ignorada |
| `scratch/` | Scripts utilitarios de mantenimiento, organizados en subcategorías | Ignorada |
| `test/` | Scripts de prueba temporales | Ignorada |
| `process/active/` | Proceso en curso: `PLAN.md`, `TASKS.md`, `VALIDATION.md`, `APPROVAL.md` | Versionada |
| `process/completed/` | Procesos validados y aprobados (registro histórico) | Versionada |

No se crea un `TASKS.md` en la raíz. Un proceso validado y aprobado se mueve **completo**
a `process/completed/YYYY/`; uno cancelado o cerrado incompleto, a `process/archive/YYYY/`
con el motivo registrado. Los procesos cerrados son histórico y no se reescriben.

## Política de instancias

Ely-Tesia permite deliberadamente **varias instancias funcionales simultáneas** en
escritorio. Es una excepción a la [política de instancia única de Core](../../Docs/features/single-instance/README.md).

- **Motivo**: la aplicación es un visualizador y entorno de práctica de archivos MIDI. No reside en la bandeja del sistema, no registra atajos globales y no expone servicios de fondo, puertos ni canales IPC que deban ser únicos. Comparar o practicar archivos distintos en paralelo es un caso de uso real del producto.
- **Recursos aislados**: cada instancia trabaja sobre su propio conjunto de archivos, su propia biblioteca en memoria y su propia ventana. El estado compartido se persiste en `%APPDATA%\Ely-Tesia\state.txt`; dos instancias que escriban a la vez pueden pisarse, por lo que se recomienda no compartir el mismo archivo en paralelo.
- **Apertura normal**: abrir la aplicación desde Inicio, el buscador o un acceso directo **crea una instancia nueva**, no reactiva otra existente.
- **Cierre**: cada instancia se cierra desde su propia ventana.
- **Qué no se implementa**: sin bandeja del sistema, sin atajos globales, sin `ServerSocket` ni `FileLock` de instancia única, sin IPC de activación.
- **Pruebas**: la ausencia de bloqueo se comprueba abriendo dos instancias del ejecutable publicado y verificando que ambas muestran su ventana y reproducen de forma independiente.

En Android el modelo es el del sistema: una sola actividad por proceso.

## Empaquetado Android

- **Icono adaptativo de 2 capas**: `mipmap-anydpi-v26/ic_launcher.xml` con fondo sólido
  (`@color/ic_launcher_background`, coherente con el tema base `#0F172A`) y primer plano
  (`@drawable/ic_launcher_foreground`) con canal alfa 100 % transparente para el emblema
  aislado. Está prohibido referenciar PNG cuadrados rígidos directamente en
  `AndroidManifest.xml`.
- **Validación táctil**: tras validar en escritorio, compilar e instalar en un teléfono
  físico (`.\gradlew.bat :composeApp:installDebug`) para comprobar la interfaz táctil.
  La compilación por sí sola no demuestra paridad funcional.
- **Firma**: `keystore.properties` y `signing/elytesia-release.jks` son la identidad
  permanente de la aplicación. No se borran, no se rotan y no se versionan.

## Identidad de la aplicación

| Elemento | Valor |
|---|---|
| `applicationId` | `com.biglexj.elytesia` |
| Nombre de artefacto (Compose / Inno / WinGet) | `ElyTesia` |
| Nombre visible | `Ely-Tesia` |
| Autoría | `biglexj` (2026) |
| Licencia | MIT |
| Repositorio | `biglexj/Ely-Tesia` |
