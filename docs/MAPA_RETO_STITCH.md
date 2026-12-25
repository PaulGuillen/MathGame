# Mapa de niveles de Reto

La referencia del mapa es `stitch_redise_o_ui_piensa_r_pido/modo_reto_mapa_de_niveles/code.html`, su `screen.png` y las capturas adjuntas. Los paneles bloqueados usan además los diseños `modo_reto_di_logo_supervivencia_bloqueado` y `modo_reto_di_logo_jefe_sumatron_bloqueado`.

Se reproduce en vistas Android la cabecera fija de recursos, el banner del mundo, el fondo degradado, el recorrido curvo de dos trazos, los nodos circulares con relieve, las estrellas, los cofres, la mascota y el retrato circular del jefe. Los niveles 8 y 9 comparten fila. El mapa conserva el desplazamiento y centra el reto actual al abrirlo por primera vez.

`ChallengeMapHeader` presenta los recursos y el mundo; `ChallengeMapView` coloca controles accesibles sobre un tablero proporcional de 390 unidades; `MapArtwork` contiene recortes y símbolos. El fragmento sigue coordinando selección de mundo, detalles, partidas y cofres. La barra de título de la aplicación se oculta únicamente en Reto y vuelve a mostrarse en las otras pestañas.

Los números de las capturas son ejemplos: la aplicación muestra los tres corazones de cada intento de jefe, estrellas acumuladas, gemas y XP reales. Los nodos bloqueados mantienen sus requisitos reales. Se conserva la navegación actual hacia Progreso. El cofre del jefe aparece al aprobarlo, para mantener la recompensa de 50 gemas sin añadir un cofre bloqueado al diseño de referencia.

Se copiaron sin alterar las imágenes locales del valle, mascota y Sumatron; el cofre se extrajo del PNG incrustado en el HTML. Las tipografías Plus Jakarta Sans y Montserrat Alternates y los iconos Material Symbols están empaquetados y no requieren conexión. Sus licencias se encuentran en `docs/licenses/`.

## Validación

```powershell
$env:JAVA_HOME='C:\Users\PAUL\.jdks\ms-17.0.16'
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :app:lintDebug --console=plain
```

Compilación debug y pruebas unitarias correctas; lint sin errores. Se ejecutaron siete pruebas instrumentadas con AndroidJUnitRunner en Pixel 8 Pro / Android 16: cinco del flujo Reto, una de navegación de estadísticas y una del nuevo mapa. La prueba del mapa comprueba cabecera fija, distribución de los nodos, estados reales, retorno a Inicio, restauración del desplazamiento al rotar y conservación de recursos. Usa un progreso temporal de cuatro niveles aprobados y restaura el progreso previo al terminar.

Se revisaron capturas de las partes superior, central e inferior. Los logs `challenge-map-*.log` y las capturas de trabajo en `.codex/` quedan fuera de Git. La adaptación nocturna y el espaciado según tamaño de fuente están implementados; queda la revisión visual en otros tamaños de dispositivo y con TalkBack.

## Diálogos bloqueados y latido de JUGAR

`ui/shell/LevelDetailSheet.kt` presenta un BottomSheetDialogFragment restaurable para niveles disponibles y bloqueados. Reproduce la composición de Stitch: insignia del modo, retrato del jefe en gris cuando está bloqueado, indicadores con relieve, objetivos de estrellas, premios posibles, requisitos reales y acción de volver al mapa. Los botones permanecen visibles y el contenido puede desplazarse en pantallas pequeñas. Abrir o cerrar el panel no guarda resultados ni concede premios.

Los requisitos del jefe se calculan a partir de los nueve niveles anteriores: se muestran las estrellas reales sobre 27 y se explica qué falta para alcanzar nueve niveles aprobados y veinte estrellas. Por ejemplo, con los nueve niveles aprobados y 19 estrellas, el mensaje indica «Necesitas conseguir 1 estrella más».

El nodo disponible y su etiqueta JUGAR tienen un latido suave doble de 1,5 segundos. La animación usa el centro visual del círculo, se detiene al pausar, desmontar el mapa o abrir el panel bloqueado y vuelve al tamaño original. Respeta la escala de animación del sistema; no se inicia si está desactivada.

`ChallengeLockedSheetTest` verifica los dos paneles, su cierre, restauración al rotar, conservación del progreso, el requisito de 19 estrellas y el latido con animaciones activadas/desactivadas y al pasar a segundo plano. Los tests restauran tanto el progreso previo como la configuración de animaciones. Las capturas de revisión son `.codex/challenge-locked-survival.png` y `.codex/challenge-locked-boss.png`.

La verificación conjunta de esta ampliación pasó diez pruebas instrumentadas: las tres nuevas, la del mapa, las cinco del flujo de Reto y la de navegación de estadísticas. También pasaron la compilación debug, las pruebas unitarias de app y lint sin errores.

## Partidas con vidas y detalle disponible

La partida normal usa ahora la referencia `modo_reto_supervivencia`: corazones en la cabecera, combo ámbar, nivel/progreso, tarjeta de operación con temporizador integrado y alternativas de cuatro colores con relieve. Los modos que requieren teclado conservan su entrada numérica dentro de esta composición. Las ilustraciones de los jefes y sus dos fases siguen funcionando.

Los niveles normales y los jefes empiezan con tres vidas; un error o un vencimiento individual consume una. Quedarse sin vidas termina el intento sin estrellas nuevas. Supervivencia conserva su regla de primer error y comienza con una vida; sus estrellas siguen dependiendo de los aciertos consecutivos alcanzados. La pausa y la rotación conservan pregunta, tiempo y vidas. Los relojes globales terminan el intento al agotarse sin descontar una vida adicional.

El detalle disponible usa la referencia `modo_reto_detalle_del_nivel`: insignia del modo, dificultad, tarjetas de tiempo/preguntas/récord, objetivos obtenidos en verde, premios reales pendientes y acciones de comenzar/reintentar y volver. Contrarreloj conserva metas de aciertos netos. Se muestran puntos del récord porque ese es el dato persistido; no se convierten a aciertos ficticios. Solo los niveles con cofre pendiente muestran gemas, y el XP pendiente depende de estrellas nuevas.

El mapa incorpora 32 unidades adicionales de margen superior. El primer JUGAR tiene espacio bajo la cabecera incluso durante el latido; se conserva la alineación de nodos, camino, cofres y mascota.

Se añadieron pruebas de tres errores/agotamiento de vidas, vencimientos sin doble descuento, pausa, primer error de Supervivencia, la nueva presentación de partida, restauración del detalle disponible y margen superior del primer JUGAR. Las capturas locales son `.codex/challenge-play-survival.png`, `.codex/challenge-detail-sprint.png` y `.codex/challenge-map-first-spacing.png`. La compilación, las veinte pruebas del dominio, las doce de app y lint terminaron correctamente. La ejecución conjunta de trece pruebas instrumentadas también pasó, incluidos los paneles bloqueados, el latido, el flujo anterior y estadísticas.
