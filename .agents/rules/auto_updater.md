---
trigger: always_on
---

# Autoactualización y release — Ely-Tesia

Regla puente. El estándar de autoactualización vive en Core y **no se replica aquí**:

- [Autoactualización desde GitHub Releases](../../../Docs/features/auto-updater/auto_updater.md).
- [Flujo de actualización en escritorio](../../../Docs/features/auto-updater/desktop-update-flow.md).
- [Guía de autoactualización con GitHub](../../../Docs/features/auto-updater/github_auto_updater_guide.md).
- [Guía del script de release](../../../Docs/features/auto-updater/release_script_guide.md).
- [Base de lanzamientos](../../../Docs/global/releases/release-baseline.md) y [protocolo de lanzamiento](../../../Docs/global/releases/protocolo_lanzamiento_actualizacion.md).

## Contratos locales

- **Repositorio y API**: la comprobación consulta
  `https://api.github.com/repos/biglexj/Ely-Tesia/releases/latest`. La versión vigente
  está centralizada en `gradle.properties` (`elytesia.versionName`, `elytesia.versionCode`)
  y se refleja en `UpdateChecker` de `desktopMain` y `androidMain`.
- **Comprobación manual**: al pulsar «Buscar actualizaciones» desde Ajustes o desde el
  diálogo «Acerca de», si ya se tiene la última versión se muestra el toast flotante
  global centrado en la parte superior con el texto `✅ Tienes la versión más reciente
  (vX.Y.Z)`, que se desvanece automáticamente. No se usan diálogos bloqueantes para ese
  caso. Si hay versión nueva, el modal de actualización se abre al 80 % de ancho.
- **Paridad de plataformas**: la descarga y la actualización no se restringen a Android;
  el comportamiento es equivalente en Windows y Android.
- **Notas de versión sanitizadas**: el cuerpo de la release se limpia de Markdown crudo
  antes de mostrarse en la interfaz.
- **Título de la release**: exactamente `Ely-Tesia vX.Y.Z`. No se añaden subtítulos.
- **Publicación con un único comando**: `mise release` prepara los artefactos y
  `mise publish` publica. No se ejecutan `git tag`, `git push` ni `gh release create`
  a mano. Ver [docs/commands.md](../../docs/commands.md).
- **Inmutabilidad**: una versión publicada no se sobrescribe ni se reetiqueta. Antes de
  publicar se comprueba la versión publicada en el remoto y se avanza el número.
