# Especificación de Requerimientos de Software (SRS)
## RingPass — Boletaje y donaciones para eventos de boxeo amateur

| Campo | Valor |
|---|---|
| Versión | 1.0 |
| Fecha | 02/12/2026 |
| Estándar de referencia | IEEE 830 / ISO/IEC/IEEE 29148 |
| Materia | Gestión del Proceso de Desarrollo de Software (Sep–Dic 2026) |
| Sistema relacionado | RingMatch (torneos y matchmaking) |

---

## 1. Introducción

### 1.1 Propósito
Este documento especifica los requerimientos funcionales y no funcionales de **RingPass**, una plataforma web (PWA) para vender boletos de los eventos de boxeo amateur publicados en **RingMatch** y recibir donaciones dirigidas a los peleadores de cada cartelera. Está dirigido al equipo de desarrollo, al docente evaluador y a quien opere el despliegue en AWS.

### 1.2 Problemática que resuelve
El boxeo amateur se financia casi siempre con recursos del propio peleador o de su gimnasio: inscripciones, viaje, equipo y exámenes médicos. Los eventos suelen vender la entrada en efectivo en la puerta, sin control de aforo, sin comprobante y sin forma de que el público apoye directamente a un peleador. RingPass resuelve tres cosas:

1. **Venta digital de boletos** con zonas, precios y aforo controlado (sin sobreventa).
2. **Acceso controlado** en la puerta mediante un código QR firmado que no puede duplicarse.
3. **Donaciones trazables** del público a un peleador concreto de la cartelera, con transparencia de lo recaudado.

### 1.3 Alcance
RingPass **no** gestiona torneos ni matchmaking: eso lo hace RingMatch. Ambos sistemas usan el **mismo servidor MySQL de la plataforma compartida del EC2, con bases separadas** por proyecto y ambiente (`ringmatch_test`, `ringmatch_prod`, `ringpass_test`, `ringpass_prod`). RingPass lee en vivo los eventos, peleas y peleadores de RingMatch mediante vistas de solo lectura y guarda en su propia base la capa comercial: boletaje, pagos, acceso y donaciones.

Dentro del alcance:
- Registro e inicio de sesión con roles.
- Catálogos administrados por el SuperAdmin.
- Lectura de eventos y cartelera de RingMatch desde vistas de solo lectura en la base de RingPass.
- Configuración de zonas, precios y aforo por evento.
- Compra de boletos con apartado temporal y pago en pasarela *sandbox*.
- Boletos digitales con QR y validación en puerta.
- Donaciones a peleadores y reporte de lo recaudado.
- Reportes de ventas y aforo.
- PWA instalable con modo sin conexión.

Fuera del alcance:
- Cobros con dinero real (solo pasarela simulada / modo de prueba).
- Asientos numerados con mapa interactivo (se venden zonas de admisión general).
- Reventa entre usuarios y facturación electrónica (CFDI).
- Dispersión real del dinero al peleador (se registra el saldo y su liquidación manual).

### 1.4 Definiciones y acrónimos

| Término | Definición |
|---|---|
| Evento | Función de boxeo importada de RingMatch (nombre, fecha, sede, estado). |
| Cartelera | Lista de peleas (esquina roja vs. azul) de un evento. |
| Zona | Sección del recinto con precio y aforo propios (ej. Ring side, General). |
| Apartado (hold) | Reserva temporal de boletos mientras el comprador paga (10 min). |
| Orden | Compra confirmada que agrupa uno o más boletos. |
| Boleto | Acceso individual con un código QR único y firmado. |
| Donación | Aportación económica del público a un peleador de la cartelera. |
| Liquidación | Registro de que el dinero donado se entregó al peleador. |
| Pasarela sandbox | Simulador de pagos sin cobros reales. |
| JWT | JSON Web Token. |
| RBAC | Control de acceso basado en roles. |
| PWA | Progressive Web App. |
| SG | Security Group de AWS EC2. |

### 1.5 Referencias
- Criterios de evaluación — Proyecto Integrador (GPDS, Sep–Dic 2026).
- Repositorio RingMatch: https://github.com/LARISSA1825alita/ring-match y su SRS (`docs/SRS_RingMatch.docx`).
- Plataforma compartida del EC2: `infra/plataforma` del repositorio ring-match (issues #18 y #19).
- IEEE Std 830-1998; ISO/IEC/IEEE 29148:2018.

---

## 2. Descripción general

### 2.1 Perspectiva del producto
RingPass es un sistema con repositorio, frontend, backend, base de datos y jobs de Jenkins propios. Corre en el mismo EC2 que RingMatch y usa la **plataforma compartida** definida en `infra/plataforma` del repositorio ring-match:

- **Nginx de borde + Certbot** (`plataforma-nginx`): único contenedor que publica 80/443. Cada sitio se declara en la variable `SITES` (`dominio=contenedor`).
- **MySQL** (`plataforma-mysql`): único contenedor que publica 3306. Tiene una base y un usuario por proyecto y ambiente.
- Redes Docker externas: `plataforma-web` (frontends ↔ Nginx) y `plataforma-db` (backends ↔ MySQL, host `mysql`).

```
                              Internet (80/443)
                                     │
                    [ plataforma-nginx + plataforma-certbot ]   red plataforma-web
            ┌───────────────┬────────┴───────┬──────────────────┐
     ringmatch.duckdns  ringmatch-test  ringpass.duckdns  ringpass-test.duckdns
            │                                  │
   prod-ringmatch-web                  prod-ringpass-web / test-ringpass-web
   (React + /api)                      (React PWA + /api)
            │                                  │
   RingMatch backend                   RingPass backend
            │                                  │
            └──────────►  plataforma-mysql  ◄──┘   red plataforma-db (host "mysql")
                          ├─ ringmatch_test   ├─ ringpass_test  (+ vistas rm_* → ringmatch_test)
                          └─ ringmatch_prod   └─ ringpass_prod  (+ vistas rm_* → ringmatch_prod)
```

**Propiedad de los datos.** Cada backend es dueño de su base:

| Base | Dueño (escribe) | Acceso de RingPass |
|---|---|---|
| `ringmatch_<ambiente>` | RingMatch | Ninguno directo. Solo a través de 5 vistas de lectura. |
| `ringpass_<ambiente>` | RingPass | Total (usuario `ringpass_<ambiente>`). |

**Vistas de lectura.** En `ringpass_<ambiente>` se crean las vistas `rm_events`, `rm_bouts`, `rm_boxers`, `rm_gyms` y `rm_weight_categories`, que apuntan a las tablas de `ringmatch_<ambiente>` **del mismo ambiente** y exponen solo las columnas necesarias. Las crea `root` desde el pipeline (§7.1). Su dueño (`DEFINER`) es `lector_ringmatch_<ambiente>`, una cuenta **bloqueada** (no puede iniciar sesión) que solo tiene `SELECT` sobre esas 5 tablas, así que:

- el usuario de RingPass **no tiene ningún permiso** sobre la base de RingMatch (se respeta "usuarios sin acceso cruzado" de la plataforma);
- las vistas son de solo lectura de verdad: un `INSERT`, `UPDATE` o `DELETE` a través de ellas se rechaza;
- test nunca lee datos de prod, y viceversa;
- RingPass lee en vivo, sin duplicar datos ni sincronizar por HTTP;
- el código de RingPass no depende del nombre de la base de RingMatch.

### 2.2 Funciones principales
1. Autenticación y RBAC.
2. Catálogos (SuperAdmin).
3. Sincronización de eventos y cartelera.
4. Configuración de boletaje por evento (Organizador).
5. Catálogo público y compra de boletos (Aficionado).
6. Pagos sandbox y órdenes.
7. Boletos QR y validación en puerta (Taquillero).
8. Donaciones a peleadores.
9. Reportes y liquidaciones.
10. PWA con modo sin conexión.

### 2.3 Roles de usuario

| Rol | Descripción | Alta |
|---|---|---|
| **SuperAdmin** | Administra catálogos, usuarios, comisiones, sincronización con RingMatch y liquidaciones de donaciones. | Sembrado por variables de entorno. |
| **Organizador** | Promotor del evento. Configura zonas, precios y ventana de venta, ve reportes y da de alta a sus taquilleros. | Lo crea el SuperAdmin. |
| **Taquillero** | Personal de puerta. Escanea y valida boletos de los eventos que tiene asignados. | Lo crea un Organizador. |
| **Aficionado** | Público. Compra boletos, dona a peleadores y consulta sus boletos (también sin conexión). | Registro propio. |

### 2.4 Restricciones
- Backend: Java 21, Spring Boot, Spring Security + JWT, Spring Data JPA, Jakarta Validation.
- Frontend: React + Vite, React Router, React Hook Form + Zod, PWA (service worker + manifest).
- Base de datos: MySQL 8.0.
- Despliegue: Docker y Docker Compose en un EC2 de AWS sobre la plataforma compartida; CI/CD con dos jobs de Jenkins tipo Pipeline (`ringpass-test` y `ringpass-prod`) disparados por webhook de GitHub.
- HTTPS obligatorio mediante el proxy de borde compartido y certificados de Let's Encrypt (Certbot).
- Puertos abiertos en el SG: únicamente 80, 443, 8080 (Jenkins) y un solo 3306. **La base de datos de RingPass no publica puertos en el host.**
- Flujo de ramas: `main` (subida inicial, ya no se toca) → `develop` → PR → `test` → PR → `prod`.
- Variables de entorno y credenciales de GitHub como *Credentials* de Jenkins; nunca en el repositorio.
- No se permite reutilizar proyectos de integradoras anteriores.

### 2.5 Suposiciones y dependencias
- La plataforma compartida (`infra/plataforma` de ring-match) ya está levantada en el EC2: redes `plataforma-web` y `plataforma-db`, `plataforma-mysql` saludable.
- RingMatch ya está desplegado en el mismo ambiente antes que RingPass, para que existan las tablas a las que apuntan las vistas `rm_*`.
- El esquema de las tablas `events`, `bouts`, `boxers`, `gyms` y `weight_categories` de RingMatch es estable; cualquier cambio en ellas se acuerda entre ambos equipos porque las vistas las usan.
- Las tablas de RingPass se crean con migraciones versionadas (Flyway) y RingPass usa `ddl-auto: validate`; Flyway no administra las vistas `rm_*` (las crea el pipeline antes de arrancar), por eso usa `baseline-on-migrate: true` con `baseline-version: 0`.
- Las referencias de RingPass a RingMatch (`event_id`, `boxer_id`) son lógicas, sin llave foránea física entre bases, para no bloquear operaciones de RingMatch.

---

## 3. Requerimientos funcionales

Prioridad: **A** = obligatoria para la entrega, **M** = deseable, **B** = si da el tiempo.

### 3.1 Autenticación y cuentas (AUTH)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-01 | El sistema debe permitir que un aficionado se registre con nombre, apellidos, correo, teléfono y contraseña segura (mín. 8 caracteres, mayúscula, minúscula, número y símbolo). | Público | A |
| RF-02 | El sistema debe autenticar con correo y contraseña y devolver un JWT con id de usuario y rol, con expiración configurable. | Todos | A |
| RF-03 | El sistema debe permitir cerrar sesión eliminando el token del cliente. | Todos | A |
| RF-04 | El sistema debe permitir que cada usuario consulte y edite su perfil y cambie su contraseña indicando la actual. | Todos | A |
| RF-05 | El sistema debe bloquear el acceso a cuentas desactivadas con un mensaje claro. | Todos | A |

### 3.2 Catálogos y usuarios (ADMIN)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-06 | El SuperAdmin debe poder hacer CRUD de **recintos** (nombre, dirección, municipio, aforo máximo). | SuperAdmin | A |
| RF-07 | El SuperAdmin debe poder hacer CRUD de **tipos de zona** (Ring side, Preferente, General, etc.) con descripción y orden de despliegue. | SuperAdmin | A |
| RF-08 | El SuperAdmin debe poder hacer CRUD de **métodos de pago** habilitados (tarjeta sandbox, transferencia simulada, efectivo en taquilla). | SuperAdmin | A |
| RF-09 | El SuperAdmin debe poder configurar el **cargo por servicio** (porcentaje o monto fijo) aplicado a boletos y la **comisión de plataforma** sobre donaciones (0 % por defecto). | SuperAdmin | A |
| RF-10 | El SuperAdmin debe poder crear organizadores, listar usuarios con filtros por rol y estado, y activarlos o desactivarlos. | SuperAdmin | A |
| RF-11 | El organizador debe poder crear, desactivar y asignar taquilleros a sus eventos. | Organizador | A |

### 3.3 Eventos y cartelera (EVT)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-12 | El sistema debe leer, a través de las vistas `rm_*`, los eventos de RingMatch en estado PUBLISHED o CLOSED y su cartelera (peleas y peleadores), siempre con datos al momento y sin copiarlos. | Sistema | A |
| RF-13 | Una tarea programada (cada 5 min) debe detectar eventos que pasaron a CANCELLED en RingMatch, suspender su venta, disparar los reembolsos (RF-41) y avisarlo al organizador y al SuperAdmin en su panel. | Sistema | A |
| RF-14 | El SuperAdmin debe poder habilitar la venta de un evento de RingMatch asignándole un organizador y un recinto (registro en `ringpass.event_sales`). | SuperAdmin | A |
| RF-15 | El sistema debe mostrar un catálogo público de eventos con venta activa, con búsqueda por nombre y filtro por estado y fecha. | Público | A |
| RF-16 | El sistema debe mostrar el detalle de un evento: fecha, sede, zonas con precio y disponibilidad, y la cartelera con ambos peleadores de cada pelea. | Público | A |

### 3.4 Configuración de boletaje (TKT)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-17 | El organizador debe poder definir las zonas de su evento (tipo de zona, precio, aforo) sin que la suma de aforos supere el aforo del recinto. | Organizador | A |
| RF-18 | El organizador debe poder definir la ventana de venta (inicio y fin) y el máximo de boletos por orden (1–10). | Organizador | A |
| RF-19 | El organizador debe poder publicar, pausar y reanudar la venta de su evento. | Organizador | A |
| RF-20 | El sistema no debe permitir bajar el aforo de una zona por debajo de los boletos ya vendidos o apartados. | Sistema | A |

### 3.5 Compra (ORD)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-21 | El aficionado debe poder elegir zona y cantidad y generar un **apartado** que reserva el inventario por 10 minutos, con contador visible. | Aficionado | A |
| RF-22 | El sistema debe liberar automáticamente los apartados vencidos y devolver el inventario. | Sistema | A |
| RF-23 | El sistema debe garantizar que nunca se vendan más boletos que el aforo de la zona, incluso con compras simultáneas. | Sistema | A |
| RF-24 | El aficionado debe poder pagar el apartado con un método habilitado; el sistema calcula subtotal, cargo por servicio y total antes de confirmar. | Aficionado | A |
| RF-25 | Al aprobarse el pago, el sistema debe crear la orden y un boleto por cada lugar, cada uno con un código QR único firmado (HMAC). | Sistema | A |
| RF-26 | Si el pago se rechaza, el sistema debe mostrar el motivo y conservar el apartado hasta su vencimiento para reintentar. | Sistema | A |
| RF-27 | El aficionado debe poder consultar sus órdenes y boletos, y ver cada boleto a pantalla completa con su QR. | Aficionado | A |
| RF-28 | El aficionado debe poder descargar su boleto en PDF. | Aficionado | M |

### 3.6 Acceso en puerta (ACC)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-29 | El taquillero debe poder escanear el QR con la cámara del dispositivo o capturar el código manualmente. | Taquillero | A |
| RF-30 | El sistema debe validar firma, evento y estado del boleto y responder **Válido**, **Ya usado** (con hora del primer acceso) o **Inválido**; un boleto válido queda marcado como usado. | Taquillero | A |
| RF-31 | El taquillero solo debe poder validar boletos de los eventos que tiene asignados. | Sistema | A |

### 3.7 Donaciones (DON)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-32 | El aficionado debe poder donar a un peleador de la cartelera un monto de una lista sugerida ($50, $100, $200, $500) o uno libre entre $20 y $10,000 MXN, con mensaje opcional (máx. 200 caracteres) y opción de donar de forma anónima. | Aficionado | A |
| RF-33 | El sistema debe procesar la donación con la misma pasarela que los boletos y emitir un comprobante. | Sistema | A |
| RF-34 | El detalle del evento debe mostrar, por peleador, el total recaudado y el número de donantes, y los últimos mensajes públicos. | Público | A |
| RF-35 | El aficionado debe poder ver el historial de sus donaciones. | Aficionado | A |
| RF-36 | El SuperAdmin debe poder consultar el saldo por peleador y registrar una **liquidación** (monto, fecha, referencia) que descuente del saldo pendiente. | SuperAdmin | A |
| RF-37 | El aficionado debe poder donar junto con la compra de boletos en el mismo pago. | Aficionado | M |

### 3.8 Reportes (REP)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-38 | El organizador debe ver, por evento: boletos vendidos y disponibles por zona, ingresos, accesos registrados y donaciones por peleador. | Organizador | A |
| RF-39 | El SuperAdmin debe ver un tablero global: ventas por evento, cargos por servicio, donaciones totales y saldos por liquidar. | SuperAdmin | A |
| RF-40 | Los reportes deben poder exportarse a CSV. | Organizador / SuperAdmin | M |

### 3.9 Cancelaciones (CAN)

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-41 | Si un evento se cancela, el sistema debe marcar sus boletos como cancelados y sus órdenes como **reembolsadas** en la pasarela sandbox. | Sistema | A |
| RF-42 | Si un peleador sale de la cartelera, sus donaciones se conservan a su nombre (no se reembolsan) y se indica en su tarjeta que ya no pelea en ese evento. | Sistema | M |

### 3.10 PWA (PWA) — puntos extra

| ID | Requerimiento | Rol | Prioridad |
|---|---|---|---|
| RF-43 | La aplicación debe poder instalarse en el dispositivo (manifest con íconos, nombre y colores; service worker). | Todos | M |
| RF-44 | Sin conexión, la interfaz debe mostrar un aviso visible de "Estás sin conexión" y deshabilitar las acciones que requieren red (comprar, donar, validar). | Todos | M |
| RF-45 | Los boletos del aficionado que ya se abrieron con conexión deben poder mostrarse con su QR sin conexión. | Aficionado | M |

---

## 4. Reglas de negocio

| ID | Regla |
|---|---|
| RN-01 | Solo se venden boletos de eventos con venta publicada, dentro de su ventana de venta y antes de la fecha del evento. |
| RN-02 | Un apartado dura 10 minutos; al vencer, el inventario regresa a la zona. |
| RN-03 | Disponible de una zona = aforo − vendidos − apartados vigentes. Nunca puede ser negativo. |
| RN-04 | Máximo de boletos por orden: el que fije el organizador (1–10). |
| RN-05 | Cargo por servicio = configuración global vigente al momento del apartado; se guarda en la orden. |
| RN-06 | El QR contiene `ticketId` + firma HMAC-SHA256 con un secreto del servidor; no contiene datos personales. |
| RN-07 | Un boleto solo puede usarse una vez. |
| RN-08 | Solo se puede donar a peleadores de la cartelera vigente de un evento no cancelado, hasta 24 h después del evento. |
| RN-09 | Donación mínima $20 MXN, máxima $10,000 MXN por operación. |
| RN-10 | Las donaciones anónimas muestran "Anónimo" en público; el SuperAdmin sí ve al donante. |
| RN-11 | El saldo por liquidar de un peleador = donado − comisión de plataforma − liquidado. |
| RN-12 | Los montos se manejan como `DECIMAL(10,2)` en MXN; nunca con `double`. |
| RN-13 | La pasarela sandbox aprueba tarjetas de prueba terminadas en número par y rechaza las impares; nunca se almacena el número completo, solo los últimos 4 dígitos y la marca. |

---

## 5. Requerimientos no funcionales

### 5.1 Seguridad
| ID | Requerimiento |
|---|---|
| RNF-01 | Todo el tráfico debe ir por HTTPS (TLS 1.2+); HTTP redirige a HTTPS. |
| RNF-02 | Autenticación por JWT firmado (HS512) con secreto de al menos 48 bytes desde variable de entorno; sesión sin estado. |
| RNF-03 | Contraseñas con BCrypt (costo ≥ 10). |
| RNF-04 | RBAC en backend (`@PreAuthorize` por endpoint) y en frontend (rutas protegidas por rol). |
| RNF-05 | Validación doble: Zod en el cliente y Jakarta Validation en todos los DTO del servidor. Mensajes de error en español. |
| RNF-06 | Propiedad de recursos: un aficionado solo ve sus órdenes, boletos y donaciones; un organizador solo sus eventos; un taquillero solo sus eventos asignados. |
| RNF-07 | Límite de intentos de inicio de sesión: 5 fallidos por correo en 15 min bloquean temporalmente. |
| RNF-08 | No se exponen trazas de error ni datos sensibles en las respuestas. |
| RNF-09 | Secretos (JWT, HMAC, BD, admin) solo como Credentials de Jenkins (*Secret file*). |

### 5.2 Integridad y concurrencia
| ID | Requerimiento |
|---|---|
| RNF-10 | El apartado de inventario debe hacerse en transacción con bloqueo (pesimista `SELECT … FOR UPDATE` o versión optimista) para impedir sobreventa. Se debe probar con compras concurrentes. |
| RNF-11 | La confirmación de pago debe ser idempotente (clave de idempotencia por apartado): reintentar no genera órdenes duplicadas. |

### 5.3 Desempeño y disponibilidad
| ID | Requerimiento |
|---|---|
| RNF-12 | El catálogo y el detalle de evento deben responder en menos de 1 s con 50 usuarios concurrentes en el EC2. |
| RNF-13 | La validación de un QR debe responder en menos de 500 ms. |
| RNF-14 | Si el backend de RingMatch se detiene, RingPass sigue operando porque depende solo de la base de datos, no del backend de RingMatch. |
| RNF-15 | El backend expone `/actuator/health` para la verificación de salud del pipeline. |

### 5.4 Usabilidad y accesibilidad
| ID | Requerimiento |
|---|---|
| RNF-16 | Comprar un boleto debe requerir como máximo 3 pantallas desde el detalle del evento (zona y cantidad → pago → boleto). |
| RNF-17 | Diseño responsivo (desde 360 px) y consistente: mismos componentes, colores y tipografía en toda la app. |
| RNF-18 | Contraste WCAG 2.1 AA, navegación por teclado y etiquetas en todos los campos. |
| RNF-19 | Estados de carga, vacío y error en cada vista; confirmación antes de acciones irreversibles. |

### 5.5 Mantenibilidad y pruebas
| ID | Requerimiento |
|---|---|
| RNF-20 | Pruebas unitarias de reglas de negocio (inventario, cálculo de totales, firma QR, donaciones) y de integración de la API con H2; se ejecutan en Jenkins en cada push. |
| RNF-21 | Arquitectura por capas: controller → service → repository, con DTOs y manejador global de excepciones. |

### 5.6 Despliegue e infraestructura
| ID | Requerimiento |
|---|---|
| RNF-22 | Cada componente tiene su Dockerfile (backend multi-stage con JRE 21 e imagen con `curl` para el health check; frontend multi-stage con Nginx que reenvía `/api/` a `http://backend:8080` con `resolver 127.0.0.11`) y un `docker-compose.yml` solo con `backend` y `frontend`, basado en la plantilla `infra/plataforma/proyecto2` de ring-match. **RingPass no levanta MySQL ni Nginx de borde propios.** |
| RNF-23 | Ningún contenedor de RingPass publica puertos (`expose`, no `ports`). El backend usa las redes `internal` y `plataforma-db` y se conecta a `jdbc:mysql://mysql:3306/${DB_NAME}`; el frontend usa `internal` y `plataforma-web` con alias `${APP_ENV}-ringpass-web`. Los únicos puertos del SG siguen siendo 80, 443, 8080 y 3306. |
| RNF-24 | Dos jobs de Jenkins tipo Pipeline leen el mismo `Jenkinsfile`: `ringpass-test` (rama `test`) y `ringpass-prod` (rama `prod`). Etapas: checkout → pruebas → verificación de la plataforma compartida → base de datos y vistas → build de imágenes → despliegue (`docker compose -p ringpass-<ambiente>`) → verificación de salud. Un push a `test` solo despliega test y uno a `prod` solo prod. |
| RNF-25 | Dominios DuckDNS `ringpass` y `ringpass-test` apuntando a la IP del EC2 (se agregan al script de DuckDNS). Se agregan a `SITES` (`ringpass.duckdns.org=prod-ringpass-web ringpass-test.duckdns.org=test-ringpass-web`) y se emiten sus certificados con `init-ssl.sh` de la plataforma; la renovación la hace `plataforma-certbot`. |
| RNF-26 | `.env.example` documentado en el repositorio; `.env` real excluido por `.gitignore`. |
| RNF-27 | Historial de commits creíble: cada commit referencia un issue (`#n`) y se integra por PR de `develop` a `test` y de `test` a `prod`. |
| RNF-28 | RingPass se conecta con el usuario MySQL `ringpass_<ambiente>` (no root), que solo tiene permisos sobre su base. Las vistas `rm_*` tienen como dueño una cuenta bloqueada con solo `SELECT`, por lo que no admiten escrituras, y se mapean como entidades `@Immutable` (`@Table(name = "rm_events")`, etc.). |
| RNF-29 | Las tablas de RingPass se crean y versionan con Flyway en `ringpass_<ambiente>` (`db/migration/V1__…`); `spring.jpa.hibernate.ddl-auto=validate`. |
| RNF-30 | En pruebas automatizadas (H2) se crean tablas `rm_*` mínimas con las mismas columnas que las vistas para que las pruebas no dependan de la base real. |

---

## 6. Modelo de datos (conceptual)

### 6.1 Vistas de lectura sobre RingMatch (en `ringpass_<ambiente>`)

| Vista | Tabla origen en `ringmatch_<ambiente>` | Columnas expuestas |
|---|---|---|
| `rm_events` | `events` | id, name, description, event_date, venue, status |
| `rm_bouts` | `bouts` | id, event_id, red_corner_id, blue_corner_id, weight_category_id, bout_order, rounds |
| `rm_boxers` | `boxers` | id, first_name, last_name, gym_id, weight_category_id, active |
| `rm_gyms` | `gyms` | id, name |
| `rm_weight_categories` | `weight_categories` | id, name |

### 6.2 Tablas propias (en `ringpass_<ambiente>`)

| Tabla | Atributos principales |
|---|---|
| `users` | id, email, password_hash, first_name, last_name, phone, role, active, created_at |
| `venues` | id, name, address, municipality, max_capacity, active |
| `zone_types` | id, name, description, sort_order, active |
| `payment_methods` | id, code, name, active |
| `fee_configs` | id, ticket_fee_percent, ticket_fee_fixed, donation_fee_percent, valid_from |
| `event_sales` | id, **event_id → rm_events.id**, venue_id, organizer_id, sales_status (DRAFT/ON_SALE/PAUSED/CLOSED/CANCELLED), sales_start, sales_end, max_per_order |
| `event_zones` | id, event_sales_id, zone_type_id, price, capacity, sold, version |
| `holds` | id, user_id, event_zone_id, quantity, expires_at, status (ACTIVE/CONVERTED/EXPIRED) |
| `orders` | id, user_id, event_sales_id, subtotal, service_fee, total, status (PAID/REFUNDED), payment_id, created_at |
| `tickets` | id, order_id, event_zone_id, code, signature, status (VALID/USED/CANCELLED), used_at, used_by |
| `donations` | id, user_id, **boxer_id → rm_boxers.id**, **event_id → rm_events.id**, amount, platform_fee, message, anonymous, status, payment_id, created_at |
| `payouts` | id, **boxer_id → rm_boxers.id**, amount, paid_at, reference, registered_by |
| `staff_assignments` | id, staff_user_id, event_sales_id |
| `payments` | id, idempotency_key, method_id, amount, status, last4, brand, provider_ref, created_at |

Relaciones clave: rm_events 1–1 event_sales; event_sales 1–N event_zones; event_zones 1–N tickets; orders 1–N tickets; rm_boxers 1–N donations; rm_boxers 1–N payouts.

> Los usuarios de RingPass (`users` en `ringpass_<ambiente>`) son independientes de los de RingMatch: los roles y el propósito de cada cuenta son distintos.

---

## 7. Interfaces externas

### 7.1 Base de datos en la plataforma compartida

Variables del `.env` (Secret file `ringpass-test-env` / `ringpass-prod-env` en Jenkins):

| Variable | test | prod |
|---|---|---|
| `APP_ENV` | `test` | `prod` |
| `DB_NAME` / `DB_USER` | `ringpass_test` | `ringpass_prod` |
| `DB_PASSWORD` | `openssl rand -hex 16` | `openssl rand -hex 16` |
| `RINGMATCH_DB` | `ringmatch_test` | `ringmatch_prod` |
| `JWT_SECRET`, `QR_SECRET` | `openssl rand -base64 48` | distinto al de test |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | SuperAdmin sembrado | SuperAdmin sembrado |

Etapa **"Base de datos"** del `Jenkinsfile`:

1. Crea base y usuario con el script de la plataforma (idempotente):
   `docker exec -e BASES="$DB_NAME:$DB_USER:$DB_PASSWORD" plataforma-mysql /docker-entrypoint-initdb.d/10-bases.sh`
2. Verifica que existan las tablas de `$RINGMATCH_DB` (RingMatch desplegado en ese ambiente).
3. Ejecuta `scripts/vistas-ringmatch.sh`, que como `root` dentro del contenedor (la clave nunca sale de él) crea la cuenta bloqueada de solo lectura y las vistas:

```sql
CREATE USER IF NOT EXISTS 'lector_ringmatch_test'@'localhost' ACCOUNT LOCK;
GRANT SELECT ON ringmatch_test.events            TO 'lector_ringmatch_test'@'localhost';
GRANT SELECT ON ringmatch_test.bouts             TO 'lector_ringmatch_test'@'localhost';
GRANT SELECT ON ringmatch_test.boxers            TO 'lector_ringmatch_test'@'localhost';
GRANT SELECT ON ringmatch_test.gyms              TO 'lector_ringmatch_test'@'localhost';
GRANT SELECT ON ringmatch_test.weight_categories TO 'lector_ringmatch_test'@'localhost';

CREATE OR REPLACE DEFINER='lector_ringmatch_test'@'localhost' SQL SECURITY DEFINER
  VIEW ringpass_test.rm_events AS
  SELECT id, name, description, event_date, venue, status FROM ringmatch_test.events;
CREATE OR REPLACE DEFINER='lector_ringmatch_test'@'localhost' SQL SECURITY DEFINER
  VIEW ringpass_test.rm_bouts AS
  SELECT id, event_id, red_corner_id, blue_corner_id, weight_category_id, bout_order, rounds FROM ringmatch_test.bouts;
CREATE OR REPLACE DEFINER='lector_ringmatch_test'@'localhost' SQL SECURITY DEFINER
  VIEW ringpass_test.rm_boxers AS
  SELECT id, first_name, last_name, gym_id, weight_category_id, active FROM ringmatch_test.boxers;
CREATE OR REPLACE DEFINER='lector_ringmatch_test'@'localhost' SQL SECURITY DEFINER
  VIEW ringpass_test.rm_gyms AS SELECT id, name FROM ringmatch_test.gyms;
CREATE OR REPLACE DEFINER='lector_ringmatch_test'@'localhost' SQL SECURITY DEFINER
  VIEW ringpass_test.rm_weight_categories AS SELECT id, name FROM ringmatch_test.weight_categories;
```

(En prod se generan igual con `ringpass_prod` y `ringmatch_prod`, a partir de `DB_NAME` y `RINGMATCH_DB`.)

### 7.2 API de RingPass (principal)
| Recurso | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login`, `GET/PUT /api/me`, `PUT /api/me/password` |
| Catálogos | `GET/POST/PUT/DELETE /api/admin/venues`, `/zone-types`, `/payment-methods`, `/fees` |
| Usuarios | `GET /api/admin/users`, `POST /api/admin/organizers`, `PATCH /api/admin/users/{id}/active`, `POST/GET /api/organizer/staff` |
| Eventos | `GET /api/events`, `GET /api/events/{id}`, `GET /api/admin/ringmatch-events` (eventos aún sin venta), `POST /api/admin/event-sales`, `PUT /api/organizer/events/{id}/sales`, `PUT /api/organizer/events/{id}/zones` |
| Compra | `POST /api/holds`, `DELETE /api/holds/{id}`, `POST /api/holds/{id}/checkout`, `GET /api/orders/mine`, `GET /api/tickets/mine`, `GET /api/tickets/{id}/pdf` |
| Acceso | `POST /api/staff/validate` |
| Donaciones | `POST /api/donations`, `GET /api/donations/mine`, `GET /api/events/{id}/donations/summary`, `GET /api/admin/fighters/balances`, `POST /api/admin/payouts` |
| Reportes | `GET /api/organizer/events/{id}/report`, `GET /api/admin/dashboard`, `…/export.csv` |

### 7.3 Interfaz de usuario (pantallas)
Landing · Catálogo de eventos · Detalle de evento (zonas + cartelera + donar) · Checkout · Mis boletos / Boleto QR · Mis donaciones · Login / Registro · Perfil · Panel Organizador (eventos, zonas, ventas, taquilleros) · Escáner de taquilla · Panel SuperAdmin (dashboard, catálogos, usuarios, sincronización, liquidaciones).

---

## 8. Casos de uso principales

**CU-01 Comprar boletos** — Actor: Aficionado.
1. Abre el detalle del evento y elige zona y cantidad.
2. El sistema crea el apartado y muestra el contador de 10 min.
3. Elige método de pago y captura la tarjeta de prueba.
4. El sistema cobra en sandbox, crea la orden y los boletos.
5. Ve sus boletos con QR.
*Alternos:* sin disponibilidad → mensaje y sugerencia de otra zona; pago rechazado → reintento; apartado vencido → volver a elegir.

**CU-02 Donar a un peleador** — Actor: Aficionado.
1. En la cartelera pulsa "Apoyar" en un peleador.
2. Elige monto, mensaje y si es anónimo.
3. Paga; el sistema registra la donación y actualiza el total del peleador.

**CU-03 Validar acceso** — Actor: Taquillero.
1. Abre el escáner de su evento y apunta al QR.
2. El sistema verifica firma, evento y estado y responde Válido / Ya usado / Inválido.

**CU-04 Configurar venta** — Actor: Organizador.
1. Abre un evento asignado, define zonas, precios y aforos y la ventana de venta.
2. Publica la venta.

**CU-05 Habilitar venta de un evento de RingMatch** — Actor: SuperAdmin.
1. Consulta los eventos publicados en RingMatch que aún no tienen venta.
2. Elige uno, le asigna organizador y recinto; el sistema crea su registro en `ringpass.event_sales` en estado DRAFT.
3. El organizador lo ve en su panel y continúa con CU-04.

**CU-06 Liquidar donaciones** — Actor: SuperAdmin.
1. Consulta saldos por peleador y registra una liquidación con referencia.

---

## 9. Matriz de trazabilidad con los criterios de evaluación

| Criterio del integrador | Cómo lo cubre RingPass |
|---|---|
| Objetivo alcanzable que resuelve una problemática | §1.2: financiamiento y control de acceso del boxeo amateur. |
| Backend, frontend y BD | Spring Boot + React + MySQL (§2.4). |
| Montado en AWS EC2 con Docker | RNF-22, RNF-23, RNF-24. |
| Contexto de seguridad [1] | RF-01–RF-05, RNF-01–RNF-09. |
| Módulos funcionales por rol | 4 roles (§2.3) con módulos propios (§3). |
| SuperAdmin con CRUD de catálogos | RF-06–RF-10. |
| Mínimo 2 roles | SuperAdmin, Organizador, Taquillero, Aficionado. |
| UI/UX funcional y atractiva [2] | RNF-16–RNF-19 (compra en ≤ 3 pantallas). |
| Pipelines test y prod + webhooks | RNF-24: jobs `ringpass-test` y `ringpass-prod`. |
| IaC (Dockerfiles, Jenkinsfile, compose, .env) [3] | RNF-22, RNF-26. |
| Sin puertos de contenedores al host [4] | RNF-23. |
| DuckDNS + Certbot + proxy inverso HTTPS [5] | RNF-25, RNF-01. |
| Historial creíble y flujo de ramas [7] | RNF-27, §2.4. |
| Variables y credenciales en Jenkins | RNF-09. |
| PWA (extra) [6] | RF-43–RF-45. |
| No reciclar proyectos | Repositorio, backend, frontend, tablas y dominio de negocio nuevos; bases `ringpass_test`/`ringpass_prod` propias; de RingMatch solo lee eventos, peleas y peleadores por vistas de solo lectura. |
| Un único puerto MySQL [4] | Ambos backends usan `plataforma-mysql` (bases separadas) por la red `plataforma-db`; no se abre otro puerto (RNF-23). |

---

## 10. Plan de trabajo (épicas → issues)

| Épica | Issues |
|---|---|
| E0 Infraestructura base | Estructura del repo · Scaffold backend · Scaffold frontend · Docker Compose · Jenkinsfile · Dominio, proxy y SSL |
| E1 Seguridad | Registro/login JWT · Perfil · RBAC y rutas protegidas |
| E2 Administración | Catálogos · Usuarios y organizadores · Cargos/comisiones |
| E3 Eventos | Lectura de eventos de RingMatch y habilitación de venta · Catálogo y detalle públicos · Configuración de zonas y venta |
| E4 Compra | Apartados e inventario · Pasarela sandbox y checkout · Boletos QR · Cancelación y reembolsos |
| E5 Acceso | Taquilleros y escáner |
| E6 Donaciones | Donar · Resumen por peleador · Liquidaciones |
| E7 Reportes | Reporte del organizador · Dashboard admin · CSV |
| E8 Calidad | PWA · UI/UX y accesibilidad · Pruebas |
