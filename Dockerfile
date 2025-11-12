FROM eclipse-temurin:17-jdk

WORKDIR /app

COPY WEB-INF/src ./WEB-INF/src

RUN mkdir -p WEB-INF/classes && \
    javac -d WEB-INF/classes \
          WEB-INF/src/com/example/hospital/model/Patient.java \
          WEB-INF/src/com/example/hospital/repository/PatientRepository.java \
          WEB-INF/src/com/example/hospital/app/PatientApplication.java

EXPOSE 8080

CMD ["java", "-cp", "WEB-INF/classes", "com.example.hospital.app.PatientApplication"]

