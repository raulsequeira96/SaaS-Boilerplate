# SaaS Boilerplate

Starter kit de producción para aplicaciones SaaS con autenticación JWT completa e integración de pagos con Mercado Pago Argentina.

## Stack tecnológico

| Capa | Tecnología |
|------|-----------|
| Frontend | Next.js 15 (App Router), TypeScript, Tailwind CSS |
| Backend | Java 17, Spring Boot 3.3.5, Spring Security 6 |
| Base de datos | PostgreSQL 16, Spring Data JPA / Hibernate |
| Autenticación | JWT stateless (access token + refresh token) |
| Pagos | Mercado Pago SDK Java 2.1.29 |
| Estado (cliente) | Zustand 5 con persistencia en localStorage |
| Formularios | React Hook Form + Zod |

## Arquitectura

```
┌─────────────────────────────────────────────────────┐
│                  Next.js 15 (puerto 3000)            │
│                                                     │
│  (auth)/login      →  React Hook Form + Zod         │
│  (auth)/register   →  React Hook Form + Zod         │
│  (dashboard)/      →  Protegido por middleware +    │
│                        Zustand (_hasHydrated)        │
│                                                     │
│  Middleware Edge   →  Verifica cookie auth_token    │
│  Zustand Store     →  Persiste tokens en LS         │
│  Axios Interceptor →  Adjunta Bearer token          │
└──────────────────────────┬──────────────────────────┘
                           │ HTTP / REST
┌──────────────────────────▼──────────────────────────┐
│             Spring Boot 3 (puerto 8080)              │
│                                                     │
│  /api/v1/auth/**     →  público                     │
│  /api/v1/payments/webhook → público                 │
│  /api/v1/**          →  requiere JWT válido         │
│                                                     │
│  JwtAuthenticationFilter → OncePerRequestFilter     │
│  SecurityConfig          → stateless, sin sesión    │
└──────────────────────────┬──────────────────────────┘
                           │ JPA / Hibernate
┌──────────────────────────▼──────────────────────────┐
│                   PostgreSQL 16                      │
│   tabla: users        (UUID PK, email, role, ...)   │
│   tabla: subscriptions (plan, status, fechas, ...)  │
└─────────────────────────────────────────────────────┘
```

### Flujo de autenticación

1. El usuario se registra o inicia sesión → el backend devuelve `access_token` y `refresh_token`.
2. El frontend almacena los tokens en Zustand (persistido en localStorage) y escribe una cookie `auth_token` accesible al middleware de Next.js.
3. En cada request, el Axios interceptor adjunta `Authorization: Bearer <access_token>`.
4. El middleware de Next.js verifica la cookie antes de servir rutas protegidas (Edge Runtime, sin llamada al backend).
5. Spring Security verifica el JWT en cada request a la API mediante `JwtAuthenticationFilter`.

### Flujo de pagos

1. El usuario elige un plan y hace clic en "Suscribirse".
2. El frontend llama a `POST /api/v1/payments/preference` con el plan elegido.
3. El backend crea una preferencia en la API de Mercado Pago con `externalReference = "userId:plan"` y devuelve la URL de checkout.
4. El frontend redirige al usuario al checkout de Mercado Pago.
5. Mercado Pago notifica el resultado al webhook `POST /api/v1/payments/webhook`.
6. El backend verifica la firma HMAC-SHA256, consulta el pago al SDK y, si está aprobado, persiste una `Subscription` en la base de datos.
7. Mercado Pago redirige al usuario de vuelta al dashboard con `?payment=success|failure|pending`.

## Estructura del proyecto

```
.
├── backend/
│   └── src/main/java/com/saasboilerplate/
│       ├── config/
│       │   ├── ApplicationConfig.java       # UserDetailsService, AuthProvider, BCrypt
│       │   ├── CorsConfig.java              # CORS con allowedOriginPatterns
│       │   ├── MercadoPagoConfiguration.java # Inicialización del SDK (@PostConstruct)
│       │   └── SecurityConfig.java          # Cadena de filtros, rutas públicas
│       ├── controller/
│       │   ├── AuthController.java          # POST /auth/register, /auth/login
│       │   └── PaymentController.java       # POST /payments/preference, /payments/webhook
│       ├── dto/
│       │   ├── request/                     # RegisterRequest, LoginRequest,
│       │   │                                # CreatePreferenceRequest, WebhookNotification
│       │   └── response/                    # AuthResponse, ApiResponse<T>
│       ├── exception/
│       │   ├── ApiException.java
│       │   └── GlobalExceptionHandler.java
│       ├── model/
│       │   ├── Role.java                    # Enum: USER, ADMIN
│       │   ├── SubscriptionPlan.java        # Enum con title y price: FREE, BASIC, PRO
│       │   ├── SubscriptionStatus.java      # Enum: ACTIVE, CANCELLED, EXPIRED
│       │   ├── Subscription.java            # Entidad JPA
│       │   └── User.java                    # Entidad JPA + implementa UserDetails
│       ├── repository/
│       │   ├── SubscriptionRepository.java
│       │   └── UserRepository.java
│       ├── security/
│       │   └── JwtAuthenticationFilter.java
│       └── service/
│           ├── AuthService.java
│           ├── JwtService.java
│           └── MercadoPagoService.java
│
└── frontend/
    └── src/
        ├── app/
        │   ├── (auth)/login/page.tsx
        │   ├── (auth)/register/page.tsx
        │   ├── (dashboard)/layout.tsx       # Protección cliente + navbar
        │   └── (dashboard)/dashboard/page.tsx # Tarjetas de planes
        ├── hooks/
        │   └── use-auth.ts                  # login, register, signOut + cookie
        ├── lib/
        │   └── api.ts                       # Axios con interceptores de auth
        ├── services/
        │   └── payment.service.ts
        ├── store/
        │   └── auth.store.ts                # Zustand + persist + _hasHydrated
        └── types/
            └── payment.types.ts
```

## Requisitos previos

| Herramienta | Versión mínima | Verificar |
|-------------|---------------|-----------|
| Java JDK | 17 | `java -version` |
| Apache Maven | 3.8 | `mvn -version` |
| Node.js | 18 | `node -version` |
| Docker | 20 | `docker -version` |
| Cuenta Mercado Pago Developers | — | `mercadopago.com.ar/developers` |

## Instalación y puesta en marcha

### 1. Clonar el repositorio

```bash
git clone <url-del-repositorio>
cd Boilerplate
```

### 2. Base de datos

Levantar PostgreSQL con Docker (un solo comando):

```bash
docker run -d \
  --name saas-boilerplate-db \
  -e POSTGRES_DB=saas_db \
  -e POSTGRES_USER=postgres \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 \
  postgres:16-alpine
```

En Windows (PowerShell):

```powershell
docker run -d --name saas-boilerplate-db -e POSTGRES_DB=saas_db -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres -p 5432:5432 postgres:16-alpine
```

### 3. Configurar el backend

Copiar el archivo de ejemplo y completar los valores reales:

```bash
cp backend/.env.example backend/.env
```

Editar `backend/.env` (mínimo indispensable para desarrollo local):

```env
# Los valores de DB ya coinciden con el contenedor Docker de arriba.
# Solo es obligatorio reemplazar las credenciales de Mercado Pago.

MP_ACCESS_TOKEN=TEST-tu-access-token-real
MP_PUBLIC_KEY=TEST-tu-public-key-real
MP_WEBHOOK_SECRET=tu-webhook-secret
```

> Las credenciales de prueba se obtienen en el panel de Mercado Pago Developers
> bajo **"Tus aplicaciones" → tu app → "Credenciales de prueba"**.

### 4. Levantar el backend

El perfil `dev` activa `ddl-auto: update` (Hibernate crea las tablas automáticamente) y habilita logs SQL:

```bash
cd backend

# Cargar variables de entorno desde .env y levantar con perfil dev
# Linux / macOS:
export $(grep -v '^#' .env | xargs) && mvn spring-boot:run -Dspring-boot.run.profiles=dev

# Windows (PowerShell):
Get-Content .env | Where-Object { $_ -notmatch '^#' -and $_ -match '=' } | ForEach-Object {
  $k, $v = $_ -split '=', 2
  [System.Environment]::SetEnvironmentVariable($k.Trim(), $v.Trim())
}
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

El backend queda disponible en `http://localhost:8080`.

### 5. Configurar el frontend

```bash
cp frontend/.env.local.example frontend/.env.local
```

El archivo generado no requiere edición para desarrollo local:

```env
NEXT_PUBLIC_API_URL=http://localhost:8080/api/v1
NEXT_PUBLIC_MP_PUBLIC_KEY=TEST-tu-public-key-real
```

### 6. Levantar el frontend

```bash
cd frontend
npm install
npm run dev
```

El frontend queda disponible en `http://localhost:3000`.

### 7. Crear el primer usuario

Acceder a `http://localhost:3000/register` y completar el formulario. No hay usuario precargado en la base de datos.

---

## Variables de entorno

### Backend (`backend/.env`)

| Variable | Default en `application.yml` | Descripción |
|----------|------------------------------|-------------|
| `DB_HOST` | `localhost` | Host de PostgreSQL |
| `DB_PORT` | `5432` | Puerto de PostgreSQL |
| `DB_NAME` | `saas_db` | Nombre de la base de datos |
| `DB_USERNAME` | `postgres` | Usuario de PostgreSQL |
| `DB_PASSWORD` | `postgres` | Contraseña de PostgreSQL |
| `DDL_AUTO` | `none` | Estrategia de Hibernate (`update` en dev) |
| `SERVER_PORT` | `8080` | Puerto del servidor |
| `CORS_ORIGINS` | `http://localhost:3000` | Orígenes permitidos (separados por coma) |
| `JWT_SECRET` | valor de ejemplo | Clave hex de 64 caracteres. Generar con: `openssl rand -hex 32` |
| `JWT_EXPIRATION` | `86400000` | Expiración del access token en ms (24 h) |
| `JWT_REFRESH_EXPIRATION` | `604800000` | Expiración del refresh token en ms (7 días) |
| `MP_ACCESS_TOKEN` | — | **Requerido.** Access token de Mercado Pago |
| `MP_PUBLIC_KEY` | — | **Requerido.** Public key de Mercado Pago |
| `MP_WEBHOOK_SECRET` | — | Secreto para verificar la firma del webhook |
| `MP_NOTIFICATION_URL` | `http://localhost:8080/api/v1/payments/webhook` | URL pública que Mercado Pago notificará |
| `MP_SANDBOX` | `true` | `true` usa `sandbox_init_point`; `false` usa `init_point` |
| `MP_SUCCESS_URL` | `http://localhost:3000/dashboard?payment=success` | Redirección post pago aprobado |
| `MP_FAILURE_URL` | `http://localhost:3000/dashboard?payment=failure` | Redirección post pago fallido |
| `MP_PENDING_URL` | `http://localhost:3000/dashboard?payment=pending` | Redirección post pago pendiente |

### Frontend (`frontend/.env.local`)

| Variable | Default | Descripción |
|----------|---------|-------------|
| `NEXT_PUBLIC_API_URL` | `http://localhost:8080/api/v1` | URL base del backend |
| `NEXT_PUBLIC_MP_PUBLIC_KEY` | — | Public key de Mercado Pago (solo para integraciones client-side futuras) |

---

## API endpoints

| Método | Ruta | Auth | Descripción |
|--------|------|------|-------------|
| `POST` | `/api/v1/auth/register` | No | Registrar nuevo usuario |
| `POST` | `/api/v1/auth/login` | No | Iniciar sesión, devuelve tokens |
| `POST` | `/api/v1/payments/preference` | JWT | Crear preferencia de pago en Mercado Pago |
| `POST` | `/api/v1/payments/webhook` | No | Receptor de notificaciones de Mercado Pago |

### Ejemplos

**Registro:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"firstName":"Juan","lastName":"García","email":"juan@ejemplo.com","password":"password123"}'
```

**Login:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"juan@ejemplo.com","password":"password123"}'
```

**Crear preferencia (requiere token del login):**
```bash
curl -X POST http://localhost:8080/api/v1/payments/preference \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <access_token>" \
  -d '{"plan":"BASIC"}'
```

---

## Planes de suscripción

| Plan | Precio | Descripción |
|------|--------|-------------|
| `FREE` | $0 ARS | 1 proyecto, 2 usuarios, 1 GB |
| `BASIC` | $9.999 ARS/mes | 5 proyectos, 10 usuarios, 10 GB |
| `PRO` | $24.999 ARS/mes | Ilimitado, soporte 24/7, 100 GB |

---

## Tarjetas de prueba (Mercado Pago Sandbox)

Usar cualquier nombre de titular y fecha de vencimiento futura.

| Resultado | Número de tarjeta | CVV |
|-----------|-------------------|-----|
| Aprobado | `5031 7557 3453 0604` | `123` |
| Aprobado | `4509 9535 6623 3704` | `123` |
| Rechazado | `5031 4332 1015 4330` | `123` |

> Para probar el flujo completo de webhook en local, usar una herramienta como
> [ngrok](https://ngrok.com) para exponer el puerto 8080 y configurar
> `MP_NOTIFICATION_URL` con la URL pública generada.

---

## Producción

Checklist antes de desplegar:

- [ ] Cambiar `MP_SANDBOX=false` y usar credenciales productivas de Mercado Pago
- [ ] Generar un `JWT_SECRET` seguro: `openssl rand -hex 32`
- [ ] Cambiar `DDL_AUTO=none` (o `validate`) y gestionar el schema con migraciones (Flyway / Liquibase)
- [ ] Configurar `CORS_ORIGINS` con el dominio real del frontend
- [ ] Configurar `MP_NOTIFICATION_URL` con la URL pública del backend
- [ ] Configurar `MP_SUCCESS_URL`, `MP_FAILURE_URL`, `MP_PENDING_URL` con el dominio real del frontend
- [ ] Usar variables de entorno del proveedor de hosting (no commitear `.env` con valores reales)
