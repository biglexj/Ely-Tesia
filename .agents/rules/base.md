---
trigger: always_on
---

# Instrucciones del proyecto — Ely-Tesia

## Documentación Core — entrada compartida

Consultar primero [Documentación Core](../../../Docs/README.md) y seleccionar solo los módulos pertinentes. Los estándares compartidos se mantienen allí; este archivo conserva el alcance y los contratos específicos del proyecto.

- [Calidad y entrega proporcionales](../../../Docs/global/quality/quality-baseline.md): build para ajustes visuales pequeños; pruebas pertinentes para elementos, lógica o páginas nuevos y cambios grandes; revisión acotada para documentación.
- [Procesos según alcance](../../../Docs/global/documentation/process-workflow.md): no añadir fases, archivos ni nuevas aprobaciones por rutina a ajustes pequeños ya autorizados.
- [Diseño común](../../../Docs/global/design/design_system.md) y [textos de interfaz](../../../Docs/global/design/interface-writing.md): contenido preciso, espacio útil, mínimo scroll innecesario, fondo global y presets compartidos, conservando la identidad del producto.
- [Estilo de comunicación](../../../Docs/global/agents/communication-style.md): tono y forma de redactar las respuestas en el chat.
- [Comandos mediante Mise](../../../Docs/global/architecture/mise-command-standard.md) y [scripts y alias](../../../Docs/global/architecture/command-scripts-standard.md): Mise es la entrada principal de comandos del proyecto.
- [Base de lanzamientos](../../../Docs/global/releases/release-baseline.md) y [protocolo de lanzamiento](../../../Docs/global/releases/protocolo_lanzamiento_actualizacion.md): versionado, artefactos, inmutabilidad de lo publicado y notas de versión.
- [Reglas de trabajo del agente](../../../Docs/global/documentation/agent-working-rules.md): entrada única, límite de tamaño y commits de resguardo.
- [Diagnósticos reutilizables](../../../Docs/troubleshooting/README.md) y [promoción a Core](../../../Docs/global/documentation/core-promotion-workflow.md): documentar en Core los fallos confirmados o aprendizajes generalizables y enlazarlos desde el proyecto; mantener locales los detalles exclusivos.

En estos criterios comunes, aplicar las bases vigentes enlazadas en lugar de copias históricas de este archivo. Respetar la dirección actual de Biglex y los contratos específicos del producto; ante una contradicción, comprobar la implementación vigente y resolverla explícitamente. Las skills generales importadas son apoyo técnico, no una autoridad para redefinir estas reglas.

Entrada única de instrucciones: `.agents/rules/base.md`. No se crean `agent.md` ni `AGENTS.md` equivalentes en la raíz.

## Alcance del proyecto

- Visualizador y herramienta de práctica de archivos MIDI para **Windows (escritorio)** y **Android (móvil)**.
- Stack: Kotlin Multiplatform + Compose Multiplatform (`composeApp/`). Android: `applicationId` `com.biglexj.elytesia`.
- Licencia MIT; autoría `biglexj` (2026). Ver [LICENSE](../../LICENSE) y [NOTICE.md](../../NOTICE.md).
- Perfil de capacidades adoptadas: [core_profile.md](core_profile.md). Una capacidad opcional no se aplica si no figura como activa.

## Contratos locales

### Política de instancias: multi-instancia deliberada (escritorio)

Ely-Tesia **no aplica el Single-Instance Lock**. El usuario puede abrir varias ventanas e instancias independientes simultáneas para practicar o comparar archivos MIDI distintos.

Es una excepción deliberada a [Instancia Única y Reactivación](../../../Docs/features/single-instance/README.md) y a [bloqueo de instancia única en Windows](../../../Docs/platforms/windows/single_instance_lock.md), justificada porque Ely-Tesia no reside en la bandeja del sistema, no registra atajos globales ni expone servicios de fondo que deban ser únicos. La aplicación no implementa bandeja, atajos globales ni puertos/IPC de instancia única.

Motivo, recursos aislados y criterios de aceptación: [docs/architecture.md](../../docs/architecture.md#política-de-instancias).

### Distribución y publicación

- La interfaz de comandos es Mise: `mise dev`, `mise build`, `mise check`, `mise test`, `mise release`, `mise publish`. Detalle completo en [docs/commands.md](../../docs/commands.md).
- `mise release` **prepara** artefactos en `release/` y **no publica** nada. `mise publish` es la única vía de publicación y es explícita.
- El artefacto oficial de Windows es el instalador EXE de Inno Setup (`-BuildInno`). MSI y MSIX están descartados como formatos de distribución; sus scripts se conservan solo como material histórico.
- La firma Android es permanente e inmutable: **no** se borran ni rotan `signing/elytesia-release.jks` ni `keystore.properties`. Perderlos impide publicar actualizaciones compatibles.
- La publicación exige árbol limpio, versión ya construida y notas de versión revisadas.

### Reglas operativas del producto

- **Icono adaptativo Android de 2 capas** (`mipmap-anydpi-v26/ic_launcher.xml`): fondo sólido coincidente con el tema base y primer plano con canal alfa 100 % transparente. Está prohibido usar PNG cuadrados rígidos directamente en `AndroidManifest.xml`.
- **Validación táctil en dispositivo físico**: tras validar en escritorio, compilar e instalar en un teléfono real (`.\gradlew.bat :composeApp:installDebug`) para comprobar la UI táctil.
- **Límites de tamaño de archivo** y **carpetas de trabajo** (`temp/`, `scratch/`, `test/`, `process/`): [docs/architecture.md](../../docs/architecture.md).

Detalle de arquitectura, convenciones de carpetas y límites de tamaño: [docs/architecture.md](../../docs/architecture.md).

## Referencias locales especializadas

Consultar las que correspondan al encargo. La entrada de instrucciones del proyecto sigue siendo este archivo.

- [auto_updater](auto_updater.md) — autoactualización y contrato de release.
- [core_profile](core_profile.md) — capacidades Core adoptadas y excepciones.
- [design_system](design_system.md) — puente al lenguaje de diseño de Core y decisiones visuales locales.
- [desktop_app_standards](desktop_app_standards.md) — puente a los estándares de escritorio y excepciones de Ely-Tesia.
- [feedback_center](feedback_center.md) — puente al centro de feedback y fase local.
- [folder_structure](folder_structure.md) — árbol de carpetas y convención de nombres del repositorio.
- [docs/architecture.md](../../docs/architecture.md) — arquitectura local, política de instancias y límites de tamaño.
- [docs/commands.md](../../docs/commands.md) — tareas Mise, lanzadores de la raíz y scripts de soporte.
