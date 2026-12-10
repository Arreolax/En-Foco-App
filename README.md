# En Foco: Organiza y concéntrate!

**En Foco** es una aplicación Android diseñada para ayudarte a organizar tus tareas y mantener la concentración. Combina una agenda sencilla, recordatorios estrictos, un widget de inicio rápido y sesiones temporizadas que bloquean distracciones.

<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" alt="Icono de En Foco" width="180">
</p>

## Características

- **Gestión de tareas**
  - Crea, edita y elimina tareas.
  - Agrega una descripción, una fecha y hora límite o una repetición diaria.
  - Marca las tareas como completadas y consulta pendientes y completadas por separado.
  - Las tareas diarias vencidas se reactivan automáticamente para el día siguiente.

- **Modo concentración estricto**
  - Configura sesiones de 15, 25, 45 o 60 minutos, o elige una duración personalizada.
  - Mantiene la pantalla activa y bloquea el uso de otras aplicaciones durante la sesión.
  - Incluye salida de emergencia y finalización automática al terminar el temporizador.

- **Alarmas estrictas**
  - Programa una alarma a una hora fija diaria o mediante intervalos de 15 a 240 minutos.
  - Selecciona el tono de alarma que prefieras.
  - Desbloquea la alarma escribiendo una palabra clave fija o una palabra aleatoria.
  - Muestra una alerta de pantalla completa y permite probar la alarma inmediatamente.

- **Recordatorios de tareas**
  - Programa una alarma exacta para cada tarea con fecha límite.
  - Restaura las alarmas programadas después de reiniciar el dispositivo.

- **Widget de Android**
  - Consulta las tareas pendientes desde la pantalla de inicio.
  - Marca tareas como completadas directamente desde el widget.
  - Accede rápidamente a la opción para crear una nueva tarea.


## Requisitos

- Android Studio con compatibilidad para el plugin de Android.
- JDK 17.
- Android 8.0 (API 26) o superior.
- Permisos opcionales según las funciones que uses:
  - Notificaciones.
  - Alarmas exactas.
  - Intento de pantalla completa.
  - Inicio al arrancar el dispositivo.


## Permisos y funcionamiento estricto

Al iniciar por primera vez, la aplicación solicitará o dirigirá al usuario a los ajustes necesarios para:

- Mostrar alarmas sobre la pantalla de bloqueo.
- Programar alarmas exactas.
- Enviar notificaciones.

El modo concentración intenta mantener la sesión activa mediante bloqueo de tareas y reapertura automática si el usuario intenta salir. Según la configuración del dispositivo y la versión de Android, puede ser necesario activar el modo de fijación o aceptar permisos adicionales en los ajustes del sistema.

## Persistencia

- Las tareas se almacenan localmente en una base de datos **Room**.
- Las preferencias de alarmas y desbloqueo se guardan con **DataStore Preferences**.
- Las alarmas se reprograman al modificar tareas o preferencias.