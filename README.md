# Museo de los Museos – App móvil

Proyecto de Desarrollo de Aplicaciones Móviles (DSY1105, Duoc UC · **Evaluación Parcial 4**).

App Android (Kotlin + Jetpack Compose) que unifica el catálogo de cursos y productos museológicos (con solicitudes de compra y cálculo de envío simulado) y el Mapa de Museos Virtuales de Iberoamérica. Se conecta a **tres microservicios propios en Spring Boot** (fichas de museos, solicitudes de compra y catálogo de productos) y consume una **API externa** (obras del Art Institute of Chicago). Todos los datos son ficticios.

**Contenido**

1. [Nombre del proyecto](#1-nombre-del-proyecto)
2. [Integrantes](#2-integrantes)
3. [Funcionalidades](#3-funcionalidades)
4. [Endpoints utilizados](#4-endpoints-utilizados)
5. [Pasos para ejecutar](#5-pasos-para-ejecutar)
6. [APK firmado y llave (.jks)](#6-apk-firmado-y-llave-jks)
7. [Pruebas unitarias](#7-pruebas-unitarias)
8. [Arquitectura](#8-arquitectura)

---

## 1. Nombre del proyecto

**Museo de los Museos**: app móvil + carpeta `backend/` (`ms-usuarios`, `ms-museos`, `ms-pedidos`, `ms-productos`).

## 2. Integrantes

| Integrante | GitHub                                           |
| ---------- | ------------------------------------------------ |
| Alan       | [Nariyato](https://github.com/Nariyato)           |
| Nicolas    | [MrJa1me](https://github.com/MrJa1me)             |
| Benjamin   | [benjalbsp](https://github.com/benjalbsp)         |
| Alanis     | [AlanisVerdugo](https://github.com/AlanisVerdugo) |

## 3. Funcionalidades

### App móvil

- **Cuentas y sesión**: registro e inicio de sesión con tres roles (Administrador, Investigador y Cliente) contra `ms-usuarios`. La app guarda el token JWT y el usuario en DataStore; al volver a abrir la app valida el token con `GET /api/auth/yo` (con `ms-usuarios` encendido). Si el token expiró o no es válido, hay que iniciar sesión otra vez.
- **Bienvenida y Dashboard**: panel según el rol con museos, cursos y productos destacados. El Administrador ve y **aprueba fichas pendientes** (se publican en el microservicio).
- **Mapa de museos**: OpenStreetMap (osmdroid) con los museos que entrega `ms-museos`, filtro por país, ubicación del usuario (permiso en tiempo de ejecución) y botón para **actualizar desde el servidor**.
- **Fichas de museo (CRUD completo con `ms-museos`)**: el Investigador **crea** y **edita** fichas con validación por campo; el Administrador las **aprueba**; el Investigador o el Administrador las **eliminan** (con diálogo de confirmación).
- **Obras de arte del mundo (API externa)**: búsqueda en vivo en la API del Art Institute of Chicago, con imágenes. Desde la ficha de un museo se abren las obras relacionadas con su país.
- **Favoritos** e **historial de QR** por usuario. **Lector QR** con Google Code Scanner.
- **Catálogo (CRUD con `ms-productos`)**: cursos y productos con búsqueda y filtros. El Administrador **agrega** (el servidor asigna el id), **edita** y **activa/desactiva** productos. Botón para **actualizar desde el servidor** y aviso «Sin conexión».
- **Carrito y envío**: cálculo de envío simulado. Al confirmar, la app **valida la disponibilidad en `ms-productos`**, **crea la solicitud en `ms-pedidos`** y luego **descuenta el stock en `ms-productos`**. Si un producto ya no alcanza, se avisa cuál; si un servidor no responde, el carrito queda intacto.
- **Historial de solicitudes (CRUD con `ms-pedidos`)**: el Cliente ve sus solicitudes y puede **cancelarlas** antes del envío. El Administrador **avanza su estado** (Pendiente → Confirmado → Enviado → Entregado), lo que genera un aviso para el cliente.
- **Funciona sin conexión**: si un microservicio está apagado, la app muestra la última copia guardada en Room con el aviso *"Sin conexión con el servidor"* y un botón *Reintentar*.
- **Perfil**: datos y foto (cámara o galería) y configuración por usuario. **Tema propio** con modo oscuro.

### Microservicios (Spring Boot 3.5, Java 17)

| Microservicio    | Puerto | Base de datos                                                      | Qué gestiona                                           |
| ---------------- | ------ | ------------------------------------------------------------------ | ------------------------------------------------------- |
| `ms-usuarios`  | 8084   | H2 en archivo `data/usuarios` (o MySQL con el perfil `mysql`; ver [5.1.2](#512-mysql-con-docker))  | Registro, login con BCrypt y emisión del token JWT     |
| `ms-museos`    | 8081   | H2 en archivo `data/museos` (o MySQL con el perfil `mysql`)    | Fichas de museos virtuales y su aprobación             |
| `ms-pedidos`   | 8082   | H2 en archivo `data/pedidos` (o MySQL con el perfil `mysql`)   | Solicitudes de compra, sus ítems y el flujo de estados |
| `ms-productos` | 8083   | H2 en archivo `data/productos` (o MySQL con el perfil `mysql`) | Catálogo de cursos y productos, activación y stock    |

Cada uno valida los datos que recibe (`@Valid`), aplica las reglas de negocio en su capa `service` y responde los errores en JSON con el código HTTP correcto (400, 404, 409). Todos cargan los mismos datos de prueba que la app la primera vez que arrancan.

**Autenticación con JWT.** `ms-usuarios` guarda las contraseñas cifradas con BCrypt y, al iniciar sesión, entrega un token JWT firmado (dura 8 horas) con el id del usuario, su rol y su nombre. La app guarda el token en DataStore y un interceptor de OkHttp lo envía como `Authorization: Bearer <token>` a los microservicios propios (nunca a la API externa). Cada microservicio valida el token por su cuenta con la misma clave secreta (`jwt.secreto`, o la variable de entorno `JWT_SECRETO`) en su filtro `seguridad/JwtFiltro`:

| Microservicio  | Sin token                                   | Permisos por rol (si no alcanza → 403)                                                              |
| -------------- | ------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| `ms-museos`    | GET permitido; escribir → 401               | Crear, editar y subir imagen: Investigador. Aprobar: Administrador. Eliminar: Administrador o Investigador |
| `ms-pedidos`   | Todo → 401                                  | Avanzar estado: Administrador. Cada sesión solo lista, consulta, crea, cambia destino o cancela **sus** solicitudes (el servidor usa el `userId` del token, no el del cuerpo ni de `?userId=`); el Administrador ve y gestiona el historial completo → si no corresponde, **403** |
| `ms-productos` | GET permitido; escribir → 401               | Revisar y descontar stock: cualquier usuario con sesión. Crear, editar, activar y eliminar: Administrador |

**Imágenes en el backend.** Las imágenes de los museos las publica `ms-museos` (`http://<host>:8081/imagenes/museo_oro.jpg`) y la ficha guarda solo la ruta (`imagenes/museo_oro.jpg`). La app las descarga con Coil, que las deja en caché. Las fotos que elige el Investigador se suben con `multipart/form-data` y quedan en la carpeta `uploads/` del microservicio (JPG, PNG o WEBP, máximo 5 MB).

### Microservicio `ms-usuarios` (`http://<host>:8084`)

| Método | Endpoint              | Uso en la app                                                       | Respuesta       |
| ------- | --------------------- | ------------------------------------------------------------------- | --------------- |
| POST    | `/api/auth/registro` | Crear una cuenta de Cliente; devuelve el token y el usuario         | 201 / 400 / 409 |
| POST    | `/api/auth/login`    | Iniciar sesión con correo, contraseña y perfil; devuelve el token   | 200 / 401       |
| GET     | `/api/auth/yo`       | Al abrir la app: comprobar que el token guardado sigue válido          | 200 / 401       |

## 4. Endpoints utilizados

Las escrituras (y todo `ms-pedidos`) exigen el encabezado `Authorization: Bearer <token>`; sin él responden **401**, y con un rol sin permiso, **403**.

### Microservicio `ms-museos` (`http://<host>:8081`)

| Método | Endpoint                     | Uso en la app                                                                                | Respuesta       |
| ------- | ---------------------------- | -------------------------------------------------------------------------------------------- | --------------- |
| GET     | `/api/museos`              | Sincronizar mapa, dashboard y fichas (`?publicado=true/false` para filtrar)                | 200 + lista     |
| GET     | `/api/museos/{id}`         | Obtener una ficha                                                                            | 200 / 404       |
| POST    | `/api/museos`              | Investigador crea una ficha (queda pendiente y el servidor asigna el id `m11`, `m12`...) | 201 / 400 / 409 |
| PUT     | `/api/museos/{id}`         | Investigador edita una ficha                                                                 | 200 / 400 / 404 |
| PATCH   | `/api/museos/{id}/aprobar` | Administrador publica una ficha                                                              | 200 / 404       |
| DELETE  | `/api/museos/{id}`         | Investigador o Administrador elimina una ficha                                               | 204 / 404       |
| POST    | `/api/museos/{id}/imagen`  | Investigador sube la foto de la ficha (`multipart/form-data`, campo `archivo`)               | 200 / 400 / 404 |
| GET     | `/imagenes/...`, `/uploads/...` | Imágenes de los museos (las descarga Coil)                                              | 200 / 404       |

### Microservicio `ms-pedidos` (`http://<host>:8082`)

| Método | Endpoint                     | Uso en la app                                                                             | Respuesta       |
| ------- | ---------------------------- | ----------------------------------------------------------------------------------------- | --------------- |
| GET     | `/api/pedidos`             | Sincronizar historial. Administrador: `?userId=` o `?estado=`. Resto: solo pedidos del token (se ignora `?userId=`) | 200 + lista     |
| GET     | `/api/pedidos/{id}`        | Ver una solicitud con sus ítems (dueño del pedido o Administrador)                      | 200 / 403 / 404 |
| POST    | `/api/pedidos`             | Confirmar el carrito; el servidor asigna el `userId` del token y recalcula totales        | 201 / 400 / 409 |
| PUT     | `/api/pedidos/{id}`        | Cambiar destino/modalidad si está pendiente (dueño o Administrador; sin pantalla en la app) | 200 / 403 / 409 |
| PATCH   | `/api/pedidos/{id}/estado` | Administrador avanza el estado (solo un paso a la vez)                                    | 200 / 403 / 409 |
| DELETE  | `/api/pedidos/{id}`        | Cancelar si aún no fue enviada (dueño o Administrador)                                    | 204 / 403 / 409 |

La documentación interactiva de cada microservicio está en **Swagger UI**: `http://localhost:8081/swagger-ui.html`, `http://localhost:8082/swagger-ui.html` y `http://localhost:8083/swagger-ui.html` y `http://localhost:8084/swagger-ui.html`.

**Probar con JWT en Swagger:** cada UI tiene el botón **Authorize** (candado). Obtén un token en **ms-usuarios** (`POST /api/auth/login` en el puerto 8084), copia el valor del campo `token` de la respuesta y pégalo en Authorize (sin escribir `Bearer `). Repite Authorize en cada puerto donde quieras llamar APIs protegidas (p. ej. `GET /api/pedidos` en 8082). El token es el mismo en los cuatro microservicios.

### Microservicio `ms-productos` (`http://<host>:8083`)

| Método | Endpoint                           | Uso en la app                                                                                                 | Respuesta       |
| ------- | ---------------------------------- | ------------------------------------------------------------------------------------------------------------- | --------------- |
| GET     | `/api/productos`                 | Sincronizar el catálogo (`?categoria=CURSO` y/o `?activo=true` para filtrar)                             | 200 + lista     |
| GET     | `/api/productos/{id}`            | Obtener un producto                                                                                           | 200 / 404       |
| POST    | `/api/productos`                 | Administrador crea un producto (el servidor asigna el id según la categoría: `c05`, `p03`, `m03k`...) | 201 / 400 / 409 |
| PUT     | `/api/productos/{id}`            | Administrador edita un producto (no cambia si está activo)                                                   | 200 / 400 / 404 |
| PATCH   | `/api/productos/{id}/activo`     | Administrador activa o desactiva un producto (`{"activo": false}`)                                          | 200 / 404       |
| DELETE  | `/api/productos/{id}`            | Eliminar (disponible en la API; la app usa desactivar)                                                        | 204 / 404       |
| POST    | `/api/productos/disponibilidad`  | Antes de confirmar el carrito: revisa stock y estado sin modificar nada                                       | 200 + problemas |
| POST    | `/api/productos/descontar-stock` | Después de crear la solicitud: descuenta el stock (todo o nada)                                              | 200 / 409       |

### API externa: Art Institute of Chicago

| Método | Endpoint                                                                                                                                                | Uso                                  |
| ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------ |
| GET     | `https://api.artic.edu/api/v1/artworks/search?q={texto}&limit=20&fields=id,title,artist_display,date_display,place_of_origin,medium_display,image_id` | Pantalla *Obras de arte del mundo* |
| GET     | `https://www.artic.edu/iiif/2/{image_id}/full/400,/0/default.jpg`                                                                                     | Imagen de cada obra (la carga Coil)  |

Es pública y no necesita clave. Sus datos **no se guardan** en Room ni en los microservicios: es información de terceros que se consulta en el momento.

## 5. Pasos para ejecutar

### Requisitos

- Android Studio (o IntelliJ con el plugin de Android), con el SDK de Android 17 (API 37).
- JDK 17 o superior para los microservicios (Android Studio ya trae uno).
- Emulador con **Google Play** (API 37) o teléfono físico. El lector QR necesita Google Play Services.

### 5.1 Levantar los microservicios

Por defecto cada microservicio usa **H2 en archivo** (`./mvnw spring-boot:run` sin perfil). Si prefieres **MySQL**, usa el perfil `mysql` (con Docker en [5.1.2](#512-mysql-con-docker) o con XAMPP/Laragon en [5.1.3](#513-mysql-con-xampp-laragon-u-otro-mysql-en-3306)).

#### 5.1.1 Microservicios con H2 (por defecto)

En cuatro terminales, desde la raíz del repositorio:

```bash
cd backend/ms-usuarios
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

```bash
cd backend/ms-museos
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

```bash
cd backend/ms-pedidos
./mvnw spring-boot:run
```

```bash
cd backend/ms-productos
./mvnw spring-boot:run
```

Revisa que respondan (`/api/pedidos` responde 401 sin token, lo que confirma que está encendido): `http://localhost:8081/api/museos`, `http://localhost:8082/api/pedidos` `http://localhost:8083/api/productos` y `http://localhost:8084/swagger-ui.html`.
También se pueden abrir como proyectos Maven en IntelliJ y ejecutar `MsUsuariosApplication` / `MsMuseosApplication` / `MsPedidosApplication` / `MsProductosApplication`.

#### 5.1.2 MySQL con Docker

El repositorio incluye `docker-compose.yml` con **MySQL 8.4**. El contenedor publica el puerto **3307** en el PC por defecto, para no chocar con otro MySQL que ya use **3306** (típico en XAMPP u otros proyectos).

**Primera vez**

1. Desde la **raíz del repositorio**, copia la plantilla de variables (opcional; los valores por defecto del compose ya usan `3307` y contraseña `museo`):

   ```bash
   cp docker/.env.example .env
   ```

   En Windows (PowerShell), si prefieres crear `.env` a mano: `MYSQL_PUBLISH_PORT=3307` y `MYSQL_ROOT_PASSWORD=museo`.

2. Levanta MySQL y espera a que quede listo:

   ```bash
   docker compose up -d
   docker compose ps          # debe verse healthy en unos segundos
   ```

3. En **cada terminal** donde vayas a arrancar un microservicio, define el puerto y la contraseña que usa Spring (deben coincidir con `.env` / `docker-compose.yml`). En **PowerShell**:

   ```powershell
   $env:MYSQL_PORT = "3307"
   $env:MYSQL_PASSWORD = "museo"
   ```

   En **bash**:

   ```bash
   export MYSQL_PORT=3307
   export MYSQL_PASSWORD=museo
   ```

4. Arranca los cuatro microservicios con el perfil `mysql` (mismas rutas que en 5.1.1):

   ```bash
   cd backend/ms-usuarios
   ./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql
   ```

   En **Windows (PowerShell)** el `-D...` hay que ir **entre comillas**, si no Maven interpreta `.run.profiles=mysql` como fase y falla:

   ```powershell
   cd backend\ms-usuarios
   $env:MYSQL_PORT = "3307"
   $env:MYSQL_PASSWORD = "museo"
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
   ```

   Alternativa sin `-D`: `$env:SPRING_PROFILES_ACTIVE = "mysql"` y luego `.\mvnw.cmd spring-boot:run`.

   Repite en `ms-museos`, `ms-pedidos` y `ms-productos`.

   La primera vez, cada servicio crea su base (`museo_usuarios`, `museo_museos`, `museo_pedidos`, `museo_productos`) y carga los **datos iniciales** igual que con H2. No hace falta crear tablas a mano.

5. **IntelliJ / Android Studio:** en la configuración de ejecución de cada `*Application`, perfil activo `mysql` y variables de entorno `MYSQL_PORT=3307` y `MYSQL_PASSWORD=museo`.

**Los días siguientes**

1. `docker compose start` (o `docker compose up -d` si paraste el contenedor con `docker compose down` sin `-v`).
2. Vuelve a exportar `MYSQL_PORT` y `MYSQL_PASSWORD` en las terminales (en PowerShell se pierden al cerrar la ventana).
3. Perfil `mysql` en cada microservicio (`./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql`; en PowerShell: `"-Dspring-boot.run.profiles=mysql"` o `SPRING_PROFILES_ACTIVE=mysql`).

Los datos de MySQL persisten en el volumen Docker `museo_mysql_data`. Para borrarlos y empezar de cero: `docker compose down -v` (elimina el volumen) y luego `docker compose up -d`.

**Si el puerto 3307 también está ocupado:** cambia `MYSQL_PUBLISH_PORT` en `.env` (por ejemplo `3308`) y usa el mismo valor en `MYSQL_PORT` al arrancar los microservicios.

**Si tienes el 3306 libre** y quieres MySQL del contenedor ahí: en `.env` pon `MYSQL_PUBLISH_PORT=3306` y `MYSQL_PORT=3306` al ejecutar Maven.

La app Android **no cambia**: sigue hablando con los mismos puertos HTTP (8081–8084).

#### 5.1.3 MySQL con XAMPP, Laragon u otro MySQL en 3306

1. Inicia MySQL en el PC (puerto **3306**).
2. Ejecuta cada microservicio con `-Dspring-boot.run.profiles=mysql` **sin** definir `MYSQL_PORT` ni `MYSQL_PASSWORD` (por defecto: `localhost:3306`, usuario `root`, contraseña vacía).
3. Si tu `root` tiene contraseña, exporta `MYSQL_PASSWORD` o edita `application-mysql.properties` del microservicio.

### 5.2 Ejecutar la app

1. Clonar el repositorio: `git clone https://github.com/MrJa1me/museo-de-los-museos-app.git`
2. Abrir la carpeta raíz en Android Studio y esperar la sincronización de Gradle.
3. Ejecutar el módulo `app` en el emulador.

El emulador llega al PC por la IP especial **`10.0.2.2`**, que es la que viene configurada (no agregues `msHost` en `gradle.properties`, o usa `msHost=10.0.2.2`).

> En Android 17 (API 37) la app pide al abrir el permiso **«Dispositivos cercanos»**. Acéptalo: sin él, Android bloquea el acceso a los microservicios y la app muestra «Sin conexión».

#### 5.2.1 Teléfono físico por Wi‑Fi (misma red que el PC)

El cable USB sirve solo para instalar la app; el tráfico HTTP va por **Wi‑Fi**.

1. IP del PC: `ipconfig` (ejemplo `192.168.1.20`).
2. En `gradle.properties`: `msHost=192.168.1.20` (quita o cambia esta línea si vuelves al emulador).
3. En `app/src/main/res/xml/network_security_config.xml` agrega `<domain includeSubdomains="false">192.168.1.20</domain>` (tu IP).
4. Microservicios encendidos en el PC (MySQL/H2 da igual para la app: solo importan los puertos 8081–8084).
5. **Sync** y **Run** para reinstalar la app.

#### 5.2.2 Teléfono físico por USB (`adb reverse`)

Útil si no compartes Wi‑Fi con el PC o quieres evitar firewall y la IP local. **ADB** hace que, en el teléfono, `127.0.0.1:8081` apunte al mismo puerto en tu PC.

| Dónde | Qué hace |
| ----- | -------- |
| Cable USB | Instalar / depurar (ADB) |
| `adb reverse` | Túnel: teléfono `localhost:8081` → PC `localhost:8081` (y 8082–8084) |
| `msHost=127.0.0.1` | La app llama al “localhost” del **teléfono**, que ADB redirige al PC |

**Una vez (configuración del proyecto)**

1. En `gradle.properties` pon `msHost=127.0.0.1` (solo mientras desarrollas con este método; para emulador quita la línea o usa `10.0.2.2`).
2. `network_security_config.xml` ya permite `127.0.0.1` y `localhost`: **no hace falta tocarlo**.
3. Compila e instala la app (`Run` en Android Studio).

**Cada vez que pruebes en el teléfono**

1. Depuración USB activada; cable conectado; el PC reconoce el dispositivo (`adb devices`).
2. Microservicios (y MySQL si usas perfil `mysql`) en el PC.
3. Redirige puertos (PowerShell, desde la raíz del repo):

   ```powershell
   .\docker\adb-reverse.ps1
   ```

   El script busca `adb.exe` en `%LOCALAPPDATA%\Android\Sdk\platform-tools\`. Si PowerShell dice que no reconoce `adb`, agrega esa carpeta al PATH de la sesión o define la ruta:

   ```powershell
   $env:PATH += ";$env:LOCALAPPDATA\Android\Sdk\platform-tools"
   ```

   O a mano (con la ruta completa si hace falta):

   ```powershell
   adb reverse tcp:8081 tcp:8081
   adb reverse tcp:8082 tcp:8082
   adb reverse tcp:8083 tcp:8083
   adb reverse tcp:8084 tcp:8084
   adb reverse --list
   ```

4. Abre la app en el teléfono.

**Tienes que repetir el paso 3** si desconectas el cable, reinicias el teléfono o ejecutas `adb kill-server`.

**Probar sin la app:** en el navegador del teléfono abre `http://127.0.0.1:8081/api/museos` (con los MS encendidos). Si no carga, el túnel no está activo.

**No afecta a MySQL:** el teléfono nunca habla con el puerto 3307; los microservicios en el PC son los que usan la base de datos.

### 5.3 Usuarios de prueba (ficticios)

Los crea `ms-usuarios` al arrancar (contraseñas guardadas con BCrypt).

| Rol           | Correo                  | Contraseña |
| ------------- | ----------------------- | ----------- |
| Administrador | admin@museo.test        | Admin123    |
| Investigador  | investigador@museo.test | Invest123   |
| Cliente       | cliente1@museo.test     | Cliente123  |
| Cliente       | cliente2@museo.test     | Cliente123  |

## 6. APK firmado y llave (.jks)

| Archivo                                          | Descripción                                                                                  |
| ------------------------------------------------ | --------------------------------------------------------------------------------------------- |
| `entrega/museo-de-los-museos-v1.0-release.apk` | APK de release firmado (versión 1.0)                                                         |
| `app/keystore/museo-release.jks`               | Llave de firma (alias `museo`, RSA 2048, válida hasta 2054)                                |
| `app/keystore/keystore.properties`             | Contraseñas y alias que lee Gradle                                                           |
| `app/build.gradle.kts`                         | Bloque `signingConfigs { create("release") { ... } }` y `release { signingConfig = ... }` |

> La pauta exige dejar la llave y su configuración en el repositorio. En una app real el `.jks` y sus contraseñas **nunca** se suben a GitHub.

**Cómo se generó**

1. Llave: `keytool -genkeypair -v -keystore app/keystore/museo-release.jks -storetype JKS -alias museo -keyalg RSA -keysize 2048 -validity 10000` (en Android Studio: *Build → Generate Signed App Bundle / APK → APK → Create new...*).
2. Firma automática: `app/build.gradle.kts` lee `keystore.properties` y asigna la firma al tipo de compilación `release`.
3. Compilación: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk` (copiado a `entrega/`).
4. Verificación: `apksigner verify --print-certs entrega/museo-de-los-museos-v1.0-release.apk`.

**Datos de la firma**

```
Propietario: CN=Museo de los Museos, OU=DSY1105 Desarrollo de Aplicaciones Moviles, O=Duoc UC, L=Santiago, ST=RM, C=CL
Válida desde: 24-11-2026 hasta: 11-04-2054
Algoritmo: SHA384withRSA, llave RSA de 2048 bits
SHA-256: E9:96:1D:E0:2A:00:F5:BC:3A:8C:EF:BE:D7:52:46:70:74:A4:E0:D9:2D:A2:C9:8D:46:F9:5C:19:D9:04:AF:C2
apksigner: Verifies (APK Signature Scheme v2)
```

**Capturas**

![APK firmado](docs/capturas/apk-firmado.png)
![Llave .jks](docs/capturas/keystore-jks.png)

## 7. Pruebas unitarias

### App móvil: 228 pruebas (JUnit 4 + MockK + kotlinx-coroutines-test)

```bash
./gradlew testDebugUnitTest   # ejecuta las pruebas
./gradlew coberturaLogica     # pruebas + reporte de cobertura JaCoCo
```

El reporte queda en `app/build/reports/jacoco/coberturaLogica/html/index.html`.

**Cobertura de la lógica: 95,2 % de líneas** (91,1 % de instrucciones). Se mide sobre `viewmodel`, `repository`, `remote`, `domain` y `model`. No incluye las pantallas Compose (se prueban en el emulador) ni el código declarativo de Room (entidades, DAO y clases generadas).

| Qué se prueba                 | Clases de prueba                                                                                                                                                                                                                                       | Qué se simula                                                                                                                                  |
| ------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| Capa remota (Retrofit)         | `MapeadoresTest`, `ErrorRemotoTest`                                                                                                                                                                                                                | Respuestas HTTP de error con `Response.error(...)`                                                                                            |
| Repositorios con microservicio | `MuseumRepositoryRemotoTest`, `OrderRepositoryRemotoTest`, `ProductRepositoryRemotoTest`                                                                                                                                                         | **MockK**: la interfaz Retrofit (`MuseosApi`, `PedidosApi`, `ProductosApi`) y el DAO de Room                                        |
| API externa                    | `ObrasArteRepositoryTest`                                                                                                                                                                                                                            | **MockK**: `ObrasArteApi` (no se llama a internet)                                                                                      |
| Repositorios Room              | `RepositoriosRoomTest`, `HistorialQrTest`                                                                                                                                                                                                          | **MockK**: los DAO                                                                                                                        |
| ViewModels                     | `DetalleMuseo`, `Mapa`, `EscanerQr`, `Login`, `Registro`, `Perfil`, `Catalogo`, `Favoritos`, `ObrasArte`, `Historial`, `Carrito`, `Dashboard`, `Notificaciones`, `DetalleProducto`, `FormularioProducto`, `Bienvenida` | *Fakes* en memoria (`fakes/Fakes.kt`), por ejemplo `MuseosConFallo` y `ProductosConFallo`, que simulan un servidor caído o que rechaza |
| Reglas de negocio              | `CalculadoraEnvioTest`, `LectorQrTest`, `Validadores*Test`, `IdsProductoTest`, `DisponibilidadStockTest`, ...                                                                                                                                | Nada: son funciones puras                                                                                                                       |

### Microservicios: 81 pruebas (JUnit 5 + Mockito + MockMvc)

```bash
cd backend/ms-usuarios && ./mvnw test   # 2 pruebas
cd backend/ms-museos && ./mvnw test     # 25 pruebas (incluye JwtFiltroTest)
cd backend/ms-pedidos && ./mvnw test    # 25 pruebas
cd backend/ms-productos && ./mvnw test  # 29 pruebas
```

- `*ServiceTest`: reglas de negocio con el repositorio JPA simulado por Mockito.
- `*ControllerTest` (`@WebMvcTest`): rutas, códigos HTTP y JSON con el servicio simulado.
- `JwtFiltroTest`: peticiones sin token (401), con un rol sin permiso (403) y con el rol correcto.
- `*ApplicationTests` (`@SpringBootTest`): levanta el microservicio completo con H2 en memoria y verifica los datos iniciales.

## 8. Arquitectura

### App móvil (MVVM)

```
View (Compose)  ──eventos──▶  ViewModel  ──▶  Repositorio  ──▶  Retrofit ──▶ Microservicio (fuente de verdad)
      ▲                         │ StateFlow<UiState>     │
      └────────── estado ───────┘                         └──▶  Room (copia local para funcionar sin conexión)
```

- **Escritura**: primero el microservicio; solo si responde OK se guarda su respuesta en Room. Así la app nunca muestra algo que el servidor rechazó.
- **Lectura**: la UI observa Room (`Flow`) y `sincronizar()` reemplaza esa copia con lo que tiene el servidor.

```
app/src/main/java/com/example/museo_de_los_museos_app/
├── model/        clases de datos (Museum, Order, ObraArte, ...)
├── domain/       reglas de negocio puras (CalculadoraEnvio, LectorQr, validadores)
├── remote/       Retrofit: ClienteHttp, MuseosApi, PedidosApi, ProductosApi, ObrasArteApi, dto/, Mapeadores, ErrorRemoto
├── repository/   repositorios (MuseumRepositoryRemoto, OrderRepositoryRemoto, ProductRepositoryRemoto, ObrasArteRepository, Room*)
│   └── db/       AppDatabase, entidades y DAO de Room
├── viewmodel/    un paquete por pantalla (ViewModel + UiState)
├── navigation/   rutas y NavHost
└── ui/           pantallas Compose, componentes, tema y utilidades
```

### Backend (`backend/`)

```
backend/
├── ms-usuarios/   puerto 8084 · auth y JWT
├── ms-museos/     puerto 8081 · fichas e imágenes
├── ms-pedidos/    puerto 8082 · solicitudes de compra
└── ms-productos/  puerto 8083 · catálogo y stock
```

### Microservicios (capas)

```
controller  →  service  →  repository (Spring Data JPA)  →  base de datos (H2 / MySQL)
   │              │
   dto (records con @Valid)      exception (GlobalExceptionHandler → JSON con 400/404/409)
   config (DatosIniciales: carga los datos de prueba)        model (@Entity)
   seguridad (JwtFiltro: valida el token antes del controller; en ms-usuarios, JwtServicio lo genera)
```

### Tecnologías

| Tecnología                                                                   | Versión                   | Uso                                               |
| ----------------------------------------------------------------------------- | -------------------------- | ------------------------------------------------- |
| Kotlin · AGP                                                                 | 2.2.10 · 9.4.1            | Lenguaje y compilación (minSdk 26, targetSdk 37) |
| Jetpack Compose (BOM) + Material 3                                            | 2026.02.01                 | Interfaz                                          |
| ViewModel + StateFlow · Navigation Compose                                   | 2.8.0-rc02 · 2.7.7        | Arquitectura MVVM y navegación                   |
| Room (SQLite) · DataStore                                                    | 2.8.5 · 1.1.0             | Copia local y sesión                             |
| **Retrofit + Gson · OkHttp (logging)**                                 | 2.11.0 · 4.12.0           | Consumo de microservicios y API externa           |
| **Coil**                                                                | 3.3.0                      | Imágenes de la API externa                       |
| osmdroid · Google Code Scanner                                               | 6.1.20 · 16.1.0           | Mapa y QR                                         |
| **JUnit 4 · MockK · coroutines-test · JaCoCo**                       | 4.13.2 · 1.14.12 · 1.7.3 | Pruebas y cobertura                               |
| **Spring Boot** (Web, Data JPA, Validation) · H2 · MySQL · springdoc | 3.5.16 · Java 17          | Microservicios                                    |

## Flujo de trabajo del equipo

- `main` es la rama estable. Cada integrante trabaja en `feature/...` y los cambios entran por Pull Request revisado.
- Commits pequeños con mensajes técnicos en español. El avance se registra en Trello.

## Enlaces

- Repositorio: https://github.com/MrJa1me/museo-de-los-museos-app
- Tablero Trello: https://trello.com/b/E2TN3rMG
