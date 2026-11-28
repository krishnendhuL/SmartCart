#!/bin/zsh

# ==============================================================================
# SmartCart Compilation Script (macOS / Apple Silicon)
# ==============================================================================

# Ensure JAVA_HOME points to a valid JDK
if [ -z "$JAVA_HOME" ]; then
    if [ -x "/usr/libexec/java_home" ]; then
        export JAVA_HOME=$(/usr/libexec/java_home 2>/dev/null)
    fi
    # Fallback to local Temurin JDK if java_home didn't resolve
    if [ -z "$JAVA_HOME" ] && [ -d "/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home" ]; then
        export JAVA_HOME="/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home"
    fi
fi

if [ -n "$JAVA_HOME" ]; then
    export PATH="$JAVA_HOME/bin:$PATH"
fi

echo "================================================="
echo "Building SmartCart Desktop Application..."
echo "Using Java at: $(which javac)"
javac -version
echo "================================================="

# Create output directory
mkdir -p bin

# Compile all packages into bin
javac -d bin -cp "lib/*" \
    src/com/smartcart/*.java \
    src/com/smartcart/config/*.java \
    src/com/smartcart/model/*.java \
    src/com/smartcart/dao/*.java \
    src/com/smartcart/service/*.java \
    src/com/smartcart/util/*.java \
    src/com/smartcart/view/*.java

if [ $? -eq 0 ]; then
    echo " Build SUCCESSFUL! All class files compiled into bin/"
else
    echo "❌ Build FAILED. Please review compilation errors above."
    exit 1
fi
