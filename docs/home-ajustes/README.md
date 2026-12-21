# Home, navegación y ajustes

Se conserva el verde de Piensa Rápido y los archivos de imagen originales.

- Inicio: encabezado verde claro, bordes y sombras; icono de salida conectado al diálogo existente. Práctica de suma, resta, multiplicación y división.
- Navegación inferior: Inicio, Reto, Noticias y Ajustes. Los destinos mantienen visible la barra.
- Reto: pantalla de «Próximamente». La futura ruta de niveles con diez subniveles por nivel todavía no se implementa.
- Ajustes: perfil con nombre y correo, edición solo del nombre, acceso a estadísticas, preferencias, soporte, cierre de sesión y versión. Las opciones de soporte conservan el orden de la referencia: sugerencias, compartir, términos y privacidad; la información adicional se despliega desde una fila.
- Apariencia: Sistema, Claro y Oscuro, con selección persistente. Se mantiene el verde en ambos temas. El único idioma disponible actualmente es español.
- La valoración permite de una a cinco estrellas y un comentario opcional de hasta 1000 caracteres.
- Los términos y la privacidad se abren dentro de la app usando las páginas que ya estaban configuradas en el proyecto. No se copió el contenido legal de InfoPerú.

## Datos

El nombre se actualiza con `Users/{uid}.update("name", ...)`; el editor no modifica el correo ni la contraseña. Las valoraciones se guardan en `Feedback/{uid}`, reemplazando la valoración anterior de esa cuenta. Los resultados de división se separan en `Divpoints/{uid}` y `AllResultsDiv`.

No se cambiaron ni desplegaron reglas de Firestore. El guardado necesita que las reglas del proyecto permitan al usuario actualizar su nombre y escribir su valoración. Las pruebas de interfaz no crean usuarios ni escriben perfiles o valoraciones reales.

## Validación

- Compilaciones debug y release con JDK 17.
- Tres pruebas instrumentadas (incluida la separaci?n del contenido respecto a la barra de estado): navegación/salida/soporte/editor; persistencia de apariencia al recrear la actividad; generación de divisiones exactas y selección de una respuesta correcta en la partida.
- La prueba del generador comprueba 400 preguntas de los cuatro niveles: divisor positivo, división exacta, cuatro respuestas distintas y presencia de la respuesta correcta.

## Capturas

Las capturas se tomaron en emulador. El editor usa «Ana» y un correo de ejemplo; el perfil vacío de Ajustes corresponde a una sesión de prueba sin usuario autenticado.

![Home](home.png)

![Ajustes](ajustes.png)

![Editar nombre](editar-nombre.png)

![Apariencia oscura](ajustes-oscuro.png)

![División](division.png)
