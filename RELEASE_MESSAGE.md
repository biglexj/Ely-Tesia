# Ely-Tesia v1.1.0

Llega **Ely-Tesia v1.1.0**, con un nuevo motor de síntesis estéreo con reverberación de sala para los 10 instrumentos virtuales, audio estéreo reparado en Android, aceleración por GPU restaurada en Windows y mejoras de ergonomía en escritorio y móvil.

---

### ✨ Novedades destacadas

- 🎹 **Nuevo Motor DSP Estéreo y Reverberación**: Los 10 instrumentos virtuales ahora comparten un sintetizador polifónico estéreo con colas naturales exponenciales al soltar cada tecla, paneo por registro (graves a la izquierda, agudos a la derecha) y reverberación cálida de sala.
- 📱 **Audio Virtual Reparado en Android**: Inicialización robusta de `AudioTrack` en estéreo (`USAGE_MEDIA`) con fallback automático, control directo de volumen multimedia y los 10 instrumentos activos en teléfono.
- ⚡ **Fluidez Total por Hardware en Windows**: Se eliminó el modo forzado por software (`SOFTWARE_COMPAT`) para recuperar el renderizado por GPU (Direct3D), eliminando el lag al pasar sobre botones y menús.
- 🧭 **Navegación y Diálogos más Cómodos**:
  - Volver a pulsar el botón activo en la barra lateral cierra solo el submenú (manteniendo el botón «Cerrar Menú»).
  - Clic en el fondo cierra *Acerca de* y *Actualización*; clic en el piano roll cierra el menú o alterna reproducir/pausar.
  - Modal *Acerca de* más compacto en móvil (Donaciones y Coffee en 2 columnas, botón *Reportar* y búsqueda por icono) y selector de *Modo de color* con iconos vectoriales sin cortes de texto.

### 📥 Descargas

| Plataforma | Archivo |
| --- | --- |
| Windows | `ElyTesia-Setup-1.1.0.exe` |
| Android | `ElyTesia-Android-1.1.0.apk` |
| Verificación | `SHA256SUMS.txt` |

---

### 💖 Apoyo y comunidad

Si disfrutas aprendiendo y practicando con **Ely-Tesia**, considera apoyar el desarrollo continuo:
- ☕ **Buy Me a Coffee**: https://buymeacoffee.com/biglexj
- 💳 **Donaciones directas**: https://www.biglexj.com/donaciones
- 🐙 **GitHub**: https://github.com/biglexj/Ely-Tesia
