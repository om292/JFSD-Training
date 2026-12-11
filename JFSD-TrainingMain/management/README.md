# User Management API (MongoDB)

## Requirements
- JDK 17 or later
- MongoDB Atlas database (or a local MongoDB server)

## Configure
Set the `MONGODB_URI` environment variable to your MongoDB connection string. Do not commit credentials. The Spring Boot 4 configuration reads this variable through `spring.mongodb.uri`.

PowerShell:
```powershell
$env:MONGODB_URI="mongodb+srv://<username>:<password>@<cluster>/user_management?retryWrites=true&w=majority"
```

## Run (Windows)
```powershell
.\mvnw.cmd spring-boot:run
```
The API runs at `http://localhost:8080`. Swagger UI, if enabled by the existing OpenAPI configuration, is available at `/swagger-ui.html`.

## Endpoints
- `POST /api/users/register`
- `GET /api/users`
- `GET /api/users/{id}`
- `PUT /api/users/{id}`
- `DELETE /api/users/{id}`

Users are stored in the MongoDB `users` collection. Numeric IDs are generated persistently using the `database_sequences` collection. Passwords are stored as hashes and are not returned by the API.
