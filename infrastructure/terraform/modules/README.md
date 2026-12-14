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

## Conexión entre módulos

- `network.apigw_security_group_id` → `apigw.vpc_link_security_group_ids`; `network.private_subnet_ids` → `alb`, `apigw`, `ecs`, `mq`, `rds`.
- `network.ecs_security_group_id` → `ecs.security_group_ids`; `network.data_security_group_id` → `rds.security_group_ids` y `mq.security_group_ids`.
- `network.bastion_security_group_id` → `bastion.security_group_ids`. El SG `data` ya permite al bastion llegar a 5432, 5671 y 443.
- `alb.target_group_arns["<servicio>"]` → `ecs.target_group_arn`; `alb.http_listener_arn` → `apigw`.
- `rds.master_user_secret_arn` → `bastion.db_master_secret_arn`; `secrets.db_service_secret_arns` → `bastion.db_service_secret_arns`.
- `secrets.rabbitmq_username` / `secrets.rabbitmq_password` → `mq.username` / `mq.password`.
- `ecs.secrets` recibe `{ SPRING_DATASOURCE_PASSWORD = "<arn>:password::" }` (también `username` y `dbname`) y `{ RABBITMQ_PASS = "<arn>:password::" }`.

## Bases de datos aisladas

`rds.application_database_names` lista `farmalink_identity`, `farmalink_organization`, `farmalink_workforce` y `farmalink_consumption`.
El bastion ejecuta `/opt/farmalink/init-databases.sh` (idempotente): crea un rol y una BD por servicio, revoca `PUBLIC` y da privilegios solo al rol dueño. Las contraseñas se leen de Secrets Manager en tiempo de ejecución; no se guardan en user-data. Para repetirlo: `sudo /opt/farmalink/init-databases.sh` (outputs `ssm_session_command` e `init_databases_command`).

## AWS Academy

- ECS usa `LabRole` como rol de ejecución y de tarea (`use_lab_role = true`); con `create_execution_role = true` o ARNs explícitos se usan otros roles.
- El bastion usa `LabInstanceProfile`.

## QA vs producción

Las diferencias se pasan como argumentos del módulo desde `environments/<env>` (los `*.tfvars` están ignorados por git): `rds` (`instance_class`, `multi_az`, `deletion_protection`, `skip_final_snapshot`, `backup_retention_period`), `mq` (`deployment_mode`), `network` (`enable_nat_gateway`) y `apigw` (`throttling_*`).
