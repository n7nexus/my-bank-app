pipeline {
  agent any

  environment {
    commit_hash = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
  }

  stages {
    stage('build') {
      parallel {
        stage('webui') {
          steps {
            bat 'docker build -t webui:${env.commit_hash} ./webui'
          }
        }
        stage('gateway') {
          steps {
            bat 'docker build -t gateway:${env.commit_hash} ./gateway'
          }
        }
        stage('account-service') {
          steps {
            bat 'docker build -t account-service:${env.commit_hash} ./services/account-service'
          }
        }
        stage('cash-service') {
          steps {
            bat 'docker build -t cash-service:${env.commit_hash} ./services/cash-service'
          }
        }
        stage('transfer-service') {
          steps {
            bat 'docker build -t transfer-service:${env.commit_hash} ./services/transfer-service'
          }
        }
        stage('notification-service') {
          steps {
            bat 'docker build -t notification-service:${env.commit_hash} ./services/notification-service'
          }
        }
      }

    }

//     stage('tag') {
//       steps {
//         sh "docker build -t spring-cicd-demo:${env.commit_hash} ."
//         sh "docker tag spring-cicd-demo:${env.commit_hash} local/spring-cicd-demo:${env.commit_hash}"
//       }
//     }

//     stage('deploy') {
//       steps {
//         sh "helm upgrade spring-cicd-demo ./helm --install --set image=local/spring-cicd-demo:${env.commit_hash}"
//       }
//     }
  }
}