---
trigger: always_on
---

# Perfil de Documentación Core — Ely-Tesia

- Última revisión: 2026-11-03
- Tipo principal: `multiplatform` (escritorio + móvil)
- Plataformas: `windows` (Desktop JVM), `android` (móvil)
- Stack: `kotlin-multiplatform`
- Funciones activas: `design-system`, `auto-updater`, `feedback-center`, `installer`

## Regla de selección

Antes de aplicar la Documentación Core, completar este perfil con el alcance real del
proyecto y consultar únicamente:

1. Las reglas globales pertinentes.
2. El tipo principal en `Docs/types`.
3. Cada plataforma distribuida en `Docs/platforms`.
4. El stack utilizado en `Docs/stacks`.
5. Las funciones realmente adoptadas en `Docs/features`.

No aplicar una capacidad por semejanza. Instancia única, bandeja, autoactualización,
instalador, IA y otras funciones deben figurar expresamente como activas.

## Documentos Core seleccionados

- `Docs/global/` (agents, architecture, design, documentation, quality, releases, security)
- `Docs/types/multiplatform/` — tipo principal.
- `Docs/types/desktop/` — destino Windows de escritorio.
- `Docs/platforms/windows/` — instalador, bloqueo de instancia única y compatibilidad de tableta.
- `Docs/stacks/kotlin-multiplatform/` — ciclo de vida y renderizado de la ventana de escritorio.
- `Docs/features/design-system/` — lenguaje visual y unificación de temas.
- `Docs/features/auto-updater/` — comprobación y descarga de actualizaciones.
- `Docs/features/feedback-center/` — canalización de reportes y sugerencias.
- `Docs/features/installer/` — instaladores de aplicaciones.

> Core no publica un módulo `platforms/android`: para el destino Android se aplican
> `types/multiplatform`, `features/design-system` y las reglas locales de
> [docs/architecture.md](../../docs/architecture.md#empaquetado-android).

## Excepciones locales

- **Multi-Instancia Permitida (Desktop JVM)**: No aplica bloqueo de instancia única
  (`single-instance lock`). Se permite la ejecución simultánea de múltiples instancias
  independientes para comparar o reproducir distintos archivos MIDI. Justificación,
  recursos aislados y criterios de aceptación:
  [docs/architecture.md](../../docs/architecture.md#política-de-instancias).
- **Sin bandeja del sistema ni atajos globales**: Ely-Tesia no implementa bandeja, menú
  contextual de bandeja, atajos globales ni IPC de activación; por eso la aplicación es
  un visualizador de archivos y no un proceso residente.
- **Sin capacidad de IA**: el proyecto no adopta `features/ai-models`; no hay modelos,
  proveedores ni claves de API configurados.
