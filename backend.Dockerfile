# ---------- 构建阶段：容器内用 JDK17 + Maven 编译源码 ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# 限制 Maven 堆，避免在小内存服务器上 OOM（配合宿主 swap）
ENV MAVEN_OPTS="-Xmx400m"
COPY pom.xml .
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- 运行阶段：仅保留 JRE + 产出的 JAR ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar

# 创建上传目录
RUN mkdir -p /app/uploads

EXPOSE 8080

ENTRYPOINT ["java", "-Xms128m", "-Xmx256m", "-XX:MaxMetaspaceSize=128m", "-jar", "/app/app.jar"]
