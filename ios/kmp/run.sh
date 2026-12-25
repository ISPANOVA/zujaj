#!/bin/sh
# gradle without the proxy noise
exec /opt/gradle/bin/gradle --console=plain -q "$@" 2>&1 | grep -v "^Picked up\|^w: "
