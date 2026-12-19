FROM docker:28-cli AS cli
FROM jenkins/jenkins:lts-jdk21
COPY --from=cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=cli /usr/local/libexec/docker/cli-plugins/ /usr/local/libexec/docker/cli-plugins/
COPY --chown=jenkins:jenkins plugins/ /usr/share/jenkins/ref/plugins/
COPY plugins.txt install.sh /tmp/
RUN sh /tmp/install.sh
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false -Xmx512m"
COPY init.groovy /usr/share/jenkins/ref/init.groovy.d/catalog.groovy
