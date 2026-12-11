# Flujo de trabajo individual

1. Crea una Issue: `#N [TIPO] Descripción`. Sustituye N por el número asignado por GitHub después de crearla.
2. Asigna responsable, etiqueta, Milestone y Project.
3. Actualiza develop y crea una [rama](templates/branch_template.md).
4. Realiza cambios y registra [commits](templates/commit_template.md).
5. Publica la rama. Cuando estén listas las tres tareas de la Milestone, abre las tres Pull Requests hacia develop con Refs #N.
6. Revisa tus propios cambios y verifica los criterios de aceptación. Corrige errores y resuelve los conflictos que aparezcan.
7. Integra en orden DOCS, FEATURE y TEST mediante merge commits; comprueba develop.
8. Al completar el trabajo de todas las Issues, abre una PR de develop a main con Closes #N por cada Issue. Tras integrarla, cierra las Issues y, al completar la [Milestone](templates/milestone_template.md), publica un tag y una [Release](templates/release_template.md).

## Normas
- No trabajes directamente en main ni en develop.
- Respeta la nomenclatura y utiliza las plantillas.
- Comprueba que el código funciona antes de integrar.
- No subas secretos ni archivos innecesarios. Usa .gitignore.

## Configuración
Publica las plantillas en la rama predeterminada. Crea las etiquetas enhancement, bug, documentation, refactor y test si faltan. Las plantillas de Issues y PR se cargan automáticamente; las de templates/ se consultan manualmente. Esta guía no impone restricciones por sí sola.
