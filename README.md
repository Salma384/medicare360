# MediCare 360

[![CI](https://github.com/Salma384/medicare360/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/Salma384/medicare360/actions/workflows/ci.yml)

Plateforme hospitalière distribuée (Jakarta EE et microservices), projet du module J2EE.

## Architecture

```mermaid
flowchart TB
  U[Navigateur] --> C[core : WildFly]
  U --> K[Keycloak]
  C --> K
  C --> P[(PostgreSQL)]
  M[Prometheus] --> C
  G[Grafana] --> M
  subgraph A venir
    GW[API Gateway] --> MS[Microservices]
    MS --> B[Artemis]
  end
```

## Lancement

Prérequis : Git et Docker Desktop.

```bash
git clone https://github.com/Salma384/medicare360.git
cd medicare360
git checkout develop
cp .env.example .env   # puis remplacer les valeurs change_me
docker compose up -d
```

## URL

| Service | Adresse |
|---|---|
| Profil | https://localhost:8443/medicare/profil |
| Journal d'audit (ADMIN) | https://localhost:8443/medicare/admin/audit |
| Santé | http://localhost:8080/medicare/health |
| Keycloak | http://localhost:8180 |
| Grafana | http://localhost:13000 |
| Prometheus | http://localhost:19090 |
| Console Artemis | http://localhost:8161 |
| MailHog | http://localhost:8025 |

Le certificat HTTPS est auto-signé : accepter l'avertissement du navigateur.

## Comptes de test

| Rôle | Utilisateur |
|---|---|
| ADMIN | admin1 |
| MEDECIN | medecin1 |
| INFIRMIER | infirmier1 |
| PHARMACIEN | pharmacien1 |
| LABORANTIN | laborantin1 |
| COMPTABLE | comptable1 |
| PATIENT | patient1 |

Le mot de passe est la valeur de `DEMO_USER_PASSWORD` dans `.env`.

## Répartition

| Bloc | Membre |
|---|---|
| E1 : cœur métier Jakarta EE | Safia |
| E2 : web et temps réel | Mohammed |
| E3 : microservices et intégration | Yassine |
| E4 : sécurité et DevOps | Salma |

## Choix technique

Le serveur est WildFly 42 (Jakarta EE 11) pour corriger des vulnérabilités critiques de WildFly 34. Le code est compilé avec l'API Jakarta EE 10.
