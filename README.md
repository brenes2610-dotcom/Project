# Off Road Parts 4x4

Tienda en línea de repuestos y accesorios para vehículos 4x4. El cliente busca repuestos por categoría, marca de vehículo y precio, los agrega al carrito y confirma el pedido. El administrador mantiene el catálogo, da seguimiento a los pedidos y consulta las ventas. El encargado de bodega registra las entradas y los ajustes de inventario.

Proyecto final del curso SC-403 Desarrollo de Aplicaciones Web y Patrones, Universidad Fidélitas.

## Integrantes

| GitHub | Aporte principal |
|---|---|
| brenes2610-dotcom | Base del proyecto, seguridad, catálogo, carrito y compra (HU01–HU05) |
| jurgen5715 | Historial de pedidos, gestión de repuestos y pedidos, inventario y reporte de ventas (HU06–HU10) |
| lpowan | Revisión de código, correcciones y documentación |

## Tecnologías

- Java 21 y Spring Boot 4.1.1 (Web, Data JPA, Security, Validation)
- Thymeleaf con fragmentos y `thymeleaf-extras-springsecurity6`
- Bootstrap 5.3.8 y Font Awesome por medio de WebJars
- Hibernate/JPA con MySQL 8
- Lombok
- Internacionalización con `messages.properties` y `messages_en.properties`
- OpenPDF 3.0.7 para el comprobante del pedido en PDF (funcionalidad investigada)

## Requisitos

- JDK 21 o superior
- Maven 3.9 o superior (o NetBeans con Maven)
- MySQL 8 corriendo en `localhost:3306`

## Cómo ejecutarlo

1. Crear la base de datos con el script incluido, desde cmd o Git Bash (en PowerShell el `<` no funciona). La opción `--default-character-set=utf8mb4` evita que las tildes queden dañadas:

   ```
   mysql -u root -p --default-character-set=utf8mb4 < 4x4.sql
   ```

2. Definir la contraseña de MySQL en la variable de entorno `DB_PASSWORD`. Así nadie tiene que subir su contraseña al repositorio.
   - PowerShell, solo para la terminal actual: `$env:DB_PASSWORD="tu_contraseña"`
   - Windows, permanente: `setx DB_PASSWORD "tu_contraseña"`. Después hay que cerrar y volver a abrir NetBeans o la terminal, porque solo leen la variable al iniciar.
   - No la configuren en *Properties > Actions* de NetBeans: eso la guarda en `nbactions.xml`, que se sube al repositorio.

3. Ejecutar:

   ```
   mvn spring-boot:run
   ```

4. Abrir http://localhost:8080

## Usuarios de prueba

El script `4x4.sql` crea un usuario por rol. Los clientes nuevos también se pueden registrar desde la página *Registrarse*.

| Rol | Correo | Contraseña |
|---|---|---|
| ADMIN | admin@offroad4x4.com | Admin4x4! |
| ENCARGADO | encargado@offroad4x4.com | Encargado4x4! |
| CLIENTE | cliente@offroad4x4.com | Cliente4x4! |

## Módulos y permisos

| Módulo | Ruta | Rol |
|---|---|---|
| Catálogo con filtros y detalle del repuesto | `/catalogo` | Público |
| Registro e inicio de sesión | `/registro`, `/login` | Público |
| Carrito de compras | `/carrito` | CLIENTE |
| Confirmación de compra y resumen del pedido | `/compra/confirmar` | CLIENTE |
| Historial de pedidos y cancelación de pedidos pendientes | `/pedidos/historial` | CLIENTE |
| Comprobante del pedido en PDF | `/pedidos/{id}/comprobante` | CLIENTE (solo sus pedidos) |
| Encargos de repuestos que no están en el catálogo | `/encargos` | CLIENTE |
| Panel de administración | `/admin` | ADMIN |
| Gestión de repuestos (crear, editar, activar y desactivar) | `/admin/productos` | ADMIN |
| Gestión de pedidos (filtros y cambio de estado) | `/admin/pedidos` | ADMIN |
| Reporte de ventas y repuestos más vendidos | `/admin/reportes/ventas` | ADMIN |
| Gestión de categorías (crear, editar, activar y desactivar) | `/admin/categorias` | ADMIN |
| Respuesta a encargos (cotizar o marcar como no disponible) | `/admin/encargos` | ADMIN |
| Control de inventario e historial de movimientos | `/inventario` | ADMIN, ENCARGADO |

El menú solo muestra las opciones del rol que inició sesión. Spring Security bloquea las rutas de otros roles con un error 403.

## Estructura

```
src/main/java/com/mycompany/proyecto/
├── config/       SecurityConfig (login, roles y rutas) e IdiomaConfig (cambio de idioma)
├── controller/   Controladores MVC
├── service/      Reglas de negocio y transacciones
├── repository/   Repositorios Spring Data JPA
└── domain/       Entidades JPA
src/main/resources/templates/   Vistas Thymeleaf (general/fragmentos.html tiene head, menú y footer)
src/main/resources/messages*.properties   Textos de la interfaz en español e inglés
4x4.sql                         Script para crear y poblar la base de datos
```

## Base de datos

Son 11 tablas: `rol`, `usuario`, `categoria`, `marca`, `producto`, `carrito`, `carrito_item`, `pedido`, `detalle_pedido`, `movimiento_inventario` y `encargo`.

Las transacciones del negocio quedan en `pedido` y `detalle_pedido` (cada compra), en `movimiento_inventario` (cada entrada o ajuste de stock, con el stock anterior, el nuevo y el responsable) y en `encargo` (cada solicitud de repuesto con su cotización y la decisión del cliente). Al confirmar una compra, el stock se descuenta en la base de datos solo si todavía alcanza. Así, si dos clientes compran el mismo repuesto al mismo tiempo, no se vende más de lo que hay. Si se cancela un pedido, lo haga el administrador o el cliente mientras está pendiente, las unidades vuelven al inventario, y un pedido cancelado ya no se puede cambiar de estado.

## Internacionalización

Toda la interfaz está en español y en inglés: menús, formularios, tablas, estados de pedido y mensajes de éxito y de error. El selector *ES | EN* del menú agrega `?lang=es` o `?lang=en` a la página actual, y el idioma elegido queda guardado en la sesión. Por defecto se muestra en español.

Los textos están en `src/main/resources/messages.properties` (español) y `messages_en.properties` (inglés). Las vistas los leen con `#{clave}` y los servicios devuelven claves de error en lugar de frases. Los nombres de repuestos, categorías y marcas son datos de la base y no se traducen.

## Funcionalidad investigada: comprobante en PDF

El cliente puede descargar el comprobante de cualquiera de sus pedidos desde el historial o desde el resumen de la compra. El PDF incluye los datos del pedido, el detalle de los repuestos y el total, y sale en el idioma que el cliente tiene seleccionado.

Se hizo con la librería [OpenPDF](https://github.com/LibrePDF/OpenPDF), que no se vio en el curso. La lógica está en `ComprobanteService` y la descarga en `ComprobanteController`. El controlador solo busca pedidos del usuario que inició sesión, así que cambiar el número en la URL no deja ver el comprobante de otro cliente.

## Estado del proyecto

### Avance 2

Están implementadas las historias HU01 a HU10. Cada una funciona de punta a punta, desde la vista hasta la base de datos:

- [x] Registro de clientes e inicio de sesión por rol
- [x] Catálogo con filtros por categoría, marca y rango de precio
- [x] Detalle del repuesto con disponibilidad
- [x] Carrito: agregar, cambiar cantidad y quitar, validando el stock
- [x] Confirmación de compra con dirección y método de pago
- [x] Historial de pedidos del cliente
- [x] CRUD de repuestos para el administrador
- [x] Gestión de pedidos con filtros por estado y fecha
- [x] Control de inventario con entradas, ajustes e historial
- [x] Reporte de ventas por período

### Entrega final

La entrega final abarca las historias HU11 a HU21. Van 6 de 11:

- [x] HU13 Cambio de idioma entre español e inglés
- [x] HU16 Cancelación de un pedido pendiente por parte del cliente, con confirmación y devolución del stock
- [x] HU17 Solicitud de repuesto por encargo
- [x] HU18 Respuesta a encargos con precio y tiempo de entrega, o como no disponible
- [x] HU19 Comprobante del pedido en PDF (funcionalidad investigada)
- [x] HU21 Gestión de categorías
- [ ] HU11 Búsqueda por nombre o código
- [ ] HU12 Filtro por modelo y año del vehículo
- [ ] HU14 Mi garaje
- [ ] HU15 Correo de confirmación del pedido
- [ ] HU20 Historial de movimientos con filtros y referencia
- [ ] Artículo científico en formato IEEE

Además, cancelar un pedido devuelve el stock, las fechas y los montos tienen el mismo formato en todas las vistas, y los errores dicen la causa (por ejemplo, un código de repuesto repetido).

## Flujo de trabajo en GitHub

- `main` guarda la versión estable.
- Cada funcionalidad o corrección se trabaja en su propia rama (por ejemplo `feature/inventario` o `fix/stock-concurrente`).
- Los cambios entran a `main` por medio de un pull request revisado por otro integrante.
