FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# 直接复制本地已构建好的 JAR 包（不在服务器上构建）
COPY target/*.jar app.jar

# 创建上传目录
RUN mkdir -p /app/uploads

EXPOSE 8080

ENTRYPOINT ["java", "-Xms128m", "-Xmx256m", "-XX:MaxMetaspaceSize=128m", "-jar", "/app/app.jar"]
