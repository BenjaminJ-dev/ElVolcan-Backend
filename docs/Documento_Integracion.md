# Documento de integración — Distribuidora de Gas El Volcán

## Arquitectura

El navegador renderiza React 19. Las páginas llaman a servicios de `src/services/`; `clienteApi.js` usa Axios para comunicarse con la API REST `/api/v1` de Spring Boot 4.1. Los controladores reciben DTO de `Contratos.java`, los servicios aplican reglas y los repositorios JPA persisten entidades en H2. Flujo: **React → Axios → API REST → Spring Boot → JPA → H2**. `VITE_API_URL` cambia la base del cliente; por defecto es `http://localhost:8080/api/v1`.

## Modelo de datos

| Entidad | Relación y propósito |
| --- | --- |
| `Usuario` | Rol CLIENTE, OPERADOR o ADMINISTRADOR, estado y hash BCrypt. Tiene pedidos y refresh tokens. |
| `Producto` | Identificador comercial, nombre, descripción, precio, activo y versión. Tiene un inventario; aparece en detalles de pedidos. |
| `Inventario` | Uno a uno con producto; stock físico y versión. |
| `Pedido` | Pertenece a un usuario; guarda entrega, estado y fecha. Tiene varios detalles. |
| `DetallePedido` | Pertenece a pedido y producto; guarda cantidad, nombre y precio históricos y cancelación. |
| `MovimientoInventario` | Pertenece a producto; registra fecha, stock anterior/nuevo y motivo de reposición o ajuste manual. |
| `RefreshToken` | Pertenece a usuario; almacena hash SHA-256 y vencimiento. |

`entity/`, `repository/`, `service/` y `controller/` separan persistencia, reglas y HTTP. `DatosIniciales` agrega cuatro productos cuando faltan y crea cuentas internas solo si se proporcionan claves bootstrap y las cuentas no existen. H2 utiliza archivo `./data/elvolcan` desde la raíz backend y JPA `ddl-auto=update`.

## Pedidos e inventario

`PaginaPedido.jsx` y `useCarrito.js` sincronizan el carrito con `/productos`. Al confirmar, `pedidosApi.js` envía datos de entrega y líneas. `PedidosService.crear` toma el cliente del JWT, valida productos, precio esperado, máximo de cuatro unidades y stock disponible dentro de una transacción. **Disponible = físico − comprometido**; comprometido corresponde a detalles activos de pedidos pendientes o en camino. Crear reserva sin descontar físico; cancelar un pendiente libera la reserva; entregar descuenta físico una vez. El operador o administrador avanza `PENDIENTE → EN_CAMINO → ENTREGADO`.

`InventarioService` permite reponer una cantidad positiva o fijar stock físico con motivo. El ajuste no puede bajar del comprometido. Ambas acciones guardan `MovimientoInventario`; `GET /inventario/movimientos` devuelve los últimos 20 movimientos manuales. `GestionInventario.jsx` muestra esas acciones y el historial a operador y administrador. Desactivar un producto es lógico y no borra detalles históricos.

## JWT, sesiones y acceso

`AuthService` comprueba BCrypt y emite access JWT HS256 de 15 minutos y refresh de siete días. `TokenService` guarda solo el hash del refresh; renovar lo rota y cerrar sesión lo revoca. El servidor es HTTP sin estado. Un access ya emitido puede seguir válido hasta vencer. `SeguridadConfig` y `ActorActual` validan rol, usuario activo y propiedad; el registro público crea solo CLIENTE.

En React, `usuariosServicio.js` guarda tokens en `localStorage`. `SesionContext.jsx` consulta `/auth/me` al recargar. `clienteApi.js` agrega Bearer y comparte un intento de refresh cuando hay 401; si falla, borra sesión. `RutaProtegida.jsx` y `App.jsx` restringen pantallas por rol y muestran `PaginaAccesoDenegado.jsx` cuando corresponde. La autorización efectiva reside en el backend. El carrito de la pestaña está en `sessionStorage`.

## Endpoints y Swagger

Swagger expone **30 operaciones** verificadas en `/v3/api-docs`. Todos los endpoints de negocio están bajo `/api/v1`:

| Grupo | Operaciones principales | Acceso |
| --- | --- | --- |
| Catálogo | GET /productos, /productos/{id} | Público |
| Auth | POST /auth/registro, /login, /refresh, /logout; GET /auth/me | Público salvo /me |
| Pedidos | POST /pedidos; GET /mis-pedidos, /pedidos, /pedidos/{id}; PATCH /pedidos/{id}/estado, /cancelacion y /detalles/{detalleId}/cancelacion | Cliente para crear/historial; operador o administrador para lista/estado; propietario o personal autorizado para detalle/cancelación |
| Inventario | GET /inventario, /inventario/{id}, /inventario/movimientos; POST /inventario/{id}/reposiciones; PUT /inventario/{id}/stock-fisico | Operador o administrador |
| Administración | CRUD lógico de /admin/productos; GET/POST /admin/usuarios, GET/PUT /admin/usuarios/{id}, PATCH /admin/usuarios/{id}/rol y /actividad; GET /admin/indicadores | Administrador |

Swagger UI: `http://localhost:8080/swagger-ui/index.html`; contrato: `http://localhost:8080/v3/api-docs`. Use un access token en **Authorize → bearerAuth** para probar rutas protegidas.

## Pruebas y límites

En esta validación de los ZIP extraídos se ejecutaron `./mvnw.cmd verify` con Java 21 y H2 en memoria (**19/19, BUILD SUCCESS**), `npm ci`, `npm test` (**63 aprobadas, 2 omitidas**) y `npm run build` (**correcto**). Las dos pruebas frontend omitidas son las que requieren API real. La verificación anterior comunicó **2/2 integraciones reales contra H2 aislada**; no se repitieron en esta fase. Las pruebas de backend se ejecutan con `./mvnw.cmd verify`; las de frontend con `npm test` y el build con `npm run build`. `backend/verificar_persistencia.py` prueba un JAR con H2 temporal. Las integraciones reales del frontend requieren `RUN_REAL_API=1`, un backend activo y entorno aislado; no son parte de la ejecución ordinaria de `npm test`. Los resultados de `verify`, `npm ci`, `npm test` y `npm run build` sí corresponden a los paquetes extraídos en esta fase.

Límites: no hay pagos, paginación ni clave de idempotencia para crear pedidos. H2 en archivo y `ddl-auto=update` son adecuados para evaluación local; un despliegue necesitaría migraciones y HTTPS. Los tokens en `localStorage` exigen proteger la aplicación frente a scripts maliciosos. El manual incorpora 13 capturas reales de Firefox Playwright sobre una H2 de demostración aislada.
