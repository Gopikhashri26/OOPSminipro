# Hospital Patient Module (No Maven)

This is a minimal patient management module for a hospital management system using only Java servlets and static HTML. It tracks patients in memory and supports create, list, update, and delete operations.

## Project layout

```
New folder (2)/
├─ index.html
└─ WEB-INF/
   ├─ web.xml
   └─ src/com/example/hospital/
      ├─ model/Patient.java
      ├─ repository/PatientRepository.java
      └─ servlet/PatientServlet.java
```

Compile the sources into `WEB-INF/classes` using only the JDK and run the standalone HTTP server. No Maven, no external container required.

## Quick start (Windows PowerShell)

1. Make sure Java 11+ is installed (`java -version`).
2. From the project root (`New folder (2)`), compile the classes into `WEB-INF\classes`:
   ```powershell
   javac -d WEB-INF\classes `
         WEB-INF\src\com\example\hospital\model\Patient.java `
         WEB-INF\src\com\example\hospital\repository\PatientRepository.java `
         WEB-INF\src\com\example\hospital\app\PatientApplication.java
   ```
3. Run the embedded HTTP server:
   ```powershell
   java -cp WEB-INF\classes com.example.hospital.app.PatientApplication
   ```
4. Open your browser at:
   ```
   http://localhost:8080/
   ```
5. Stop the server with `Ctrl+C` in the terminal.

### Change the port
Run `java -cp WEB-INF\classes com.example.hospital.app.PatientApplication 9090` to listen on port 9090 instead of 8080.

## Notes

- Patient records live in memory; restarting the app clears them.
- Replace `PatientRepository` with your own storage layer to persist data.
- The app serves HTML directly via the built-in JDK `HttpServer`, keeping dependencies to plain Java + HTML.

