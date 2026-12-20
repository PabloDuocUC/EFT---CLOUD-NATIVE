# Plataforma de Venta de Entradas – CDY2204 EFT

Venta de entradas a eventos con microservicios Spring Boot, autenticación con Microsoft Entra (Azure AD), API Gateway de AWS, colas RabbitMQ, Oracle Database y almacenamiento en S3. Despliegue automático en EC2 con GitHub Actions.

## Arquitectura

```
Frontend (MSAL) ──► API Gateway (JWT Authorizer) ──► ms-bff :8081 ──► RabbitMQ (cola 1 / cola 2)
                              │                          │
                              └──► ms-eventos :8080 ◄────┘
                                        │
                                  Oracle + S3
```

| Componente | Descripción |
|---|---|
| `ms-eventos` | Eventos, registro de compras, tickets, Oracle y S3 |
| `ms-bff` | Backend for Frontend: arma el resumen de compra y orquesta las colas |
| `frontend` | Página web con inicio de sesión de Microsoft (MSAL) |
| `db` | Scripts de Oracle (tablas y datos iniciales) |
| `.github/workflows` | Pipeline CI/CD: pruebas y despliegue en EC2 |

## Flujo de compra

1. El cliente elige un evento y la cantidad.
2. `ms-bff` consulta el evento a `ms-eventos`, calcula el total, devuelve el resumen y **produce** el mensaje en `compras.cola1`.
3. `POST /api/cola/consumir` **consume** la cola 1 y registra cada compra en Oracle. El comprobante se guarda en S3 (`compras/evento-{id}/compra-{id}.txt`).
4. Si la compra falla, el mensaje queda en `compras.cola2.errores` (Dead Letter Queue).

## Endpoints

| Servicio | Método y ruta | Rol |
|---|---|---|
| ms-eventos | GET /api/eventos | admin, cliente |
| ms-eventos | GET /api/eventos/{id} | admin, cliente |
| ms-eventos | POST /api/eventos | admin |
| ms-eventos | GET /api/compras/historial | admin |
| ms-eventos | POST /api/compras/registro (uso interno del BFF) | admin |
| ms-eventos | POST /api/tickets, POST /api/tickets/{id}/s3, PUT y DELETE /api/tickets/{id} | admin |
| ms-eventos | GET /api/tickets/usuario/{usuario}/descarga, GET /api/tickets/evento/{eventoId}/descarga | admin, cliente |
| ms-eventos | GET /api/eventos/{eventoId}/estadisticas | admin |
| ms-bff | POST /api/compras (produce en cola 1) | admin, cliente |
| ms-bff | POST /api/cola/consumir (consume cola 1) | admin |
| ms-bff | GET /api/cola/estado | admin |

## Ejecución

Backend en la EC2 (Oracle, RabbitMQ y microservicios):

```bash
cp .env.example .env   # completar valores
bash deploy.sh
```

Frontend en local (http://localhost:5173):

```bash
cd frontend
docker build -t frontend-entradas .
docker run -d -p 5173:80 frontend-entradas
```

## Pipeline CI/CD

En cada push a `main` se ejecutan las pruebas de ambos microservicios y, si pasan, se despliega en la EC2 por SSH (`deploy.sh`).

Secrets del repositorio: `EC2_HOST` (IP pública de la EC2) y `EC2_SSH_KEY` (contenido de `labsuser.pem`).

## Pruebas

Colección Postman en `postman/`. Completar `token_admin` y `token_cliente`.
