# Modo Reto — fase 1

Implementación en la rama `feature/challenge-mode`, desde `master`. No se publicaron ni fusionaron cambios. El árbol inicial estaba limpio.

## Estructura

- `challenge-domain`: módulo JVM Kotlin sin Android. `Campaign.kt` contiene las cuarenta configuraciones, calibración de operandos, generación, estrellas, combos, desbloqueos y recompensas. `Session.kt` contiene la máquina de estados con reloj monotónico y aleatoriedad inyectados.
- `app/.../challenge/ChallengeViewModel.kt`: única partida observable, eventos serializados en el hilo principal y temporizador ajeno a las vistas. Los tokens impiden aceptar respuestas duplicadas o atrasadas. El reloj se pausa al abandonar el primer plano.
- `ChallengeStore.kt`: documento local por UID o invitado, guardado con un único `SharedPreferences.commit` bajo bloqueo. Los mejores puntos y estrellas solo aumentan; XP y gemas se derivan de las estrellas y cofres únicos. No utiliza las colecciones ni las preferencias de práctica.
- `ui/shell/ChallengeFragment.kt`: mapa con camino Bézier entre nodos medidos, mundos, estados, detalles, cofres, recursos y recuperación del desplazamiento.
- `ChallengeActivity.kt` y `activity_challenge.xml`: partida, alternativas/teclado, memoria, jefe, feedback, resultados y repaso de errores sin premios. Conserva la pregunta al rotar mediante ViewModel. Al pasar a segundo plano oculta la pregunta y conserva el tiempo restante. Confirma antes de abandonar.

Se reutilizan el tema, tipografía, ilustración de experto y componentes Material existentes. La animación del jefe cambia en la fase de furia y respeta la escala de animaciones del sistema. No se añadieron sonidos o vibraciones: la práctica actual tampoco expone preferencias de estos efectos. Inicio, perfil, clasificación y estadísticas clásicas conservan su implementación.

El acceso de práctica «Ir al Modo Reto» sigue funcionando con el destino existente `MainActivity(tab=nav_challenge)`. El resultado del cuarto jefe y el mapa muestran el cierre de campaña, permitiendo repetir niveles.

## Reglas que conviene conocer

- Solo el primer nivel empieza disponible. Cada jefe exige los nueve niveles aprobados y veinte estrellas en esos nueve niveles.
- Las estrellas porcentuales se calculan con enteros y sin redondear. 4/5 concede una estrella; 9/10 concede dos.
- Los aciertos netos de Contrarreloj restan uno por error y nunca generan deuda negativa. Los puntos de combo se muestran por separado.
- Los relojes globales de Contrarreloj y Jefe siguen avanzando mientras se lee feedback. Los relojes por pregunta empiezan con la siguiente pregunta. La pausa del sistema detiene ambos tipos.
- Los cofres se reclaman explícitamente en el mapa después de aprobar los niveles 3, 7 y 10. Reintentar o reabrir no duplica estrellas, XP ni gemas.
- Solo se persisten resultados terminados. Si Android mata el proceso durante un intento, comienza un intento nuevo; los resultados confirmados permanecen guardados.

## Verificación real

Entorno: Windows, JDK `C:\Users\PAUL\.jdks\ms-17.0.16`, wrapper Gradle 7.3.3, emulador Pixel 8 Pro / Android 16 (`emulator-5554`). Variantes de app: `debug` y `release`, sin flavors. Se verificó `debug`.

```powershell
$env:JAVA_HOME='C:\Users\PAUL\.jdks\ms-17.0.16'
.\gradlew.bat :app:assembleDebug :app:assembleDebugAndroidTest :app:testDebugUnitTest :challenge-domain:test :app:lintDebug --console=plain
```

Compilación y pruebas JVM correctas: 17 pruebas nuevas de dominio y 12 pruebas existentes de app. Incluyen una campaña completa de cuarenta niveles, operandos y alternativas, incógnitas, umbrales, daño/furia/corazones, victoria en la última pregunta permitida, expiración y pausa, respuestas duplicadas, combos, cofres idempotentes y mejora de una a tres estrellas (+50 XP). La campaña perfecta termina con 120 estrellas, 3000 XP y 320 gemas.

Lint termina con **cero errores**. Mantiene advertencias generales del proyecto. Se anotaron cuatro atributos ya existentes de las barras del sistema con su API correspondiente (`tools:targetApi`); Android ignora esos atributos en las versiones anteriores.

Se ejecutó `connectedDebugAndroidTest`. El ejecutor UTP de esta versión de AGP presentó un error de plataforma y llegó a utilizar un APK de pruebas anterior. La verificación final del dispositivo usa instalación explícita y el runner AndroidJUnitRunner:

```powershell
$adb='C:\Users\PAUL\AppData\Local\Android\Sdk\platform-tools\adb.exe'
& $adb install -r app/build/outputs/apk/debug/app-debug.apk
& $adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
& $adb shell am instrument -w -e class devpaul.business.piensarapido.ChallengeFlowTest devpaul.business.piensarapido.test/androidx.test.runner.AndroidJUnitRunner
& $adb shell am instrument -w -e class devpaul.business.piensarapido.PracticeFlowTest,devpaul.business.piensarapido.StatsTabNavigationTest devpaul.business.piensarapido.test/androidx.test.runner.AndroidJUnitRunner
```

Resultados: cinco pruebas instrumentadas de Reto y cinco pruebas clásicas correctas. Reto verifica partida completa, resultados conservados al rotar, pregunta/tiempo conservados al rotar y pasar a segundo plano, ocultación de pregunta, aislamiento de almacenamiento, reapertura del repositorio, mapa y acceso desde práctica. Las pruebas conservan el progreso previo del perfil. Se repitió la suite de Reto con modo avión y Wi-Fi desactivado; pasó sin conexión. Al terminar se restauró la conectividad original del emulador.

Los informes JVM y lint están en `challenge-domain/build/reports/tests/test`, `app/build/reports/tests/testDebugUnitTest` y `app/build/reports/lint-results-debug.html`. Los logs locales `challenge-*.log` están ignorados por Git. Se revisó visualmente una captura del mapa.

## Comprobaciones manuales pendientes

1. En un dispositivo físico, revisar todos los mundos con TalkBack, fuente grande, tema claro/oscuro y animaciones desactivadas; comprobar las alternativas, teclado y los tres tipos de pregunta de los jefes.
2. Reclamar un cofre, cerrar la aplicación desde el sistema y volver a abrir: recursos y récord deben conservarse. Repetir tras matar el proceso a mitad de un intento: no debe conceder premios parciales.
3. Cambiar entre dos cuentas reales e invitado usando el flujo de sesión y comprobar que cada uno recupera su campaña. La separación de documentos se probó automáticamente; no se realizaron cambios de autenticación de cuentas reales.
4. Recorrer manualmente hasta el cuarto jefe y comprobar el resumen y el retorno a niveles anteriores. Las cuarenta combinaciones y su progresión se probaron automáticamente en el dominio; no se jugaron las cuarenta pantallas a mano.

No se incluyeron ligas, duelos, misiones diarias, rachas, tienda, entrenamiento adaptativo ni mundos adicionales.
