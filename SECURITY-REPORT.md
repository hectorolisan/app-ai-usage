# Security report — app-ai-usage — 2026-12-07

Scope: desktop app (JVM, reads local agent files, Ktor LAN server), Android client, Claude OAuth token handling,
CI/release workflows. No web frontend, database, user accounts, payments, uploads or chatbot.

## Resumen

Críticos: 0 · Altos: 0 · Medios: 2 · Bajos: 7 · Arreglados: 5 · Pendientes: 3

## Hallazgos

| # | Severidad | Área | Hallazgo | Ubicación | Estado | Arreglo / acción |
|---|-----------|------|----------|-----------|--------|------------------|
| 1 | Medio | Secretos | Al renovar el token de Claude, `.credentials.json` se reescribía con los permisos por defecto (`644` en macOS/Linux): access y refresh token legibles por otros usuarios locales | `desktop/LimitsReader.kt` (`saveClaudeOAuth`) | Arreglado | El temporal se crea `rw-------` antes de escribir y se mueve de forma atómica; test `savedCredentialsAreOwnerOnly` (corre en Linux en CI) |
| 2 | Medio | Transporte | La sincronización va por HTTP en claro: en la misma Wi-Fi se puede capturar el código de emparejamiento y leer el dashboard (proyectos, títulos de sesión, uso) | `SyncServer.kt`, `MainActivity.kt` (`usesCleartextTraffic`) | Arreglado | `SyncKeys`: el código no viaja; PBKDF2 (100k) deriva el `Bearer` y una clave AES-GCM; el dashboard va cifrado y autenticado. Tests `SyncKeysTest`, `servesDashboardOnlyWithToken` |
| 3 | Bajo | Auth | Sin límite de intentos del código de emparejamiento (código de 64 bits, fuerza bruta inviable, pero sin freno ni registro) | `SyncServer.kt` | Arreglado | `AuthThrottle`: 10 fallos/min por IP → 429 durante 1 min; cada rechazo se registra con la IP (sin el código) |
| 4 | Bajo | Exposición | El servidor escucha en todas las interfaces y en cualquier red, también en Wi-Fi públicas | `SyncServer.kt` (`0.0.0.0`) | Pendiente | Opción para desactivar la sincronización o limitarla a redes privadas |
| 5 | Bajo | Auth | El código de emparejamiento no se puede regenerar desde el escritorio; «Desvincular» solo lo borra del móvil | `Main.kt`, `Pairing.kt` | Arreglado | «Regenerar código» (con confirmación) crea un token nuevo; el servidor lo lee en cada petición y el móvil vuelve a la pantalla de emparejar con 401 |
| 6 | Bajo | Distribución | La APK de la release es debug: `debuggable`, extraíble con `adb run-as` y firmada con una clave distinta en cada build de CI (las actualizaciones no instalan encima) | `release.yml`, `androidApp` | Pendiente | Keystore de release como secret de GitHub y firma `release` en CI |
| 7 | Bajo | Secretos | La renovación del token rota el refresh token compartido con el CLI `claude`; si ambos renuevan a la vez, uno queda inválido y hay que repetir `/login`. Endpoints no documentados (`/api/oauth/usage`, `platform.claude.com/v1/oauth/token`) | `LimitsReader.kt` | Aceptado | Solo se renueva a < 5 min de caducar o con 401; se escribe el token nuevo para que el CLI lo use |
| 8 | Bajo | Dependencias | Sin escáner automático de vulnerabilidades en Gradle | `gradle/libs.versions.toml` | Pendiente | Añadir OSV-Scanner o OWASP dependency-check al CI (preguntar antes de instalar) |
| 9 | Bajo | Secretos | Los mensajes de excepción al renovar el token iban tal cual a `AgentLimits.error` (servido por la LAN): podían citar fragmentos de `.credentials.json` o rutas locales | `LimitsReader.kt` | Arreglado | Texto fijo «No se pudo actualizar los límites»; solo el tipo de excepción al log local. Test `errorNeverQuotesCredentials` |

## Acciones para el usuario

- No hay claves que rotar: no se encontró ningún secreto en el árbol ni en el historial de Git.
- Decidir si se implementa TLS para la sincronización (#2), la opción de desactivar el servidor (#4) y la firma de release de la APK (#6, requiere crear un keystore y guardarlo como secret).
- No se recomienda rotar el código automáticamente: desvincularía el móvil en cada rotación; se usa «Regenerar código» cuando haga falta.
- Los cambios de firewall de Windows documentados en el README abren el puerto 47821 solo en redes privadas.

## Verificación

- Historial de Git: `git log --all --full-history` sobre `*.env*`, `*credentials*`, claves y keystores, y grep en `git log -p` de patrones de claves (Anthropic, GitHub, AWS, Google, Slack, claves privadas, `accessToken`/`refreshToken`). Sin resultados. `gitleaks`/`trufflehog` no están instalados.
- Auditoría `/security-audit` (perfil quick, solo código): 0 confirmados; los 2 `needs_validation` (#2 y #9) quedan arreglados.
- Servidor LAN contra la app local (`192.168.1.189:47821`):
  - Sin `Authorization` y con código incorrecto → `401`, sin stack traces ni cabecera `Server`.
  - Preflight CORS desde `https://evil.example` → `405`, sin cabeceras `Access-Control-*`.
  - Ruta desconocida / traversal → `404`.
  - 10 códigos incorrectos → `429` desde esa IP incluso con el código correcto; desde otra dirección → `200`; 10 líneas «rejected code» en el log.
- Comparación del código en tiempo constante (`isAuthorized`) y token de 64 bits con `SecureRandom` (`newToken`), cubiertos por tests.
- Permisos de `.credentials.json` tras guardar: test en CI (Linux).
- No se probó la captura de tráfico en la Wi-Fi (#2): se deduce del uso de HTTP en claro.

## N/A

- 7–14 (sesiones web, contraseñas, cookies, CSRF, OTP, recuperación, bots): no hay cuentas de usuario; el único secreto es el código de emparejamiento.
- 15–22 (admin, IDOR, RLS, mass assignment, precios, webhooks, condiciones de carrera): no hay roles, recursos por usuario, base de datos ni pagos.
- 23–25 (cifrado en reposo, base de datos, inyección SQL/NoSQL): no hay base de datos; los datos son los ficheros locales de los agentes.
- 27 (XSS): la UI es Compose y pinta texto plano, no HTML.
- 28 (uploads), 29 (IA/chatbot): no existen.
- 30–32 (HTTPS, security headers, CORS de una web): no hay web; el transporte LAN está en #2 y CORS se verificó arriba.
- 36–37 (backups): la app no guarda datos propios aparte del código de emparejamiento.
- 39–40 (logs centralizados, alertas): app local de escritorio; los rechazos se registran en stderr.
- Puntos que pasan sin hallazgo: secretos fuera del cliente (1), `.env*` en `.gitignore` (2), sin archivos sensibles servidos (5), errores genéricos al cliente (6), validación de entrada (26: JSON tipado con kotlinx.serialization), `allowBackup="false"` en Android, CI con `permissions` mínimos y acciones fijadas por SHA.
