# Stage 1 : build the Jar
FROM eclipse-temurin:27-jdk As build
WORKDIR /app
COPY . .
RUN sh mvnw clean package -DskipTests


# Stage 2 : run it
FROM eclipse-temurin:27-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
