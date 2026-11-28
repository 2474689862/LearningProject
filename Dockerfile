# ===== 多阶段构建：AI 学习助手 =====
# 阶段 1：用 Maven + JDK 11 构建 war（课程基线：maven.compiler.release=11）
FROM maven:3.9-eclipse-temurin-11 AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests clean package

# 阶段 2：Tomcat 9 + JDK 11 运行（JavaEE 8 / javax.servlet 4.0，禁止 Tomcat 10+）
FROM tomcat:9.0-jdk11-temurin
LABEL maintainer="AI Study Assistant"
# 删除 Tomcat 自带示例应用，降低攻击面
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=builder /build/target/ai-study.war /usr/local/tomcat/webapps/ai-study.war
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Dfile.encoding=UTF-8"
EXPOSE 8080
CMD ["catalina.sh", "run"]
