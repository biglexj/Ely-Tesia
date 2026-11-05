---
trigger: always_on
---

# Lenguaje de diseño — Ely-Tesia

Regla puente. El lenguaje de diseño compartido vive en Core y **no se replica aquí**:

- [Lenguajes de diseño del ecosistema](../../../Docs/global/design/design_system.md): criterios comunes de composición, Android y escritorio.
- [Textos de interfaz](../../../Docs/global/design/interface-writing.md): redacción de botones, ajustes, avisos y descripciones.
- [Base de diseño del producto](../../../Docs/features/design-system/design-system-baseline.md) y [gestión de temas](../../../Docs/global/design/theme-management.md).
- [Componentes](../../../Docs/global/design/components.md), [layouts y formularios](../../../Docs/global/design/layouts-and-forms.md) y [movimiento y accesibilidad](../../../Docs/global/design/motion-accessibility.md).

La identidad visual de Ely-Tesia (tema oscuro con acentos audible, estela de movimiento y
partículas) es propia del producto y se conserva: Core no la sustituye.

## Decisiones locales vigentes

- **Modales en móvil**: los diálogos modales se configuran con
  `DialogProperties(usePlatformDefaultWidth = false)` y `fillMaxWidth(0.80f)` (máximo
  480.dp) para evitar botones comprimidos en pantallas estrechas. Es una decisión de
  este producto, no un porcentaje universal del ecosistema.
- **Paletas tonales**: se usan roles `primaryContainer`, `onPrimaryContainer` y
  `surfaceContainerHighest`. Está prohibido el uso de colores primarios planos y
  saturados (rojo puro `#FF0000`, azul puro `#0000FF`).
- **Superficies con propósito**: las superficies planas son válidas cuando separan o
  agrupan por proximidad; no se añade elevación ni fondo adicional por costumbre.
- **Composición del reproductor**: la línea de tiempo continua, la estela de movimiento
  vertical y las partículas del piano roll son identidad del producto y conservan su
  comportamiento actual (deslizador sub-píxel, head glow y aislamiento de la fase de
  dibujo).
- **Temas de usuario**: los archivos `.elytheme.json` se validan contra
  `docs/themes/theme-v1.schema.json` antes de instalarse. Ver
  [docs/themes/](../../docs/themes/README.md).

## Verificación

Aplicar la [calidad y entrega proporcionales](../../../Docs/global/quality/quality-baseline.md):
un ajuste de espaciado o color no activa pruebas ni capturas; basta el build pertinente
y una entrega breve.
