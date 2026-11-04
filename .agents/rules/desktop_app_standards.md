---
trigger: always_on
---

# Estándares de escritorio — Ely-Tesia

Regla puente. Los estándares de aplicaciones de escritorio viven en Core y **no se
replican aquí**:

- [Guía de arquitectura para aplicaciones de escritorio](../../../Docs/types/desktop/desktop_app_standards.md).
- [Estado de la ventana](../../../Docs/types/desktop/window-state.md): tamaño, posición y estado maximizado entre sesiones.
- [Ciclo de vida y renderizado de la ventana en Compose Desktop](../../../Docs/stacks/kotlin-multiplatform/compose_desktop_window_lifecycle.md).
- [Instancia única y reactivación](../../../Docs/features/single-instance/README.md) y [bloqueo de instancia única en Windows](../../../Docs/platforms/windows/single_instance_lock.md).
- [Instaladores](../../../Docs/features/installer/README.md) y [instalador de Windows](../../../Docs/platforms/windows/installer.md).
- [Actualización integrada en escritorio](../../../Docs/features/auto-updater/desktop-update-flow.md).

## Excepciones y decisiones de Ely-Tesia

- **Multi-instancia deliberada**: no se aplica el bloqueo de instancia única. Ely-Tesia no
  reside en la bandeja, no registra atajos globales y no expone puertos ni servicios de
  fondo. Justificación y criterios de aceptación:
  [docs/architecture.md](../../docs/architecture.md#política-de-instancias).
- **Sin bandeja del sistema**: no hay minimise-to-tray, ni menú contextual de bandeja,
  ni atajo global. El botón de cerrar cierra la ventana de la instancia.
- **Sin migración a modo IA**: Ely-Tesia no consume claves de API ni tiene modo local /
  modo inteligente; esa sección del estándar de escritorio no aplica.
- **Persistencia del estado de la ventana**: se conserva el tamaño, la posición y el
  estado maximizado entre sesiones, igual que exige el estándar de Core. No se fuerza un
  tamaño fijo de reinicio.
- **Actualizaciones sin fricción**: la verificación silenciosa al iniciar, el modal
  central de actualización y la descarga directa desde GitHub Releases se aplican en
  Windows y Android por igual. Ver [auto_updater.md](auto_updater.md).
- **Instalador propio**: el instalador oficial de Windows es el EXE de Inno Setup
  generado por `scripts/packaging/Build-Installer.ps1`, localizado al español, con
  branding de `biglexj` y soporte de los modos `/passive` y `/qn` para la actualización
  desde la aplicación. MSI y MSIX están descartados como formatos de distribución.
