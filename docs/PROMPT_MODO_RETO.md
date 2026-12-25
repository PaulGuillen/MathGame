# Prompt para implementar Modo Reto en Piensa Rápido

Actúa como desarrollador Android senior y diseñador de juegos educativos. Implementa la fase 1 completa en MathGame. Entrega código funcional, recursos y pruebas. Empieza revisando el proyecto y continúa hasta verificar la implementación. Trabaja en una rama feature/challenge-mode a partir de la base actual, conserva los cambios locales del usuario y evita publicar o fusionar cambios automáticamente.

## Integración

- Lee las instrucciones del repositorio y revisa app, Gradle, MainActivity, ui/shell/ChallengeFragment.kt, fragment_challenge.xml, shell_strings.xml, LevelActivity y el flujo de estadísticas. El paquete actual es devpaul.business.piensarapido. Usa docs/REDISENO_STITCH.md y las capturas como referencia visual. El código de docs/AndroidBase es material de consulta.
- Reemplaza «Próximamente» en la pestaña Reto. Conserva Inicio como práctica libre, la navegación inferior, las preferencias de sonido y vibración, el perfil y los resultados actuales. Comprueba también el acceso «Ir al Modo Reto».
- Sigue los patrones Kotlin, Fragment, XML, tema y dependencias del módulo existente. Reutiliza operaciones y componentes compatibles. Mantén la puntuación de Reto separada de la clasificación clásica. Toda la campaña debe funcionar sin conexión.

## Experiencia de juego

Crea un mapa vertical original con nodos en zigzag unidos por un camino, inspirado en la progresión por lecciones de Duolingo. Usa iconografía propia, contraste legible, etiquetas accesibles, áreas táctiles de al menos 48 dp y animaciones que respeten la configuración del sistema.

Muestra XP, gemas, estrellas del mundo y progreso de niveles. Centra el nivel actual al entrar por primera vez y recupera la posición al volver. Distingue completado, disponible y bloqueado con iconos y texto. Al tocar un nodo muestra objetivo, tiempo, recompensa, récord y botón Jugar o Reintentar. Si está bloqueado explica exactamente qué falta.

| Mundo | Operación | Jefe |
|---|---|---|
| Valle de los números | Suma | Sumatron |
| Desierto perdido | Resta | Minus |
| Volcán matemático | Multiplicación | Multiplex |
| Reino de hielo | División | Divisor |

Cada mundo tiene diez niveles. Implementa las 40 combinaciones mediante configuración compartida. Abre solo el primer nivel al comenzar. Al aprobar desbloquea el siguiente. Para entrar al jefe exige los nueve niveles aprobados y 20 de 27 estrellas. Al derrotarlo abre el siguiente mundo. Tras el cuarto jefe muestra el resumen de campaña y permite mejorar récords.

## Reglas por nivel

| N.º | Modo | Objetivo y tiempo |
|---|---|---|
| 1 | Principiante | 5 preguntas sin reloj, cuatro alternativas |
| 2 | Intermedio | 10 preguntas, 15 s por pregunta |
| 3 | Avanzado | 10 preguntas, 12 s por pregunta, teclado numérico |
| 4 | Experto | 15 preguntas, 10 s por pregunta, teclado numérico |
| 5 | Contrarreloj | Máximo de aciertos en 60 s con dificultad intermedia |
| 6 | Memoria | 10 operaciones intermedias visibles 3 s cada una, luego 10 s para escribir |
| 7 | Número oculto | 10 preguntas intermedias, 12 s para hallar un operando |
| 8 | Supervivencia | Hasta 15 preguntas avanzadas, 8 s cada una, el primer fallo termina la partida |
| 9 | Frenesí | 20 preguntas, cuatro bloques de cinco desde principiante hasta experto, 12/10/8/6 s |
| 10 | Jefe | Hasta 20 preguntas en 120 s, tres corazones por intento |

En 1–4, 6, 7 y 9 otorga 1/2/3 estrellas desde 70/85/100 % de aciertos sin redondear. En 5 usa 8/12/16 aciertos y resta un punto por error sin bajar de cero. En 8 usa 8/12/15 aciertos consecutivos. Por debajo del primer umbral otorga cero estrellas. Una estrella basta para aprobar. El tiempo agotado equivale a un error en preguntas individuales. Permite reintentos ilimitados.

Genera operandos positivos. Para suma y resta usa máximos 9, 99, 999 y 9999 según dificultad. Ordena la resta para evitar negativos. Para multiplicación usa factores de hasta 5×5, 10×10, 25×12 y 99×25. Para división genera divisor y cociente con esos rangos y calcula el dividendo para garantizar resultados enteros. Evita incógnitas ambiguas, duplicados consecutivos y alternativas repetidas. Incluye exactamente una respuesta válida. Permite calibrar estos valores sin modificar la UI.

## Combate y recompensas

- El jefe tiene 1000 puntos de vida. Cada acierto inflige 60 de daño o 100 si tarda menos de 3 s. Cada quinto acierto consecutivo suma 150 de daño. Un error quita un corazón y reinicia el combo. Al llegar al 50 % de vida cambia la animación y sube de avanzado a experto. Alterna cálculo directo, verdadero/falso y número oculto usando la operación del mundo.
- Gana al reducir la vida del jefe a cero, incluso en la última respuesta válida. Pierde al quedarse sin corazones, preguntas o tiempo con el jefe aún vivo. En victoria otorga tantas estrellas como corazones restantes.
- En todos los modos suma 10 puntos por acierto y aplica multiplicadores de ×1,2, ×1,5, ×2, ×3 y ×5 al alcanzar 3, 5, 10, 15 y 20 aciertos seguidos. El combo se reinicia al fallar. Muestra la próxima meta y el récord personal para que el usuario compita consigo mismo.
- Otorga 25 XP por cada estrella nueva. Ofrece cofres tras los niveles 3, 7 y 10 con 10, 20 y 50 gemas respectivamente, reclamables una sola vez por mundo. Guarda el mejor resultado y evita duplicar premios al repetir, rotar o reabrir.
- En la partida muestra progreso, reloj cuando corresponda, combo y feedback inmediato. Al fallar enseña la solución. En resultados muestra estrellas, precisión, tiempo, récord, recompensas y errores para practicar sin premios. Incluye Reintentar, Continuar y Volver al mapa según corresponda.

## Arquitectura y persistencia

Separa reglas y generación en Kotlin puro. Usa un ViewModel con estado observable, eventos de usuario y una única fuente de verdad para la partida. Inyecta reloj monotónico y aleatoriedad controlable para pruebas. Mantén el temporizador fuera de las vistas. Evita respuestas dobles y carreras entre envío y vencimiento. Pausa al pasar a segundo plano, oculta la pregunta y reanuda con el tiempo restante. La rotación debe conservar la misma pregunta y el progreso. Confirma antes de abandonar una partida.

Reutiliza el almacenamiento local adecuado del proyecto. Persiste por perfil o invitado los mejores resultados, estrellas, cofres y recursos con actualizaciones atómicas. Deriva los desbloqueos del progreso. No mezcles cuentas ni modifiques datos de práctica. Si el proceso muere, conserva como mínimo todos los resultados confirmados y evita entregar premios parciales.

## Verificación y entrega

1. Añade pruebas unitarias de las 40 configuraciones, operaciones válidas, límites de estrellas, combos, temporizadores, daño, última respuesta, desbloqueos y recompensas idempotentes.
2. Comprueba que 4/5 da una estrella, 9/10 da dos y que mejorar de una a tres añade solo 50 XP. Verifica que 19 estrellas bloquean al jefe y 20 lo habilitan con los nueve niveles aprobados.
3. Prueba navegación, rotación, segundo plano, cambio de perfil, modo sin red y restauración al reiniciar. Comprueba que Inicio y estadísticas clásicas siguen funcionando.
4. Identifica las variantes Gradle disponibles y ejecuta compilación debug, pruebas unitarias, lint y pruebas instrumentadas si hay dispositivo. Corrige fallos introducidos. Entrega resumen, archivos relevantes, comandos, resultados reales y pasos manuales para lo que quede sin verificar.

## Ampliaciones posteriores

Deja fuera de esta entrega las ligas online, duelos por enlace, misiones diarias, rachas, tienda, entrenamiento adaptativo y tres mundos adicionales de operaciones mixtas, combinadas y dominio general. Para la futura competición separa XP de puntos de liga, usa desafíos equivalentes con intentos limitados, sin potenciadores y con validación en servidor.
