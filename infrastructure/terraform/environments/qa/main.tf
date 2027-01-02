locals {
  project_name = var.project_name
  name_slug    = lower(var.project_name)

  common_tags = merge(
    {
      Project     = var.project_name
      Environment = var.environment
      ManagedBy   = "Terraform"
      Owner       = "FarmaLink"
      Application = "PharmacyBenefitsPlatform"
    },
    var.common_tags
  )

  resource_prefix = lower(
    "${var.project_name}-${var.environment}"
  )

  # Sizing that differs between QA (testing) and production.
  profile = {
    vpc_cidr             = "10.40.0.0/16"
    public_subnet_cidrs  = ["10.40.0.0/24", "10.40.1.0/24"]
    private_subnet_cidrs = ["10.40.10.0/24", "10.40.11.0/24"]
    rds_instance_class   = "db.t3.micro"
    rds_storage_gib      = 20
    rds_max_storage_gib  = 50
    rds_multi_az         = false
    rds_backup_days      = 1
    rds_deletion_guard   = false
    rds_skip_final       = true
    mq_instance_type     = "mq.m7g.medium"
    mq_deployment_mode   = "SINGLE_INSTANCE"
    task_cpu             = 256
    task_memory          = 1024
    desired_count        = 1
    log_retention_days   = 7
    container_insights   = false
    api_rate_limit       = 50
    api_burst_limit      = 100
    secret_recovery_days = 0
  }

  availability_zones = ["${var.aws_region}a", "${var.aws_region}b"]

  # Real ports, API paths and database names of the backend services.
  # ALB rule priorities are fixed so adding a service never renumbers the existing rules.
  services = {
    identity = {
      port          = 8081
      path_patterns = []
      priority      = null
    }
    organization = {
      port          = 8082
      priority      = 11
      path_patterns = ["/api/v1/organizations", "/api/v1/organizations/*"]
    }
    workforce = {
      port          = 8083
      priority      = 12
      path_patterns = ["/api/v1/workforce", "/api/v1/workforce/*"]
    }
    consumption = {
      port          = 8084
      priority      = 10
      path_patterns = ["/api/v1/consumption", "/api/v1/consumption/*"]
    }
    catalog = {
      port          = 8085
      priority      = 13
      path_patterns = ["/api/v1/catalog", "/api/v1/catalog/*"]
    }
  }

  # AWS Academy Learner Lab denies servicediscovery:* (Cloud Map), so services call
  # each other through the internal ALB (path-based routing) instead of DNS names.
  internal_base_url = "http://${module.alb.load_balancer_dns_name}"

  # Amazon MQ (mq:CreateBroker) is denied in Learner Lab: RabbitMQ runs on EC2 (modules/rabbitmq).
  rabbitmq_host = module.rabbitmq.private_ip

  # Local clients plus the web app published on S3.
  cors_origins = concat(var.cors_allow_origins, [module.web.website_url])

  common_environment = {
    APP_ENV              = var.environment
    CORS_ALLOWED_ORIGINS = join(",", local.cors_origins)
    JWT_JWK_SET_URI      = "${local.internal_base_url}/.well-known/jwks.json"
  }

  rabbitmq_environment = {
    RABBITMQ_HOST                  = local.rabbitmq_host
    RABBITMQ_AMQP_PORT             = "5672"
    SPRING_RABBITMQ_SSL_ENABLED    = "false"
    RABBITMQ_LISTENER_AUTO_STARTUP = "true"
  }

  rabbitmq_secrets = {
    RABBITMQ_USER = "${module.secrets.rabbitmq_secret_arn}:username::"
    RABBITMQ_PASS = "${module.secrets.rabbitmq_secret_arn}:password::"
  }

  service_environment = {
    for name, service in local.services : name => merge(
      local.common_environment,
      {
        SERVER_PORT           = tostring(service.port)
        SPRING_DATASOURCE_URL = "jdbc:postgresql://${module.rds.endpoint}:${module.rds.port}/${module.rds.database_name_by_service[name]}"
      },
      name == "identity" ? {
        JWT_ISSUER = module.apigw.api_endpoint
        AD_ENABLED = tostring(var.ad_enabled)
        AD_URL     = var.ad_url
      } : {},
      contains(["workforce", "consumption"], name) ? local.rabbitmq_environment : {},
      # Test data (same as local) is loaded only in QA, never in production.
      name == "catalog" && var.environment == "qa" ? {
        CATALOG_DATA_LOCATIONS = "optional:classpath:db/demo-data.sql"
      } : {},
      name == "consumption" ? {
        ORGANIZATION_SERVICE_URL = local.internal_base_url
      } : {}
    )
  }

  service_secrets = {
    for name, service in local.services : name => merge(
      {
        SPRING_DATASOURCE_USERNAME = "${module.secrets.db_service_secret_arns[name]}:username::"
        SPRING_DATASOURCE_PASSWORD = "${module.secrets.db_service_secret_arns[name]}:password::"
      },
      name == "identity" ? {
        JWT_PRIVATE_KEY_PEM = "${module.secrets.jwt_secret_arn}:private_key::"
        JWT_PUBLIC_KEY_PEM  = "${module.secrets.jwt_secret_arn}:public_key::"
      } : {},
      contains(["workforce", "consumption"], name) ? local.rabbitmq_secrets : {}
    )
  }

  health_check = {
    for name, service in local.services : name => [
      "CMD-SHELL",
      "curl -fsS http://localhost:${service.port}/actuator/health/liveness || exit 1"
    ]
  }

  other_services = {
    for name, service in local.services : name => service if name != "identity"
  }
}

data "aws_rds_engine_version" "postgres" {
  engine       = "postgres"
  version      = "16"
  default_only = true
}

module "ecr" {
  source = "../../modules/ecr"

  environment          = var.environment
  image_tag_mutability = "MUTABLE"
  max_image_count      = 10
  common_tags          = local.common_tags
}

module "web" {
  source = "../../modules/web"

  bucket_name = "${local.name_slug}-${var.environment}-web-${var.aws_account_id}"
}

module "network" {
  source = "../../modules/network"

  name                 = local.resource_prefix
  vpc_cidr             = local.profile.vpc_cidr
  availability_zones   = local.availability_zones
  public_subnet_cidrs  = local.profile.public_subnet_cidrs
  private_subnet_cidrs = local.profile.private_subnet_cidrs
  enable_nat_gateway   = true
  app_ports            = [for service in local.services : service.port]
  admin_ssh_cidrs      = var.admin_ssh_cidrs
  mq_port              = 5672
  tags                 = local.common_tags
}

module "secrets" {
  source = "../../modules/secrets"

  project_name            = local.name_slug
  environment             = var.environment
  secret_names            = ["directory-bind"]
  database_services       = keys(local.services)
  recovery_window_in_days = local.profile.secret_recovery_days
  tags                    = local.common_tags
}

module "rds" {
  source = "../../modules/rds"

  project_name            = local.name_slug
  environment             = var.environment
  subnet_ids              = module.network.private_subnet_ids
  security_group_ids      = [module.network.data_security_group_id]
  engine_version          = data.aws_rds_engine_version.postgres.version
  instance_class          = local.profile.rds_instance_class
  allocated_storage       = local.profile.rds_storage_gib
  max_allocated_storage   = local.profile.rds_max_storage_gib
  multi_az                = local.profile.rds_multi_az
  backup_retention_period = local.profile.rds_backup_days
  deletion_protection     = local.profile.rds_deletion_guard
  skip_final_snapshot     = local.profile.rds_skip_final
  databases               = keys(local.services)
  tags                    = local.common_tags
}

module "rabbitmq" {
  source = "../../modules/rabbitmq"

  project_name        = local.name_slug
  environment         = var.environment
  subnet_id           = module.network.private_subnet_ids[0]
  security_group_ids  = [module.network.data_security_group_id]
  rabbitmq_secret_arn = module.secrets.rabbitmq_secret_arn
  instance_type       = "t3.small"
  tags                = local.common_tags
}

module "alb" {
  source = "../../modules/alb"

  project_name             = local.name_slug
  environment              = var.environment
  vpc_id                   = module.network.vpc_id
  subnet_ids               = module.network.private_subnet_ids
  security_group_ids       = [module.network.alb_security_group_id]
  default_target_group_key = "identity"
  tags                     = local.common_tags

  target_groups = {
    for name, service in local.services : name => {
      port          = service.port
      path_patterns = service.path_patterns
      priority      = service.priority
    }
  }
}

module "apigw" {
  source = "../../modules/apigw"

  project_name           = local.name_slug
  environment            = var.environment
  private_subnet_ids     = module.network.private_subnet_ids
  security_group_ids     = [module.network.apigw_security_group_id]
  alb_listener_arn       = module.alb.http_listener_arn
  cors_allow_origins     = local.cors_origins
  throttling_rate_limit  = local.profile.api_rate_limit
  throttling_burst_limit = local.profile.api_burst_limit
  tags                   = local.common_tags
}

# identity creates the shared cluster and the Cloud Map namespace.
module "ecs_identity" {
  source = "../../modules/ecs"

  project_name              = local.name_slug
  environment               = var.environment
  vpc_id                    = module.network.vpc_id
  private_subnet_ids        = module.network.private_subnet_ids
  security_group_ids        = [module.network.ecs_security_group_id]
  enable_service_discovery  = false
  service_name              = "identity"
  container_name            = "identity-service"
  container_image           = "${module.ecr.repository_urls["identity"]}:${var.image_tag}"
  container_port            = local.services["identity"].port
  task_cpu                  = local.profile.task_cpu
  task_memory               = local.profile.task_memory
  desired_count             = local.profile.desired_count
  target_group_arn          = module.alb.target_group_arns["identity"]
  environment_variables     = local.service_environment["identity"]
  secrets                   = local.service_secrets["identity"]
  container_health_check    = local.health_check["identity"]
  log_retention_days        = local.profile.log_retention_days
  enable_container_insights = local.profile.container_insights
  tags                      = local.common_tags
}

module "ecs_services" {
  source   = "../../modules/ecs"
  for_each = local.other_services

  project_name              = local.name_slug
  environment               = var.environment
  vpc_id                    = module.network.vpc_id
  create_cluster            = false
  existing_cluster_id       = module.ecs_identity.cluster_id
  enable_service_discovery  = false
  private_subnet_ids        = module.network.private_subnet_ids
  security_group_ids        = [module.network.ecs_security_group_id]
  service_name              = each.key
  container_name            = "${each.key}-service"
  container_image           = "${module.ecr.repository_urls[each.key]}:${var.image_tag}"
  container_port            = each.value.port
  task_cpu                  = local.profile.task_cpu
  task_memory               = local.profile.task_memory
  desired_count             = local.profile.desired_count
  target_group_arn          = module.alb.target_group_arns[each.key]
  environment_variables     = local.service_environment[each.key]
  secrets                   = local.service_secrets[each.key]
  container_health_check    = local.health_check[each.key]
  log_retention_days        = local.profile.log_retention_days
  enable_container_insights = local.profile.container_insights
  tags                      = local.common_tags
}

module "bastion" {
  source = "../../modules/bastion"

  project_name           = local.name_slug
  environment            = var.environment
  subnet_id              = module.network.public_subnet_ids[0]
  security_group_ids     = [module.network.bastion_security_group_id]
  db_host                = module.rds.endpoint
  db_port                = module.rds.port
  db_master_secret_arn   = module.rds.master_user_secret_arn
  db_service_secret_arns = module.secrets.db_service_secret_arns
  tags                   = local.common_tags
}
