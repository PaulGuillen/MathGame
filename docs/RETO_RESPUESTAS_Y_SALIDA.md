# Respuestas por selección y confirmación de salida

La campaña de Reto usa alternativas en todos sus niveles. Esta regla actualiza las indicaciones de teclado de `PROMPT_MODO_RETO.md`; la práctica de Inicio conserva su funcionamiento.

- Cálculo, Memoria, Número oculto, Supervivencia, Frenesí y jefes muestran cuatro opciones. Las preguntas verdadero/falso muestran dos.
- Memoria conserva los tres segundos de observación sin alternativas visibles. Al ocultar la operación aparecen las respuestas.
- Número oculto ofrece los operandos candidatos, no el resultado de la operación.
- Repasar errores también permite seleccionar, sin teclado y sin entregar recompensas.
- Salir abre una confirmación redondeada con «Seguir jugando» y «Salir al mapa». El temporizador queda en pausa, incluso al rotar o pasar a segundo plano. Cancelar reanuda la misma pregunta; salir conserva los resultados anteriores sin premiar el intento.
- En el mapa, Memoria conserva el azul y Número oculto el morado al estar disponibles o completados. Los bloqueados conservan candados y colores neutros. Las estrellas siguen indicando las victorias.

Implementación: `ChallengeActivity`, `LeaveChallengeDialog`, `activity_challenge.xml` y `ChallengeMapView`. Las reglas, temporizadores, vidas y recompensas permanecen en el dominio y en el ViewModel existentes.

Verificación: `ChallengeSelectionAndExitTest` recorre los 70 niveles, comprueba Memoria y verdadero/falso, el repaso, la pausa/restauración del diálogo, la salida sin premios y los colores del mapa. `ChallengePlayDesignTest` y `ChallengeFlowTest` cubren el juego y su navegación.
