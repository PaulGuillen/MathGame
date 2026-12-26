# Explorar mundos

El botón «Cambiar» del mapa abre `ExploreWorldsActivity`, una pantalla independiente a toda la altura disponible, con cabecera fija, botón de volver, estrellas totales y una lista desplazable. El explorador no usa un BottomSheet ni muestra la navegación inferior de Inicio. Los detalles de nivel siguen usando su panel existente.

La composición usa las ilustraciones originales de `modo_reto_explorar_mundos/images/`, la mascota incluida en su HTML, las tipografías del proyecto, tarjetas redondeadas, etiquetas de colores, progreso y el botón blanco con relieve de Stitch. El contador usa el total real de la campaña: 210 estrellas para 70 niveles.

Las etiquetas se obtienen de `Campaign.worlds[world].operation`, la misma configuración que utiliza el generador:

| Mundo | Operación |
| --- | --- |
| 1 · Valle de los números | Suma |
| 2 · Desierto perdido | Resta |
| 3 · Volcán matemático | Multiplicación |
| 4 · Reino de hielo | División |
| 5 · Tormenta numérica | Operaciones mixtas |
| 6 · Reino del caos | Operaciones mixtas |
| 7 · Olimpo matemático | Operaciones mixtas |

Los bloqueos se calculan con el progreso existente. Un mundo posterior exige derrotar al jefe anterior; no se sustituyen estos requisitos por las cifras de muestra o el «Próximamente» de la maqueta. Las tarjetas muestran niveles aprobados, estrellas y el jefe correspondiente.

Elegir un mundo disponible devuelve su índice mediante Activity Result al mapa existente. Solo un cambio de mundo reinicia el desplazamiento; cancelar conserva el mundo y la posición anterior. Seleccionar, volver y rotar no concede estrellas, XP, gemas ni cofres. La selección, el desplazamiento del explorador y la identidad se conservan al recrear la pantalla.

## Verificación

- Compilación debug, APK de pruebas y lint correctos.
- 26 pruebas del dominio y 12 de app correctas. Las nuevas pruebas de configuración verifican los cuatro mundos únicos en todos los modos y fases de jefe, y las cuatro operaciones en los tres mundos mixtos.
- Tres pruebas instrumentadas del explorador correctas: pantalla completa, datos reales, bloqueo de mundos, selección y retorno, conservación del desplazamiento, rotación y ausencia de recompensas. La configuración de animaciones y el progreso previos se restauran al terminar.
- Las cinco pruebas instrumentadas existentes de presentación de partida/detalle y mapa también pasan.
- Capturas reales en `.codex/captures/world-explorer/top.png` y `mixed.png`.
