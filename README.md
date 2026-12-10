# RingPass 🎟️🥊

Plataforma web (PWA) para **vender boletos** de los eventos de boxeo amateur publicados en [RingMatch](https://github.com/LARISSA1825alita/ring-match) y **recibir donaciones** para los peleadores de cada cartelera.

| Capa | Tecnología |
|---|---|
| Backend | Java 21 · Spring Boot · Spring Security + JWT · Spring Data JPA · Jakarta Validation · Flyway |
| Frontend | React · Vite · React Router · React Hook Form + Zod · PWA |
| Base de datos | MySQL 8.0 (compartido con RingMatch, base propia por ambiente) |
| Infraestructura | Docker · Docker Compose · Jenkins · AWS EC2 · Nginx + Certbot · DuckDNS |

Documentación formal: [`docs/SRS_RingPass.md`](docs/SRS_RingPass.md) (IEEE 830).

---

## Problema que resuelve

En el boxeo amateur la entrada se cobra en efectivo en la puerta, sin control de aforo ni comprobante, y el público no tiene forma de apoyar directamente a un peleador. RingPass agrega:

1. **Venta digital de boletos** por zonas con aforo controlado (sin sobreventa).
2. **Acceso en puerta** con QR firmado de un solo uso.
3. **Donaciones trazables** a peleadores de la cartelera.

## Roles

| Rol | Qué hace |
|---|---|
| **SuperAdmin** | CRUD de catálogos (recintos, tipos de zona, métodos de pago, cargos), usuarios, habilitación de eventos y liquidación de donaciones. |
| **Organizador** | Configura zonas, precios, aforo y ventana de venta; ve reportes; da de alta taquilleros. |
| **Taquillero** | Escanea y valida boletos en la puerta. |
| **Aficionado** | Compra boletos, dona a peleadores y consulta sus boletos (también sin conexión). |

## Estructura

```
ringpass/
├── backend/     API REST Spring Boot
├── frontend/    SPA React (PWA) + Nginx interno
└── docs/        SRS
```

## Relación con RingMatch

Ambos proyectos corren en el mismo EC2 sobre la plataforma compartida (`infra/plataforma` de ring-match):

- **Un solo MySQL** (`plataforma-mysql`) con bases separadas: `ringpass_test` y `ringpass_prod`.
- **Un solo Nginx HTTPS** con Certbot: `boxring.duckdns.org/ringpass/` y `boxring.duckdns.org/ringpass-test/`.
- RingPass lee eventos, peleas y peleadores de RingMatch mediante **vistas de solo lectura** (`rm_*`) en su propia base; nunca escribe en la base de RingMatch.

## Ejecutar en local

Requisito: RingMatch corriendo en local con su plataforma compartida (en el repositorio ring-match: `./scripts/local-up.sh`).

```bash
./scripts/local-up.sh
```

Abre http://localhost:8089. El script crea `.env` desde `.env.example` si no existe, crea la base `ringpass_local` en `plataforma-mysql`, crea las vistas `rm_*` sobre `ringmatch_local` y levanta backend y frontend.

Detener: `docker compose -p ringpass-local down`.

### Desarrollo con recarga en caliente

```bash
cd backend && DB_URL="jdbc:mysql://localhost:3307/ringpass_local" DB_USER=ringpass_local DB_PASSWORD=... ./mvnw spring-boot:run
cd frontend && npm install && npm run dev   # Vite reenvía /api a localhost:8080
```

### Pruebas

```bash
cd backend && ./mvnw test                         # 135 pruebas (H2 en memoria)
cd frontend && npm run lint && npm test && npm run build
```

Jenkins corre ambas en cada push y publica los reportes JUnit del backend.

| Área | Qué se prueba |
|---|---|
| Seguridad | Registro, login, bloqueo por intentos, JWT alterado/vencido, cambio de contraseña que cierra otras sesiones, matriz de 27 permisos rol × endpoint y una prueba que falla si algún endpoint no declara su rol |
| Catálogos y usuarios | CRUD, duplicados, borrado de registros en uso, contraseñas temporales, aislamiento entre organizadores |
| Eventos | Lectura de RingMatch (tablas `rm_*` simuladas), habilitación de venta, catálogo público con filtros, cancelación automática |
| Compra | Apartados de 10 min, **30 compras simultáneas sobre 5 lugares → exactamente 5**, pasarela sandbox (Luhn, par/impar, vencida), idempotencia, tarjeta nunca guardada |
| Boletos y acceso | QR firmado (HMAC) y alterado, uno por lugar, validación Válido / Ya usado / Inválido, taquillero no asignado |
| Donaciones | Montos, cartelera, anónimos, comisión, saldos y liquidaciones |
| Reembolsos y reportes | Cancelación con reembolso y boletos cancelados, reportes y CSV (con escape de fórmulas) |
| Flujo completo | De la habilitación a la liquidación pasando por los 4 roles (`FullFlowTest`) |
| Frontend | Vista previa de cargos idéntica al backend, permisos por ruta y validaciones de formularios |

## Despliegue en el EC2 (Jenkins)

> Guía completa paso a paso, con dominios, HTTPS, checklist y problemas comunes: [`docs/DESPLIEGUE-EC2.md`](docs/DESPLIEGUE-EC2.md).

Requisitos en el servidor (ver README de ring-match):

- Plataforma compartida levantada (`infra/plataforma`): `plataforma-nginx`, `plataforma-certbot` y `plataforma-mysql`, redes `plataforma-web` y `plataforma-db`.
- Jenkins en el host (puerto 8080) con el **JDK** 21 (`openjdk-21-jdk-headless`; el JRE solo no compila), el usuario `jenkins` en el grupo `docker` y los plugins *Pipeline*, *Git*, *GitHub*, *Credentials Binding*, *JUnit* y *Timestamper*.
- **RingMatch desplegado en el mismo ambiente** antes que RingPass (sus tablas son el origen de las vistas `rm_*`).

### 1. Credenciales (Manage Jenkins → Credentials)

| ID | Tipo | Contenido |
|---|---|---|
| `Jenkins` | Username with password | Usuario de GitHub + token personal (la misma que usa RingMatch) |
| `ringpass-test-env` | Secret file | `.env` de test (ver tabla abajo) |
| `ringpass-prod-env` | Secret file | `.env` de prod |

Parte de `.env.example` y cambia:

| Variable | test | prod |
|---|---|---|
| `APP_ENV` | `test` | `prod` |
| `DB_NAME` / `DB_USER` | `ringpass_test` | `ringpass_prod` |
| `DB_PASSWORD` | `openssl rand -hex 16` | otra distinta |
| `RINGMATCH_DB` | `ringmatch_test` | `ringmatch_prod` |
| `JWT_SECRET` / `QR_SECRET` | `openssl rand -base64 48` | otras distintas |
| `ADMIN_PASSWORD` | contraseña segura | otra distinta |
| `SEED_DEMO` | `true` o `false` | `false` |

Borra `WEB_HOST_PORT`: solo se usa en local.

### 2. Jobs (New Item → Pipeline)

| Job | Rama | Secret file | URL |
|---|---|---|---|
| `ringpass-test` | `*/test` | `ringpass-test-env` | https://boxring.duckdns.org/ringpass-test/ |
| `ringpass-prod` | `*/prod` | `ringpass-prod-env` | https://boxring.duckdns.org/ringpass/ |

En cada job:

- *Build Triggers*: **GitHub hook trigger for GITScm polling**.
- *Pipeline*: **Pipeline script from SCM** → Git → `https://github.com/JesusDre/ringpass.git`, credencial `Jenkins`, rama según la tabla, *Script Path* `Jenkinsfile`.

### 3. Webhook de GitHub

En el repositorio: Settings → Webhooks → Add webhook → `http://<IP-EC2>:8080/github-webhook/`, tipo `application/json`, evento *Just the push event*.

Con esto, un merge a `test` solo despliega test y uno a `prod` solo despliega prod.

### Etapas del pipeline

1. **Checkout**: detecta el ambiente por la rama (o por el nombre del job).
2. **Pruebas backend**: `./mvnw test` y publica los reportes JUnit.
3. **Lint frontend**: `npm ci && npm run lint` dentro de un contenedor `node:22-alpine`.
4. **Plataforma compartida**: verifica redes y que `plataforma-mysql` esté sano.
5. **Base de datos**: crea la base y el usuario con `10-bases.sh` de la plataforma y las vistas con `scripts/vistas-ringmatch.sh` (falla con un mensaje claro si RingMatch no está desplegado en ese ambiente).
6. **Build de imágenes** y **Despliegue**: `docker compose -p ringpass-<ambiente>`.
7. **Verificación de salud**: backend `UP`, el frontend sirve la app y su Nginx alcanza al backend por `/api/`.

### Dominio HTTPS

En `infra/plataforma/.env` del EC2 agrega a `SITES`:

```
boxring.duckdns.org/ringpass/=prod-ringpass-web boxring.duckdns.org/ringpass-test/=test-ringpass-web
```

y emite los certificados con `init-ssl.sh` de la plataforma (issue #6).

## Flujo de ramas

```
main (subida inicial, ya no se toca)
 └─ develop         ← trabajo diario, cada commit referencia su issue (#n)
     └─ PR → test   ← despliega https://boxring.duckdns.org/ringpass-test/ (job ringpass-test)
         └─ PR → prod ← despliega https://boxring.duckdns.org/ringpass/ (job ringpass-prod)
```

El plan de trabajo está en los [issues](https://github.com/JesusDre/ringpass/issues).
