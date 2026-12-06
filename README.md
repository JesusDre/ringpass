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
- **Un solo Nginx HTTPS** con Certbot: `ringpass.duckdns.org` y `ringpass-test.duckdns.org`.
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
cd backend && ./mvnw test
cd frontend && npm run lint && npm run build
```

## Flujo de ramas

```
main (subida inicial, ya no se toca)
 └─ develop         ← trabajo diario, cada commit referencia su issue (#n)
     └─ PR → test   ← despliega https://ringpass-test.duckdns.org (job ringpass-test)
         └─ PR → prod ← despliega https://ringpass.duckdns.org (job ringpass-prod)
```

El plan de trabajo está en los [issues](https://github.com/JesusDre/ringpass/issues).
