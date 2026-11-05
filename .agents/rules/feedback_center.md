---
trigger: always_on
---

# Centro de feedback y reportes — Ely-Tesia

Regla puente. El estándar del centro de feedback vive en Core y **no se replica aquí**:

- [Estándar universal del centro de feedback y diagnóstico](../../../Docs/features/feedback-center/feedback_center.md): canales, taxonomía, contrato de datos, metadatos y sanitización.
- [Textos de interfaz](../../../Docs/global/design/interface-writing.md): redacción de la acción de envío.
- [Soporte oficial y diálogo «Acerca de»](../../../Docs/features/official-support/official-support-baseline.md).

## Decisión local vigente

- **Canal actual (provisional)**: la acción «Enviar Feedback / Reportar Error 💬» enlaza
  directamente a las incidencias del repositorio:
  `https://github.com/biglexj/Ely-Tesia/issues`. La opción está visible en el diálogo
  «Acerca de la Aplicación» y en el panel de Ajustes.
- **Canal planificado**: cuando se integre el centro unificado de Aurora
  (`https://www.biglexj.com/feedback`), la aplicación abrirá esa URL inyectando los
  metadatos que define el estándar de Core (`app=ElyTesia`, `version`, `os` y `type`).
  Ese envío **no está implementado todavía**: no se anuncia en la interfaz como
  disponible.

Los enlaces oficiales de apoyo (donaciones, Buy Me a Coffee y perfil de GitHub) y el
contenido del diálogo «Acerca de» se resuelven según la base de
[Core](../../../Docs/features/official-support/official-support-baseline.md), no con una
copia local.
