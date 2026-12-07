pipeline {
  agent any

  environment {
    commit_hash = bat(script: '@git rev-parse --short HEAD', returnStdout: true).trim()
  }

  stages {
    stage('build') {
       steps {
          bat "gradlew.bat build -x test -x contractTest"
       }
    }

    stage('tag') {
      parallel {
        stage('webui-image') {
          steps {
            tagImage('webui', './webui')
          }
        }
        stage('gateway-image') {
          steps {
            tagImage('gateway', './gateway')
          }
        }
        stage('account-service-image') {
          steps {
            tagImage('account-service', './services/account-service')
          }
        }
        stage('cash-service-image') {
          steps {
            tagImage('cash-service', './services/cash-service')
          }
        }
        stage('transfer-service-image') {
          steps {
            tagImage('transfer', './services/transfer-service')
          }
        }
        stage('notification-service-image') {
          steps {
            tagImage('notification', './services/notification-service')
          }
        }
      }
    }

//     stage('deploy') {
//       steps {
//         bat "helm upgrade my_bank_app ./my-bank-chart --install --set image=local/spring-cicd-demo:${env.commit_hash}"
//       }
//     }
  }
}

def tagImage(String serviceName, String buildContextPath) {
  bat "docker build -t ${serviceName}:${env.commit_hash}  ${buildContextPath}"
  bat "docker tag ${serviceName}:${env.commit_hash} local/${serviceName}:${env.commit_hash}"
}