# Employee Management API (MongoDB)

## Requirements
- JDK 21 or later
- MongoDB Atlas database (or a local MongoDB server)

## Configure
Set the `MONGODB_URI` environment variable to your MongoDB connection string. Do not commit credentials. The Spring Boot 4 configuration reads this variable through `spring.mongodb.uri`.

PowerShell:
```powershell
$env:MONGODB_URI="mongodb+srv://<username>:<password>@<cluster>/employee_management?retryWrites=true&w=majority"
```

## Run (Windows)
```powershell
.\mvnw.cmd spring-boot:run
```
The API runs at `http://localhost:8080`.

## Endpoints
- `POST /api/employees`
- `GET /api/employees`
- `GET /api/employees/{id}`
- `PUT /api/employees/{id}`
- `DELETE /api/employees/{id}`
- `GET /api/employees/department/{department}`
- `GET /api/employees/type/{type}`

Employees are stored in the MongoDB `employees` collection. Numeric IDs are generated persistently using the `database_sequences` collection.

## API documentation
After starting the application, open Swagger UI at `http://localhost:8080/swagger-ui/index.html`.
