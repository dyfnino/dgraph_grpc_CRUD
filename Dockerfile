FROM maven:3.8.4-openjdk-11 as mavenrepo

WORKDIR /app
COPY . vcms
WORKDIR /app/vcms/
COPY ./settings.xml /usr/share/maven/conf/settings.xml
RUN mvn clean package -DskipTests

FROM openjdk:11.0-jre-slim
ENV TZ=Asia/Shanghai
WORKDIR         /usr/local/test

COPY --from=mavenrepo /app/vcms/vcms/target/vcms-0.0.1.jar /usr/local/test/vcms.jar

CMD ["java", "-Xms512m", "-Xmx512m", "-Dfile.encoding=UTF-8", "-jar", "-Dspring.config.location=/usr/local/test/config/application.properties", "/usr/local/test/vcms.jar"]