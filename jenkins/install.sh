#!/bin/sh
set -eu
cd /usr/share/jenkins/ref/plugins
while read -r name version sha; do
    if [ ! -f "$name.jpi" ]; then
        curl -fsSL --retry 3 --connect-timeout 12 -o "$name.jpi" \
          "https://updates.jenkins.io/download/plugins/$name/$version/$name.hpi"
    fi
    echo "$sha  $name.jpi" | sha256sum -c -
done < /tmp/plugins.txt
