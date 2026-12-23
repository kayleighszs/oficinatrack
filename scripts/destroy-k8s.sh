#!/usr/bin/env bash
# Remove a aplicação e o banco do cluster, inclusive o load balancer da AWS.
# Rode ANTES de apagar o cluster (terraform destroy ou console): o load balancer foi criado
# pelo Kubernetes, e se sobrar ele continua cobrando e trava a exclusão da VPC.
#
# Uso: bash scripts/destroy-k8s.sh
set -euo pipefail

AWS_REGION="${AWS_REGION:-us-east-1}"
CLUSTER_NAME="${CLUSTER_NAME:-oficinatrack-eks}"

aws eks update-kubeconfig --region "$AWS_REGION" --name "$CLUSTER_NAME" >/dev/null
kubectl delete namespace oficina --wait=true --timeout=300s

echo
echo "Aplicação removida. Confira em EC2 > Load Balancers se não sobrou nenhum."
echo "O ECR não é apagado por este script."
