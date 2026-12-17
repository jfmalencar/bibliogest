#!/bin/sh
# Cria um certificado autoassinado quando ainda não existe nenhum em deploy/certs.
# Em produção, coloque lá o certificado da biblioteca com estes mesmos nomes.
set -e

pasta=/etc/nginx/certs

if [ ! -f "$pasta/servidor.crt" ] || [ ! -f "$pasta/servidor.key" ]; then
    openssl req -x509 -newkey rsa:2048 -nodes -days 365 \
        -subj "/CN=localhost" \
        -addext "subjectAltName=DNS:localhost,IP:127.0.0.1" \
        -keyout "$pasta/servidor.key" \
        -out "$pasta/servidor.crt"
    chmod 600 "$pasta/servidor.key"
fi
