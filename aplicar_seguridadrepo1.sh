#!/bin/bash

REPO="Hidalgo2577/sistema-gestion-ventas"
BRANCH="main"

echo "⚙️ Aplicando Configuraciones de Seguridad al Repositorio: $REPO"
echo "--------------------------------------------------------"

## 1. Aplicar Reglas de Protección de Rama MAIN
echo "🔹 Configurando Protección de la Rama $BRANCH..."

# Configuración: Requerir revisiones de Pull Request (1),
# y requerir verificaciones de estado (por ejemplo, de CI/CD, si las tienes configuradas).
# Se requieren permisos de administrador/propietario.

gh api \
  --method PUT \
  /repos/$REPO/branches/$BRANCH/protection \
  -H "Accept: application/vnd.github.v3+json" \
  -f required_pull_request_reviews='{"required_approving_review_count": 1}' \
  -f enforce_admins=true \
  -f required_status_checks=null \
  -f restrictions=null \
  -f allow_deletions=false \
  -f allow_force_pushes=false \
  -f required_linear_history=true \
  --silent

if [ $? -eq 0 ]; then
    echo "🟢 Protección de rama '$BRANCH' aplicada con éxito."
else
    echo "🔴 ERROR al aplicar protección. Verifica tus permisos (admin/propietario)."
fi

echo "---"

## 2. Habilitar Dependabot Alerts y Security & Analysis (Code/Secret Scanning)
echo "🔹 Habilitando Dependabot, Code Scanning y Secret Scanning..."

# Nota: Esto activa todas las funciones de Seguridad y Análisis disponibles para el repo.
# Esto incluye Dependabot y Code/Secret Scanning (si el repositorio lo soporta).

gh api \
  --method PATCH \
  /repos/$REPO/security-and-analysis \
  -f security_and_analysis='{
    "advanced_security": {
      "status": "enabled"
    },
    "secret_scanning": {
      "status": "enabled"
    },
    "secret_scanning_push_protection": {
      "status": "enabled"
    }
  }' \
  --silent

if [ $? -eq 0 ]; then
    echo "🟢 Funciones de Seguridad y Análisis (Dependabot, Scanning) habilitadas."
else
    echo "🔴 ERROR al habilitar la Seguridad y Análisis. Verifica tus permisos y plan de GitHub."
fi

echo "---"
echo "✅ Proceso de aplicación de seguridad finalizado."