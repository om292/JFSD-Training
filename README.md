# FSD Training Exercises

The two supplied management projects have been updated to use MongoDB instead of in-memory collections:

- `JFSD-TrainingMain/management` — User Management API (`users` collection).
- `employeemanagement` — Employee Management API (`employees` collection).

Both projects also use a MongoDB `database_sequences` collection to generate persistent numeric IDs. OOPs is not included because it has already been completed separately.

## Minimum setup

1. Create a free MongoDB Atlas cluster: https://www.mongodb.com/products/platform/atlas-database
2. Create a database user and allow your current IP address in Network Access.
3. Copy the Java driver connection string. Replace its password placeholder and include the database name as shown below. Do not put the real URI in any source file or commit it to GitHub.
4. Open a terminal in the project you want to run and use the matching PowerShell commands.

### User Management (port 8080)

```powershell
cd JFSD-TrainingMain\management
$env:MONGODB_URI="mongodb+srv://USERNAME:PASSWORD@CLUSTER.mongodb.net/user_management?retryWrites=true&w=majority"
.\mvnw.cmd spring-boot:run
```

### Employee Management (port 8080)

```powershell
cd employeemanagement
$env:MONGODB_URI="mongodb+srv://USERNAME:PASSWORD@CLUSTER.mongodb.net/employee_management?retryWrites=true&w=majority"
.\mvnw.cmd spring-boot:run
```

Replace `USERNAME`, `PASSWORD`, and `CLUSTER` with your Atlas values. Run one project at a time, or change the second project's port with `--server.port=8081` if you want both running simultaneously. The included Maven Wrapper scripts download Maven on first use, so an internet connection is required. These wrapper scripts are self-bootstrapping and do not require a separate `maven-wrapper.jar`. User Management targets Java 17; Employee Management targets Java 21.

## API endpoints

### User Management
- `POST /api/users/register`
- `GET /api/users`
- `GET /api/users/{id}`
- `PUT /api/users/{id}`
- `DELETE /api/users/{id}`

### Employee Management
- `POST /api/employees`
- `GET /api/employees`
- `GET /api/employees/{id}`
- `PUT /api/employees/{id}`
- `DELETE /api/employees/{id}`
- `GET /api/employees/department/{department}`
- `GET /api/employees/type/{type}`

## Scope

This ZIP contains the two MongoDB-backed management projects only. OOPs and Approval Workflow are separate assignments and have not been changed or added.
