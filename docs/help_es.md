# aoooa-adb Guía de uso

[简体中文](help.md) | [English](help_en.md) | [Русский](help_ru.md) | [العربية](help_ar.md) | **Español** | [Français](help_fr.md)

Documento actualizado el 1 de enero de 2027.

## Prefacio

Si es nuevo en aoooa-adb, comience con Introducción para conectar un dispositivo. Luego salte a duplicación de pantalla, administración de archivos o registros según sea necesario. No es necesario leer la guía completa antes de comenzar.

- **Controlador**: El dispositivo que ejecuta aoooa-adb e inicia conexiones y acciones.
- **Destino**: El dispositivo que acepta la conexión ADB y realiza esas acciones. Cuando emparejas y conectas el mismo dispositivo, actúa como controlador y objetivo.

Esta guía se centra en los controles y funciones de aoooa-adb. La configuración de Android varía según la versión y el fabricante; siga las instrucciones en su dispositivo. Las referencias del final cubren la configuración del sistema o herramientas de terceros, no los controles de la aplicación.

### Permisos y privacidad

**Para utilizar todas las funciones, otorgue todos los permisos y autorizaciones del sistema solicitados por la aplicación. Los permisos faltantes pueden impedir que funcionen las funciones relacionadas. Las configuraciones de permisos disponibles varían según la versión de Android; sigue las indicaciones que se muestran en tu dispositivo.**

Los permisos y autorizaciones se utilizan para los siguientes fines:

- **Notificaciones**: ingrese códigos de emparejamiento desde el panel de notificaciones y vea el estado del servicio y el progreso de la descarga. Habilite las notificaciones de aplicaciones antes de vincular este dispositivo.
- **Red y dispositivos cercanos**: conéctese mediante depuración inalámbrica y descubra dispositivos en la red local. El acceso a la red también se utiliza para buscar actualizaciones y descargar APK. Android otorga algunos permisos automáticamente sin un aviso por separado.
- **Acceso a archivos**: lea los archivos y APK que seleccione para transferir o instalar. Dependiendo de su sistema, el acceso se puede otorgar mediante un permiso de almacenamiento o el selector de archivos del sistema.
- **Lista de aplicaciones instaladas**: le permite seleccionar aplicaciones instaladas en este dispositivo e instalarlas en el dispositivo de destino.
- **Acceso USB**: permite que la aplicación acceda a un dispositivo USB conectado. También debe aprobar la depuración USB en el dispositivo de destino.
- **Instalar aplicaciones desconocidas**: instale actualizaciones de aplicaciones a través del instalador del paquete del sistema.
- **Autorización de Shizuku**: utilice funciones que dependen de Shizuku, como la captura de registros a través de Shizuku. Inicie Shizuku y otorgue acceso antes de usar estas funciones. Esta autorización no es necesaria si no los utiliza.

**Esta aplicación no roba tus datos privados. Los permisos se utilizan únicamente para proporcionar funciones como conexiones de dispositivos, depuración, transferencias de archivos, administración de aplicaciones y registro, no para recopilar datos privados sin su autorización.**

Las comprobaciones de actualizaciones y las descargas de APK se ponen en contacto con servidores de actualización o servicios de descarga; No todas las funciones funcionan completamente sin conexión. Los registros y la salida de comandos pueden contener información confidencial. Revíselos antes de compartirlos y elimine los detalles confidenciales antes de enviar comentarios. Tenga cuidado al autorizar clientes MCP: permitir que un cliente ejecute comandos puede darle acceso a los datos del dispositivo de destino.

## Contenidos

- [1. Primeros pasos](#1-primeros-pasos)
- [2. Configuración de MCP](#2-configuración-de-mcp)
- [3. Comentarios](#3-comentarios)
- [4. Modo de control y duplicación de pantalla](#4-modo-de-control-y-duplicación-de-pantalla)
- [5. Gestión de archivos y aplicaciones](#5-gestión-de-archivos-y-aplicaciones)
- [6. Registros en vivo](#6-registros-en-vivo)
- [7. Copia de seguridad, restauración y actualizaciones](#7-copia-de-seguridad-restauración-y-actualizaciones)
- [8. Notas de funciones](#8-notas-sobre-funciones)
- [Referencias](#referencias)
- [Epílogo](#epílogo)

## 1 Primeros pasos

### 1.1 Depuración USB (conexión por cable)

En el teléfono que ejecuta esta aplicación, habilite la conexión OTG si su sistema proporciona ese interruptor. En el dispositivo de destino, habilite la "depuración de USB" (USB debugging) en las opciones de desarrollador. Los nombres y ubicaciones de las configuraciones varían según el teléfono; busque los pasos para su modelo si es necesario. Las instrucciones específicas del dispositivo no se tratan aquí.

En la pantalla de inicio de aoooa-adb, toque el menú de tres líneas en la parte superior izquierda y seleccione depuración por cable. Conecte los dispositivos mediante un cable de datos USB y un adaptador OTG si es necesario. Permita que la aplicación acceda al dispositivo USB, luego desbloquee el dispositivo de destino y apruebe su mensaje de depuración USB. Si la conexión no se inicia automáticamente, toque el botón de conexión en la página de depuración por cable. Cuando el estado en la parte superior derecha cambia de "Desconectado" (Disconnected) a "Conectado" (Connected), la conexión estará lista.

### 1.2 Depuración inalámbrica

#### Habilitar la depuración inalámbrica (Android 11 y versiones posteriores)

Siga estos pasos en el dispositivo de destino. Si está emparejando este teléfono consigo mismo, use la configuración de este teléfono.

1. Abra "Configuración > Acerca del teléfono" (Settings > About phone) y busque "Número de compilación" (Build number). En algunos teléfonos, se encuentra en "Información de software" (Software information) o "Información de versión" (Version information). Tóquelo siete veces e ingrese su PIN o contraseña de bloqueo de pantalla si se le solicita, hasta que se habilite el modo de desarrollador. Omita este paso si ya está habilitado.
2. Vuelva a Configuración y busque "Opciones de desarrollador" (Developer options), generalmente en "Sistema" (System) o "Configuración adicional" (Additional settings). También puedes buscarlo en Configuración.
3. Conecte el teléfono a Wi-Fi, abra "Opciones de desarrollador > Depuración inalámbrica" (Developer options > Wireless debugging) ​​y habilítelo. Si se le solicita permitir la depuración en la red actual, apruebe solo si confía en la red.
4. Abra la página de detalles de depuración inalámbrica para encontrar la dirección IP y el puerto de la conexión. Seleccione "Emparejar dispositivo con código de emparejamiento" (Pair device with pairing code) para ver la dirección IP de emparejamiento, el puerto de emparejamiento y el código de emparejamiento.

Los nombres y ubicaciones de configuración varían según el teléfono. Estos pasos son sólo como referencia; siga lo que realmente muestra su dispositivo. Si falta una opción o los pasos no funcionan, busque instrucciones para la marca, modelo y versión del sistema de su teléfono. Los métodos específicos del dispositivo no se tratan aquí. Este método de emparejamiento no se aplica a Android 10 o versiones anteriores.

#### Conectarse a un dispositivo

Abre la aplicación. La página de depuración inalámbrica se muestra de forma predeterminada; cámbielo si es necesario.

- **Android 10 y versiones anteriores**: habilitar la depuración USB por sí solo no habilita las conexiones inalámbricas. Esta aplicación puede habilitar el puerto `5555` en el objetivo a través de una conexión ADB existente. Si aún no está conectado, siga [Depuración USB](#11-depuración-usb-conexión-por-cable) para conectarse por USB y aprobar la depuración en el destino. En el controlador, abra "Herramientas" (Tools), busque "Estado de depuración inalámbrica (5555)" (Wireless Debugging Status(5555)) en "Información del dispositivo conectado" (Connected Device Info) y toque "Activado" (On). La conexión ADB actual se cerrará al cambiar de modo. Regrese a Depuración inalámbrica en Inicio e ingrese el `IP:5555` del objetivo en el campo de conexión general. Si el destino ya escucha en otro puerto, utilice ese puerto en su lugar. Esta es una conexión TCP/IP, no el procedimiento de emparejamiento de Android 11+ que se describe a continuación.
- **Android 11 y posterior**: empareje el dispositivo antes de conectarlo por primera vez, como se describe a continuación. Para un dispositivo previamente emparejado, ingrese la dirección IP y el puerto de la conexión desde su página de detalles de depuración inalámbrica en el campo de conexión general de la aplicación, en formato `IP:port`, luego toque Conectar.

**El puerto de emparejamiento y el puerto de conexión son diferentes. Utilice el puerto en el cuadro de diálogo del código de emparejamiento para el emparejamiento y el puerto en la página de detalles de depuración inalámbrica para conectarse. La dirección IP o el puerto pueden cambiar después de reiniciar la depuración inalámbrica o cambiar de red. Verifique los valores actuales en lugar de reutilizar una dirección anterior.**

### 1.3 Emparejamiento inalámbrico

Los dispositivos Android 11 y posteriores que admiten la depuración inalámbrica del sistema se pueden emparejar y conectar sin una computadora ni un cable. Habilite la depuración inalámbrica primero siguiendo los pasos anteriores.

En "Emparejamiento de Android 11+" (Android 11+ Pairing), elige si deseas vincular este dispositivo u otro y luego sigue las indicaciones.

#### Emparejar este dispositivo

Habilite las notificaciones de la aplicación, seleccione "Emparejar este dispositivo" (Pair This Device) y siga las indicaciones de la aplicación. Abra "Depuración inalámbrica > Emparejar dispositivo con código de emparejamiento" (Wireless debugging > Pair device with pairing code) en la configuración de su teléfono. Mantenga abierto el cuadro de diálogo de emparejamiento, baje la pantalla de notificación e ingrese y envíe el código actual a través de la notificación de emparejamiento de la aplicación.

La entrada de código basada en notificaciones requiere que las notificaciones de la aplicación estén habilitadas. Utilice el código que se muestra en el cuadro de diálogo actual; si caduca, consiga uno nuevo.

#### Emparejar otro dispositivo

Conecte el controlador y el objetivo a la misma red local. Hay tres modos de emparejamiento disponibles; Se recomiendan los dos primeros:

- **Emparejamiento inteligente**: en el dispositivo de destino, abra "Depuración inalámbrica > Emparejar dispositivo con código de emparejamiento" y mantenga el cuadro de diálogo abierto. La aplicación descubre automáticamente la dirección de emparejamiento y el puerto. Seleccione el dispositivo de destino e ingrese su código de emparejamiento.
- **Emparejamiento QR**: en el dispositivo de destino, seleccione "Emparejar dispositivo con código QR" (Pair device with QR code). Utilice ese dispositivo para escanear el código QR que muestra esta aplicación y luego siga las instrucciones.
- **Emparejamiento manual**: abra el cuadro de diálogo del código de emparejamiento en el dispositivo de destino, luego ingrese la dirección IP, el puerto de emparejamiento y el código de emparejamiento de ese diálogo en esta aplicación.

Si el "Emparejamiento inteligente" (Smart Pairing) o el "Emparejamiento de código QR" (QR Code Pairing) dejan de encontrar nuevos dispositivos, consulte [La detección se detiene después de 60 segundos](#81-emparejar-otro-dispositivo-el-descubrimiento-se-detiene-después-de-60-segundos).

El emparejamiento no significa necesariamente que el dispositivo esté conectado. Si el estado en la parte superior derecha todavía dice "Desconectado", regrese a la página de detalles de depuración inalámbrica del dispositivo de destino e ingrese su dirección IP y puerto de conexión en el campo de conexión general de la aplicación.

### Notas importantes

Todas las operaciones de depuración inalámbrica anteriores, tanto en Android 11 y posteriores como en Android 10 y anteriores, requieren que los dispositivos estén en la misma red local. Incluso en la misma red Wi-Fi, una red de invitados o una configuración de aislamiento del enrutador pueden impedir que los dispositivos se comuniquen entre sí. Si el descubrimiento falla, intente el emparejamiento manual y verifique la configuración de su red.

Habilite la depuración solo en redes confiables. No comparta códigos de emparejamiento con extraños ni autorice dispositivos que no reconoce. Desactive la depuración inalámbrica cuando ya no sea necesaria.

## 2 Configuración de MCP

Abra "Configuración > Configuración de MCP" (Settings > MCP Settings) en la aplicación para configurar MCP. El servicio MCP (Model Context Protocol) permite a los clientes de IA como Claude Desktop y Cursor llamar a las herramientas integradas de la aplicación a través de un protocolo estándar para enviar y depurar el dispositivo conectado. El servidor prefiere la versión 2025-11-25 del protocolo MCP y es compatible con clientes 2025-06-18 y 2024-11-05; el servidor y las herramientas declaran iconos integrados, que los clientes compatibles muestran como el icono de la aplicación.

### 2.1 Modos de comunicación y conmutación de servicio

- **Habilitar servidor MCP**: interruptor maestro. Mientras se ejecuta, el estado en curso se muestra en la barra de notificaciones.
- **Permitir acceso LAN**: cuando está habilitado, los dispositivos en la misma red pueden acceder al servicio MCP local. Aparece un cuadro de diálogo de advertencia de riesgo antes de habilitarlo y se recomienda encarecidamente la autenticación de token. Si aún así lo dejas desactivado, úsalo sólo en una red en la que confíes.
- **Modos de comunicación**: el modo HTTP estándar (SHTTP) y el modo de transmisión SSE se pueden habilitar en cualquier combinación, pero al menos uno debe permanecer encendido; el modo SSE tiene un número máximo configurable de clientes (predeterminado 2). Al cambiar los modos, se activa el reinicio del servicio.
- **Dirección de escucha y configuración del cliente**: toque la dirección de escucha para copiarla; la "Configuración del cliente (JSON oficial)" (Client Config (Official JSON)) se puede pegar directamente en clientes como Claude Desktop y Cursor.
- **Configuración del servidor**: configure el puerto de escucha (1024–65535) y el token de acceso al servicio (regenerable). Con la verificación de autenticación habilitada, los clientes deben presentar el token.

### 2.2 Reglas de bloqueo de seguridad

La sección "Reglas de seguridad" (Security Rules) bloquea los comandos de alto riesgo solicitados por los clientes y admite agregar, editar y eliminar por lotes:

- **Coincidencia exacta**: intercepta cuando la cadena de comando recortada coincide exactamente.
- **Coincidencia de verbos**: intercepta cuando el verbo de comando principal coincide después de la expansión del comando encadenado.
- Cada regla puede llevar una descripción, devuelta a la IA como explicación cuando se activa una intercepción.

### 2.3 Herramientas disponibles

- **Ejecutar comando de shell (`execute_shell_command`)**: ejecuta comandos de shell no interactivos en el dispositivo Android conectado para administración del sistema, consultas de estado y filtrado de registros; La salida demasiado larga se almacena en caché en páginas y se puede leer más pasando un número de página.
- **Listar reglas de seguridad (`list_security_rules`)**: Devuelve las reglas de bloqueo de seguridad activas (modo, patrón y descripción) para que la IA pueda evitar de manera proactiva comandos prohibidos de alto riesgo.

### Notas importantes

- No confiar únicamente en las reglas; es posible que se pasen por alto.
- Habilite siempre la autenticación de token cuando habilite el acceso a LAN.
- Autorizar a los clientes con precaución: un cliente al que se le permite ejecutar comandos puede acceder a los datos en el dispositivo de destino.

## 3 Comentarios

Si algo sale mal, vuelva a intentar la función primero. Si ve un mensaje de error que no comprende, intente buscarlo en línea. Si eso no resuelve el problema, guarde los registros, luego reinicie la aplicación e inténtelo nuevamente; Si el problema persiste, también puedes reiniciar tu teléfono después de guardar los registros. No borre los registros o los datos de la aplicación primero, ya que esto puede eliminar la información necesaria para investigar.

- **Registros de la pantalla de inicio**: toque "Copiar registro" (Copy Log) en el panel de registro de la pantalla de inicio, luego pegue el texto en un archivo o nota y guárdelo. No confíe únicamente en el portapapeles para mantener sus registros.
- **Diagnóstico de la aplicación**: en el controlador, abra "Configuración > Diagnóstico de la aplicación" (Settings > App diagnostics) y toque "Exportar todos los registros" (Export all logs) para guardar un ZIP. Para exportar un solo registro, toque "Ver todos los registros" (View all logs), abra el registro y toque "Exportar" (Export). Para exportar varios, elija "Editar" (Edit) en el menú de la parte superior derecha, seleccione los registros y expórtelos como ZIP. También puede abrir la "Guía de uso" (Usage guide) y los "Comentarios" (Feedback) desde el diagnóstico de la aplicación.
- **Buscar los archivos de registro de la aplicación manualmente**: Generalmente se almacenan en `/sdcard/Android/data/com.aoooa.adb/files/logs/`. Algunos sistemas restringen el acceso a `Android/data` y la aplicación utiliza un directorio interno si el almacenamiento externo no está disponible. Intente exportar primero a través de "Diagnóstico de aplicación" (App diagnostics). Estos son los registros de tiempo de ejecución de la aplicación, no Logcat en vivo.

Si reiniciar no resuelve el problema, abra un problema en la [página de problemas de GitHub](https://github.com/aoooa101/aoooa-adb-android/issues). Incluya los registros guardados, la hora del problema, los pasos para reproducirlo, el modelo de su teléfono, la versión de Android y la versión de la aplicación. Se requiere una cuenta de GitHub para enviar un problema.

Los registros pueden contener información confidencial. Redactelo antes de enviarlo y no adjunte contraseñas, tokens, códigos de emparejamiento ni claves privadas de ADB.

## 4 Modo de control y duplicación de pantalla

Establezca una conexión ADB en la pestaña Inicio del controlador. Abra "Consola" (Console) en la navegación inferior, toque el ícono de tres líneas en la parte superior izquierda y elija "Modo de control" (Control Mode). Las conexiones Fastboot no admiten la duplicación de pantalla.

1. Elija un nivel de "Calidad de video" (Video quality). Habilite "Visualización de media pantalla" (Half-screen display) para una vista de media pantalla, o déjela desactivada para pantalla completa.
2. Habilite "Permitir control" (Allow control) para enviar entradas táctiles y de teclas al objetivo, o déjelo desactivado para verlo únicamente. Active "Audio" por separado si desea escuchar el objetivo. Funciona independientemente de "Permitir control".
3. Toque "Conectar" (Connect) para comenzar a duplicar. Toque "Desconectar" (Disconnect) cuando haya terminado.

**Si la imagen se entrecorta, el teléfono se calienta o la conexión inalámbrica es inestable, intente reducir la calidad del video. Si puede ver la imagen pero no escucha nada, primero verifique que "Audio" esté habilitado. Si la aplicación vuelve al vídeo silenciado, la transmisión de audio no pudo iniciarse o no es compatible. Todavía puedes ver la imagen.**

## 5 Gestión de archivos y aplicaciones

### 5.1 Administrador de archivos

Después de conectarse al objetivo, abra la "Consola" en el controlador, toque el ícono de tres líneas en la parte superior izquierda y elija "Administrador de archivos" (File Manager). Los directorios mostrados pertenecen al objetivo.

- **Buscar y organizar archivos**: use el campo "Ruta del dispositivo" (Device Path) en la parte superior para ver o ingresar una ruta en el destino, y los controles adyacentes para buscar el directorio actual o actualizar. Toque "Agregar" (Add) para crear una carpeta. En el menú de acciones de un archivo de destino, elija "Cambiar nombre" (Rename), "Copiar" (Copy), "Mover" (Move), "Propiedades" (Properties) o "Eliminar" (Delete) para la acción correspondiente. Al pegar nunca se sobrescribe un destino con el mismo nombre.
- **Cargar un archivo**: abra el directorio de destino en el destino, toque "Cargar archivo" (Upload File) y seleccione el archivo del controlador.
- **Descargar un archivo**: elija "Descargar" (Download) en el menú de acciones del archivo de destino y luego elija dónde guardarlo en el controlador.
- **Instalar una aplicación o ejecutar un script**: para un archivo APK, elija "Instalar APK" (Install APK) en el menú de acciones. Para un archivo de secuencia de comandos, elija "Ejecutar secuencia de comandos" (Run Script); el script se ejecuta con privilegios ADB, así que asegúrese de confiar en su fuente.
- **Editar permisos de archivo**: para un archivo normal, elija "Permisos" (Permissions) en el menú de acciones para ver los permisos actuales y cambiarlos con "Cambiar propietario" (Change owner), "Cambiar grupo" (Change group) o "Permisos". La casilla de verificación "Elevar (SU)" (Elevate (SU)) se aplica solo al cuadro de diálogo actual y se debe marcar nuevamente después de volver a abrirlo. Cuando no está marcado, los comandos se ejecutan como el usuario del shell ADB (normalmente el usuario del shell). Cuando están marcados, se ejecutan como root a través del binario su del dispositivo, lo cual es útil para archivos a los que el usuario del shell no puede acceder; Es posible que su teléfono le solicite que le otorgue acceso de root la primera vez.

**Mantenga la conexión abierta durante las transferencias. Al eliminar un archivo o carpeta, se elimina del destino y no se puede deshacer. Verifique el camino antes de continuar. Los permisos de carpeta no se pueden cambiar.**

### 5.2 Administrador de aplicaciones

Elija "Administrador de aplicaciones" (App Manager) en el mismo menú para ver las aplicaciones en el objetivo. Puede instalar un APK desde el controlador o seleccionar una aplicación ya instalada en el controlador. Verifique el dispositivo que se muestra junto a "Instalar destino" (Install target) antes de continuar.

- **Instalación transmitida por ADB**: envía el APK directamente a la sesión de instalación del sistema del objetivo sin preparar primero un archivo APK temporal.
- **ADB Push Install**: prepara el APK en `/data/local/tmp` en el destino antes de instalarlo. Puede habilitar "Eliminar automáticamente APK temporal al realizar la instalación" (Automatically delete temporary APK upon installation).
- **Acciones de la aplicación**: toque una aplicación en el objetivo para abrir su menú de acciones, donde puede "Iniciar" (Launch), "Forzar detención" (Force Stop), "Borrar caché" (Clear Cache), "Borrar datos" (Clear Data), "Desactivar" (Disable), "Desinstalar" (Uninstall), "Extraer APK" (Extract APK) o ver "Detalles de la aplicación" (App Details). Las aplicaciones del sistema desinstaladas para el usuario actual se pueden restaurar desde "Aplicaciones del sistema desinstaladas" (Uninstalled System Apps).
- **Filtrar y buscar**: busque por nombre de aplicación o nombre de paquete en la parte superior, o filtre por "Todas las aplicaciones" (All Apps), "Aplicaciones del sistema" (System Apps), "Aplicaciones de usuario" (User Apps), "Aplicaciones en ejecución" (Running Apps), "Aplicaciones deshabilitadas" (Disabled Apps) o "Aplicaciones del sistema desinstaladas".

**Acciones como Borrar datos, Desinstalar y Desactivar no se pueden deshacer. Consulta la aplicación antes de continuar.**

## 6 registros en vivo

Abra "Consola" en el controlador, toque el ícono de tres líneas en la parte superior izquierda y elija "Registros" (Logs). Toque el botón de reproducción en la parte inferior derecha para iniciar la captura y toque pausar para detenerla. Puede filtrar por nivel de registro, buscar palabras clave o establecer una lista blanca o negra de aplicaciones en la configuración de registro.

- **Capturar registros del sistema desde el objetivo**: primero establezca una conexión ADB. La aplicación intenta capturar Logcat a través de la conexión ADB actual antes de utilizar cualquier otra fuente.
- **Capture registros del sistema desde el controlador**: siga [Emparejar este dispositivo](#emparejar-este-dispositivo), establezca una conexión ADB con el controlador y luego comience la captura en "Registros". **No se requiere Shizuku.** Si prefiere usar Shizuku, desconecte la conexión ADB actual, inicie Shizuku en el controlador y autorice esta aplicación antes de capturar. La aplicación prueba primero la conexión ADB actual y utiliza Shizuku autorizado solo si no puede iniciar la captura a través de ADB. Consulte el [manual de usuario oficial de Shizuku](https://shizuku.rikka.app/guide/setup/) para la configuración.
- **Solucionar problemas aoooa-adb en sí mismo**: Guarde el "Registro de terminal" (Terminal Log) de la pantalla de inicio o los registros de tiempo de ejecución detallados descritos en [Comentarios](#3-comentarios). Estos no son los registros del sistema capturados en el modo "Registros".

## 7 Copia de seguridad, restauración y actualizaciones

### 7.1 Copia de seguridad y restauración

En el controlador, abra "Configuración > Copia de seguridad y restauración" (Settings > Backup & Restore). La configuración de la aplicación y las claves ADB se exportan por separado.

- **Configuración de exportación/Configuración de importación**: utilícelas para mover preferencias como tema e idioma, categorías personalizadas, ajustes preestablecidos de comandos y algunas configuraciones de MCP. La importación puede sobrescribir la configuración existente, así que primero haga una copia de seguridad de su configuración actual.
- **Exportar clave ADB/Importar clave ADB**: utilícelas para mover credenciales ADB entre controladores. La importación reemplaza las credenciales actuales, por lo que los objetivos previamente conectados pueden requerir autorización o emparejamiento nuevamente.

**Las copias de seguridad de la configuración pueden incluir un token MCP y los archivos de clave ADB contienen una clave privada. Mantenga ambos tipos de archivos seguros y no los comparta como registros.**

### 7.2 Buscar actualizaciones

En el controlador, abra "Configuración > Acerca de" (Settings > About) y toque "Buscar actualizaciones" (Check for Updates). Si hay una actualización disponible, siga las indicaciones de la aplicación para descargarla e instalarla usando el instalador del paquete del sistema. Si Android bloquea la instalación desde esta fuente, siga las indicaciones del sistema para otorgar permiso. Esto actualiza aoooa-adb en el controlador; no instala un APK en el objetivo.

## 8 notas sobre funciones

### 8.1 Emparejar otro dispositivo: el descubrimiento se detiene después de 60 segundos

**El emparejamiento y la conexión son pasos separados.** El emparejamiento establece confianza utilizando la dirección, el puerto de emparejamiento y el código del cuadro de diálogo de emparejamiento del objetivo o escaneando un código QR. La conexión ADB utiliza la dirección y el puerto de conexión que se muestran en la pantalla principal de depuración inalámbrica del objetivo.

El cuadro de diálogo "Emparejar otro dispositivo" (Pair Another Device) busca el **puerto de conexión** en segundo plano para que pueda conectarse automáticamente después del emparejamiento. "Emparejamiento inteligente" y "Emparejamiento de código QR" también escuchan el **puerto de emparejamiento** por separado. Después de 60 segundos, el diálogo detiene a ambos oyentes en segundo plano. **Este es un límite en el descubrimiento de puertos, no en la vida útil del código de emparejamiento. No cierra el cuadro de diálogo, no desactiva la depuración inalámbrica ni desconecta una sesión ADB activa.**

Una vez que el emparejamiento se realiza correctamente, la aplicación utiliza el puerto de conexión que ya encontró o lo vuelve a buscar brevemente. Si todavía dice "Desconectado", ingrese `IP:connection-port` desde la pantalla principal de depuración inalámbrica del objetivo en el campo de conexión general del controlador. No utilice el puerto del cuadro de diálogo de emparejamiento ni vuelva a emparejarlo simplemente porque la conexión automática no se inició.

- **El objetivo aún no ha aparecido**: cierre y vuelva a abrir "Emparejar otro dispositivo", luego abra nuevamente el cuadro de diálogo del código de emparejamiento en el objetivo o escanee el código QR nuevamente. "Actualizar" (Refresh) en "Emparejamiento de códigos QR" solo genera un nuevo código QR; no reinicia el descubrimiento.
- **El objetivo ya apareció**: si el objetivo aún muestra un código de emparejamiento válido, puedes ingresarlo y continuar. No es necesario empezar de nuevo sólo porque el descubrimiento se ha detenido.
- **El objetivo aún no aparece**: cambie a "Emparejamiento manual" (Manual Pairing) e ingrese la dirección IP, el puerto de emparejamiento y el código de emparejamiento que se muestran actualmente en el objetivo. El emparejamiento manual no depende del descubrimiento.

### 8.2 Herramientas

Abra "Herramientas" en la navegación inferior del controlador para ejecutar las siguientes acciones en el dispositivo conectado. Toca el ícono de tres líneas en la parte superior izquierda para cambiar entre "Herramientas" y "Preajustes" (Presets):

- **Información del dispositivo conectado**: muestra el estado de la conexión, el modelo, el sistema operativo, la batería, SELinux y más. En Android 10 y versiones anteriores, toque "Activado" o "Desactivado" (Off) en la fila "Estado de depuración inalámbrica (5555)" para alternar la escucha del puerto 5555 en el objetivo.
- **Congelador de aplicaciones en caché**: activa o desactiva el Congelador de aplicaciones en caché del objetivo; el estado actual se muestra como "Activado" (Enabled) o "Desactivado" (Disabled).
- **Modificar DPI de pantalla**: Muestra la densidad física predeterminada y la densidad actual. Ingrese un "Valor de DPI objetivo" (Target DPI Value) en el cuadro de diálogo y confirme para aplicarlo, o toque "Restablecer valor predeterminado" (Reset Default).
- **Captura de pantalla**: captura la pantalla actual del objetivo para obtener una vista previa; puede "Guardar en la galería" (Save to Gallery), "Volver a tomar" (Retake) o "Eliminar archivo remoto" (Delete Remote File).
- **ADB Auth**: escanea aplicaciones privilegiadas o de marco instaladas en el objetivo, le permite seleccionarlas y otorga permisos o inicia servicios por lotes. Los resultados aparecen en "Resultado de autorización ADB" (ADB Authorization Result).
- **Enviar archivo al dispositivo**: seleccione un archivo local y un "Directorio de destino" (Target Directory), luego toque "Iniciar transferencia" (Start Transfer).
- **Imagen de partición flash**: en el modo Fastboot, seleccione un archivo .img, ingrese la "Partición de destino" (Target Partition) y toque "Flash ahora" (Flash Now). Flashear particiones es arriesgado; Confirme que la imagen coincida con la partición antes de continuar.

**La mayoría de las herramientas requieren una conexión ADB y las herramientas Fastboot requieren una conexión Fastboot. Los botones que no se aplican se desactivan cuando no hay ningún dispositivo conectado o el dispositivo está en modo Fastboot.**

### 8.3 Preajustes

En la página "Herramientas", toque el ícono de tres líneas en la parte superior izquierda y elija "Preajustes". La aplicación incluye comandos integrados en "Frameworks", "Sistema", "Energía" (Power) y "Fastboot". Toque un comando para ejecutarlo en el objetivo y ver el resultado.

- Utilice la búsqueda superior para filtrar comandos. El menú superior derecho le permite "Agregar comando personalizado" (Add Custom Command), "Nueva categoría" (New Category) o ingresar "Administrar" (Manage) para seleccionar todo, "Mover a categoría" (Move to Category) y "Eliminar seleccionados" (Delete Selected).
- En "Configuración > General" (Settings > General), toque "Restaurar ajustes preestablecidos predeterminados" (Restore Default Presets) para restaurar los comandos integrados; Primero aparece un mensaje de confirmación.
- Al tocar un comando mientras no hay ningún dispositivo conectado, se le solicitará que se conecte primero.

### 8.4 Consola y terminal Shell

Abra "Consola" en la navegación inferior del controlador. Muestra la vista "Terminal Shell" (Shell Terminal) de forma predeterminada. Toque el ícono de tres líneas en la parte superior izquierda para alternar entre "Terminal Shell", "Registros", "Modo de control", "Administrador de archivos" y "Administrador de aplicaciones"; estas son las mismas vistas a las que se llega desde el menú.

En Shell Terminal, ingrese un comando y envíelo para ejecutar. Encima de la entrada hay teclas rápidas para Ctrl, Tab (completar comando), Enter y símbolos comunes. El menú en la parte superior derecha le permite "Copiar salida" (Copy Output) o "Borrar" (Clear). El terminal no puede ejecutar comandos mientras no haya ningún dispositivo conectado.

El terminal admite las secuencias de control ANSI habituales: colores de texto e inversión de vídeo, borrado de pantalla, desplazamiento del cursor a izquierda y derecha, borrado e inserción de caracteres, caracteres anchos (como el chino) alineados en dos columnas y tabulaciones cada 8 columnas. Los programas que redibujan toda la pantalla (como top y vi) aún no son compatibles; la salida se sigue añadiendo línea por línea y puede verse distorsionada.

### 8.5 Descripción general de la configuración

Abra "Configuración" (Settings) en la navegación inferior. Las páginas principales son:

- **Preferencias**: cambie "Tema" (Theme) ("Seguir el sistema" (Follow System), "Oscuro" (Dark) o "Claro" (Light)), "Color del tema" (Theme Color), "Idioma" (Language) y "Acción de toque del dispositivo LAN" (LAN Device Tap Action) (si al tocar un dispositivo LAN descubierto se "Conectará directamente" (Connect Directly) o "Rellenará solo la entrada" (Fill Input Only)). "Idioma" es una lista desplegable con "Seguir el sistema" (Follow system), "中文", "English" y "Русский". La interfaz actualmente solo está disponible en chino, inglés y ruso; si el idioma del sistema no es uno de ellos (incluido con Seguir el sistema), se muestra en inglés.
- **General**: interruptor de habilitación "ADB Proxy", puerto de escucha y "Permitir acceso LAN" (Allow LAN Access) (aparece una advertencia de riesgo antes de habilitar el acceso LAN); Estado de "Permiso de notificación" (Notification Permission) y "Conceder" (Grant); estado de "Ignorar la optimización de la batería" (Ignore Battery Optimization) y "Abrir ajustes" (Open settings) (en algunos sistemas también hay que permitir la actividad en segundo plano en el administrador del teléfono); "Actualizar configuración de notificaciones" (Update Notification Settings) con "Normal", "7 días" (7 Days), "14 días" (14 Days) o "Nunca" (Never); y "Restaurar ajustes preestablecidos predeterminados".
- **Configuración de MCP**, **Copia de seguridad y restauración**, **Administración de almacenamiento** (estadísticas del tamaño de la aplicación y limpieza de caché), **Diagnóstico de la aplicación** y **Acerca de**.

**ADB Proxy admite solo un subconjunto de servicios ADB, no es un servidor ADB oficial completo y no proporciona autenticación adicional. Habilite "Permitir acceso a LAN" solo en una red confiable y apáguelo cuando haya terminado.**

### 8.6 Preguntas frecuentes

Estos consejos cubren las situaciones habituales y pueden no aplicarse a todas las causas. Si el problema persiste, guarde los registros y abra un problema como se describe en [Comentarios](#3-comentarios).

- **La conexión se corta después de un rato**: puede deberse a la suspensión del sistema u otras restricciones en segundo plano. Primero pruebe "Configuración > General" (Settings > General) > "Ignorar la optimización de la batería" (Ignore Battery Optimization) y permita según las indicaciones del sistema; en algunos teléfonos también hay que permitir que la aplicación funcione en segundo plano en el administrador del teléfono. Si sigue cortándose, revise la red y el estado de la depuración inalámbrica.
- **Programas como top o vi se ven distorsionados en el terminal**: estos programas redibujan toda la pantalla, lo que el terminal todavía no admite; la salida se sigue añadiendo línea por línea y puede verse distorsionada.
- **Al elegir "Seguir el sistema" (Follow system) la interfaz aparece en inglés**: la interfaz solo está disponible en chino, inglés y ruso; si el idioma del sistema es otro, se muestra en inglés. Puede elegir el idioma manualmente en "Configuración > Preferencias" (Settings > Preferences).
- **Mensaje "[MCP] Error al iniciar el servidor: el puerto … puede estar en uso"**: puede que el puerto esté en uso por otro programa; en "Configuración > Configuración de MCP" (Settings > MCP Settings) elija otro puerto entre 1024 y 65535 y reinicie el servicio.
- **Mensaje "Error de autenticación de ADB" (ADB authentication failed)**: confirme de nuevo la autorización de depuración USB en el objetivo y vuelva a conectar; para la conexión inalámbrica, pruebe a emparejar de nuevo. Si sigue fallando, reinicie la depuración inalámbrica en el objetivo y vuelva a intentarlo.
- **Mensaje "Código de emparejamiento incorrecto o error de negociación SPAKE2"**: puede que el código haya caducado. Vuelva a abrir "Emparejar dispositivo con código de emparejamiento" en el objetivo para obtener un código nuevo, mantenga el cuadro de diálogo abierto e introdúzcalo.
- **La comprobación de actualizaciones informa de red o límite de solicitudes**: puede ser un problema de red o un límite de solicitudes; inténtelo de nuevo más tarde.
- **La pantalla duplicada se pone en negro al cambiar a otra aplicación y volver**: pruebe primero a desconectar y volver a conectar; si sigue en negro, vuelva a entrar en el modo de control e inténtelo de nuevo.

## Referencias

Estos recursos oficiales cubren la configuración del sistema y herramientas de terceros, no los controles de esta aplicación. Los comandos del escritorio que se muestran allí no representan botones ni funciones en aoooa-adb.

- [Documentación de Android: ADB, depuración USB y depuración inalámbrica](https://developer.android.com/tools/adb)
- [Documentación de Android: Habilitar opciones de desarrollador](https://developer.android.com/studio/debug/dev-options)
- [Documentación de Shizuku: manual de usuario y configuración](https://shizuku.rikka.app/guide/setup/)

## Epílogo

Antes de conectarse, transferir un archivo o instalar una aplicación, verifique si la acción se aplica al controlador o al destino. Si la guía no coincide con lo que ve, siga los pasos en [Comentarios](#3-comentarios) e incluya la versión de su aplicación y dónde difieren las instrucciones.

Si este proyecto le ayuda, considere darle una estrella en [GitHub](https://github.com/aoooa101/aoooa-adb-android).
