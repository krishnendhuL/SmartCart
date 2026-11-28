#!/bin/zsh

# ==============================================================================
# SmartCart Execution Script (macOS / Apple Silicon)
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

if [ ! -d "bin/com/smartcart" ]; then
    echo "Compiled files not found. Running ./compile.sh first..."
    ./compile.sh || exit 1
fi

echo "Launching SmartCart..."
echo "To set a custom MySQL password, use: export SMARTCART_DB_PASSWORD=\"your_password\""

java -cp "bin:lib/*" com.smartcart.Main "$@"
