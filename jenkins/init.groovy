import jenkins.model.Jenkins
import hudson.security.HudsonPrivateSecurityRealm
import hudson.security.FullControlOnceLoggedInAuthorizationStrategy
import org.jenkinsci.plugins.workflow.job.WorkflowJob
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition

def server = Jenkins.get()
if (!(server.securityRealm instanceof HudsonPrivateSecurityRealm)) {
    def realm = new HudsonPrivateSecurityRealm(false)
    def password = UUID.randomUUID().toString()
    realm.createAccount("admin", password)
    def file = new File(server.rootDir, "secrets/catalog-password")
    file.text = password + "\n"
    file.setReadable(false, false)
    file.setReadable(true, true)
    server.securityRealm = realm
}
def strategy = new FullControlOnceLoggedInAuthorizationStrategy()
strategy.allowAnonymousRead = false
server.authorizationStrategy = strategy
server.numExecutors = 1
server.save()

def job = server.getItem('catalog') ?: server.createProject(WorkflowJob, 'catalog')
job.definition = new CpsFlowDefinition(new File('/project/Jenkinsfile').getText('UTF-8'), true)
job.description = 'Сборка и запуск каталога из локальной папки проекта'
job.save()
