FROM docker:28-cli AS cli
FROM jenkins/jenkins:lts-jdk21

# Jenkins использует Docker и Compose с движком хоста.
COPY --from=cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=cli /usr/local/libexec/docker/cli-plugins/ /usr/local/libexec/docker/cli-plugins/

RUN jenkins-plugin-cli --plugins workflow-job workflow-cps workflow-durable-task-step pipeline-stage-step
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"
