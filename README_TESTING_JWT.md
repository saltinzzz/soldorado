# Pruebas JWT - El Sol Dorado

## Usuarios de prueba

```json
{
  "username": "admin",
  "password": "admin123"
}
```

```json
{
  "username": "empleado",
  "password": "empleado123"
}
```

```json
{
  "username": "cliente",
  "password": "cliente123"
}
```

## Login

POST `http://localhost:8080/auth/login`

Headers:

```text
Content-Type: application/json
```

Body:

```json
{
  "username": "admin",
  "password": "admin123"
}
```

Luego copiar el token y usarlo así:

```text
Authorization: Bearer <token>
```

## Reglas aplicadas

### Reservas

- CLIENTE: crea reservas y ve solo las suyas.
- EMPLEADO: ve todas las reservas, no crea reservas.
- ADMIN: crea, ve, actualiza y elimina reservas.

### Pedidos

- CLIENTE: crea pedidos y ve solo los suyos.
- EMPLEADO: crea pedidos, ve todos, actualiza estado y elimina.
- ADMIN: crea pedidos, ve todos, actualiza estado y elimina.

### Mesas

- Público: ve solo `/mesas/disponibles`.
- CLIENTE: no administra mesas.
- EMPLEADO: ve mesas y cambia disponibilidad.
- ADMIN: crea, ve, actualiza y elimina mesas.

## Ejemplo reserva cliente

POST `http://localhost:8080/reservas`

```json
{
  "nombreCliente": "cualquier valor, el backend lo reemplaza por el usuario autenticado si es CLIENTE",
  "telefono": "987654321",
  "fecha": "2026-07-05",
  "hora": "20:00:00",
  "cantidadPersonas": 4,
  "observacion": "Mesa cerca a la ventana"
}
```

## Ejemplo pedido cliente

POST `http://localhost:8080/pedidos`

```json
{
  "nombreCliente": "cualquier valor, el backend lo reemplaza por el usuario autenticado si es CLIENTE",
  "telefono": "987654321",
  "direccion": "Av. Perú 123",
  "referencia": "Casa azul",
  "detalles": [
    {
      "idPlato": 1,
      "cantidad": 2
    }
  ]
}
```

## Respuestas de error mejoradas

Los errores ahora devuelven JSON con:

```json
{
  "timestamp": "...",
  "status": 403,
  "error": "Forbidden",
  "message": "No tienes permisos para esta acción...",
  "solution": "Usa un usuario con el rol requerido..."
}
```

## Corrección aplicada: reservas con mesa y duplicados

Para crear reserva usa POST /reservas con el mismo JSON que ya venías usando:

```json
{
  "nombreCliente": "Juan",
  "telefono": "987654321",
  "fecha": "2026-07-05",
  "hora": "20:00:00",
  "cantidadPersonas": 4,
  "observacion": "Mesa cerca a la ventana"
}
```

El sistema ahora:

- Asigna automáticamente una mesa disponible con capacidad suficiente.
- Evita duplicar una reserva activa del mismo cliente, teléfono, fecha y hora.
- Evita asignar una mesa que ya tenga reserva activa en la misma fecha y hora.
- Responde con un mensaje y una solución cuando no hay mesa disponible o cuando se intenta duplicar una reserva.

Si deseas forzar una mesa específica, puedes enviar opcionalmente:

```json
"mesa": { "id": 2 }
```

Ejemplo:

```json
{
  "nombreCliente": "Juan",
  "telefono": "987654321",
  "fecha": "2026-07-05",
  "hora": "20:00:00",
  "cantidadPersonas": 4,
  "observacion": "Mesa cerca a la ventana",
  "mesa": { "id": 2 }
}
```
