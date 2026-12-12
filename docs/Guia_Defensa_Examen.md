# Guía breve de defensa individual

Cada estudiante puede realizar el mismo recorrido con cuentas de demostración y explicar qué archivo implementa cada paso.

| Tema | Qué mostrar y explicar | Archivos reales para abrir |
| --- | --- | --- |
| Backend y modelo de datos | Entidades, relaciones y persistencia H2; stock físico y comprometido. | `backend/src/main/java/cl/elvolcan/entity/Usuario.java`, `Pedido.java`, `DetallePedido.java`, `Inventario.java`, `MovimientoInventario.java`; `backend/src/main/resources/application.properties` |
| REST y CRUD | Catálogo público, alta/edición/desactivación lógica de productos, cuentas internas y estados de pedido. Mostrar Swagger. | `backend/src/main/java/cl/elvolcan/controller/ProductosController.java`, `UsuariosController.java`, `PedidosController.java`, `InventarioController.java`; `backend/src/main/java/cl/elvolcan/service/ProductosService.java` |
| Integración con Axios | Una pantalla llama a un adaptador, que usa el cliente HTTP y recibe DTO de la API. | `src/pages/PaginaPedido.jsx`, `src/services/pedidosApi.js`, `src/services/clienteApi.js` |
| JWT y roles | Login, Bearer, refresh, roles y validación en backend. | `backend/src/main/java/cl/elvolcan/service/AuthService.java`, `security/TokenService.java`, `config/SeguridadConfig.java` |
| Gestión de sesiones | Persistencia local, comprobación al recargar y renovación al recibir 401. | `src/services/usuariosServicio.js`, `src/context/SesionContext.jsx`, `src/services/clienteApi.js` |
| Restricciones de acceso | Abrir /mis-pedidos, /operador y /admin con roles distintos; explicar que la API también autoriza. | `src/App.jsx`, `src/components/RutaProtegida.jsx`, `src/pages/PaginaAccesoDenegado.jsx`, `backend/src/main/java/cl/elvolcan/security/ActorActual.java` |

Antes de demostrar, iniciar ambos proyectos con las instrucciones de sus README y usar únicamente datos ficticios. Evitar mostrar contraseñas o tokens en pantalla.

