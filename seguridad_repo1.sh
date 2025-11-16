#!/bin/bash

REPO="Hidalgo2577/sistema-gestion-ventas"

echo "🔍 Verificando seguridad del repositorio: $REPO"
echo "---------------------------------------------"

echo "🔹 Visibilidad del repositorio:"
gh repo view $REPO --json visibility --jq '.visibility'

echo "🔹 Protección de la rama MAIN:"
gh api repos/$REPO/branches/main/protection > /dev/null 2>&1 && echo "🟢 Protegida" || echo "🔴 NO protegida"

echo "🔹 Seguridad y análisis:"
gh api repos/$REPO/security-and-analysis --jq '.security_and_analysis'

echo "🔹 Alertas de Dependabot:"
ALERTS=$(gh api -H "Accept: application/vnd.github+json" /repos/$REPO/dependabot/alerts | wc -l)
echo "Encontradas: $ALERTS"
[ $ALERTS -eq 0 ] && echo "🟢 Sin vulnerabilidades conocidas" || echo "🟠 Revisar dependabot"

echo "🔹 Commits firmados (si está habilitado en la rama):"
gh api repos/$REPO/branches/main --jq '.commit.commit.verification.verified'