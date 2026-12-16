package cl.elvolcan;
import cl.elvolcan.entity.*;
import cl.elvolcan.repository.*;
import cl.elvolcan.service.*;
import cl.elvolcan.config.DatosIniciales;
import cl.elvolcan.dto.Contratos.*;
import cl.elvolcan.exception.NegocioException;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;


@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:pruebas;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000","spring.jpa.hibernate.ddl-auto=create-drop","BOOTSTRAP_ADMIN_PASSWORD=","BOOTSTRAP_OPERADOR_PASSWORD="})

@AutoConfigureMockMvc
class BackendTest {
 @org.springframework.test.context.DynamicPropertySource static void jwtSecret(org.springframework.test.context.DynamicPropertyRegistry r){r.add("app.jwt.secret",()->java.util.Base64.getEncoder().encodeToString(new java.security.SecureRandom().generateSeed(32)));}
 @Autowired MockMvc mvc; @Autowired ProductosService productos; @Autowired PedidosService pedidos; @Autowired InventarioService stock;
 @Autowired UsuarioRepository usuarios; @Autowired RefreshTokenRepository refreshRepo; @Autowired org.springframework.security.oauth2.jwt.JwtEncoder jwtEncoder; @Autowired ProductoRepository catalogo; @Autowired InventarioRepository inventarios; @Autowired MovimientoInventarioRepository movimientos; @Autowired PedidoRepository pedidoRepo; @Autowired DetallePedidoRepository detalleRepo; @Autowired PasswordEncoder encoder; @Autowired DatosIniciales semilla;
 @BeforeEach void preparar(){detalleRepo.deleteAll();pedidoRepo.deleteAll();movimientos.deleteAll();inventarios.deleteAll();catalogo.deleteAll();refreshRepo.deleteAll();usuarios.deleteAll();semilla.run();cuenta("cliente",Rol.CLIENTE);cuenta("otro",Rol.CLIENTE);cuenta("admin",Rol.ADMINISTRADOR);cuenta("operador",Rol.OPERADOR);actor("admin");}
 @AfterEach void limpiar(){SecurityContextHolder.clearContext();}
 void cuenta(String nombre,Rol rol){var u=new Usuario();u.setUsuario(nombre);u.setNombre(nombre);u.setRol(rol);u.setActivo(true);u.setPasswordHash(encoder.encode("prueba123"));usuarios.save(u);}
 String token(String usuario) throws Exception { var body=mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"usuario\":\""+usuario+"\",\"password\":\"prueba123\"}")).andReturn().getResponse().getContentAsString(); return com.jayway.jsonpath.JsonPath.read(body,"$.accessToken"); }
 void actor(String nombre){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(nombre,"",List.of()));}
 CrearPedido compra(String id,int cantidad,int precio){return new CrearPedido("Cliente","912345678","Calle 1",List.of(new Linea(id,cantidad,BigDecimal.valueOf(precio))));}
 @Test void crudPersistenteYSemillaNoSobrescribe(){assertEquals(4,catalogo.count());productos.editar("5KG",new EditarProducto("Editado","Descripcion",BigDecimal.valueOf(7000)));semilla.run();assertEquals("Editado",catalogo.findById("5KG").orElseThrow().getNombre());productos.crear(new CrearProducto("NUEVO","Cilindro","Descripcion",BigDecimal.TEN,2));assertEquals(2,inventarios.findById("NUEVO").orElseThrow().getStockFisico());productos.desactivar("NUEVO");assertFalse(catalogo.findById("NUEVO").orElseThrow().getActivo());assertEquals(4,productos.listar(false).size());}
 @Test void historialYDesactivacion(){actor("cliente");var p=pedidos.crear(compra("5KG",2,6000));actor("admin");productos.editar("5KG",new EditarProducto("Nuevo nombre","Descripcion",BigDecimal.valueOf(9000)));productos.desactivar("5KG");assertEquals("Cilindro GLP 5KG",pedidos.obtener(p.id()).items().getFirst().nombre());assertEquals(0,BigDecimal.valueOf(6000).compareTo(pedidos.obtener(p.id()).items().getFirst().precioUnitario()));actor("cliente");assertThrows(NegocioException.class,()->pedidos.crear(compra("5KG",1,9000)));}
 @Test void cancelacionParcialYTotalLiberaReservas(){actor("cliente");var p=pedidos.crear(new CrearPedido("Cliente","912345678","Calle",List.of(new Linea("5KG",1,BigDecimal.valueOf(6000)),new Linea("11KG",1,BigDecimal.valueOf(11000)))));pedidos.cancelar(p.id(),p.items().getFirst().id());assertEquals(0,stock.comprometido("5KG"));assertEquals(EstadoPedido.PENDIENTE,pedidos.obtener(p.id()).estado());pedidos.cancelar(p.id(),null);assertEquals(EstadoPedido.CANCELADO,pedidos.obtener(p.id()).estado());assertEquals(0,stock.comprometido("11KG"));assertEquals(25,inventarios.findById("5KG").orElseThrow().getStockFisico());}
 @Test void entregaDescuentaUnaVezYBloqueaCancelacion(){actor("cliente");var p=pedidos.crear(compra("5KG",2,6000));actor("operador");pedidos.avanzar(p.id(),EstadoPedido.EN_CAMINO);assertThrows(NegocioException.class,()->pedidos.cancelar(p.id(),null));pedidos.avanzar(p.id(),EstadoPedido.ENTREGADO);assertEquals(23,inventarios.findById("5KG").orElseThrow().getStockFisico());assertEquals(0,stock.comprometido("5KG"));assertThrows(NegocioException.class,()->pedidos.avanzar(p.id(),EstadoPedido.ENTREGADO));}
 @Test void rechazaPrecioCantidadDuplicadosYNoReservaParcial(){actor("cliente");assertThrows(NegocioException.class,()->pedidos.crear(compra("5KG",1,1)));assertThrows(NegocioException.class,()->pedidos.crear(compra("5KG",5,6000)));var l=new Linea("5KG",1,BigDecimal.valueOf(6000));assertThrows(NegocioException.class,()->pedidos.crear(new CrearPedido("Nombre","912345678","Calle",List.of(l,l))));actor("admin");productos.crear(new CrearProducto("SIN","Vacio","Sin stock",BigDecimal.TEN,0));actor("cliente");assertThrows(NegocioException.class,()->pedidos.crear(new CrearPedido("Nombre","912345678","Calle",List.of(l,new Linea("SIN",1,BigDecimal.TEN)))));assertEquals(0,pedidoRepo.count());assertEquals(0,stock.comprometido("5KG"));}
 @Test void propiedadYRoles(){actor("cliente");var p=pedidos.crear(compra("5KG",1,6000));assertThrows(NegocioException.class,()->productos.desactivar("5KG"));actor("otro");assertThrows(NegocioException.class,()->pedidos.cancelar(p.id(),null));assertThrows(NegocioException.class,()->pedidos.obtener(p.id()));actor("admin");assertEquals(EstadoPedido.EN_CAMINO,pedidos.avanzar(p.id(),EstadoPedido.EN_CAMINO).estado());}
 @Test void comprasSimultaneasNoSobrevenden() throws Exception {
  productos.crear(new CrearProducto("ULTIMO","Ultimo","Prueba concurrencia",BigDecimal.TEN,1));
  var inicio=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(2);
  Callable<Boolean> tarea=()->{actor("cliente");inicio.await();try{pedidos.crear(compra("ULTIMO",1,10));return true;}catch(NegocioException e){assertEquals("SIN_STOCK",e.codigo);return false;}finally{SecurityContextHolder.clearContext();}};
  try{var a=pool.submit(tarea);var b=pool.submit(tarea);inicio.countDown();assertNotEquals(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS));assertEquals(1,stock.comprometido("ULTIMO"));assertEquals(1,pedidoRepo.count());}finally{pool.shutdownNow();}
 }
 @Test void httpPublicoSwaggerYPermisos() throws Exception {
  mvc.perform(get("/api/v1/productos")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(4));
  mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andExpect(jsonPath("$.paths['/api/v1/admin/productos/{id}'].delete").exists());
  mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
  mvc.perform(get("/api/v1/admin/usuarios")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization","Bearer "+token("cliente"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization","Bearer "+token("admin"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].passwordHash").doesNotExist()).andExpect(jsonPath("$[0].password").doesNotExist());
 }
 @Test void httpCrudValidacionYRegistro() throws Exception {
  mvc.perform(post("/api/v1/admin/productos").header("Authorization","Bearer "+token("admin")).contentType("application/json").content("{\"id\":\"API\",\"nombre\":\"Cilindro\",\"descripcion\":\"Nuevo\",\"precio\":100,\"stock\":1}")).andExpect(status().isCreated());
  mvc.perform(put("/api/v1/admin/productos/API").header("Authorization","Bearer "+token("admin")).contentType("application/json").content("{\"nombre\":\"Editado\",\"descripcion\":\"Nuevo\",\"precio\":200}")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value("API"));
  mvc.perform(delete("/api/v1/admin/productos/API").header("Authorization","Bearer "+token("admin"))).andExpect(status().isNoContent());
  mvc.perform(get("/api/v1/productos/API")).andExpect(status().isNotFound());
  mvc.perform(post("/api/v1/auth/registro").contentType("application/json").content("{\"usuario\":\"nuevo\",\"nombre\":\"Nombre\",\"password\":\"clave123\"}")).andExpect(status().isCreated()).andExpect(jsonPath("$.rol").value("CLIENTE")).andExpect(jsonPath("$.password").doesNotExist());
  assertTrue(encoder.matches("clave123",usuarios.findByUsuario("nuevo").orElseThrow().getPasswordHash()));
  mvc.perform(post("/api/v1/pedidos").header("Authorization","Bearer "+token("cliente")).contentType("application/json").content("{\"nombre\":\"Nombre\",\"telefono\":\"mal\",\"direccion\":\"Calle\",\"items\":[]}")).andExpect(status().isBadRequest());
 }
 @Test void loginRenovacionRotacionLogoutYRoles() throws Exception {
  mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"usuario\":\"admin\",\"password\":\"mal\"}")).andExpect(status().isUnauthorized());
  var login=mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"usuario\":\"cliente\",\"password\":\"prueba123\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("CLIENTE")).andReturn().getResponse().getContentAsString();
  String access=com.jayway.jsonpath.JsonPath.read(login,"$.accessToken");String raw=com.jayway.jsonpath.JsonPath.read(login,"$.refreshToken");
  assertFalse(refreshRepo.findAll().getFirst().getTokenHash().equals(raw));
  assertTrue(encoder.matches("prueba123",usuarios.findByUsuario("cliente").orElseThrow().getPasswordHash()));
  mvc.perform(get("/api/v1/auth/me").header("Authorization","Bearer "+access)).andExpect(status().isOk());
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization","Bearer "+access)).andExpect(status().isForbidden());
  mvc.perform(get("/api/v1/auth/me").header("Authorization","Bearer invalido")).andExpect(status().isUnauthorized());
  var nuevo=mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{\"refreshToken\":\""+raw+"\"}")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
  mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{\"refreshToken\":\""+raw+"\"}")).andExpect(status().isUnauthorized());
  String rawNuevo=com.jayway.jsonpath.JsonPath.read(nuevo,"$.refreshToken");
  mvc.perform(post("/api/v1/auth/logout").contentType("application/json").content("{\"refreshToken\":\""+rawNuevo+"\"}")).andExpect(status().isNoContent());
  mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{\"refreshToken\":\""+rawNuevo+"\"}")).andExpect(status().isUnauthorized());
 }
 @Test void tokensExpiradosSeRechazan() throws Exception {
  var now=java.time.Instant.now();
  var claims=org.springframework.security.oauth2.jwt.JwtClaimsSet.builder().issuer("api-el-volcan").subject("cliente").issuedAt(now.minusSeconds(3600)).expiresAt(now.minusSeconds(60)).claim("roles",List.of("CLIENTE")).build();
  var header=org.springframework.security.oauth2.jwt.JwsHeader.with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
  var jwt=jwtEncoder.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(header,claims)).getTokenValue();
  mvc.perform(get("/api/v1/auth/me").header("Authorization","Bearer "+jwt)).andExpect(status().isUnauthorized());
  var login=mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"usuario\":\"cliente\",\"password\":\"prueba123\"}")).andReturn().getResponse().getContentAsString();
  String raw=com.jayway.jsonpath.JsonPath.read(login,"$.refreshToken");
  var refresh=refreshRepo.findAll().getFirst();refresh.setExpiraEn(now.minusSeconds(1));refreshRepo.save(refresh);
  mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{\"refreshToken\":\""+raw+"\"}")).andExpect(status().isUnauthorized());
  assertEquals(0,refreshRepo.count());
 }
 @Test void httpPedidoPropioCancelacionParcialYStock() throws Exception {
  var cliente="Bearer "+token("cliente");var otro="Bearer "+token("otro");
  var cuerpo="{\"nombre\":\"Cliente\",\"telefono\":\"912345678\",\"direccion\":\"Calle\",\"items\":[{\"productoId\":\"5KG\",\"cantidad\":1,\"precioEsperado\":6000},{\"productoId\":\"11KG\",\"cantidad\":1,\"precioEsperado\":11000}]}";
  var creado=mvc.perform(post("/api/v1/pedidos").header("Authorization",cliente).contentType("application/json").content(cuerpo)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
  Long id=((Number)com.jayway.jsonpath.JsonPath.read(creado,"$.id")).longValue();
  Long detalle=((Number)com.jayway.jsonpath.JsonPath.read(creado,"$.items[0].id")).longValue();
  mvc.perform(get("/api/v1/mis-pedidos").header("Authorization",cliente)).andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
  mvc.perform(get("/api/v1/pedidos/"+id).header("Authorization",otro)).andExpect(status().isForbidden());
  mvc.perform(patch("/api/v1/pedidos/"+id+"/detalles/"+detalle+"/cancelacion").header("Authorization",otro)).andExpect(status().isForbidden());
  mvc.perform(patch("/api/v1/pedidos/"+id+"/detalles/"+detalle+"/cancelacion").header("Authorization",cliente)).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].cancelado").value(true));
  assertEquals(0,stock.comprometido("5KG"));
  mvc.perform(patch("/api/v1/pedidos/"+id+"/cancelacion").header("Authorization",cliente)).andExpect(status().isOk()).andExpect(jsonPath("$.estado").value("CANCELADO"));
  assertEquals(0,stock.comprometido("11KG"));
  mvc.perform(post("/api/v1/pedidos").header("Authorization",cliente).contentType("application/json").content(cuerpo.replace("\"precioEsperado\":6000","\"precioEsperado\":1"))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PRECIO_CAMBIADO"));
 }
 @Test void administracionUsuariosValidaYNoExponeClaves() throws Exception {
  var admin="Bearer "+token("admin");
  var cliente="Bearer "+token("cliente");
  var operador="Bearer "+token("operador");
  var cuerpo="{\"usuario\":\"interno\",\"nombre\":\"Cuenta interna\",\"password\":\"segura123\",\"rol\":\"OPERADOR\"}";
  mvc.perform(post("/api/v1/admin/usuarios").header("Authorization",cliente).contentType("application/json").content(cuerpo)).andExpect(status().isForbidden());
  mvc.perform(post("/api/v1/admin/usuarios").header("Authorization",operador).contentType("application/json").content(cuerpo)).andExpect(status().isForbidden());
  var creado=mvc.perform(post("/api/v1/admin/usuarios").header("Authorization",admin).contentType("application/json").content(cuerpo))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.activo").value(true)).andExpect(jsonPath("$.passwordHash").doesNotExist()).andReturn().getResponse().getContentAsString();
  Long id=((Number)com.jayway.jsonpath.JsonPath.read(creado,"$.id")).longValue();
  assertTrue(encoder.matches("segura123",usuarios.findById(id).orElseThrow().getPasswordHash()));
  mvc.perform(post("/api/v1/admin/usuarios").header("Authorization",admin).contentType("application/json").content(cuerpo)).andExpect(status().isConflict());
  mvc.perform(post("/api/v1/admin/usuarios").header("Authorization",admin).contentType("application/json").content(cuerpo.replace("segura123","123"))).andExpect(status().isBadRequest());
  mvc.perform(get("/api/v1/admin/usuarios/"+id).header("Authorization",admin)).andExpect(status().isOk()).andExpect(jsonPath("$.passwordHash").doesNotExist());
  mvc.perform(get("/api/v1/admin/usuarios/999999").header("Authorization",admin)).andExpect(status().isNotFound());
  mvc.perform(put("/api/v1/admin/usuarios/"+id).header("Authorization",admin).contentType("application/json").content("{\"nombre\":\"Nuevo nombre\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.nombre").value("Nuevo nombre"));
 }
 @Test void sesionesVigentesPierdenPermisosYSeConservaUltimoAdmin() throws Exception {
  var admin="Bearer "+token("admin");
  var operador="Bearer "+token("operador");
  Long operadorId=usuarios.findByUsuario("operador").orElseThrow().getId();
  Long adminId=usuarios.findByUsuario("admin").orElseThrow().getId();
  mvc.perform(patch("/api/v1/admin/usuarios/"+adminId+"/actividad").header("Authorization",admin).contentType("application/json").content("{\"activo\":false}"))
   .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ULTIMO_ADMINISTRADOR"));
  mvc.perform(patch("/api/v1/admin/usuarios/"+adminId+"/rol").header("Authorization",admin).contentType("application/json").content("{\"rol\":\"CLIENTE\"}"))
   .andExpect(status().isConflict());
  mvc.perform(patch("/api/v1/admin/usuarios/"+operadorId+"/rol").header("Authorization",admin).contentType("application/json").content("{\"rol\":\"ADMINISTRADOR\"}"))
   .andExpect(status().isOk());
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization",operador)).andExpect(status().isUnauthorized());
  mvc.perform(patch("/api/v1/admin/usuarios/"+adminId+"/actividad").header("Authorization",admin).contentType("application/json").content("{\"activo\":false}"))
   .andExpect(status().isOk());
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization",admin)).andExpect(status().isUnauthorized());
  mvc.perform(post("/api/v1/auth/login").contentType("application/json").content("{\"usuario\":\"admin\",\"password\":\"prueba123\"}"))
   .andExpect(status().isUnauthorized());
 }
 @Test void administradorDegradadoNoConservaPermisosConJwtAnterior() throws Exception {
  cuenta("segundoAdmin",Rol.ADMINISTRADOR);
  var tokenAdmin="Bearer "+token("admin");
  var tokenSegundo="Bearer "+token("segundoAdmin");
  Long adminId=usuarios.findByUsuario("admin").orElseThrow().getId();
  mvc.perform(patch("/api/v1/admin/usuarios/"+adminId+"/rol").header("Authorization",tokenSegundo)
   .contentType("application/json").content("{\"rol\":\"CLIENTE\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.rol").value("CLIENTE"));
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization",tokenAdmin)).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/v1/admin/usuarios").header("Authorization",tokenSegundo)).andExpect(status().isOk());
 }
 @Test void inventarioReponeAjustaYPersisteMotivo() throws Exception {
  var admin="Bearer "+token("admin");
  var operador="Bearer "+token("operador");
  var cliente="Bearer "+token("cliente");
  mvc.perform(get("/api/v1/inventario/5KG").header("Authorization",operador))
   .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(25));
  mvc.perform(post("/api/v1/inventario/5KG/reposiciones").header("Authorization",cliente)
   .contentType("application/json").content("{\"cantidad\":2}"))
   .andExpect(status().isForbidden());
  mvc.perform(post("/api/v1/inventario/5KG/reposiciones").header("Authorization",operador)
   .contentType("application/json").content("{\"cantidad\":2}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(27));
  assertEquals(27,inventarios.findById("5KG").orElseThrow().getStockFisico());
  mvc.perform(put("/api/v1/inventario/5KG/stock-fisico").header("Authorization",admin)
   .contentType("application/json").content("{\"stockFisico\":20,\"motivo\":\"Conteo de bodega\"}"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.disponible").value(20));
  assertEquals("Conteo de bodega",movimientos.findAll().getLast().getMotivo());
  mvc.perform(get("/api/v1/inventario/movimientos").header("Authorization",operador))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].motivo").value("Conteo de bodega"))
   .andExpect(jsonPath("$[0].stockAnterior").value(27))
   .andExpect(jsonPath("$[0].stockNuevo").value(20));
  mvc.perform(get("/api/v1/inventario/movimientos").header("Authorization",cliente))
   .andExpect(status().isForbidden());
  assertEquals(20,inventarios.findById("5KG").orElseThrow().getStockFisico());
  mvc.perform(get("/api/v1/inventario/INEXISTENTE").header("Authorization",admin)).andExpect(status().isNotFound());
  mvc.perform(post("/api/v1/inventario/INEXISTENTE/reposiciones").header("Authorization",admin)
   .contentType("application/json").content("{\"cantidad\":1}"))
   .andExpect(status().isNotFound());
 }
 @Test void inventarioRechazaCantidadesInvalidasYRespetaReservas() throws Exception {
  var admin="Bearer "+token("admin");
  mvc.perform(post("/api/v1/inventario/5KG/reposiciones").header("Authorization",admin)
   .contentType("application/json").content("{\"cantidad\":-1}"))
   .andExpect(status().isBadRequest());
  mvc.perform(put("/api/v1/inventario/5KG/stock-fisico").header("Authorization",admin)
   .contentType("application/json").content("{\"stockFisico\":-1,\"motivo\":\"Conteo\"}"))
   .andExpect(status().isBadRequest());
  actor("cliente");
  var pedido=pedidos.crear(compra("5KG",2,6000));
  mvc.perform(put("/api/v1/inventario/5KG/stock-fisico").header("Authorization",admin)
   .contentType("application/json").content("{\"stockFisico\":1,\"motivo\":\"Conteo\"}"))
   .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("STOCK_COMPROMETIDO"));
  actor("admin");
  assertEquals(23,stock.obtener("5KG").disponible());
  actor("cliente");
  pedidos.cancelar(pedido.id(),null);
  actor("admin");
  assertEquals(25,stock.obtener("5KG").disponible());
 }
 @Test void filtrosPermisosYCancelacionRepetida() throws Exception {
  actor("cliente");
  var pedido=pedidos.crear(compra("5KG",1,6000));
  var cliente="Bearer "+token("cliente");
  var otro="Bearer "+token("otro");
  var admin="Bearer "+token("admin");
  mvc.perform(get("/api/v1/pedidos").header("Authorization",cliente)).andExpect(status().isForbidden());
  mvc.perform(get("/api/v1/pedidos").header("Authorization",admin).param("estado","PENDIENTE")
   .param("id",pedido.id().toString()).param("cliente","cliente"))
   .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(pedido.id()));
  mvc.perform(get("/api/v1/pedidos").header("Authorization",admin).param("cliente","otro"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/api/v1/mis-pedidos").header("Authorization",otro)).andExpect(status().isOk())
   .andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/api/v1/pedidos/999999").header("Authorization",admin)).andExpect(status().isNotFound());
  mvc.perform(get("/api/v1/pedidos").header("Authorization",admin).param("estado","INVALIDO"))
   .andExpect(status().isBadRequest());
  mvc.perform(patch("/api/v1/pedidos/"+pedido.id()+"/detalles/"+pedido.items().getFirst().id()+"/cancelacion")
   .header("Authorization",cliente)).andExpect(status().isOk());
  mvc.perform(patch("/api/v1/pedidos/"+pedido.id()+"/detalles/"+pedido.items().getFirst().id()+"/cancelacion")
   .header("Authorization",cliente)).andExpect(status().isConflict());
  assertEquals(0,stock.comprometido("5KG"));
  assertEquals(25,inventarios.findById("5KG").orElseThrow().getStockFisico());
  assertEquals(EstadoPedido.CANCELADO,pedidoRepo.findById(pedido.id()).orElseThrow().getEstado());
 }
 @Test
 void openApiDocumentaRutasSeguridadYFiltros() throws Exception {
  var documento = mvc.perform(get("/v3/api-docs"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
      .andExpect(jsonPath("$.security").doesNotExist())
      .andExpect(jsonPath("$.paths['/api/v1/productos'].get.security").doesNotExist())
      .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").doesNotExist())
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post.security[0].bearerAuth").exists())
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].get.parameters.length()").value(3))
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post.responses['201']").exists())
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post.responses['201'].content['application/json'].schema").exists())
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post.responses['409'].content['application/problem+json'].schema").exists())
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post.responses['401'].content").doesNotExist())
      .andExpect(jsonPath("$.paths['/api/v1/auth/logout'].post.responses['204'].content").doesNotExist())
      .andExpect(jsonPath("$.paths['/api/v1/pedidos'].post.requestBody.content['application/json'].schema").exists())
      .andExpect(jsonPath("$.paths['/api/v1/inventario/{id}/stock-fisico'].put.responses['409']").exists())
      .andExpect(jsonPath("$.paths['/api/v1/admin/usuarios/{id}/rol'].patch.summary").value("Cambiar rol"))
      .andExpect(jsonPath("$.components.schemas.CrearPedido.properties.items").exists())
      .andReturn().getResponse().getContentAsString();

  Map<String, Map<String, Map<String, Object>>> rutas =
      com.jayway.jsonpath.JsonPath.read(documento, "$.paths");
  int operaciones = 0;
  for (var metodos : rutas.values()) {
   for (var operacion : metodos.values()) {
    assertTrue(operacion.containsKey("summary"));
    assertTrue(operacion.containsKey("responses"));
    operaciones++;
   }
  }
  assertEquals(30, operaciones);
  mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
 }
}

