# Adaptación nativa del diseño de Stitch

Referencia: los 29 HTML de `docs/diseño/stitch_redise_o_ui_piensa_r_pido/` y las capturas entregadas por el usuario.

Se trasladó el estilo a layouts XML y Material Components: fondo `#F8FBEC`, texto `#191D14`, acciones `#3E6A00`, tarjetas blancas y radios de 12–16 dp. Se conservaron los archivos de imagen originales y las integraciones existentes con Authentication y Firestore. No se incorporó HTML mediante WebView.

La adaptación abarca bienvenida, acceso, registro, inicio, niveles, tres partidas, resultados, perfil, estadísticas, historial, resumen gráfico, noticias, ajustes y estados de carga/vacío/conexión. Los elementos de las referencias que requerirían funciones nuevas no se añadieron como controles inactivos. Por ejemplo, no se muestra un interruptor de sonido sin una implementación de audio. El cierre de sesión utiliza el mismo diálogo desde el perfil y desde Atrás en el inicio.

La tipografía de cuerpo usa la fuente nativa del sistema; se conserva Montserrat Alternates donde ya se utiliza. Es una adaptación de las referencias, no una reproducción exacta en píxeles del HTML. Los textos se mantienen como recursos Android.

## Capturas de la app ejecutándose

Estas imágenes proceden del flujo real Inicio → Suma → Fácil; no contienen datos de ejemplo de Firestore.

### Inicio

![Inicio](inicio.png)

### Niveles

![Niveles](niveles.png)

### Partida de suma

![Partida](partida-suma.png)

## Validación

- Compilaciones debug y release completadas con JDK 17.
- `StitchDesignTest`: carga de los layouts, compatibilidad de campos de registro y navegación real de inicio a niveles y partida, incluyendo selección de una respuesta.
- Prueba ejecutada directamente con AndroidJUnitRunner en el emulador; resultado esperado: `OK (1 test)`.
- El test cancela el cronómetro al terminar y no registra usuarios ni guarda resultados en Firebase.

Las pruebas no cubren el registro remoto ni todas las combinaciones de datos de Firestore. Las operaciones de resta y multiplicación comparten la estructura de la partida de suma, pero no se recorrieron funcionalmente en esta prueba.
