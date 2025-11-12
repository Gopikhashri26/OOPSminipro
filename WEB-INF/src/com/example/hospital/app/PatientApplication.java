package com.example.hospital.app;

import com.example.hospital.model.Patient;
import com.example.hospital.repository.PatientRepository;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class PatientApplication {

    private static final PatientRepository repository = new PatientRepository();

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? parsePort(args[0]) : 8080;
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", exchange -> {
            if ("GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                respondHtml(exchange, 200, homePage());
            } else {
                sendMethodNotAllowed(exchange);
            }
        });

        server.createContext("/patients", exchange -> {
            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                respondHtml(exchange, 200, patientsListPage());
            } else {
                sendMethodNotAllowed(exchange);
            }
        });

        server.createContext("/patients/form", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            Map<String, String> queryParams = parseQuery(exchange.getRequestURI());
            String id = queryParams.get("id");
            Patient patient = id == null ? null : repository.findById(id);
            respondHtml(exchange, 200, patientFormPage(patient));
        });

        server.createContext("/patients/save", exchange -> {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }

            Map<String, String> form = parseForm(exchange);
            String id = trimToNull(form.get("id"));
            Patient patient = id == null ? new Patient(UUID.randomUUID().toString()) : repository.findById(id);
            if (patient == null) {
                patient = new Patient(UUID.randomUUID().toString());
            }

            patient.setFullName(trimToEmpty(form.get("fullName")));
            patient.setGender(trimToEmpty(form.get("gender")));
            patient.setDateOfBirth(trimToEmpty(form.get("dateOfBirth")));
            patient.setContactNumber(trimToEmpty(form.get("contactNumber")));
            patient.setAddress(trimToEmpty(form.get("address")));
            patient.setMedicalHistory(trimToEmpty(form.get("medicalHistory")));

            repository.save(patient);
            redirect(exchange, "/patients");
        });

        server.createContext("/patients/delete", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendMethodNotAllowed(exchange);
                return;
            }
            Map<String, String> queryParams = parseQuery(exchange.getRequestURI());
            String id = queryParams.get("id");
            if (id != null) {
                repository.delete(id);
            }
            redirect(exchange, "/patients");
        });

        server.setExecutor(null);
        server.start();

        System.out.printf("Patient module running at http://localhost:%d/%n", port);
    }

    private static int parsePort(String value) {
        try {
            int port = Integer.parseInt(value);
            return port > 0 && port <= 65535 ? port : 8080;
        } catch (NumberFormatException ex) {
            return 8080;
        }
    }

    private static Map<String, String> parseQuery(URI uri) {
        String query = uri.getRawQuery();
        return query == null ? new LinkedHashMap<>() : decodeParams(query);
    }

    private static Map<String, String> parseForm(HttpExchange exchange) throws IOException {
        try (InputStream input = exchange.getRequestBody()) {
            String body = new String(input.readAllBytes(), StandardCharsets.UTF_8);
            return decodeParams(body);
        }
    }

    private static Map<String, String> decodeParams(String raw) {
        Map<String, String> result = new LinkedHashMap<>();
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        String[] pairs = raw.split("&");
        for (String pair : pairs) {
            String[] parts = pair.split("=", 2);
            String key = urlDecode(parts[0]);
            String value = parts.length > 1 ? urlDecode(parts[1]) : "";
            result.put(key, value);
        }
        return result;
    }

    private static String urlDecode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private static void respondHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] response = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.sendResponseHeaders(status, response.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(response);
        }
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().set("Location", location);
        exchange.sendResponseHeaders(303, -1);
        exchange.close();
    }

    private static void sendMethodNotAllowed(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(405, -1);
        exchange.close();
    }

    private static String homePage() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Hospital Patient Module</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 2rem; }
                        a.button { display: inline-block; padding: 0.6rem 1rem; background: #1976d2; color: #fff; text-decoration: none; border-radius: 4px; }
                    </style>
                </head>
                <body>
                    <h1>Hospital Patient Module</h1>
                    <p>Manage patient records without any external dependencies.</p>
                    <p><a class="button" href="/patients">View Patients</a></p>
                </body>
                </html>
                """;
    }

    private static String patientsListPage() {
        List<Patient> patients = repository.findAll();
        String rows = patients.stream()
                .map(patient -> String.format("""
                        <tr>
                            <td>%s</td>
                            <td>%s</td>
                            <td>%s</td>
                            <td>%s</td>
                            <td>
                                <a href="/patients/form?id=%s">Edit</a> |
                                <a href="/patients/delete?id=%s" onclick="return confirm('Delete this patient?');">Delete</a>
                            </td>
                        </tr>
                        """,
                        escape(patient.getFullName()),
                        escape(patient.getGender()),
                        escape(patient.getDateOfBirth()),
                        escape(patient.getContactNumber()),
                        escape(patient.getId()),
                        escape(patient.getId())))
                .collect(Collectors.joining());

        if (rows.isEmpty()) {
            rows = """
                    <tr>
                        <td colspan="5" style="text-align: center;">No patients recorded yet.</td>
                    </tr>
                    """;
        }

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>Patient List</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 2rem; }
                        table { border-collapse: collapse; width: 100%; }
                        th, td { border: 1px solid #ccc; padding: 0.5rem; text-align: left; }
                        th { background-color: #f5f5f5; }
                        a.button { display: inline-block; padding: 0.4rem 0.6rem; background: #1976d2; color: #fff; text-decoration: none; border-radius: 4px; }
                    </style>
                </head>
                <body>
                    <h1>Patients</h1>
                    <p><a class="button" href="/patients/form">Register Patient</a></p>
                    <table>
                        <thead>
                            <tr>
                                <th>Full Name</th>
                                <th>Gender</th>
                                <th>Date of Birth</th>
                                <th>Contact</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                """ + rows + """
                        </tbody>
                    </table>
                    <p><a href="/">Back to Home</a></p>
                </body>
                </html>
                """;
    }

    private static String patientFormPage(Patient patient) {
        boolean editing = patient != null;
        String idField = editing
                ? "<input type=\"hidden\" name=\"id\" value=\"" + escape(patient.getId()) + "\"/>"
                : "";

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <title>%s Patient</title>
                    <style>
                        body { font-family: Arial, sans-serif; margin: 2rem; max-width: 720px; }
                        label { display: block; margin-bottom: 0.8rem; }
                        input[type=text], input[type=date], textarea, select { width: 100%%; padding: 0.5rem; }
                        button { padding: 0.6rem 1.2rem; background: #1976d2; color: #fff; border: none; border-radius: 4px; cursor: pointer; }
                        a { color: #1976d2; }
                    </style>
                </head>
                <body>
                    <h1>%s Patient</h1>
                    <form method="post" action="/patients/save">
                        %s
                        <label>Full Name:<br/>
                            <input type="text" name="fullName" value="%s" required/>
                        </label>
                        <label>Gender:<br/>
                            <select name="gender">
                                %s
                            </select>
                        </label>
                        <label>Date of Birth:<br/>
                            <input type="date" name="dateOfBirth" value="%s" required/>
                        </label>
                        <label>Contact Number:<br/>
                            <input type="text" name="contactNumber" value="%s" required/>
                        </label>
                        <label>Address:<br/>
                            <textarea name="address" rows="3">%s</textarea>
                        </label>
                        <label>Medical History:<br/>
                            <textarea name="medicalHistory" rows="4">%s</textarea>
                        </label>
                        <button type="submit">Save</button>
                    </form>
                    <p><a href="/patients">Back to list</a></p>
                </body>
                </html>
                """.formatted(
                editing ? "Edit" : "Register",
                editing ? "Edit" : "Register",
                idField,
                editing ? escape(patient.getFullName()) : "",
                genderOptions(editing ? patient.getGender() : null),
                editing ? escape(patient.getDateOfBirth()) : "",
                editing ? escape(patient.getContactNumber()) : "",
                editing ? escape(patient.getAddress()) : "",
                editing ? escape(patient.getMedicalHistory()) : ""
        );
    }

    private static String genderOptions(String selected) {
        return """
                <option value="Male"%s>Male</option>
                <option value="Female"%s>Female</option>
                <option value="Other"%s>Other</option>
                """.formatted(
                isSelected(selected, "Male"),
                isSelected(selected, "Female"),
                isSelected(selected, "Other")
        );
    }

    private static String isSelected(String current, String expected) {
        return expected.equalsIgnoreCase(trimToEmpty(current)) ? " selected" : "";
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
        }

    private static String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}

