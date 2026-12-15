# Módulos Terraform de FarmaLink (FAR-52)

| Módulo | Qué crea |
|---|---|
| `network` | VPC, subredes públicas/privadas, NAT opcional y los SG `apigw`, `alb`, `ecs`, `data` (RDS + MQ) y `bastion` |
| `alb` | ALB interno, listener HTTP, target groups por servicio y reglas por ruta |
| `apigw` | HTTP API, VPC Link, integración al ALB, CORS y rate limit |
| `ecs` | Cluster Fargate, Cloud Map, task definition y servicio (una invocación por servicio) |
| `rds` | 1 instancia PostgreSQL por ambiente (las 4 BD aisladas se crean desde el bastion) |
| `mq` | Amazon MQ for RabbitMQ (AMQPS 5671) |
| `secrets` | Secretos vacíos + credenciales generadas por servicio, RabbitMQ y par de llaves JWT |
| `bastion` | EC2 con acceso por SSM/SSH; crea las BD y roles aislados |

## Conexión entre módulos (valores reales usados en `environments/*/main.tf`)

- `network` → `name`, `availability_zones`, `public_subnet_cidrs`, `private_subnet_cidrs`, `enable_nat_gateway = true` (las tareas privadas necesitan salida para ECR y Secrets Manager).
- `network.private_subnet_ids` → `alb.subnet_ids`, `apigw.private_subnet_ids`, `ecs.private_subnet_ids`, `rds.subnet_ids`, `mq.subnet_ids` (solo la primera).
- `network.alb_security_group_id` → `alb.security_group_ids`; `network.apigw_security_group_id` → `apigw.security_group_ids`; `network.ecs_security_group_id` → `ecs.security_group_ids`.
- `network.data_security_group_id` → `rds.security_group_ids` y `mq.security_group_ids` (acepta ECS y bastion).
- `network.bastion_security_group_id` → `bastion.security_group_ids`; `network.public_subnet_ids[0]` → `bastion.subnet_id`.
- `alb.target_group_arns[<servicio>]` → `ecs.target_group_arn`; `alb.http_listener_arn` → `apigw.alb_listener_arn`.
- `rds.master_user_secret_arn` → `bastion.db_master_secret_arn`; `secrets.db_service_secret_arns` → `bastion.db_service_secret_arns`.
- `secrets.rabbitmq_username` / `secrets.rabbitmq_password` → `mq.username` / `mq.password`.
- `ecs.secrets` recibe `SPRING_DATASOURCE_USERNAME`/`PASSWORD` (`<arn>:username::`, `<arn>:password::`), `JWT_PRIVATE_KEY_PEM`/`JWT_PUBLIC_KEY_PEM` (identity) y `RABBITMQ_USER`/`RABBITMQ_PASS` (workforce y consumption).
- El primer módulo `ecs` (identity) crea el cluster y el namespace Cloud Map `<env>.farmalink.internal`; los demás servicios los reutilizan con `existing_cluster_id` y `existing_service_discovery_namespace_id`.

## Bases de datos aisladas

`rds.application_database_names` lista `farmalink_identity`, `farmalink_organization`, `farmalink_workforce` y `farmalink_consumption`.
El bastion ejecuta `/opt/farmalink/init-databases.sh` (idempotente): crea un rol y una BD por servicio, revoca `PUBLIC` y da privilegios solo al rol dueño. Las contraseñas se leen de Secrets Manager en tiempo de ejecución; no se guardan en user-data. Para repetirlo: `sudo /opt/farmalink/init-databases.sh` (outputs `ssm_session_command` e `init_databases_command`).

## AWS Academy

- ECS usa `LabRole` como rol de ejecución y de tarea (`use_lab_role = true`); con `create_execution_role = true` o ARNs explícitos se usan otros roles.
- El bastion usa `LabInstanceProfile`.

## QA vs producción

Las diferencias se pasan como argumentos del módulo desde `environments/<env>` (los `*.tfvars` están ignorados por git): `rds` (`instance_class`, `multi_az`, `deletion_protection`, `skip_final_snapshot`, `backup_retention_period`), `mq` (`deployment_mode`), `network` (`enable_nat_gateway`) y `apigw` (`throttling_*`) y `ecs` (CPU, memoria y `desired_count`). Los valores están en `local.profile` de cada environment.
