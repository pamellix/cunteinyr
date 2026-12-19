#!/bin/sh
set -eu
cd /usr/share/jenkins/ref/plugins
xargs -n3 -P6 sh -ec '
    name=$1
    version=$2
    sha=$3
    if [ ! -f "$name.jpi" ]; then
        curl -fsSL --retry 3 --connect-timeout 12 -o "$name.jpi" \
          "https://updates.jenkins.io/download/plugins/$name/$version/$name.hpi"
    fi
    echo "$sha  $name.jpi" | sha256sum -c -
' plugin < /tmp/plugins.txt
