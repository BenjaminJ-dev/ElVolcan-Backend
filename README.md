# Backend — Distribuidora de Gas El Volcán

API REST con Java 21, Spring Boot 4.1, Spring Security, JPA, H2 y Swagger/OpenAPI. Este directorio es un proyecto Maven independiente con `pom.xml`, `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` y `src/`.

Repositorio: <https://github.com/BenjaminJ-dev/ElVolcan-Backend>.

## Inicio local

Se requiere JDK 21. El primer uso del Maven Wrapper descarga Maven y dependencias.

### Desde IntelliJ IDEA

1. Abra la carpeta del backend como proyecto Maven y espere a que termine la importación.
2. Verifique que el SDK del proyecto sea un JDK 21 (*File → Project Structure → Project*).
3. Antes de iniciar en un equipo nuevo, o si se borró `data/`, abra *Run → Edit Configurations*, seleccione `ElVolcanApplication`, pulse *Modify options*, active *Environment variables* y escriba, en una sola línea:

   ```
   BOOTSTRAP_ADMIN_PASSWORD=<clave-admin>;BOOTSTRAP_OPERADOR_PASSWORD=<clave-operador>
   ```

   Deje desmarcada la opción *Store as project file*, para que las claves queden solo en el equipo y no en el repositorio.
4. Ejecute `ElVolcanApplication` con **Run**. El backend está listo cuando la consola muestra `Started ElVolcanApplication`.

### Desde la terminal

Desde esta raíz, en PowerShell:

```powershell
$env:JAVA_HOME='C:/ruta/a/jdk-21'
$env:BOOTSTRAP_ADMIN_PASSWORD='<clave-admin>'
$env:BOOTSTRAP_OPERADOR_PASSWORD='<clave-operador>'
./mvnw.cmd spring-boot:run
```

### Variables de entorno

- `JWT_SECRET` es opcional. Si no se define, el backend genera una clave aleatoria de firma en cada arranque; por eso cada reinicio invalida los access token emitidos antes, y los refresh token, que están en la base, permiten renovar la sesión. Para conservar los access token entre reinicios, o en un despliegue real, defina una clave propia de al menos 32 bytes, por ejemplo con `python -c "import secrets; print(secrets.token_urlsafe(48))"`, y asígnela solo en su entorno.
- `BOOTSTRAP_ADMIN_PASSWORD` y `BOOTSTRAP_OPERADOR_PASSWORD` son opcionales. `DatosIniciales` crea `admin` y `operador` si no existen y su variable está definida; cada clave necesita al menos seis caracteres. Si la cuenta ya existe, el arranque no cambia su contraseña, rol ni estado, por lo que después de la primera ejecución no hace falta volver a definirlas. Una cuenta administradora también puede crear cuentas internas desde Usuarios.
- Los valores `<clave-admin>` y `<clave-operador>` son marcadores: no escriba claves reales en el repositorio ni en este documento.

## Base y persistencia

H2 usa por defecto `jdbc:h2:file:./data/elvolcan;LOCK_TIMEOUT=10000;WRITE_DELAY=0`. Inicie desde esta raíz para conservar la ubicación. `DB_URL`, `DB_USER` y `DB_PASSWORD` permiten cambiar la conexión; por defecto se usa `sa` sin contraseña. JPA utiliza `ddl-auto=update` para evaluación local. Se agregan cuatro productos de demostración solo si faltan; no se crean clientes ni pedidos. No inicie dos procesos sobre el mismo archivo H2.

## API y permisos

Base: `http://127.0.0.1:8080/api/v1`. Swagger UI: `http://localhost:8080/swagger-ui/index.html`; OpenAPI JSON: `http://localhost:8080/v3/api-docs`.

| Endpoints bajo /api/v1 | Permiso |
| --- | --- |
| GET /productos y /productos/{id}; POST /auth/registro, /auth/login, /auth/refresh, /auth/logout | Público |
| GET /auth/me | Autenticado |
| POST /pedidos; GET /mis-pedidos | Cliente |
| GET /pedidos, /inventario, /inventario/{id}, /inventario/movimientos; POST /inventario/{id}/reposiciones; PUT /inventario/{id}/stock-fisico | Operador o administrador |
| GET /pedidos/{id} | Propietario, operador o administrador |
| PATCH /pedidos/{id}/estado | Operador o administrador |
| PATCH /pedidos/{id}/cancelacion y /pedidos/{id}/detalles/{detalleId}/cancelacion | Propietario, operador o administrador; solo pendiente |
| GET/POST /admin/usuarios; GET/PUT /admin/usuarios/{id}; PATCH /admin/usuarios/{id}/rol y /actividad | Administrador |
| GET/POST /admin/productos; PUT/DELETE /admin/productos/{id}; GET /admin/indicadores | Administrador |

El registro público crea solo clientes. Un pedido reserva stock disponible; la entrega descuenta stock físico. Reponer suma unidades; ajustar fija el total sin bajar del comprometido. Ambas operaciones registran movimientos. Desactivar un producto conserva su historial.

## Capas y seguridad

`src/main/java/cl/elvolcan/` contiene `controller/` (HTTP y Swagger), `dto/` (contratos), `service/` (reglas y transacciones), `repository/` (JPA), `entity/` (modelo), `security/` y `config/`. `src/test/` contiene pruebas.

El access JWT HS256 dura 15 minutos. El refresh dura siete días, se almacena como hash, se rota al renovar y se revoca al salir. No hay sesión HTTP persistente. Un access emitido puede seguir válido hasta vencer.

## Pruebas y cuidado de datos

```powershell
./mvnw.cmd verify
python verificar_persistencia.py
```

`BackendTest` usa su propia clave JWT y no crea cuentas iniciales, por lo que no depende de las variables de entorno del equipo. La segunda prueba requiere Python y el JAR generado; usa H2 temporal. No publique secretos, tokens, bases H2 con datos personales, `data/`, logs ni `target/`.

Documentos del examen: [manual de usuario](docs/Manual_Usuario.md), [integración](docs/Documento_Integracion.md) y [guía de defensa](docs/Guia_Defensa_Examen.md).
