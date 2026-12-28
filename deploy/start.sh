#!/bin/bash
# Reads the secrets from AWS Parameter Store, so they are never saved on the server, and starts the API.
set -euo pipefail

parameter() {
  aws ssm get-parameter --name "/penny/$1" --with-decryption --query Parameter.Value --output text
}

DB_HOST=$(parameter DB_HOST)
DB_PASSWORD=$(parameter DB_PASSWORD)
JWT_SECRET=$(parameter JWT_SECRET)
export DB_PASSWORD JWT_SECRET
export SPRING_DATASOURCE_URL="jdbc:postgresql://$DB_HOST:5432/finance?sslmode=require"

# Half of the memory, which leaves room for Caddy and Ubuntu.
exec java -XX:MaxRAMPercentage=50 -jar /opt/penny/penny.jar
