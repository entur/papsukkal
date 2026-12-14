# Runtime image for Papsukkal (run-once batch CronJob).
#
# The Spring Boot fat jar is built by Maven in CI (`mvn -B -ntp package`), which has access to
# Entur's Maven repository for the `superpom` parent. This image just packages the pre-built jar —
# it does not build, so no Maven credentials are needed at image-build time.
# Distroless Java, pinned to its digest. Dependabot opens a PR when the digest changes.
FROM gcr.io/distroless/java25-debian13:nonroot@sha256:1824306a43ade0e23658a606e8b6bd4422778a5e5d437cfc7c4035dce32396ca

# JVM options (heap, file encoding, spring.config.additional-location) are set by the Helm chart
# via JDK_JAVA_OPTIONS at deploy time.

WORKDIR /app
COPY target/papsukkal.jar /app/papsukkal.jar

# The Helm chart sets runAsUser/runAsGroup/fsGroup = 1000.
USER 1000:1000
ENTRYPOINT ["java", "-jar", "/app/papsukkal.jar"]
