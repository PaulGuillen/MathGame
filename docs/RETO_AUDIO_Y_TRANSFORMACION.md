# Audio y transformación de los jefes

El audio se limita a los combates contra los siete jefes del modo Reto. Inicio y los niveles normales conservan su comportamiento.

## Sonidos originales

Los recursos de `app/src/main/res/raw/boss_*.ogg` se generaron con Sound para este proyecto. Las muestras de acierto, crítico, error y cambio de fase son las presentadas durante el diseño; combo, victoria, derrota y la base musical completan la integración. Se exportaron como OGG mono, con ganancias ajustadas para dejar margen y sin dependencias de red durante el juego.

| Recurso | Uso |
| --- | --- |
| `boss_hit` | Acierto y daño normal en un solo golpe |
| `boss_critical` | Golpe crítico que sustituye al normal |
| `boss_miss` | Pérdida de vida |
| `boss_combo` | Acento corto cada cinco aciertos |
| `boss_transform` | Transformación con prioridad sobre los impactos |
| `boss_victory`, `boss_defeat` | Cierre del combate |
| `boss_music_phase1`, `boss_music_phase2` | Fondo instrumental ligero en bucle |

La música usa una base original de fantasía con percusión suave y espacio para resolver operaciones. La segunda fase conserva esa base a un tempo un 10 % mayor. Los extremos del bucle se mezclaron para suavizar la unión. La reproducción cambia entre fases con fundidos y baja al 18 % de su volumen configurado durante la transformación. Al terminar la partida, la música se desvanece en 350 ms.

`BossBattleAudio` usa SoundPool para efectos breves y MediaPlayer para música en streaming. Gestiona preparación asíncrona, foco de audio, interrupciones y desconexión de auriculares. Al pausar o destruir la actividad detiene los efectos, cancela acentos pendientes y pausa o libera los reproductores. Los eventos consumidos por el ViewModel evitan repetir impactos, transformación o resultado tras ticks o rotación.

## Ajustes

La sección «Sonido de los jefes» en Ajustes tiene interruptores y volumen independientes para música y efectos. Los valores se guardan localmente en `boss_audio`, con música al 20 % y efectos al 65 % por defecto. Los botones físicos de volumen controlan el canal multimedia durante el combate.

## Segunda fase

Al cruzar la mitad de vida y seguir vivo, `ChallengeViewModel` bloquea respuestas y avance y pausa la sesión antes de publicar el estado. Así no se descuenta tiempo global, tiempo de pregunta ni tiempo acumulado durante la transformación. La animación ocurre una vez por intento y vuelve a habilitarse al reintentar.

`BossPhaseTransitionView` anima un acercamiento suave, partículas laterales del color del jefe, una única iluminación tenue, una vibración visual breve y la etiqueta «FASE 2» cerca del borde inferior de la arena. `BossSceneView` cruza las imágenes suministradas mediante una instantánea limitada a 720 píxeles de ancho. El rostro queda despejado y la transformación no modifica las cuatro opciones de colores ni los estilos numéricos. La UI adopta el tema de segunda fase al terminar; entonces reaparecen el resultado del golpe y su combo.

Con las animaciones del sistema desactivadas se usa únicamente una disolución de 200 ms, sin movimiento de cámara, partículas ni sacudidas. Una interrupción, la confirmación de salida o la rotación cancelan la presentación y conservan la segunda fase, evitando repetirla o dejar el temporizador bloqueado. Volver de segundo plano reanuda desde ese estado, sin cobrar tiempo fuera de la app.

## Verificación

`BossBattlePresentationTest` comprueba pausa de plazos y bloqueo de entrada en los siete jefes, consumo único de eventos y reinicio, transición visual, rotación, modo sin animaciones, reproducción real, silencio al pausar/liberar y persistencia independiente de los controles. Las pruebas existentes de barras nativas, temas, efectos, victoria y derrota siguen cubriendo la UI después de completar la transición.
