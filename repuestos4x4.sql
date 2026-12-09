-- Off Road Parts 4x4: script completo de la base de datos.
-- Se ejecuta de una sola vez: borra la base si existe y la crea de nuevo con sus datos.
DROP DATABASE IF EXISTS repuestos4x4;

CREATE DATABASE repuestos4x4
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE repuestos4x4;

-- HU-01: Roles y usuarios
CREATE TABLE rol (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(30) NOT NULL UNIQUE
);

CREATE TABLE usuario (
    id        BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre    VARCHAR(80)  NOT NULL,
    correo    VARCHAR(120) NOT NULL UNIQUE,
    password  VARCHAR(100) NOT NULL,
    telefono  VARCHAR(20),
    activo    BOOLEAN NOT NULL DEFAULT TRUE,
    rol_id    BIGINT NOT NULL,
    FOREIGN KEY (rol_id) REFERENCES rol(id)
);

-- HU-02 y HU-03: Catálogo
CREATE TABLE categoria (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(60) NOT NULL UNIQUE,
    activa  BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE marca (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre  VARCHAR(60) NOT NULL UNIQUE
);

CREATE TABLE producto (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo         VARCHAR(40)  NOT NULL UNIQUE,
    nombre         VARCHAR(120) NOT NULL,
    descripcion    VARCHAR(500),
    precio         DECIMAL(10,2) NOT NULL,
    stock          INT NOT NULL DEFAULT 0,
    imagen_url     VARCHAR(255),
    compatibilidad VARCHAR(255),
    activo         BOOLEAN NOT NULL DEFAULT TRUE,
    categoria_id   BIGINT NOT NULL,
    marca_id       BIGINT NOT NULL,
    FOREIGN KEY (categoria_id) REFERENCES categoria(id),
    FOREIGN KEY (marca_id) REFERENCES marca(id)
);

-- HU-04: Carrito
CREATE TABLE carrito (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id  BIGINT NOT NULL UNIQUE,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id)
);

CREATE TABLE carrito_item (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    carrito_id   BIGINT NOT NULL,
    producto_id  BIGINT NOT NULL,
    cantidad     INT NOT NULL,
    FOREIGN KEY (carrito_id) REFERENCES carrito(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
);

-- HU-05: Pedidos (tabla transaccional)
CREATE TABLE pedido (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id        BIGINT NOT NULL,
    fecha             DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado            VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    direccion_entrega VARCHAR(255) NOT NULL,
    metodo_pago       VARCHAR(30) NOT NULL,
    total             DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id)
);

CREATE TABLE detalle_pedido (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    pedido_id        BIGINT NOT NULL,
    producto_id      BIGINT NOT NULL,
    cantidad         INT NOT NULL,
    precio_unitario  DECIMAL(10,2) NOT NULL,
    FOREIGN KEY (pedido_id) REFERENCES pedido(id),
    FOREIGN KEY (producto_id) REFERENCES producto(id)
);

-- Inventario: entradas y ajustes de stock (tabla transaccional)
CREATE TABLE movimiento_inventario (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    producto_id     BIGINT NOT NULL,
    usuario_id      BIGINT NOT NULL,
    tipo            VARCHAR(20) NOT NULL,
    cantidad        INT NOT NULL,
    stock_anterior  INT NOT NULL,
    stock_nuevo     INT NOT NULL,
    fecha           DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (producto_id) REFERENCES producto(id),
    FOREIGN KEY (usuario_id) REFERENCES usuario(id)
);

-- HU-17 y HU-18: encargos de repuestos que no están en el catálogo
CREATE TABLE encargo (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    usuario_id       BIGINT NOT NULL,
    marca_id         BIGINT NOT NULL,
    modelo           VARCHAR(60) NOT NULL,
    anio             INT NOT NULL,
    descripcion      TEXT NOT NULL,
    estado           VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',
    precio           DECIMAL(10,2),
    dias_entrega     INT,
    nota             VARCHAR(255),
    fecha            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta  DATETIME,
    FOREIGN KEY (usuario_id) REFERENCES usuario(id),
    FOREIGN KEY (marca_id) REFERENCES marca(id)
);

-- Datos iniciales
INSERT INTO rol (nombre) VALUES ('ADMIN'), ('CLIENTE'), ('ENCARGADO');

-- Usuarios de prueba (contraseñas en BCrypt; en texto plano están en el README)
INSERT INTO usuario (nombre, correo, password, telefono, rol_id) VALUES
  ('Administrador Off Road', 'admin@offroad4x4.com',
   '$2a$10$98Z2xjI811NKnknwKvUPzeDbPRRURa0oTcyHn7f7mBTlkrAHCUY4K', '8888-0001',
   (SELECT id FROM rol WHERE nombre = 'ADMIN')),
  ('Encargado de Bodega', 'encargado@offroad4x4.com',
   '$2a$10$9ORsAPU7b.1MQdf6.t4XCuaTm.SmHB0c1ArQoUN6p0vkKj9oJjyxC', '8888-0002',
   (SELECT id FROM rol WHERE nombre = 'ENCARGADO')),
  ('Cliente de Prueba', 'cliente@offroad4x4.com',
   '$2a$10$3RQtQGipoVRUR76vdVhPwuf9a6eVko5dMtCCwOukBT6SyHRsUopw2', '8888-0003',
   (SELECT id FROM rol WHERE nombre = 'CLIENTE'));

INSERT INTO categoria (nombre) VALUES
  ('Luces LED'), ('Winches y accesorios'), ('Suspensión'),
  ('Accesorios exteriores'), ('Transmisión');

INSERT INTO marca (nombre) VALUES
  ('Toyota'), ('Jeep'), ('Nissan'), ('Mitsubishi'), ('Universal');

INSERT INTO producto
  (codigo, nombre, descripcion, precio, stock, imagen_url, compatibilidad, categoria_id, marca_id)
VALUES
  ('LED-001', 'Barra LED 22"', 'Barra de luz LED doble hilera', 45000.00, 15, '/img/led-001.webp', 'Universal', 1, 5),
  ('WIN-001', 'Winch 9500 lb', 'Winch eléctrico con control remoto', 185000.00, 5, '/img/win-001.webp', 'Toyota Hilux 2005-2020', 2, 1),
  ('SUS-001', 'Kit de suspensión 2"', 'Lift kit con amortiguadores', 220000.00, 0, '/img/sus-001.webp', 'Jeep Wrangler JK 2007-2018', 3, 2);
