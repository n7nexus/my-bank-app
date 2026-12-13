pipeline {
  agent any

  environment {
    commit_hash = bat(script: '@git rev-parse --short HEAD', returnStdout: true).trim()
    CHART_DIR   = "my-bank-chart"
    RELEASE     = "bank-app"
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
//         stage('gateway-image') {
//           steps {
//             tagImage('gateway', './gateway')
//           }
//         }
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
            tagImage('transfer-service', './services/transfer-service')
          }
        }
        stage('notification-service-image') {
          steps {
            tagImage('notification-service', './services/notification-service')
          }
        }
      }
    }
    stage('helm dependencies') {
      steps {
        bat "helm dependency update ./%CHART_DIR%/"
        bat "helm dependency build ./%CHART_DIR%/"
      }
    }
    stage('deploy') {
      input {
        message "Proceed deploy"
      }
      steps {
        script {
          def ciValues = """
account-service:
  image: account-service:${env.commit_hash}
cash-service:
  image: cash-service:${env.commit_hash}
transfer-service:
  image: transfer-service:${env.commit_hash}
notification-service:
  image: notification-service:${env.commit_hash}
"""
            writeFile file: 'values-ci.yaml', text: ciValues
        }
        bat """
          helm upgrage --install %RELEASE% ./%CHART_DIR% ^
            -f ./%CHART_DIR%/values.yaml ^
            -f ./%CHART_DIR%/values-secret.yaml ^
            -f values-ci.yaml ^
        """
      }
    }
  }
  post {
    always {
        bat 'del values-ci.yaml 2>NUL || echo no file'
    }
  }
}

def tagImage(String serviceName, String buildContextPath) {
  bat "docker build -t ${serviceName}:${env.commit_hash}  ${buildContextPath}"
  bat "docker tag ${serviceName}:${env.commit_hash} local/${serviceName}:${env.commit_hash}"
}