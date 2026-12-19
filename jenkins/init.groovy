import jenkins.model.Jenkins
import hudson.security.HudsonPrivateSecurityRealm
import hudson.security.FullControlOnceLoggedInAuthorizationStrategy
import org.jenkinsci.plugins.workflow.job.WorkflowJob
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition

def jenkins = Jenkins.get()

// Учебный вход только для локального стенда. Регистрация выключена.
def users = new HudsonPrivateSecurityRealm(false)
users.createAccount('admin', 'admin')
jenkins.securityRealm = users
def access = new FullControlOnceLoggedInAuthorizationStrategy()
access.allowAnonymousRead = false
jenkins.authorizationStrategy = access
jenkins.numExecutors = 1
jenkins.save()

// Одно задание. При старте читаем его этапы из Jenkinsfile.
def job = jenkins.getItem('catalog')
if (job == null) {
    job = jenkins.createProject(WorkflowJob, 'catalog')
}
def script = new File('/project/Jenkinsfile').getText('UTF-8')
job.definition = new CpsFlowDefinition(script, true)
job.save()
