package com.example.hospital.servlet;

import com.example.hospital.model.Patient;
import com.example.hospital.repository.PatientRepository;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import java.util.UUID;

public class PatientServlet extends HttpServlet {

    private final PatientRepository repository = new PatientRepository();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        if ("form".equals(action)) {
            renderForm(request, response);
        } else if ("delete".equals(action)) {
            deletePatient(request, response);
        } else {
            renderList(response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String id = valueOrEmpty(request.getParameter("id"));
        Patient patient = id.isEmpty()
                ? new Patient(UUID.randomUUID().toString())
                : repository.findById(id);

        if (patient == null) {
            patient = new Patient(UUID.randomUUID().toString());
        }

        patient.setFullName(valueOrEmpty(request.getParameter("fullName")));
        patient.setGender(valueOrEmpty(request.getParameter("gender")));
        patient.setDateOfBirth(valueOrEmpty(request.getParameter("dateOfBirth")));
        patient.setContactNumber(valueOrEmpty(request.getParameter("contactNumber")));
        patient.setAddress(valueOrEmpty(request.getParameter("address")));
        patient.setMedicalHistory(valueOrEmpty(request.getParameter("medicalHistory")));

        repository.save(patient);
        response.sendRedirect(request.getContextPath() + "/patients");
    }

    private void renderList(HttpServletResponse response) throws IOException {
        List<Patient> patients = repository.findAll();
        response.setContentType("text/html;charset=UTF-8");

        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<meta charset=\"UTF-8\"/>");
            out.println("<title>Patient List</title>");
            out.println("<style>");
            out.println("body { font-family: Arial, sans-serif; margin: 2rem; }");
            out.println("table { border-collapse: collapse; width: 100%; }");
            out.println("th, td { border: 1px solid #ccc; padding: 0.5rem; text-align: left; }");
            out.println("th { background-color: #f5f5f5; }");
            out.println("a.button { display: inline-block; padding: 0.4rem 0.6rem; background: #1976d2; color: #fff; text-decoration: none; border-radius: 4px; }");
            out.println("a.button.delete { background: #d32f2f; }");
            out.println("</style>");
            out.println("</head>");
            out.println("<body>");
            out.println("<h1>Hospital Patient Module</h1>");
            out.println("<p><a class=\"button\" href=\"patients?action=form\">Register Patient</a></p>");
            if (patients.isEmpty()) {
                out.println("<p>No patients recorded yet.</p>");
            } else {
                out.println("<table>");
                out.println("<thead>");
                out.println("<tr>");
                out.println("<th>Full Name</th>");
                out.println("<th>Gender</th>");
                out.println("<th>Date of Birth</th>");
                out.println("<th>Contact</th>");
                out.println("<th>Actions</th>");
                out.println("</tr>");
                out.println("</thead>");
                out.println("<tbody>");
                for (Patient patient : patients) {
                    out.println("<tr>");
                    out.printf("<td>%s</td>%n", escape(patient.getFullName()));
                    out.printf("<td>%s</td>%n", escape(patient.getGender()));
                    out.printf("<td>%s</td>%n", escape(patient.getDateOfBirth()));
                    out.printf("<td>%s</td>%n", escape(patient.getContactNumber()));
                    out.printf(
                            "<td><a class=\"button\" href=\"patients?action=form&id=%s\">Edit</a> "
                                    + "<a class=\"button delete\" href=\"patients?action=delete&id=%s\" "
                                    + "onclick=\"return confirm('Delete this patient?');\">Delete</a></td>%n",
                            escape(patient.getId()),
                            escape(patient.getId())
                    );
                    out.println("</tr>");
                }
                out.println("</tbody>");
                out.println("</table>");
            }
            out.println("</body>");
            out.println("</html>");
        }
    }

    private void renderForm(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        String id = request.getParameter("id");
        Patient patient = id == null ? null : repository.findById(id);
        boolean editing = patient != null;

        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html>");
            out.println("<head>");
            out.println("<meta charset=\"UTF-8\"/>");
            out.printf("<title>%s Patient</title>%n", editing ? "Edit" : "Register");
            out.println("<style>");
            out.println("body { font-family: Arial, sans-serif; margin: 2rem; max-width: 720px; }");
            out.println("label { display: block; margin-bottom: 0.6rem; }");
            out.println("input[type=text], input[type=date], textarea, select { width: 100%; padding: 0.4rem; }");
            out.println("button { padding: 0.5rem 1rem; background: #1976d2; color: #fff; border: none; border-radius: 4px; cursor: pointer; }");
            out.println("a { color: #1976d2; }");
            out.println("</style>");
            out.println("</head>");
            out.println("<body>");
            out.printf("<h1>%s Patient</h1>%n", editing ? "Edit" : "Register");
            out.println("<form method=\"post\" action=\"patients\">");
            if (editing) {
                out.printf("<input type=\"hidden\" name=\"id\" value=\"%s\"/>%n", escape(patient.getId()));
            }
            out.printf("<label>Full Name:<br/><input type=\"text\" name=\"fullName\" value=\"%s\" required/></label>%n",
                    editing ? escape(patient.getFullName()) : "");
            out.println("<label>Gender:<br/><select name=\"gender\">");
            renderOption(out, "Male", editing ? patient.getGender() : null);
            renderOption(out, "Female", editing ? patient.getGender() : null);
            renderOption(out, "Other", editing ? patient.getGender() : null);
            out.println("</select></label>");
            out.printf("<label>Date of Birth:<br/><input type=\"date\" name=\"dateOfBirth\" value=\"%s\" required/></label>%n",
                    editing ? escape(patient.getDateOfBirth()) : "");
            out.printf("<label>Contact Number:<br/><input type=\"text\" name=\"contactNumber\" value=\"%s\" required/></label>%n",
                    editing ? escape(patient.getContactNumber()) : "");
            out.printf("<label>Address:<br/><textarea name=\"address\" rows=\"3\">%s</textarea></label>%n",
                    editing ? escape(patient.getAddress()) : "");
            out.printf("<label>Medical History:<br/><textarea name=\"medicalHistory\" rows=\"4\">%s</textarea></label>%n",
                    editing ? escape(patient.getMedicalHistory()) : "");
            out.println("<button type=\"submit\">Save</button>");
            out.println("</form>");
            out.println("<p><a href=\"patients\">Back to list</a></p>");
            out.println("</body>");
            out.println("</html>");
        }
    }

    private void deletePatient(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String id = request.getParameter("id");
        if (id != null && !id.isEmpty()) {
            repository.delete(id);
        }
        response.sendRedirect(request.getContextPath() + "/patients");
    }

    private void renderOption(PrintWriter out, String option, String selectedValue) {
        boolean selected = option.equalsIgnoreCase(valueOrEmpty(selectedValue));
        out.printf("<option value=\"%s\"%s>%s</option>%n",
                escape(option),
                selected ? " selected" : "",
                escape(option));
    }

    private String escape(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private String valueOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}

