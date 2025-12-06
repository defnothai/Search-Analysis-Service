# ========== BUILD STAGE ==========
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /app

# Copy source code
COPY . .

# Build ứng dụng (bỏ qua test)
RUN ./mvnw clean package -DskipTests

# ========== RUN STAGE ==========
FROM eclipse-temurin:21-jre
WORKDIR /app

# Copy file JAR đã build
COPY --from=builder /app/target/*.jar app.jar

# Mở port
EXPOSE 8080

# Chạy ứng dụng
ENTRYPOINT ["java", "-jar", "app.jar"]
