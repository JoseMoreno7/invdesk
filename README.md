# InvDesk (Swing + SQL Server)

Inventario de escritorio con módulos de Compras, Ventas, Transferencias, Ajustes, Canjes, Stock y Kardex.

## Requisitos
- Java 17+ (JRE/JDK)
- SQL Server 2019+ (o compatible)
- Maven Wrapper incluido (`mvnw`)

## Configuración
1. Crear BD ejecutando `InvSysDB.sql` (opcional: `InvSysDB_test.sql`).
2. Copiar `src/main/resources/application-example.properties` a `application.properties`
   y editar:
