#!/usr/bin/env bash
# Turns a fresh clone of the base into a new app: package, applicationId, project and app name.
# Usage: scripts/rename-project.sh <package> <ProjectName> [app name shown on the phone]
#   scripts/rename-project.sh pion.tech.photoeditor PhotoEditor "Photo Editor"
# Needs a clean git tree, so that a wrong name can be undone with git.
set -euo pipefail
cd "$(dirname "$0")/.."

fail() {
    echo "rename-project: $1" >&2
    exit 1
}

[[ $# -eq 2 || $# -eq 3 ]] || fail "usage: scripts/rename-project.sh <package> <ProjectName> [app name]"
export NEW_PACKAGE="$1" NEW_PROJECT="$2" NEW_APP_NAME="${3:-$2}"

# The current names come from the build files, so the script also works on a renamed project.
OLD_PACKAGE="$(sed -nE 's/^ *namespace = "(.*)"/\1/p' app/build.gradle.kts)"
export OLD_PACKAGE
[[ -n "$OLD_PACKAGE" ]] || fail "no namespace found in app/build.gradle.kts."

[[ "$NEW_PACKAGE" =~ ^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$ ]] ||
    fail "'$NEW_PACKAGE' is not a valid package: lowercase words separated by dots, at least two."
KEYWORDS=" abstract as assert boolean break byte case catch char class const continue default do double else enum extends false final finally float for fun goto if implements import in instanceof int interface is long native new null object package private protected public return short static strictfp super switch synchronized this throw throws transient true try typealias typeof val var void volatile when while "
for word in ${NEW_PACKAGE//./ }; do
    [[ "$KEYWORDS" != *" $word "* ]] || fail "'$word' is a Java or Kotlin keyword and cannot be in a package."
done
[[ "$NEW_PROJECT" =~ ^[A-Za-z][A-Za-z0-9_-]*$ ]] ||
    fail "'$NEW_PROJECT' is not a valid project name: letters, digits, - and _ only."
[[ "$NEW_PACKAGE" != "$OLD_PACKAGE" ]] || fail "the package is already $OLD_PACKAGE."
[[ "$NEW_PACKAGE." != "$OLD_PACKAGE."* && "$OLD_PACKAGE." != "$NEW_PACKAGE."* ]] ||
    fail "the new package must not contain, or be inside, $OLD_PACKAGE."

git rev-parse --verify --quiet HEAD >/dev/null || fail "run it inside the clone, before deleting .git."
[[ -z "$(git status --porcelain)" ]] || fail "commit or stash your changes first."

OLD_PATH="${OLD_PACKAGE//.//}"
NEW_PATH="${NEW_PACKAGE//.//}"

echo "Package: $OLD_PACKAGE -> $NEW_PACKAGE"
git grep -lIzF -e "$OLD_PACKAGE" -e "$OLD_PATH" | xargs -0 perl -pi -e '
    BEGIN {
        ($old, $new) = @ENV{qw(OLD_PACKAGE NEW_PACKAGE)};
        ($old_path = $old) =~ tr{.}{/};
        ($new_path = $new) =~ tr{.}{/};
    }
    s/(?<![\w.])\Q$old\E(?!\w)/$new/g;
    s/(?<!\w)\Q$old_path\E(?!\w)/$new_path/g;
'

for root in */src/*/kotlin; do
    [[ -d "$root/$OLD_PATH" ]] || continue
    # Through a temporary name: the old and new paths may share their first folders.
    mv "$root/$OLD_PATH" "$root/.rename"
    (cd "$root" && rmdir -p "$(dirname "$OLD_PATH")" 2>/dev/null) || true
    mkdir -p "$root/$(dirname "$NEW_PATH")"
    mv "$root/.rename" "$root/$NEW_PATH"
done

# Moved, not deleted: Room needs the old versions to generate the auto-migrations.
for schema in data/schemas/"$OLD_PACKAGE".*; do
    [[ -d "$schema" ]] || continue
    mv "$schema" "data/schemas/$NEW_PACKAGE${schema#data/schemas/"$OLD_PACKAGE"}"
done

echo "Project: $NEW_PROJECT, app name: $NEW_APP_NAME"
perl -pi -e 's/^(rootProject\.name = ").*"/$1$ENV{NEW_PROJECT}"/' settings.gradle.kts
perl -pi -e '
    BEGIN {
        $name = $ENV{NEW_APP_NAME};
        $name =~ s/&/&amp;/g;
        $name =~ s/</&lt;/g;
        $name =~ s/([\\\x27"])/\\$1/g;
    }
    s{(<string name="app_name"[^>]*>).*(</string>)}{$1$name$2};
' app/src/main/res/values/strings.xml

if git grep --untracked -nIF -e "$OLD_PACKAGE" -e "$OLD_PATH"; then
    fail "the lines above still use the old package."
fi

# Hilt and KSP code generated for the old package would break the next build.
echo "Removing old build output..."
./gradlew clean --quiet

# The import order depends on the package name. --rerun: a cached result would leave the files unsorted.
echo "Sorting imports..."
./gradlew detekt --auto-correct --rerun --quiet

echo "Done. Next: ./gradlew gate, then the remaining steps in README.md."
echo "Wrong name? Undo with: git reset --hard && git clean -fd"
