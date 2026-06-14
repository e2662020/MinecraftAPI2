#!/bin/bash
# MinecraftAPI 全版本构建脚本
# 用法: ./build-all.sh              # 构建所有版本
#       ./build-all.sh clean        # 清理后构建
#       ./build-all.sh v1_21_4      # 仅构建指定版本

set -e
SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
cd "$SCRIPT_DIR"

# 使用本地 Gradle（如可用）
if [ -d "$HOME/.gradle/wrapper/dists/gradle-8.11-bin" ]; then
    GRADLE=$(find "$HOME/.gradle/wrapper/dists/gradle-8.11-bin" -name gradle -type f 2>/dev/null | head -1)
fi
if [ -z "$GRADLE" ]; then
    GRADLE="./gradlew"
fi

echo "========================================="
echo " MinecraftAPI — 全版本构建"
echo " 工具: $GRADLE"
echo "========================================="

# 通用配置设置
export JAVA_HOME=""
export _JAVA_OPTIONS="-Xmx3G"

# 版本列表
VERSIONS=("v1_20_4" "v1_20_5" "v1_21" "v1_21_4")

TARGET="${1:-all}"

# 功能函数
build_modules() {
    local modules="$@"
    echo ""
    echo ">>> 构建: $modules"
    echo "---"
    "$GRADLE" $modules:build --no-daemon --console=plain 2>&1 | tail -20
    local rc=${PIPESTATUS[0]}
    if [ $rc -ne 0 ]; then
        echo "*** FAILED: $modules ***"
        return 1
    fi
    echo "*** OK: $modules ***"
    return 0
}

build_version() {
    local ver="$1"
    echo ""
    echo "========================================="
    echo " 构建 $ver"
    echo "========================================="
    build_modules ":$ver" ":$ver:check"
}

if [ "$TARGET" = "clean" ]; then
    echo ">>> 清理所有构建产物..."
    "$GRADLE" clean --no-daemon 2>&1
    exit 0
fi

if [ "$TARGET" = "all" ]; then
    # 1. 先构建 common
    build_modules ":common" || exit 1
    echo ""
    echo ">>> common 核心模块构建成功"
    echo ""

    # 2. 并行构建所有版本
    FAILED=0
    for ver in "${VERSIONS[@]}"; do
        build_version "$ver" || FAILED=1
    done

    echo ""
    echo "========================================="
    if [ $FAILED -eq 0 ]; then
        echo " ✅ 全版本构建成功！"
        echo ""
        echo " 产物:"
        for ver in "${VERSIONS[@]}"; do
            ls -lh "$ver/build/libs/"*.jar 2>/dev/null
        done
    else
        echo " ❌ 部分版本构建失败"
    fi
    echo "========================================="
    exit $FAILED
fi

# 构建指定版本
build_version "$TARGET"
