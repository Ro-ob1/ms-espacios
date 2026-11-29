# ms-espacios

Microservicio de **Espacios** de EventoITCH (puerto 8085). Registra, edita, da de baja (borrado lógico con
`estatus`) y reactiva los espacios del instituto (auditorios, aulas, laboratorios, canchas), con su capacidad,
tipo, estado (DISPONIBLE / MANTENIMIENTO) y foto.

Spring Boot 4.1 · Java 25 · PostgreSQL · Eureka · Spring Security con JWT.
**Despliegue: JAR nativo** (`java -jar`, sin Docker).

## Correrlo en esta compu

1. Crear la base `espacios_db` en PostgreSQL.
2. Copiar `local.properties.example` como `local.properties` y poner la contraseña de PostgreSQL y el `JWT_SECRET`
   (pedirlo a David por privado). Ese archivo **no se sube** a GitHub.
3. Las fotos se guardan en `C:/Image` (o en la carpeta de `IMAGENES_RUTA`).
4. Correr `MsEspaciosApplication` desde STS, o en la terminal: `.\mvnw spring-boot:run`.
5. Revisar `http://localhost:8085/actuator/health` → `{"status":"UP"}`.

## Variables de entorno (nube)

| Variable | Qué poner |
|---|---|
| `DB_URL` | `jdbc:postgresql://HOST/espacios_db?sslmode=require` (la de la base en la nube) |
| `DB_USERNAME`, `DB_PASSWORD` | Usuario y contraseña de esa base |
| `DB_POOL` | `3` |
| `JWT_SECRET` | La misma de ms-autenticacion (David) |
| `IMAGENES_RUTA` | Carpeta que no se borre al reiniciar (en Azure: `/home/imagenes`) |
| `EUREKA_ENABLED` | `true` |
| `EUREKA_URL` | `https://eventoitch-eureka.onrender.com/eureka` |
| `EUREKA_PREFER_IP` | `false` |
| `EUREKA_HOSTNAME` | Dirección pública de este servicio, sin `https://` |
| `EUREKA_HTTP` / `EUREKA_HTTPS` | `false` / `true` |
| `CORS_ORIGENES` | `https://eventoitch-front.vercel.app,http://localhost:5173` |
| `SHOW_SQL` | `false` |
| `PORT` | Lo pone el proveedor |

## Desplegar en Azure App Service (JAR, Azure for Students)

1. Compilar el JAR: `.\mvnw clean package -DskipTests` → `target/ms-espacios-0.0.1-SNAPSHOT.jar`.
2. En el portal: *App Services › Create › Web App*. Publicar: **Code**; pila: **Java (Java SE)**;
   sistema: Linux; plan **Free F1**. Si dice que no hay cuota, probar otra región.
3. *Deployment Center*: subir el JAR (o conectar este repositorio de GitHub).
4. *Configuration › Application settings*: las variables de arriba. Azure da el puerto en `PORT`.
5. *Health check*: `/actuator/health`.
6. Revisar `https://SU-DIRECCION.azurewebsites.net/actuator/health` y que aparezca en UP en el Eureka de David: https://eventoitch-eureka.onrender.com.

En Azure la carpeta `/home` no se borra al reiniciar, por eso las fotos van en `/home/imagenes`.
