# Runs Mi Create's Windows compiler on Mac or Linux. Contains no compiler: build.sh downloads it.
FROM --platform=linux/amd64 debian:trixie-slim
RUN apt-get update && apt-get install -y --no-install-recommends wine64 wine ca-certificates curl xz-utils \
 && rm -rf /var/lib/apt/lists/*
RUN mkdir -p /usr/share/wine/mono && curl -fsSL https://dl.winehq.org/wine/wine-mono/9.4.0/wine-mono-9.4.0-x86.tar.xz | tar xJ -C /usr/share/wine/mono
RUN useradd -m builder
USER builder
ENV WINEDEBUG=-all WINEPREFIX=/home/builder/.wine WINEDLLOVERRIDES=mshtml=
RUN wine --version && (wineboot -i; wineserver -w; ls /home/builder/.wine)
