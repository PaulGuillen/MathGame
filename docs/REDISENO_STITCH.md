# Piensa Rápido: referencias y prompt para Stitch

## Cómo usar este material

1. Abre [la galería de capturas](galeria.html) para revisar las pantallas.
2. Adjunta a Stitch los PNG de `capturas/`. Si los trabajas en varios grupos, empieza con bienvenida, login, registro, inicio y niveles; continúa con juegos y resultados; termina con perfil, estadísticas, historial, noticias y ajustes.
3. Adjunta también las imágenes de `imagenes-originales/`, especialmente `logo.png`, las tres ilustraciones de bienvenida y las imágenes de operaciones y niveles.
4. Copia el prompt completo de abajo. Mantén la misma instrucción de conservación de imágenes en cada grupo.

Las capturas muestran el diseño actual, no una propuesta de rediseño. Se obtuvieron en un emulador Pixel 8 Pro, en vertical, a 1344 × 2992 px. Para cubrir las pantallas protegidas y sus estados sin modificar Firebase, se renderizaron los layouts Android originales en una actividad temporal de captura. Se usaron datos ficticios en perfil, partidas, resultados, estadísticas, historial y noticias. La noticia y sus imágenes son ejemplos de composición, no contenido publicado. La captura del error de registro también es un ejemplo. Este material documenta la interfaz; no acredita pruebas de navegación, autenticación ni lecturas reales del servidor.

Los archivos originales de imagen se copiaron desde `app/src/main/res/drawable-xxxhdpi/` sin redimensionar, retocar ni volver a comprimir. Sus rutas de origen y huellas SHA-256 están en [el inventario de imágenes](imagenes-originales/inventario.json). Los vectores y las variantes para otras densidades siguen en los recursos del proyecto.

## Prompt para copiar en Stitch

```text
Rediseña la interfaz completa de mi aplicación Android “Piensa Rápido”, un juego educativo en español para practicar cálculo mental con sumas, restas y multiplicaciones. Usa las capturas adjuntas como referencia de funciones, pantallas e identidad. Quiero una experiencia móvil moderna, clara, amable y coherente para estudiantes.

RESTRICCIÓN OBLIGATORIA SOBRE LAS IMÁGENES
Conserva EXACTAMENTE las imágenes originales que adjunto: logo de la pizarra, ilustraciones de bienvenida, imágenes de operaciones, niveles, perfil, noticias, ajustes, resultados y demás recursos gráficos. Reutiliza los archivos proporcionados. No los redibujes, no los reemplaces por imágenes generadas, emojis o ilustraciones de otra colección, no cambies sus colores y no apliques filtros. Respeta la proporción, transparencia y contenido completo. Puedes cambiar su posición, tamaño de presentación y el espacio que las rodea sin deformarlas ni recortarlas. Si una imagen se ve pixelada, conserva el original y úsalo a un tamaño adecuado; no inventes una versión nueva. Los iconos gráficos existentes también deben conservar su identidad. Si falta un archivo necesario, señala cuál falta antes de sustituirlo.

DIRECCIÓN VISUAL
Mantén el verde #8BC34A como color de marca y #689F38 como apoyo. Usa fondos claros, superficies suaves, texto oscuro y contraste accesible. Puedes usar un verde más oscuro para texto sobre fondo claro. Para botones verdes, elige texto con contraste suficiente. Reserva rojo para errores o acciones que lo requieran. Usa sombras discretas, bordes redondeados consistentes y una escala de espaciado de 4/8 dp. Evita grandes manchas decorativas que compitan con las operaciones y sombras muy pesadas.

Conserva la personalidad de la tipografía Montserrat Alternates existente en títulos, con tamaños moderados. Prioriza una lectura clara en formularios, datos y números. Diseña primero para un ancho móvil de 360–412 dp; las capturas tienen alta resolución, no deben usarse como medidas literales de interfaz. Respeta las áreas seguras del sistema, el teclado, el desplazamiento y los tamaños de fuente accesibles. Los objetivos táctiles deben medir al menos 48 dp.

PANTALLAS Y REQUISITOS
1. Bienvenida: tres pasos con las ilustraciones originales, título breve, descripción legible, indicadores de página y acciones “Siguiente” / “Empezar”. Conserva el propósito de cada paso.
2. Login: correo y contraseña, botón “Ingresar” y acceso claro a “Registrarme”. Incluye etiquetas visibles, mostrar/ocultar contraseña, carga y errores comprensibles.
3. Registro: SOLO nombre, correo y contraseña. Sin apellido, confirmación de contraseña, teléfono ni campos adicionales. Explica de forma breve los requisitos de la contraseña. No muestres datos técnicos de Firebase en el formulario.
4. Inicio: conserva el logo y los seis accesos existentes: Sumar, Restar, Multiplicar, Perfil, Noticias y Ajustes. Evita etiquetas cortadas como “Multi…”. Da prioridad visual a las tres operaciones. Mejora la escala del encabezado, las tarjetas y el uso del espacio sin ocultar funciones.
5. Niveles: Fácil, Intermedio, Avanzado y Experto, con sus imágenes actuales. La operación elegida debe estar clara. No inventes niveles bloqueados, pagos ni requisitos nuevos.
6. Partida: variantes de suma, resta y multiplicación. La operación matemática debe ser protagonista. Mantén el cronómetro, progreso o puntaje, cuatro opciones grandes de respuesta y feedback de acierto/error con texto además del color. Reduce distracciones y evita cambios de posición entre preguntas.
7. Resultado: variantes de las tres operaciones. Conserva las imágenes de resultado y récord. Presenta puntaje actual y mejor puntaje con jerarquía clara, y acciones inequívocas de volver a jugar y volver al inicio.
8. Perfil: nombre, correo, fecha de creación y acceso a estadísticas de cada operación. No mostrar contraseñas. El UID es un identificador interno, no un dato protagonista de la interfaz. Mantén la imagen de perfil original.
9. Estadísticas y clasificación: variantes de suma, resta y multiplicación. Muestra puntaje propio, último intento, mejor puntaje, fecha, clasificación y acción de historial. Usa tarjetas y filas consistentes con cifras fáciles de comparar.
10. Historial: lista de intentos con operación, nivel, aciertos, errores, preguntas y duración. Jerarquía sencilla y sin repetir títulos innecesarios.
11. Resumen estadístico: gráfico de aciertos y errores con leyenda y cifras legibles, total de preguntas, tiempo y mejor puntaje. No comuniques los resultados únicamente por color.
12. Noticias: tarjetas con título, imagen original, descripción y fecha. El contenido de las capturas es ficticio; conserva la estructura y no lo presentes como una noticia real.
13. Ajustes: ordena los accesos existentes de información, recomendación, términos, privacidad y versión, manteniendo sus funciones y recursos originales.
14. Cierre de sesión: diálogo centrado sobre el inicio, icono de salida ARRIBA, pregunta “¿Quieres cerrar sesión?” y exactamente dos botones: “Cerrar sesión” con el verde de la app y “Cancelar” como acción secundaria. Cancelar mantiene la pantalla; confirmar vuelve al login.
15. Estados: diseña carga, listas vacías, ausencia de conexión y errores de registro. Usa mensajes breves en español y una acción de recuperación cuando corresponda. No uses un aviso genérico para todas las causas de error. No agregues botones de reintento a estados que no tengan una acción implementada sin identificarlos como propuesta.

MEJORAS QUE BUSCO
Corrige los textos truncados, márgenes irregulares, bloques vacíos excesivos, formularios con demasiado espacio, títulos muy grandes, navegación de regreso poco clara y estilos de botones inconsistentes. Asegura que el registro y los formularios se puedan desplazar cuando aparece el teclado. Conserva las ilustraciones completas y evita que compitan con las acciones principales. La firma del autor puede ser discreta y secundaria.

ENTREGA
Propón todas las pantallas como una misma familia visual y conserva la correspondencia con las capturas. Incluye un pequeño sistema de diseño con colores, tipografía, espaciados, botones, campos, tarjetas y diálogos. Muestra estados de carga, vacío y error junto a sus pantallas. Prioriza una propuesta implementable en Android con Material Components. No conviertas la app en una web de escritorio. No agregues chat, tienda, suscripciones, redes sociales, operaciones nuevas ni funciones ajenas al flujo actual.

Antes de terminar, comprueba: registro con solo tres campos; login con correo y contraseña; tres operaciones con cuatro niveles; cuatro respuestas por pregunta; imágenes originales intactas; ausencia de textos truncados; contraste legible; diálogo de cierre con icono superior y dos botones; coherencia entre todas las pantallas.
```

## Capturas de referencia

El índice siguiente enlaza cada captura con su layout de origen. Las imágenes son referencias del estado actual; los datos ficticios no deben copiarse como información de usuarios reales.

### 01. Bienvenida 1

Layout: `activity_on_boarding.xml`.

![Bienvenida 1](capturas/01-bienvenida.png)

### 02. Bienvenida 2

Layout: `activity_on_boarding.xml`.

![Bienvenida 2](capturas/02-bienvenida.png)

### 03. Bienvenida 3

Layout: `activity_on_boarding.xml`.

![Bienvenida 3](capturas/03-bienvenida.png)

### 04. Inicio de sesión

Layout: `activity_login.xml`.

![Inicio de sesión](capturas/04-login.png)

### 05. Registro

Layout: `activity_register.xml`.

![Registro](capturas/05-registro.png)

### 06. Inicio

Layout: `activity_main.xml`.

![Inicio](capturas/06-inicio.png)

### 07. Niveles

Layout: `activity_level.xml`.

![Niveles](capturas/07-niveles.png)

### 08. Juego de suma

Layout: `activity_sum.xml`.

![Juego de suma](capturas/08-juego-suma.png)

### 09. Juego de resta

Layout: `activity_rest.xml`.

![Juego de resta](capturas/09-juego-resta.png)

### 10. Juego de multiplicación

Layout: `activity_mult.xml`.

![Juego de multiplicación](capturas/10-juego-multiplicacion.png)

### 11. Resultado de suma

Layout: `activity_game_over_suma.xml`.

![Resultado de suma](capturas/11-resultado-suma.png)

### 12. Resultado de resta

Layout: `activity_game_over_rest.xml`.

![Resultado de resta](capturas/12-resultado-resta.png)

### 13. Resultado de multiplicación

Layout: `activity_game_over_multiplicacion.xml`.

![Resultado de multiplicación](capturas/13-resultado-multiplicacion.png)

### 14. Perfil

Layout: `activity_perfil.xml`.

![Perfil](capturas/14-perfil.png)

### 15. Estadísticas de suma

Layout: `activity_sum_detail.xml`.

![Estadísticas de suma](capturas/15-estadisticas-suma.png)

### 16. Estadísticas de resta

Layout: `activity_res_detail.xml`.

![Estadísticas de resta](capturas/16-estadisticas-resta.png)

### 17. Estadísticas de multiplicación

Layout: `activity_mul_detail.xml`.

![Estadísticas de multiplicación](capturas/17-estadisticas-multiplicacion.png)

### 18. Historial

Layout: `activity_view_historical_student.xml`.

![Historial](capturas/18-historial.png)

### 19. Resumen gráfico

Layout: `activity_laderboard.xml`.

![Resumen gráfico](capturas/19-resumen-grafico.png)

### 20. Noticias

Layout: `activity_news_game.xml`.

![Noticias](capturas/20-noticias.png)

### 21. Ajustes

Layout: `activity_settings.xml`.

![Ajustes](capturas/21-ajustes.png)

### 22. Confirmación de cierre de sesión

Layout: `activity_main.xml`.

![Confirmación de cierre de sesión](capturas/22-cerrar-sesion.png)

### 23. Noticias sin datos

Layout: `activity_news_game.xml`.

![Noticias sin datos](capturas/23-noticias-sin-datos.png)

### 24. Historial sin datos

Layout: `activity_view_historical_student.xml`.

![Historial sin datos](capturas/24-historial-sin-datos.png)

### 25. Estadísticas sin datos

Layout: `activity_sum_detail.xml`.

![Estadísticas sin datos](capturas/25-estadisticas-sin-datos.png)

### 26. Resumen sin datos

Layout: `activity_laderboard.xml`.

![Resumen sin datos](capturas/26-resumen-sin-datos.png)

### 27. Indicador de carga

Layout: `activity_main.xml`.

![Indicador de carga](capturas/27-cargando.png)

### 28. Diálogo de conexión

Layout: `activity_main.xml`.

![Diálogo de conexión](capturas/28-sin-conexion.png)

### 29. Error de registro (ejemplo)

Layout: `activity_register.xml`.

![Error de registro (ejemplo)](capturas/29-error-registro.png)

## Imágenes originales que deben conservarse

Las siguientes imágenes son copias exactas de los recursos del proyecto. Se permite reorganizar la interfaz que las rodea; su contenido debe permanecer igual.

### ajustes.png

Origen: `app/src/main/res/drawable-xxxhdpi/ajustes.png`.

![ajustes.png](imagenes-originales/ajustes.png)

### anadir.png

Origen: `app/src/main/res/drawable-xxxhdpi/anadir.png`.

![anadir.png](imagenes-originales/anadir.png)

### avanzado.png

Origen: `app/src/main/res/drawable-xxxhdpi/avanzado.png`.

![avanzado.png](imagenes-originales/avanzado.png)

### corazon.png

Origen: `app/src/main/res/drawable-xxxhdpi/corazon.png`.

![corazon.png](imagenes-originales/corazon.png)

### exclamacion.png

Origen: `app/src/main/res/drawable-xxxhdpi/exclamacion.png`.

![exclamacion.png](imagenes-originales/exclamacion.png)

### exit.png

Origen: `app/src/main/res/drawable-xxxhdpi/exit.png`.

![exit.png](imagenes-originales/exit.png)

### experto.png

Origen: `app/src/main/res/drawable-xxxhdpi/experto.png`.

![experto.png](imagenes-originales/experto.png)

### facil.png

Origen: `app/src/main/res/drawable-xxxhdpi/facil.png`.

![facil.png](imagenes-originales/facil.png)

### first_view.png

Origen: `app/src/main/res/drawable-xxxhdpi/first_view.png`.

![first_view.png](imagenes-originales/first_view.png)

### game_over.png

Origen: `app/src/main/res/drawable-xxxhdpi/game_over.png`.

![game_over.png](imagenes-originales/game_over.png)

### high_score.png

Origen: `app/src/main/res/drawable-xxxhdpi/high_score.png`.

![high_score.png](imagenes-originales/high_score.png)

### intermedio.png

Origen: `app/src/main/res/drawable-xxxhdpi/intermedio.png`.

![intermedio.png](imagenes-originales/intermedio.png)

### logo.png

Origen: `app/src/main/res/drawable-xxxhdpi/logo.png`.

![logo.png](imagenes-originales/logo.png)

### loudspeaker.png

Origen: `app/src/main/res/drawable-xxxhdpi/loudspeaker.png`.

![loudspeaker.png](imagenes-originales/loudspeaker.png)

### math_games.png

Origen: `app/src/main/res/drawable-xxxhdpi/math_games.png`.

![math_games.png](imagenes-originales/math_games.png)

### multiplicar.png

Origen: `app/src/main/res/drawable-xxxhdpi/multiplicar.png`.

![multiplicar.png](imagenes-originales/multiplicar.png)

### noticias.png

Origen: `app/src/main/res/drawable-xxxhdpi/noticias.png`.

![noticias.png](imagenes-originales/noticias.png)

### play.png

Origen: `app/src/main/res/drawable-xxxhdpi/play.png`.

![play.png](imagenes-originales/play.png)

### restar.png

Origen: `app/src/main/res/drawable-xxxhdpi/restar.png`.

![restar.png](imagenes-originales/restar.png)

### restart.png

Origen: `app/src/main/res/drawable-xxxhdpi/restart.png`.

![restart.png](imagenes-originales/restart.png)

### second_view.png

Origen: `app/src/main/res/drawable-xxxhdpi/second_view.png`.

![second_view.png](imagenes-originales/second_view.png)

### star.png

Origen: `app/src/main/res/drawable-xxxhdpi/star.png`.

![star.png](imagenes-originales/star.png)

### stopwatch.png

Origen: `app/src/main/res/drawable-xxxhdpi/stopwatch.png`.

![stopwatch.png](imagenes-originales/stopwatch.png)

### think.png

Origen: `app/src/main/res/drawable-xxxhdpi/think.png`.

![think.png](imagenes-originales/think.png)

### third_view.png

Origen: `app/src/main/res/drawable-xxxhdpi/third_view.png`.

![third_view.png](imagenes-originales/third_view.png)

### user.png

Origen: `app/src/main/res/drawable-xxxhdpi/user.png`.

![user.png](imagenes-originales/user.png)

### warning_person.png

Origen: `app/src/main/res/drawable-xxxhdpi/warning_person.png`.

![warning_person.png](imagenes-originales/warning_person.png)
