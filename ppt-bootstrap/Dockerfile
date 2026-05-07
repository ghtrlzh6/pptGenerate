# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17-alpine AS builder

WORKDIR /app
COPY pom.xml ./
COPY ppt-common/pom.xml ppt-common/
COPY ppt-domain/pom.xml ppt-domain/
COPY ppt-application/pom.xml ppt-application/
COPY ppt-api/pom.xml ppt-api/
COPY ppt-infrastructure/pom.xml ppt-infrastructure/
COPY ppt-infrastructure/llm-adapter/pom.xml ppt-infrastructure/llm-adapter/
COPY ppt-infrastructure/rag-adapter/pom.xml ppt-infrastructure/rag-adapter/
COPY ppt-infrastructure/search-adapter/pom.xml ppt-infrastructure/search-adapter/
COPY ppt-infrastructure/persistence-adapter/pom.xml ppt-infrastructure/persistence-adapter/
COPY ppt-infrastructure/cache-adapter/pom.xml ppt-infrastructure/cache-adapter/
COPY ppt-infrastructure/ppt-generator-adapter/pom.xml ppt-infrastructure/ppt-generator-adapter/
COPY ppt-evaluation/pom.xml ppt-evaluation/
COPY ppt-bootstrap/pom.xml ppt-bootstrap/

# 预下载依赖（利用 Docker layer cache）
RUN mvn dependency:go-offline -q

# 复制源代码并构建
COPY . .
RUN mvn package -DskipTests -q

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app
COPY --from=builder /app/ppt-bootstrap/target/ppt-bootstrap-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
