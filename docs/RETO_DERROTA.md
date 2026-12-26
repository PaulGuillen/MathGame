# Pantalla de derrota

Los intentos con cero estrellas muestran `ChallengeDefeatView`, una vista que ocupa toda el área de la partida, como la pantalla de victoria. Comparte el fondo, las fuentes, las superficies redondeadas y los botones del modo Reto. Incluye contexto del nivel, icono, explicación y estadísticas del intento.

El mensaje distingue falta de vidas, fin del tiempo global y precisión insuficiente. Aciertos, errores, puntos, mejor racha y tiempo proceden del estado terminado. No concede XP, gemas ni cofres y conserva los avances anteriores.

«Reintentar» comienza el mismo nivel desde cero; «Volver al mapa», la cruz superior y el botón Atrás cierran la partida. «Repasar errores» conserva la selección de respuestas existente y regresa a esta pantalla. Los botones no tienen elevación ni sombras. El contenido permite desplazarse en pantallas pequeñas.

El ViewModel conserva el resultado al rotar y la actividad vuelve a renderizar la vista. Al perder contra un jefe se retiran sus efectos y se restauran el tema normal y las barras del sistema. Si falla el guardado, la pantalla muestra el error y deshabilita el reintento.

`ChallengeDefeatViewTest` comprueba que la vista cubre todo el área disponible, derrota por vidas y precisión, Supervivencia, jefe en segunda fase, rotación, reintento, repaso, salida al mapa, conservación de recursos y botones sin sombras.
