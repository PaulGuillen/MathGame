# Victoria y recompensas de Reto

Las partidas aprobadas muestran `ChallengeVictoryView` dentro de la misma actividad y conservan el ViewModel del intento. La vista sustituye la tarjeta de operación por la composición de Stitch: insignia de nivel/mundo completado, cierre circular, ilustración original con borde dorado, estrellas obtenidas, título y descripción, tarjetas de recompensas, estadísticas y acciones. Las derrotas mantienen el resumen existente.

La referencia y su imagen están en `docs/stitch_redise_o_ui_piensa_r_pido/modo_reto_victoria_y_recompensas/`. La imagen se copia sin regenerarla a `challenge_result_victory.png`. La vista usa las fuentes y colores del proyecto, conserva la variante nocturna y permite desplazarse en pantallas pequeñas.

## Datos reales

- Un nivel normal muestra «Nivel N completado»; solo derrotar al jefe muestra «Mundo N completado».
- Las estrellas son las obtenidas en el intento, no las máximas históricas.
- El XP es el incremento realmente guardado por `ChallengeViewModel`: cada estrella nueva aporta 25 XP y repetir un resultado no vuelve a concederlo.
- Las gemas de un cofre sin abrir se identifican como pendientes y se explica que se obtienen al abrirlo en el mapa. La victoria no reclama cofres ni modifica las gemas. Un cofre reclamado figura como abierto y no anuncia gemas nuevas.
- Precisión, tiempo, puntos y récord proceden del intento. `RoundState.bestCombo` conserva la mayor racha alcanzada, aunque después ocurra un error; un nuevo intento reinicia esta estadística.
- Si falla el guardado, se muestra el error y se bloquea la continuación hasta que el guardado se complete.

## Navegación y legibilidad

La acción principal continúa al siguiente nivel disponible. Tras un jefe, «Explorar Mundo N» vuelve al mapa del mundo siguiente en la actividad principal existente mediante un intent validado. El jefe final ofrece volver al mapa. Se conservan las acciones de reintentar y repasar errores, además de cerrar y volver al mapa sin repetir recompensas.

Las etiquetas del mapa se mantienen dentro de un margen lateral de 8 dp para evitar recortes junto a los bordes. La insignia «NIVEL 1» de la partida tiene una sola línea y margen interior adicional. Las capturas de comprobación muestran también «Principiante» completo en el mapa y en la partida.

## Verificación

`BestComboTest` comprueba que la mejor racha sobrevive a errores y pausas y se reinicia en un intento nuevo. `ChallengeVictoryTest` comprueba victoria normal y de jefe, rotación, repetición sin XP duplicado, cofres reclamados o pendientes, navegación al siguiente mundo, victoria parcial y legibilidad del nivel 1. Los tests restauran el progreso y las escalas de animación previas.

Capturas locales: `.codex/captures/victory/victory-boss-world-one.png`, `victory-level-one.png`, `level-one-play.png` y `level-one-map.png`.

Compilación debug, APK de pruebas y lint correctos. Pasaron 40 pruebas JVM y 19 instrumentadas de victoria, peleas de jefe, partidas y detalles, mapa, explorador y flujo general. Las cinco pruebas de victoria también pasaron con una pantalla más corta de 1080 × 2160, conservando el tamaño del texto y el acceso por desplazamiento a las acciones; las capturas están en `compact/`. Se restauró el tamaño original del emulador.
