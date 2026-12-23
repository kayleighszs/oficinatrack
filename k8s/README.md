# Manifestos Kubernetes

| Arquivo | Recurso | Para que serve |
|---|---|---|
| `00-namespace.yaml` | Namespace `oficina` | Isola os recursos da aplicação |
| `configmap.yaml` | ConfigMap | Variáveis não sensíveis (mesmos nomes do `.env`) |
| `secret.example.yaml` | Secret (modelo) | Lista as variáveis sensíveis. **Não é aplicado**: o Secret real é criado pela pipeline ou à mão |
| `deployment.yaml` | Deployment | Pods da aplicação, com probes, `requests/limits` e rolling update sem indisponibilidade |
| `service.yaml` | Service `LoadBalancer` | Endereço público estável na frente dos pods |
| `hpa.yaml` | HorizontalPodAutoscaler | Escala de 2 a 5 pods por CPU (60%) e memória (90%) |
| `postgres.yaml` | StatefulSet + Service | Postgres no cluster com disco temporário (`emptyDir`), para quando não há banco gerenciado. Dados somem se o pod for recriado |
| `local/postgres.yaml` | StatefulSet + Service | Postgres **só para teste local**. Na nuvem, use um banco gerenciado (ex.: RDS) |

O `deployment.yaml` tem o marcador `${IMAGE}`, substituído com `envsubst` no momento do deploy.

## Deploy num cluster EKS (com o cluster já criado)

Um script faz tudo: conecta o `kubectl`, builda e envia a imagem ao ECR, sobe o Postgres, cria os Secrets e aplica Deployment, Service e HPA.

```bash
cp .env.k8s.example .env.k8s        # preencha as 4 senhas (o arquivo não vai para o Git)
# credenciais da AWS válidas na sessão (no AWS Academy: ~/.aws/credentials)
bash scripts/deploy-k8s.sh          # ao final imprime a URL do Swagger
```

O nome do cluster, a região e o repositório ECR vêm de variáveis (padrão: `oficinatrack-eks`, `us-east-1`, `oficinatrack`). Se o Terraform usar outros nomes, defina `CLUSTER_NAME`, `AWS_REGION` e `ECR_REPOSITORY` no `.env.k8s`.

Para apagar a aplicação (e o load balancer) **antes** de destruir o cluster: `bash scripts/destroy-k8s.sh`.

## Testar localmente (Kubernetes do Docker Desktop)

1. Docker Desktop → *Settings* → *Kubernetes* → marque **Enable Kubernetes** → *Apply & restart*.
2. Rode, a partir da raiz do projeto (Git Bash):

```bash
kubectl config use-context docker-desktop
docker build -t oficinatrack:local .

kubectl apply -f k8s/00-namespace.yaml
kubectl apply -f k8s/local/postgres.yaml
kubectl apply -f k8s/configmap.yaml

kubectl create secret generic oficinatrack-secrets -n oficina \
  --from-literal=DB_URL="jdbc:postgresql://postgres:5432/oficina" \
  --from-literal=DB_USERNAME=postgres \
  --from-literal=DB_PASSWORD=postgres-local \
  --from-literal=JWT_SECRET="segredo-local-com-pelo-menos-32-caracteres" \
  --from-literal=GESTOR_PASSWORD=Senha@123 \
  --from-literal=ATENDENTE_PASSWORD=Senha@123 \
  --from-literal=MECANICO_PASSWORD=Senha@123 \
  --dry-run=client -o yaml | kubectl apply -f -

IMAGE=oficinatrack:local envsubst '${IMAGE}' < k8s/deployment.yaml | kubectl apply -f -
kubectl apply -f k8s/service.yaml
kubectl apply -f k8s/hpa.yaml

kubectl -n oficina rollout status deployment/oficinatrack --timeout=300s
kubectl -n oficina get pods,svc,hpa
curl http://localhost/actuator/health   # o Docker Desktop publica o LoadBalancer em localhost:80
```

O HPA mostra `<unknown>` enquanto o cluster não tiver o **metrics-server**, que é de onde ele lê CPU e memória. O Docker Desktop e o EKS não trazem o metrics-server por padrão. Para instalar:

```bash
kubectl apply -f https://github.com/kubernetes-sigs/metrics-server/releases/latest/download/components.yaml
# Só no Docker Desktop / kind (certificados locais):
kubectl -n kube-system patch deployment metrics-server --type=json \
  -p='[{"op":"add","path":"/spec/template/spec/containers/0/args/-","value":"--kubelet-insecure-tls"}]'
```

No EKS também dá para ativar pelo Console: cluster → *Add-ons* → *metrics-server*.

Para limpar: `kubectl delete namespace oficina`.

## Comandos de diagnóstico

```bash
kubectl -n oficina get pods                          # estado dos pods
kubectl -n oficina describe pod <pod>                # eventos: ImagePull, probes, OOMKilled
kubectl -n oficina logs deploy/oficinatrack          # logs da aplicação
kubectl -n oficina logs <pod> --previous             # logs do container que caiu
kubectl -n oficina describe hpa oficinatrack         # por que o HPA (não) escalou
kubectl -n oficina rollout undo deploy/oficinatrack  # volta para a versão anterior
```
