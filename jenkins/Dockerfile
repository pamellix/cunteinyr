FROM docker:28-cli AS cli
FROM jenkins/jenkins:lts-jdk21

# Jenkins использует Docker и Compose с движком хоста.
COPY --from=cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=cli /usr/local/libexec/docker/cli-plugins/ /usr/local/libexec/docker/cli-plugins/

RUN jenkins-plugin-cli --plugins pipeline-model-definition
COPY config.xml /usr/share/jenkins/ref/jobs/catalog/config.xml
