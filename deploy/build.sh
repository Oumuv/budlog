#!/bin/zsh
set -e

SCRIPT_DIR=${0:A:h}
PROJECT_ROOT=${SCRIPT_DIR:h}
H5_DEPLOY_DIR="$SCRIPT_DIR/h5"

if (( $# > 1 )) || [[ $# == 1 && $1 != --check ]]; then
  print -u2 "Usage: $0 [--check]"
  exit 1
fi

SDKMAN_INSTALL_DIR=${SDKMAN_DIR:-"$HOME/.sdkman"}
SDKMAN_INIT="$SDKMAN_INSTALL_DIR/bin/sdkman-init.sh"
JAVA_VERSION=${BUDLOG_JAVA_VERSION:-8.0.361-orcl}
MAVEN_INSTALL_DIR=${BUDLOG_MAVEN_HOME:-"$HOME/apache-maven-3.6.0"}
MAVEN_EXECUTABLE=${MAVEN_BIN:-"$MAVEN_INSTALL_DIR/bin/mvn"}
MAVEN_REPOSITORY=${MAVEN_REPO_LOCAL:-"$MAVEN_INSTALL_DIR/repository"}

if [[ ! -s "$SDKMAN_INIT" ]]; then
  print -u2 "SDKMAN init script not found: $SDKMAN_INIT"
  exit 1
fi
if [[ ! -x "$MAVEN_EXECUTABLE" ]]; then
  print -u2 "Maven executable not found: $MAVEN_EXECUTABLE"
  exit 1
fi
if [[ ! -d "$MAVEN_REPOSITORY" ]]; then
  print -u2 "Maven local repository not found: $MAVEN_REPOSITORY"
  exit 1
fi
if [[ ! -d "$PROJECT_ROOT/budlog-app/node_modules" ]]; then
  print -u2 "Frontend dependencies are missing. Run npm ci in budlog-app first."
  exit 1
fi
if ! command -v rsync >/dev/null 2>&1; then
  print -u2 "rsync is required to synchronize frontend artifacts"
  exit 1
fi

source "$SDKMAN_INIT"
sdk use java "$JAVA_VERSION"
set -u

BUILD_ROOT=$(mktemp -d "${TMPDIR:-/tmp}/budlog-build.XXXXXXXX")
trap 'rm -rf "$BUILD_ROOT"' EXIT
cp -R "$PROJECT_ROOT/budlog-server/pom.xml" "$PROJECT_ROOT/budlog-server/src" "$BUILD_ROOT/"
JAR="$BUILD_ROOT/target/budlog-server.jar"
H5_BUILD_DIR="$BUILD_ROOT/h5"
(
  cd "$BUILD_ROOT"
  "$MAVEN_EXECUTABLE" -o -nsu -llr \
    -Dmaven.repo.local="$MAVEN_REPOSITORY" \
    package
)

(
  cd "$PROJECT_ROOT/budlog-app"
  npm run type-check
  UNI_OUTPUT_DIR="$H5_BUILD_DIR" npm run build:h5
)

if [[ ! -s "$JAR" ]]; then
  print -u2 "Backend artifact was not generated"
  exit 1
fi
if [[ ! -s "$H5_BUILD_DIR/index.html" ]]; then
  print -u2 "Frontend artifact was not generated"
  exit 1
fi
if [[ ! -s "$H5_BUILD_DIR/version.json" ]]; then
  print -u2 "Frontend version metadata was not generated"
  exit 1
fi

if [[ ${1:-} == --check ]]; then
  print "Backend tests, packaging, type check and H5 build passed"
  exit 0
fi

# An older checkout must not replace a newer deployment's migration history.
DEPLOY_JAR="$SCRIPT_DIR/budlog-server.jar"
if [[ -f "$DEPLOY_JAR" ]]; then
  unzip -Z1 "$DEPLOY_JAR" > "$BUILD_ROOT/entries"
  while IFS= read -r entry; do
    [[ $entry == BOOT-INF/classes/db/migration/*.sql ]] || continue
    unzip -p "$DEPLOY_JAR" "$entry" > "$BUILD_ROOT/previous.sql"
    if ! unzip -p "$JAR" "$entry" > "$BUILD_ROOT/candidate.sql" ||
       ! cmp -s "$BUILD_ROOT/previous.sql" "$BUILD_ROOT/candidate.sql"; then
      print -u2 "Refusing to replace deployment artifacts: missing or changed migration $entry"
      exit 1
    fi
  done < "$BUILD_ROOT/entries"
fi

mkdir -p "$H5_DEPLOY_DIR"

# Keep previously published hashed assets so already-open clients can finish loading them.
rsync -a \
  --exclude '/android/' \
  --exclude '/index.html' \
  --exclude '/version.json' \
  "$H5_BUILD_DIR/" "$H5_DEPLOY_DIR/"

H5_INDEX_TEMP="$H5_DEPLOY_DIR/.index.html.$$"
H5_VERSION_TEMP="$H5_DEPLOY_DIR/.version.json.$$"
JAR_TEMP="$SCRIPT_DIR/.budlog-server.jar.$$"
cleanup_staged_artifacts() {
  rm -f "$H5_INDEX_TEMP" "$H5_VERSION_TEMP" "$JAR_TEMP"
}
trap 'cleanup_staged_artifacts; rm -rf "$BUILD_ROOT"' EXIT

cp "$JAR" "$JAR_TEMP"
cp "$H5_BUILD_DIR/index.html" "$H5_INDEX_TEMP"
cp "$H5_BUILD_DIR/version.json" "$H5_VERSION_TEMP"
chmod 0644 "$H5_INDEX_TEMP" "$H5_VERSION_TEMP"
mv -f "$JAR_TEMP" "$DEPLOY_JAR"
mv -f "$H5_INDEX_TEMP" "$H5_DEPLOY_DIR/index.html"
mv -f "$H5_VERSION_TEMP" "$H5_DEPLOY_DIR/version.json"

if [[ ! -s "$SCRIPT_DIR/budlog-server.jar" ]]; then
  print -u2 "Backend deployment artifact was not copied"
  exit 1
fi
if [[ ! -s "$H5_DEPLOY_DIR/index.html" ]]; then
  print -u2 "Frontend deployment artifact was not copied"
  exit 1
fi
if [[ ! -s "$H5_DEPLOY_DIR/version.json" ]]; then
  print -u2 "Frontend version metadata was not copied"
  exit 1
fi

print "Deployment artifacts generated:"
print "  $SCRIPT_DIR/budlog-server.jar"
print "  $SCRIPT_DIR/h5/"
