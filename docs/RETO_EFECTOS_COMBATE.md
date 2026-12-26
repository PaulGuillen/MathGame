# Avisos de combate de los jefes

Los siete jefes comparten avisos flotantes durante el combate, en ambas fases. La presentación usa las fuentes y superficies redondeadas del juego, sin cambiar el daño, los plazos, las vidas ni las recompensas.

La barra de vida es verde en la primera fase de todos los jefes. Al llegar al 50 % de HP, el mismo estado que activa la segunda ilustración cambia su color: Sumatron rojo, Minus ámbar, Multiplex naranja, Divisor azul hielo, Voltrix rosa eléctrico, Caosión fucsia y Áureon dorado. El fondo de la barra usa un tinte suave del mismo color. Reintentar restaura el verde; el progreso y el temporizador de los demás niveles conservan su presentación. `BossSystemBarsTest` comprueba los colores realmente dibujados en ambas fases de los siete jefes y después del reintento.

En segunda fase, `BossPhaseChrome` aplica esa misma identidad a la cabecera, cierre, vidas, combo, tarjeta de operación, barra de tiempo y botones de acción que antes eran verdes. Usa superficies teñidas, bordes de acento y botones oscuros con texto blanco. Conserva los colores, tipografías y tamaños de los números, así como las cuatro alternativas de colores. No cambia las dimensiones ni la colocación de las vistas. El tema se conserva al rotar y se retira al terminar o reintentar. La paleta adapta el contraste al modo claro u oscuro; el fondo del combo sigue siendo claro para conservar legible su número negro.

`BossPhaseChromeTest` verifica los siete jefes, las alternativas originales, los estilos numéricos, la rotación, la derrota y el reintento. También comprueba el contraste de la paleta nocturna sin cambiar la configuración global del teléfono. Capturas: `.codex/captures/boss-phase-ui/divisor-choices.png`, `divisor-next.png` y `sumatron-next.png`. Compilación, lint y ambas pruebas de presentación correctas; las regresiones de centrado, barras y avisos de combate también pasan.

- Cada golpe muestra los HP realmente descontados. Una respuesta en menos de tres segundos se identifica como crítico y explica la condición.
- Desde dos aciertos seguidos aparece «Combo ×N». Cada quinto acierto anuncia la bonificación aplicada para los lectores de pantalla; la cápsula de daño muestra el total efectivo del golpe.
- Un fallo muestra la vida perdida y explica que la racha vuelve a cero.
- Los avisos son cápsulas pequeñas de una línea, como «Combo ×5» o «¡CRÍTICO! −250 HP». Las explicaciones completas de críticos, bonificaciones y rachas se conservan para los lectores de pantalla.
- El crítico queda fijado en el extremo inferior derecho del espacio de combate, con el combo a la izquierda. Los demás avisos eligen posiciones alrededor del personaje, excluyendo una zona conservadora que protege toda su mitad superior. La selección considera su crecimiento máximo y el desplazamiento completo para evitar solapamientos entre ellos o con la cabeza. Los destellos también se recortan fuera de la zona protegida. Si el espacio no permite colocar un aviso, no se usa la cara como alternativa.
- La entrada amplía suavemente el aviso; después flota y desaparece. Un destello breve acompaña los impactos. Con las animaciones desactivadas se conserva el texto estático durante un intervalo breve.
- La capa no recibe toques y se recorta al espacio del jefe: no cubre el HUD, la operación ni los controles. Pausar, abrir la confirmación de salida o abandonar la pantalla retira los efectos. La victoria conserva su transición directa a las recompensas.

`Session` publica `BossHit` con el daño efectivo, crítico, combo y bonificación. `ChallengeViewModel` consume cada identificador una sola vez, conserva esa entrega al recrear la actividad y la reinicia al reintentar. `BossCombatEffectsView` presenta el evento sin extraer cifras del texto de feedback ni recalcular reglas. Las preguntas normales no generan efectos de jefe.

`BossHitTest` verifica los siete jefes, el límite exacto de tres segundos, el quinto acierto, el golpe final limitado por los HP restantes, los errores y las respuestas duplicadas. `BossCombatEffectsTest` comprueba los avisos en ambas fases, sus límites, la restauración, el reintento, el movimiento reducido y la ausencia de efectos en niveles normales.

La compilación debug, el APK de pruebas y lint pasan. Pasaron 44 pruebas JVM (32 del dominio y 12 de app) y las regresiones instrumentadas de centrado/barras de los jefes y victorias. `BossCombatEffectsTest` comprueba que las cápsulas no superen los 32 dp de altura y que ninguna parte de su animación cruce la zona de la cabeza en las dos fases de los siete jefes, además de cubrir pausa, restauración, reintento y movimiento reducido.

Las tres pruebas de cápsulas y protección de la cabeza pasan tanto con la densidad habitual de 480 dpi como con 640 dpi, que reduce el espacio disponible a unos 336 dp de ancho. Se restaura la densidad original al terminar. Capturas de la presentación actual: `.codex/captures/boss-face-safe-pills.png` y `boss-face-safe-pills-compact.png`.
