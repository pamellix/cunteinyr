FROM docker:28-cli AS cli
FROM jenkins/jenkins:lts-jdk21

# Jenkins использует Docker и Compose с движком хоста.
COPY --from=cli /usr/local/bin/docker /usr/local/bin/docker
COPY --from=cli /usr/local/libexec/docker/cli-plugins/ /usr/local/libexec/docker/cli-plugins/

RUN jenkins-plugin-cli --plugins pipeline-model-definition configuration-as-code startup-trigger-plugin:2.9.4
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"
ENV CASC_JENKINS_CONFIG=/etc/jenkins/jenkins.yaml
COPY jenkins.yaml /etc/jenkins/jenkins.yaml
COPY config.xml /usr/share/jenkins/ref/jobs/catalog/config.xml.override
