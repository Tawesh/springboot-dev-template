#!/usr/bin/env bash
set -euo pipefail

# 将模板工程重命名为业务工程。
# 用法：./scripts/init-project.sh <project-name> <package> [groupId] [version]
# 示例：./scripts/init-project.sh mes-core com.acme.mes

if [ $# -lt 2 ]; then
  echo "Usage: $0 <project-name> <package> [groupId] [version]" >&2
  exit 1
fi

PROJECT_NAME="$1"
PACKAGE="$2"
GROUP_ID="${3:-$(echo "$PACKAGE" | awk -F. '{OFS="."; NF--; print}')}"
VERSION="${4:-1.0.0}"

OLD_PACKAGE="cn.veshu.template"
OLD_ARTIFACT="springboot-dev-template"
OLD_CLASS="TemplateApplication"

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$REPO_ROOT"

if [ ! -f pom.xml ]; then
  echo "未找到 pom.xml，请在模板仓库根目录执行本脚本。" >&2
  exit 1
fi

PASCAL="$(echo "$PROJECT_NAME" | awk -F'[-_]' '{for (i = 1; i <= NF; i++) printf "%s%s", toupper(substr($i, 1, 1)), substr($i, 2)}')"
NEW_CLASS="${PASCAL}Application"
OLD_PATH="$(echo "$OLD_PACKAGE" | tr '.' '/')"
NEW_PATH="$(echo "$PACKAGE" | tr '.' '/')"

# 1. 移动源码目录
for root in src/main/java src/test/java; do
  if [ -d "$root/$OLD_PATH" ]; then
    mkdir -p "$root/$(dirname "$NEW_PATH")"
    rm -rf "$root/$NEW_PATH"
    mv "$root/$OLD_PATH" "$root/$NEW_PATH"
  fi
done

# 2. 重命名启动类
if [ -f "src/main/java/$NEW_PATH/$OLD_CLASS.java" ]; then
  mv "src/main/java/$NEW_PATH/$OLD_CLASS.java" "src/main/java/$NEW_PATH/$NEW_CLASS.java"
fi

# 3. 批量替换文本（排除 .git / target / 脚本自身）
FILES="$(grep -rlE "$OLD_PACKAGE|$OLD_ARTIFACT|$OLD_CLASS" . \
  --exclude-dir=.git --exclude-dir=target --exclude-dir=.idea --exclude-dir=logs \
  --exclude=init-project.ps1 --exclude=init-project.sh || true)"

if [ -n "$FILES" ]; then
  echo "$FILES" | while IFS= read -r file; do
    sed -i.bak -e "s|$OLD_PACKAGE|$PACKAGE|g" -e "s|$OLD_ARTIFACT|$PROJECT_NAME|g" -e "s|$OLD_CLASS|$NEW_CLASS|g" "$file"
    rm -f "$file.bak"
  done
fi

# 4. 更新 pom 元信息
sed -i.bak "0,/<groupId>cn\.veshu<\/groupId>/s//<groupId>$GROUP_ID<\/groupId>/" pom.xml
sed -i.bak "0,/<version>1\.0\.0<\/version>/s//<version>$VERSION<\/version>/" pom.xml
rm -f pom.xml.bak

echo ""
echo "初始化完成："
echo "  artifactId : $PROJECT_NAME"
echo "  groupId    : $GROUP_ID"
echo "  version    : $VERSION"
echo "  package    : $PACKAGE"
echo "  启动类     : $NEW_CLASS"
echo ""
echo "请检查 README.md / AGENTS.md 中的项目说明，并执行 mvn verify 验证。"
