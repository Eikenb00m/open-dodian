# Runtime image only. tools/scripts/package_unraid.sh collects the build context.
FROM eclipse-temurin:21-jre

# 99:100 is nobody:users, the owner Unraid gives to appdata.
WORKDIR /app
RUN chown 99:100 /app

COPY --chown=99:100 data/ /app/.data/
COPY --chown=99:100 server.jar entrypoint.sh /app/

USER 99:100
EXPOSE 49594/tcp

# Same JVM flags as applicationDefaultJvmArgs in server/app/build.gradle.kts.
ENV JAVA_OPTS="-XX:AutoBoxCacheMax=65535 -Duser.language=en -Duser.country=US -Xms512m -Xmx4g -XX:MinHeapFreeRatio=5 -XX:MaxHeapFreeRatio=20 -XX:+G1PeriodicGCInvokesConcurrent -XX:G1PeriodicGCInterval=15000"
ENTRYPOINT ["sh", "/app/entrypoint.sh"]
