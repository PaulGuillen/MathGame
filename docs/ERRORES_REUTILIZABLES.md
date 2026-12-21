# Diálogo común de errores

El componente `AppErrorDialog` centraliza la tarjeta blanca redondeada, el icono rojo sobre fondo suave, el texto centrado y las acciones primaria verde y secundaria clara. El botón secundario solo se muestra cuando existe una segunda acción útil.

Se usa en validaciones de login/registro, errores de Authentication y guardado de perfil, cargas de noticias, perfil, estadísticas, historial y resumen, y fallos al guardar puntajes/resultados. Los mensajes de éxito siguen siendo independientes.

## Uso en un flujo nuevo

Desde una `AppCompatActivity`:

```kotlin
import devpaul.business.piensarapido.ui.error.showAppError
import devpaul.business.piensarapido.ui.error.showAuthError
import devpaul.business.piensarapido.ui.error.showFieldError

showAppError(error)
showAppError(error, R.string.error_save_title)
showAuthError(error, registering = false)
showFieldError(R.string.error_invalid_email, R.id.edt_correo)
```

Para acciones específicas, usar `AppErrorDialog.show(...)`. Las acciones disponibles son cerrar, enfocar un campo, ejecutar el botón de reintento existente, abrir login y volver a autenticarse. Se guardan como argumentos del fragmento para conservarlas al recrear la pantalla. El componente evita diálogos duplicados y no presenta mensajes técnicos del servidor ni credenciales al usuario.

El correo ya registrado ofrece «Ir a iniciar sesión» y «Corregir correo». Un fallo al guardar el perfil permite reintentar con el UID ya creado, sin crear otra cuenta. La contraseña o el correo incorrectos comparten un mensaje de credenciales y permiten volver a los campos.

## Validación

`AppErrorDialogTest` comprueba los mensajes de errores de credenciales, formato de correo, red y permisos, y el diálogo de correo existente tras recrear la actividad, incluida su acción de enfocar el correo y la prevención de duplicados. Usa errores simulados, sin crear cuentas ni consultar Firebase.

![Ejemplo de correo existente](diseno-implementado/error-correo-existente.png)
