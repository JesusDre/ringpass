# Despliegue de RingPass en el EC2

RingPass se despliega en el **mismo EC2 que RingMatch** y usa su plataforma compartida
(`infra/plataforma` del repositorio [ring-match](https://github.com/LARISSA1825alita/ring-match)):
un solo MySQL, un solo Nginx con HTTPS y Jenkins en el host.

```
Internet ─► 80/443 ─► plataforma-nginx (HTTPS de todos los dominios, Certbot)
                         │ red plataforma-web
   ┌──────────────┬──────┴─────────┬──────────────────┐
prod-ringmatch-web test-ringmatch-web prod-ringpass-web  test-ringpass-web
   │                │                │ /api              │ /api
 backend          backend          backend            backend
   └────────────────┴──────┬─────────┴──────────────────┘
                           │ red plataforma-db
                     plataforma-mysql: ringmatch_test · ringmatch_prod · ringpass_test · ringpass_prod
```

| Puerto | Uso | Security Group |
|---|---|---|
| 22 | SSH | solo tu IP |
| 80 / 443 | Nginx de la plataforma | abierto |
| 8080 | Jenkins | abierto (idealmente solo tu IP) |
| 3306 | MySQL compartido (el único) | solo tu IP |

RingPass **no publica puertos**: sus contenedores solo usan `expose` y las redes `plataforma-web`/`plataforma-db`.

---

## 0. Requisitos (ya los deja listos RingMatch)

- EC2 con Docker, plugin compose, Jenkins con el JDK 21 (`openjdk-21-jdk-headless`) y los usuarios `ubuntu` y `jenkins` en el grupo `docker`.
- Plataforma levantada: `docker ps` muestra `plataforma-nginx`, `plataforma-certbot` y `plataforma-mysql`.
- **RingMatch desplegado en test y en prod** (jobs `ringmatch-test` y `ringmatch-prod` en verde). RingPass lee sus
  tablas por vistas; si RingMatch no está en ese ambiente, el pipeline de RingPass se detiene con un mensaje claro.

Comprobación rápida en el EC2:

```bash
docker ps --format '{{.Names}}\t{{.Status}}' | grep -E 'plataforma|ringmatch'
```

## 1. Dominios en DuckDNS (issue #6)

1. En https://www.duckdns.org crea `ringpass-int` y `ringpass-int-test` apuntando a la IP pública del EC2.
2. Agrégalos a la lista de dominios que actualiza el cron de DuckDNS (`~/.duckdns`):

   ```bash
   DUCKDNS_DOMAINS=ringmatch,ringmatch-test,ringpass-int,ringpass-int-test
   ```

3. Verifica desde tu computadora que resuelvan a la IP del EC2:

   ```bash
   getent hosts boxring.duckdns.org/ringpass/ boxring.duckdns.org/ringpass-test/
   ```

## 2. HTTPS en el Nginx compartido (issue #6)

En el EC2, en el clon de ring-match:

```bash
cd ring-match/infra/plataforma
nano .env      # en SITES cambia proyecto2 por ringpass (ver abajo)
./init-ssl.sh  # solo pide los certificados que faltan y recrea Nginx
```

`SITES` debe quedar así (una sola línea):

```
SITES=ringmatch.duckdns.org=prod-ringmatch-web ringmatch-test.duckdns.org=test-ringmatch-web boxring.duckdns.org/ringpass/=prod-ringpass-web boxring.duckdns.org/ringpass-test/=test-ringpass-web
```

Mientras pruebas puedes usar `CERTBOT_STAGING=1` para no topar el límite de Let's Encrypt; para la entrega
vuelve a `0`, borra `certbot/conf/live/ringpass*` y corre otra vez `./init-ssl.sh`.

> Hasta que RingPass se despliegue, `https://boxring.duckdns.org/ringpass/` responde 502: Nginx ya tiene el certificado
> pero el contenedor `prod-ringpass-web` aún no existe. Es normal.

## 3. Credenciales en Jenkins

*Manage Jenkins → Credentials → (global) → Add Credentials*

| ID | Tipo | Contenido |
|---|---|---|
| `Jenkins` | Username with password | Ya existe (la usa RingMatch). El token necesita acceso a `JesusDre/ringpass`. |
| `ringpass-test-env` | Secret file | `.env` de test (abajo) |
| `ringpass-prod-env` | Secret file | `.env` de prod (abajo) |

Genera los secretos **en tu computadora** y crea los dos archivos a partir de `.env.example`:

```bash
openssl rand -hex 16        # DB_PASSWORD (distinto en test y prod)
openssl rand -base64 48     # JWT_SECRET  (distinto en test y prod)
openssl rand -base64 48     # QR_SECRET   (distinto en test y prod)
```

| Variable | `ringpass-test-env` | `ringpass-prod-env` |
|---|---|---|
| `APP_ENV` | `test` | `prod` |
| `DB_NAME` / `DB_USER` | `ringpass_test` | `ringpass_prod` |
| `DB_PASSWORD` | generado | generado (otro) |
| `RINGMATCH_DB` | `ringmatch_test` | `ringmatch_prod` |
| `JWT_SECRET` / `QR_SECRET` | generados | generados (otros) |
| `ADMIN_EMAIL` | tu correo de administrador | tu correo de administrador |
| `ADMIN_PASSWORD` | contraseña segura | otra contraseña segura |
| `SEED_DEMO` | `false` | `false` |
| `WEB_HOST_PORT` | **bórrala** | **bórrala** |

Sube cada archivo como *Secret file* y borra las copias locales. Nunca los subas al repositorio.

## 4. Jobs de Jenkins

*New Item → Pipeline*, dos veces:

| Job | Branch Specifier | URL final |
|---|---|---|
| `ringpass-test` | `*/test` | https://boxring.duckdns.org/ringpass-test/ |
| `ringpass-prod` | `*/prod` | https://boxring.duckdns.org/ringpass/ |

En cada uno:

- *Build Triggers*: **GitHub hook trigger for GITScm polling**.
- *Pipeline*: **Pipeline script from SCM** → Git → `https://github.com/JesusDre/ringpass.git`,
  credencial `Jenkins`, rama según la tabla, *Script Path* `Jenkinsfile`.

Etapas que corre cada job: checkout → pruebas del backend (JUnit) → lint y pruebas del frontend → espera a que el
MySQL compartido acepte conexiones → crea la base `ringpass_<ambiente>`, su usuario y las vistas `rm_*` →
construye las imágenes → despliega `ringpass-<ambiente>` → verifica salud (backend UP, frontend y proxy `/api`).

## 5. Webhook de GitHub

En `JesusDre/ringpass` → *Settings → Webhooks → Add webhook*:

- Payload URL: `http://<IP-EC2>:8080/github-webhook/`
- Content type: `application/json`
- Evento: *Just the push event*

## 6. Publicar siguiendo el flujo de ramas

```
main (subida inicial) ─ develop ──PR──► test ──PR──► prod
```

1. PR **develop → test** y merge → Jenkins despliega `ringpass-test`.
2. Prueba en https://boxring.duckdns.org/ringpass-test/ (checklist de abajo).
3. PR **test → prod** y merge → Jenkins despliega `ringpass-prod` en https://boxring.duckdns.org/ringpass/.

## 7. Checklist después de cada despliegue

```bash
# En el EC2
docker ps --format '{{.Names}}\t{{.Status}}\t{{.Ports}}' | grep ringpass   # sin puertos publicados
curl -sI https://boxring.duckdns.org/ringpass-test/ | head -1                       # HTTP/2 200
curl -s  https://boxring.duckdns.org/ringpass-test//api/events | head -c 200         # JSON del catálogo
curl -sI http://boxring.duckdns.org/ringpass-test/ | grep -i location               # redirige a https
```

En el navegador:

- [ ] Entra el SuperAdmin; en **Funciones** aparecen los eventos publicados en RingMatch del mismo ambiente.
- [ ] Habilitar venta → el organizador configura zonas y publica → aparece en **Eventos** sin sesión.
- [ ] Un aficionado compra con la tarjeta de prueba 4242 4242 4242 4242 y ve sus boletos con QR.
- [ ] El taquillero asignado valida un boleto (Válido) y el segundo intento dice "Ya usado".
- [ ] La app se puede **instalar** (ícono en la barra del navegador) y sin conexión muestra el aviso.

## Problemas comunes

| Síntoma | Causa y solución |
|---|---|
| El pipeline se detiene en "Base de datos" con "Faltan tablas de RingMatch" | RingMatch no está desplegado en ese ambiente. Corre primero `ringmatch-test` o `ringmatch-prod`. |
| "Esperando MySQL compartido…" varios minutos la primera vez | MySQL inicializa su volumen nuevo; puede tardar varios minutos. El pipeline espera hasta 5. |
| `502 Bad Gateway` en el dominio | El contenedor `<ambiente>-ringpass-web` no está arriba o el alias no coincide con `SITES`. |
| El navegador avisa de certificado inválido | Se emitió con `CERTBOT_STAGING=1`. Ver el paso 2. |
| El backend no arranca con "JWT_SECRET/QR_SECRET debe tener al menos 32 caracteres" | El Secret file tiene un secreto corto o vacío. |

## Rollback

Cada despliegue es el commit de la rama. Para volver a la versión anterior en test:

```bash
git checkout test && git revert -m 1 <merge-commit> && git push   # Jenkins redepliega
```

### Problemas que se encontraron en el primer despliegue

| Síntoma | Solución |
|---|---|
| `release version 21 not supported` en "Pruebas backend" | El servidor tenía solo el JRE: `sudo apt install openjdk-21-jdk-headless`. |
| Los builds quedan "Esperando por un ejecutor" y el nodo dice "espacio en disco muy bajo" | `/tmp` es tmpfs pequeña. Override de systemd con `-Djava.io.tmpdir=/var/lib/jenkins/tmp` y volver a poner el nodo en línea. |
| Una prueba de fechas falla solo en Jenkins | El servidor corre en UTC; surefire fija `-Duser.timezone=America/Mexico_City` (#28). |
| El primer build de prod dice `Jenkinsfile not found` | El webhook llegó antes de que GitHub moviera la rama; *Construir ahora* una vez. |
