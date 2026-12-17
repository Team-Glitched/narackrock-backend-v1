// Jenkins builds the image on its Docker agent and streams it to CT 102 over SSH.
// deploy/deploy.sh verifies the inactive slot and shares the private STOMP broker across slots.
// Credentials: agent-ssh (SSH key for root on CT 102) and narackrock-env (secret file, the API's app.env).
pipeline {
  agent { label 'docker' }

  options {
    disableConcurrentBuilds()
    timeout(time: 30, unit: 'MINUTES')
    buildDiscarder(logRotator(numToKeepStr: '20'))
  }

  environment {
    DEPLOY_HOST = '10.42.1.2'
    SERVICE = 'api'
  }

  stages {
    stage('Build and deploy') {
      when { branch 'main' }
      steps {
        script {
          env.TAG = env.GIT_COMMIT.take(12)
          env.IMAGE = "narackrock-${env.SERVICE}:${env.TAG}"
        }
        withCredentials([
          sshUserPrivateKey(credentialsId: 'agent-ssh', keyFileVariable: 'SSH_KEY', passphraseVariable: 'SSH_PASSPHRASE'),
          file(credentialsId: 'narackrock-env', variable: 'APP_ENV'),
        ]) {
          sh '''#!/bin/bash
            set -euo pipefail
            # Load the (passphrase-protected) key into a private ssh-agent; host keys come from /etc/ssh/ssh_known_hosts.
            eval "$(ssh-agent -s)" > /dev/null
            askpass=$(mktemp)
            trap 'rm -f "$askpass"; ssh-agent -k > /dev/null' EXIT
            printf '#!/bin/sh\\nprintf "%%s\\\\n" "$SSH_PASSPHRASE"\\n' > "$askpass"
            chmod 0700 "$askpass"
            SSH_ASKPASS="$askpass" SSH_ASKPASS_REQUIRE=force DISPLAY=none ssh-add "$SSH_KEY" < /dev/null
            remote() { ssh -o BatchMode=yes -o StrictHostKeyChecking=yes "root@$DEPLOY_HOST" "$@"; }

            docker build --pull --tag "$IMAGE" .
            docker save "$IMAGE" | gzip -1 | remote 'gzip -d | docker load'
            docker image rm "$IMAGE" > /dev/null

            dir="/opt/narackrock/$SERVICE"
            remote "install -d -m 0700 '$dir'"
            remote "cat > '$dir/compose-blue-green.yaml.new' && mv '$dir/compose-blue-green.yaml.new' '$dir/compose-blue-green.yaml'" < deploy/compose.yaml
            remote "install -d -m 0750 -o 10001 -g 10001 /opt/narackrock/uploads"
            remote "umask 077 && cat > '$dir/app.env.new' && mv '$dir/app.env.new' '$dir/app.env'" < "$APP_ENV"
            remote "cat > '$dir/prepare-broker.sh'" < deploy/prepare-broker.sh
            remote sh -s -- "$TAG" < deploy/deploy.sh
          '''
        }
      }
    }
  }
}
