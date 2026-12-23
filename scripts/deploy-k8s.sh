set -euo pipefail

cd "$(dirname "$0")/.."

if [ -f .env.k8s ]; then
  set -a
  # shellcheck disable=SC1091
  source .env.k8s
  set +a
fi

AWS_REGION="${AWS_REGION:-us-east-1}"
CLUSTER_NAME="${CLUSTER_NAME:-oficinatrack-eks}"
ECR_REPOSITORY="${ECR_REPOSITORY:-oficinatrack}"
IMAGE_TAG="${IMAGE_TAG:-$(git rev-parse --short HEAD 2>/dev/null || date +%Y%m%d%H%M%S)}"
SKIP_BUILD="${SKIP_BUILD:-0}" # 1 = reaproveita a imagem que já está no ECR com IMAGE_TAG
NAMESPACE=oficina

for var in DB_PASSWORD GESTOR_PASSWORD ATENDENTE_PASSWORD MECANICO_PASSWORD; do
  if [ -z "${!var:-}" ]; then
    echo "ERRO: defina $var (no .env.k8s ou exportando no terminal)." >&2
    exit 1
  fi
done

for cmd in aws kubectl docker envsubst; do
  command -v "$cmd" >/dev/null || { echo "ERRO: '$cmd' não encontrado no PATH." >&2; exit 1; }
done

passo() { printf '\n==> %s\n' "$1"; }

passo "Conectando o kubectl ao cluster $CLUSTER_NAME ($AWS_REGION)"
aws sts get-caller-identity --query Arn --output text
aws eks update-kubeconfig --region "$AWS_REGION" --name "$CLUSTER_NAME" >/dev/null
kubectl get nodes

ACCOUNT_ID="$(aws sts get-caller-identity --query Account --output text)"
REGISTRY="$ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"
export IMAGE="$REGISTRY/$ECR_REPOSITORY:$IMAGE_TAG"

if [ "$SKIP_BUILD" = "1" ]; then
  passo "Reaproveitando a imagem $IMAGE"
else
  passo "Build e push da imagem $IMAGE"
  aws ecr get-login-password --region "$AWS_REGION" | docker login --username AWS --password-stdin "$REGISTRY"
  docker build -t "$IMAGE" .
  docker push "$IMAGE"
fi

passo "Namespace e ConfigMap"
kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/configmap.yaml

passo "Banco de dados (PostgreSQL no cluster)"
kubectl create secret generic postgres-credentials -n "$NAMESPACE" \
  --from-literal=username=postgres \
  --from-literal=password="$DB_PASSWORD" \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/postgres.yaml
kubectl -n "$NAMESPACE" rollout status statefulset/postgres --timeout=180s

# Reaproveita o JWT_SECRET já existente: trocar a cada deploy invalidaria os tokens emitidos
if [ -z "${JWT_SECRET:-}" ]; then
  JWT_SECRET="$(kubectl -n "$NAMESPACE" get secret oficinatrack-secrets \
    -o jsonpath='{.data.JWT_SECRET}' 2>/dev/null | base64 -d 2>/dev/null || true)"
  JWT_SECRET="${JWT_SECRET:-$(openssl rand -base64 48)}"
fi

passo "Secret da aplicação"
kubectl create secret generic oficinatrack-secrets -n "$NAMESPACE" \
  --from-literal=DB_URL="jdbc:postgresql://postgres:5432/oficina" \
  --from-literal=DB_USERNAME=postgres \
  --from-literal=DB_PASSWORD="$DB_PASSWORD" \
  --from-literal=JWT_SECRET="$JWT_SECRET" \
  --from-literal=GESTOR_PASSWORD="$GESTOR_PASSWORD" \
  --from-literal=ATENDENTE_PASSWORD="$ATENDENTE_PASSWORD" \
  --from-literal=MECANICO_PASSWORD="$MECANICO_PASSWORD" \
  --dry-run=client -o yaml | kubectl apply -f -

passo "Deployment, Service e HPA"
envsubst '${IMAGE}' < k8s/deployment.yaml | kubectl apply -f -
kubectl apply -f k8s/service.yaml
kubectl apply -f k8s/hpa.yaml
kubectl -n "$NAMESPACE" rollout status deployment/oficinatrack --timeout=300s

passo "Aguardando o endereço público do load balancer"
HOST=""
for _ in $(seq 1 30); do
  HOST="$(kubectl -n "$NAMESPACE" get svc oficinatrack -o jsonpath='{.status.loadBalancer.ingress[0].hostname}')"
  [ -n "$HOST" ] && break
  sleep 10
done
[ -n "$HOST" ] || { echo "ERRO: o load balancer não recebeu endereço. Veja: kubectl -n $NAMESPACE describe svc oficinatrack" >&2; exit 1; }

# O DNS do load balancer leva alguns minutos para propagar
curl --fail --silent --show-error --retry 30 --retry-delay 10 --retry-all-errors \
  "http://$HOST/actuator/health/readiness"
echo

kubectl -n "$NAMESPACE" get pods,svc,hpa
printf '\nDeploy concluído.\n  Swagger: http://%s/swagger-ui/index.html\n' "$HOST"
