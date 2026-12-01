# ms-espacios

Microservicio de **Espacios** de EventoITCH (puerto 8085). Registra, edita, da de baja (borrado lógico con
`estatus`) y reactiva los espacios del instituto (auditorios, aulas, laboratorios, canchas), con su capacidad,
tipo, estado (DISPONIBLE / MANTENIMIENTO) y foto.

**Tipos de espacio** (30 nov 2026): CRUD pequeño en `/api/v1/tipos-espacio` (listar, ver, crear, editar y dar
de baja; los cambios solo los hace un ADMINISTRADOR). Antes los tipos eran fijos (aula, auditorio, cancha,
laboratorio) y no se podía registrar, por ejemplo, una explanada. Al arrancar, el servicio registra esos 4 tipos
si la tabla está vacía y quita la regla vieja de la base que solo aceptaba esos 4. El espacio sigue guardando el
tipo como texto (`AULA`, `EXPLANADA`...), así que ms-eventos y la agenda no cambian.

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
| `PORT` | En Azure: `80` (App Service manda el trafico a ese puerto) |

## Desplegado en Azure App Service (JAR, Azure for Students)

Direccion: https://ms-espacios-esgyhkfhe4gba6am.westus-01.azurewebsites.net
(grupo `eventoitch`, Web App `ms-espacios`, plan `ASP-eventoitch-aba1` F1 gratis, Linux, Java SE 25, region West US).

1. Compilar el JAR: `.\mvnw clean package -DskipTests` → `target/ms-espacios-0.0.1-SNAPSHOT.jar`.
2. En el portal: *App Services › Crear › Aplicacion web*. Publicar: **Codigo**; pila: **Java 25** + **Java SE (Embedded Web Server)**;
   sistema: **Linux**; plan **Gratis F1**.
   - Azure for Students solo permite 5 regiones (westus, westus2, northcentralus, chilecentral, brazilsouth)
     y en westus2 y northcentralus la cuota de F1 es 0. Se uso **West US**.
   - Si despues de crearla `az webapp config show ... --query linuxFxVersion` sale vacio, poner el runtime:
     `az webapp config set -g eventoitch -n ms-espacios --linux-fx-version '"JAVA|25-java25"'`
3. *Configuracion › Variables de entorno › Edicion avanzada*: las variables de arriba (incluida `PORT=80`).
4. Subir el JAR (Azure lo guarda como `/home/site/wwwroot/app.jar`):
   `az webapp deploy -g eventoitch -n ms-espacios --src-path target\ms-espacios-0.0.1-SNAPSHOT.jar --type jar`
   En F1 el comando puede quedarse esperando; el resultado real se ve con `az webapp log deployment list -g eventoitch -n ms-espacios` (status 4 = correcto).
5. Fotos: subir los archivos de `IMAGENES_RUTA` local (`C:/Image/fotos_espacios`) a `/home/imagenes/fotos_espacios`
   con la API de archivos de App Service (`https://<app>.scm.<region>.azurewebsites.net/api/vfs/imagenes/fotos_espacios/<archivo>`, PUT con el token de `az account get-access-token`).
6. Revisar `https://SU-DIRECCION.azurewebsites.net/actuator/health` y que aparezca en UP en el Eureka de David: https://eventoitch-eureka.onrender.com.

### Despues de subir una version nueva: reiniciar

Al subir un JAR nuevo (paso 4), Azure enciende la version nueva **antes** de apagar la vieja. Al apagarse, la
vieja le avisa a Eureka que esta DOWN con el mismo nombre de instancia que la nueva, y Eureka se queda con
ese DOWN aunque el servicio si responda. Se nota asi:

- En Eureka, `MS-ESPACIOS` aparece **DOWN**.
- `/actuator/health` responde **503** con `"description":"Remote status from Eureka server","status":"DOWN"`.
- ms-eventos deja de encontrar a ms-espacios (Eureka solo entrega servicios en UP), asi que los eventos salen
  sin el nombre del lugar.

Solucion: cuando termine el despliegue, reiniciar la Web App (ya sin la version vieja, se registra limpia en UP):

```
az webapp restart -g eventoitch -n ms-espacios
```

En 1 o 2 minutos `MS-ESPACIOS` vuelve a UP en Eureka y `/actuator/health` responde 200
(paso comprobado el 30 nov 2026, despues de subir los tipos de espacio).

Notas del plan F1: no permite la *Comprobacion de estado* (Health check) del portal ni *Always On*;
se apaga sin uso y tiene 60 minutos de CPU al dia. En Azure la carpeta `/home` no se borra al reiniciar,
por eso las fotos van en `/home/imagenes`.
