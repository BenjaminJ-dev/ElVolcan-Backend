# Manual de usuario — Distribuidora de Gas El Volcán

Abra `http://localhost:5173` con el backend encendido. Use cuentas, nombres, direcciones y pedidos de demostración. Las trece imágenes siguientes fueron capturadas con Firefox Playwright headless sobre la aplicación real y una H2 de demostración aislada.

## Visitante y catálogo

En **Inicio** puede ir a **Productos** para ver cilindros activos y precios. **Comprar** abre **Realizar pedido** con el producto seleccionado. Puede preparar el carrito sin cuenta, pero debe iniciar sesión como cliente para confirmar.

![Captura real M01: Inicio y navegación pública, ruta /](capturas/M01.png)
![Captura real M02: Catálogo con tarjetas y precios, ruta /productos](capturas/M02.png)

## Registro e inicio de sesión

Pulse **Registrarse**, complete nombre, usuario, contraseña y confirmación, y pulse **Crear cuenta**. El registro público crea una cuenta cliente. En **Iniciar sesión**, escriba usuario y contraseña y pulse **Ingresar**. Las cuentas internas se crean por administración o mediante la configuración inicial del backend.

![Captura real M03: Formulario de registro vacío, /registro](capturas/M03.png)
![Captura real M04: Formulario de acceso vacío, /login](capturas/M04.png)

## Carrito y compra

En **Realizar pedido**, complete nombre de entrega, teléfono de nueve dígitos y dirección. Elija cilindro y cantidad y pulse **Agregar al carrito**. El máximo es cuatro unidades por pedido. Use **+**, **−** o **Quitar** para corregirlo. Revise precio y disponibilidad antes de **Confirmar pedido**. Si cambió el catálogo, la pantalla avisa y puede bloquear la confirmación. La API vuelve a verificar precio y stock al guardar. Un pedido exitoso vacía el carrito. No se cobra en línea.

![Captura real M05: Formulario de entrega y carrito con datos ficticios, /pedido](capturas/M05.png)
![Captura real M06: Confirmación real de pedido registrado, /pedido, tras comprar en la H2 de demostración](capturas/M06.png)

## Historial y cancelación

Como cliente, abra **Mis pedidos** y pulse **Ver detalle**. Verá productos, total, estado y datos de entrega. Mientras esté **Pendiente**, puede pulsar **Cancelar ítem** o **Cancelar pedido** y confirmar el aviso. En camino o entregado ya no admite esas cancelaciones.

![Captura real M07: Historial, detalle y controles de cancelación de pedido pendiente de demostración, /mis-pedidos](capturas/M07.png)

## Operador y pedidos

En **Pedidos realizados**, consulte pedidos y detalles. Un pendiente puede cancelarse o marcarse **En camino**; luego puede marcarse **Entregado**. El operador también ve el inventario.

![Captura real M08: Panel operador y gestión de pedido pendiente con controles de avance, /operador](capturas/M08.png)

## Administrador y productos

El administrador abre **Panel de administración**. **Dashboard** muestra indicadores. En **Productos**, **Crear producto** pide identificador, nombre, descripción, precio y stock inicial. **Editar** cambia datos permitidos; el identificador no se modifica. **Desactivar** retira el producto de futuras compras y conserva el historial.

![Captura real M09: Dashboard del administrador, /admin](capturas/M09.png)
![Captura real M10: Tabla y formulario de productos, /admin → Productos](capturas/M10.png)

## Administración de usuarios

En **Usuarios**, pulse **Crear cuenta interna** y complete usuario, nombre, contraseña y rol. Puede editar el nombre, cambiar el rol en la tabla y activar o desactivar una cuenta. Cada cambio solicita confirmación. La tabla no muestra contraseñas. El backend impide desactivar al último administrador activo.

![Captura real M11: Usuarios y formulario de cuenta interna, /admin → Usuarios; ocultar datos personales](capturas/M11.png)

## Inventario e historial

En **Inventario** del panel administrador, o en el panel operador, pulse **Reponer [producto]** e indique una cantidad positiva para sumar stock físico. **Ajustar [producto]** fija el stock corregido y exige un motivo. El ajuste no puede dejar el físico por debajo de unidades comprometidas. Confirme el cambio. **Movimientos manuales recientes** muestra las últimas 20 reposiciones y ajustes, con fecha, producto, stock anterior, nuevo y motivo. Una entrega de pedido modifica stock, pero no figura en ese listado manual.

![Captura real M12: Inventario, controles de reposición/ajuste e historial de movimientos, /operador o /admin → Inventario](capturas/M12.png)

## Acceso denegado y sesión

Si entra a una ruta de otro rol, aparece **Acceso denegado**. Inicie sesión con una cuenta autorizada o vuelva a su panel. Al recargar una ruta privada puede ver **Validando sesión...**. **Cerrar sesión** elimina la sesión local y revoca el token de renovación; el carrito de la pestaña permanece.

![Captura real M13: Acceso denegado, /acceso-denegado, con cuenta de demostración](capturas/M13.png)

## Origen de las capturas

M01–M13 se obtuvieron de la interfaz local con Firefox Playwright headless, un perfil temporal y una H2 nueva de demostración. La cuenta, dirección, teléfono y pedido visibles son ficticios. La captura M06 muestra la confirmación real; M12 muestra una reposición registrada en el historial. No se accedió a sesiones personales.
