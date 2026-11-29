# ALUCARD — proyecto completo (Fases 1 a 4)

Proyecto Android completo, listo para abrir en Android Studio.

| Fase | Estado |
| --- | --- |
| 1. Planificación | Hecha (documento de arquitectura) |
| 2. Proyecto base y diseño | Hecha |
| 3. Cuentas y persistencia | Hecha, con SQLite local en lugar de Firebase |
| 4. Personajes, amigos y salas | **Hecha (esta entrega)** |
| 5. Juego 2D (mapa, movimiento, minijuego) | Pendiente |
| 6. Reglas y multijugador | Pendiente |
| 7. Pruebas | Pendiente |
| 8. Entrega final | Pendiente |

## Cómo abrirlo

1. Descomprime el zip; saldrá la carpeta `ALUCARD`.
2. En Android Studio **Quail 4 (2026.1.4)** o posterior: **File → Open** y elige la carpeta `ALUCARD`.
3. Pulsa **Trust Project** y espera a que termine la sincronización. La primera vez necesita internet.
4. Si falta el SDK de Android 17 (API 37), pulsa el enlace para instalarlo.
5. Ejecuta `app` (▶) en un emulador o móvil con Android 8.0 o superior.

Si ya tenías instalada una versión anterior, **no hace falta desinstalarla**: la base de datos pasa sola de la versión 1 a la 2 y conserva las cuentas.

## Qué hay en la app

- **Cuenta:** carga, inicio de sesión, registro con código de recuperación, recuperar contraseña, pop-up de condiciones con casilla y sesión que se conserva.
- **Menú principal:** Jugar, Opciones, Cerrar sesión y avatar (con el retrato de tu personaje) que abre el perfil.
- **Perfil:** Player ID, estadísticas y personaje elegido.
- **Opciones:** volumen, música, efectos, vibración, idioma, controles para diestros o zurdos y restaurar. Se abre desde el menú principal y desde el menú de juego.

### Nuevo en la Fase 4

- **Menú de juego** (botón Jugar): Buscar partida, Crear partida, Agregar amigos, Personaje, Opciones y Volver. Si estás en una sala aparece «Volver a mi sala», y avisa de las invitaciones pendientes.
- **Selección de personaje:** cuadrícula con `RecyclerView` y 8 personajes originales en pixel art: 3 vampiros, 3 cazadores y 2 humanos. Cada tarjeta muestra el retrato, el estilo, el nombre, la descripción y la marca «✓ Elegido». La elección se guarda en la base de datos y se ve en el menú, el perfil, los amigos y las salas.
    - La apariencia **no decide el rol**: el rol se asignará en secreto en la Fase 6.
    - El catálogo admite personajes desbloqueables (`UnlockRule`), pero hoy todos son gratuitos.
- **Amigos:**
    - buscar por Player ID (admite minúsculas y espacios) y enviar solicitudes;
    - pestañas Amigos, Recibidas y Enviadas;
    - aceptar, rechazar, cancelar y eliminar (con confirmación);
    - última conexión de cada amigo;
    - no se permiten duplicados ni solicitudes a uno mismo. Si los dos se envían solicitud, la amistad se acepta sola.
- **Crear partida:** capacidad de 4 a 10 jugadores, sala pública o privada y código de 6 caracteres. Quien la crea es el anfitrión.
- **Buscar partida:** busca salas públicas abiertas cada 3 segundos, con opción de cancelar o buscar de nuevo. También muestra las invitaciones de tus amigos y permite unirse con un código.
- **Sala de espera:**
    - código (copiable), anfitrión, visibilidad, jugadores/capacidad y cuántos faltan;
    - lista de jugadores con su retrato y las etiquetas Anfitrión y Tú;
    - invitar amigos, abandonar la sala (con confirmación) y volver al menú sin salir de ella;
    - «Iniciar partida» solo lo ve el anfitrión y solo se activa con el mínimo de jugadores.

### Reglas que protege la base de datos

Cada operación de amigos y salas es una transacción con todas sus comprobaciones:

- Un jugador solo puede estar en **una sala a la vez**; la tabla lo impide con `UNIQUE`.
- Siempre hay **un único anfitrión**. Si se va, pasa a serlo quien lleva más tiempo en la sala; si la sala se queda vacía, se cierra.
- No se puede superar la capacidad, entrar en salas cerradas o empezadas, ni invitar a quien no es tu amigo.
- No se puede iniciar con menos jugadores del mínimo.

## Limitaciones actuales

- **Iniciar partida** comprueba que todo está listo, pero el juego en el castillo llega en la **Fase 5**.
- Como la base de datos es local (SQLite), **solo las cuentas de este mismo dispositivo** pueden ser amigas o compartir sala. Para probarlo, crea varias cuentas y cambia de una a otra cerrando sesión. El multijugador entre móviles necesita una conexión de red, que decidiremos antes de la Fase 6. Las pantallas no tendrán que cambiar: usan los contratos `FriendsRepository` y `RoomRepository`.
- Con una sola sesión a la vez en el móvil, la «última conexión» es la última vez que esa cuenta entró o salió, no si está conectada ahora.

## Cómo probar la Fase 4

En las compilaciones de **depuración** (botón ▶ normal) basta con **2 jugadores** para iniciar, para no tener que crear 4 cuentas. La versión release exige 4. Se cambia en `app/src/debug/res/values/integers.xml`.

1. Crea la cuenta **A**. Ve a Jugar → Personaje y elige uno: el avatar del menú cambia.
2. Copia el Player ID de A desde Jugar → Agregar amigos, y cierra sesión.
3. Crea la cuenta **B**. En Agregar amigos, pega el Player ID de A y pulsa **Enviar solicitud**; aparece en Enviadas.
4. Cierra sesión y entra con A. En Recibidas está B: pulsa **Aceptar** y pasa a Amigos.
5. Con A: Crear partida → capacidad 4, Pública → **Crear sala**. Eres el anfitrión e «Iniciar partida» está desactivado.
6. **Invitar amigos** → Invitar a B. Pulsa Volver para quedarte en la sala.
7. Cierra sesión y entra con B. El menú de juego avisa de 1 invitación. En **Buscar partida** aparecen la invitación y la sala: pulsa **Unirse**.
8. Cierra sesión y entra con A. Jugar → **Volver a mi sala**: hay 2 jugadores y se puede iniciar, con el aviso de que la partida llega en la Fase 5.
9. **Abandonar sala** con A. Al entrar con B, B es ahora el anfitrión.

## Estructura del código

| Paquete (`app/src/main/java/com/alucard/game/`) | Contenido |
| --- | --- |
| `auth/` | Carga, inicio de sesión, registro, recuperación y condiciones |
| `home/`, `profile/`, `settings/` | Menú principal, perfil y opciones |
| `characters/` | Catálogo de personajes (`RecyclerView`) y sus textos y retratos |
| `friends/` | Pantalla de amigos |
| `lobby/` | Menú de juego, crear y buscar partida, sala e invitaciones |
| `domain/` | Modelos y reglas en Kotlin puro: cuentas, personajes, amigos, salas y ajustes |
| `data/local/` | Base de datos SQLite (versión 2) y su migración |
| `data/account/`, `data/friends/`, `data/rooms/`, `data/settings/` | Repositorios |
| `core/` | Audio, vibración, idioma y utilidades de interfaz |

**Base de datos (`alucard.db`, versión 2):** tablas `users`, `session`, `friendships`, `rooms`, `room_players` y `room_invites`. Puedes verla con App Inspection → Database Inspector.

## Pruebas

Clic derecho en `app/src/test/java` → **Run 'Tests in…'**. Deben pasar las **24**: validación, cifrado, códigos, cuentas, personajes y reglas de amistad y de salas.

## Qué he comprobado

- Las 24 pruebas unitarias pasan.
- He ejecutado el **código SQL real** de cuentas, amigos y salas contra un SQLite de verdad, con un escenario de 55 comprobaciones que pasan todas. Entre ellas:
    - solicitudes, duplicados y amistad cruzada;
    - invitaciones;
    - sala llena, cerrada o privada;
    - cambio de anfitrión;
    - dos uniones simultáneas a la misma plaza.
- La **migración** de una base de datos de la Fase 2 a la versión 2 conserva la cuenta y su contraseña.
- Los ViewModels nuevos compilan, y una simulación de las pantallas (personaje, crear, buscar, sala y amigos) hace lo esperado.
- Todos los XML son válidos, no hay referencias a recursos inexistentes y los textos coinciden en español e inglés.

**No he podido compilar la app Android completa** desde mi entorno. Si Android Studio da algún error, copia el mensaje de la pestaña Build y pégamelo.

## Recursos

- Retratos de los 8 personajes, icono, botones y avatar: pixel art original creado para ALUCARD.
- Fondo: tu imagen de referencia.
- Fuentes Grenze Gotisch y Pixelify Sans, con licencia SIL OFL; la licencia está en `assets/licenses`.
- Música y efectos: originales, sintetizados por código.
