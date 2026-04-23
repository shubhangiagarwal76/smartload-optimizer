#!/bin/sh
# Maven wrapper - downloads Maven if not present
MAVEN_VERSION=3.9.6
MAVEN_HOME="${HOME}/.m2/wrapper/dists/apache-maven-${MAVEN_VERSION}"

if [ ! -f "${MAVEN_HOME}/bin/mvn" ]; then
  echo "Downloading Maven ${MAVEN_VERSION}..."
  mkdir -p "${MAVEN_HOME}"
  curl -sL "https://archive.apache.org/dist/maven/maven-3/${MAVEN_VERSION}/binaries/apache-maven-${MAVEN_VERSION}-bin.tar.gz" \
    | tar -xz -C "${MAVEN_HOME}" --strip-components=1
fi

exec "${MAVEN_HOME}/bin/mvn" "$@"
