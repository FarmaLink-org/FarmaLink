output "vpc_id" {
  description = "VPC identifier."
  value       = aws_vpc.this.id
}

output "vpc_cidr" {
  description = "VPC CIDR block."
  value       = aws_vpc.this.cidr_block
}

output "internet_gateway_id" {
  description = "Internet Gateway identifier."
  value       = aws_internet_gateway.this.id
}

output "public_subnet_ids" {
  description = "Public subnet identifiers."
  value       = aws_subnet.public[*].id
}

output "private_subnet_ids" {
  description = "Private subnet identifiers."
  value       = aws_subnet.private[*].id
}

output "public_route_table_id" {
  description = "Public route table identifier."
  value       = aws_route_table.public.id
}

output "private_route_table_ids" {
  description = "Private route table identifiers."
  value       = aws_route_table.private[*].id
}

output "nat_gateway_ids" {
  description = "NAT Gateway identifiers."
  value       = aws_nat_gateway.this[*].id
}

output "apigw_security_group_id" {
  description = "API Gateway VPC Link security group."
  value       = aws_security_group.apigw.id
}

output "alb_security_group_id" {
  description = "ALB security group."
  value       = aws_security_group.alb.id
}

output "ecs_security_group_id" {
  description = "ECS security group."
  value       = aws_security_group.ecs.id
}

output "data_security_group_id" {
  description = "PostgreSQL and RabbitMQ security group."
  value       = aws_security_group.data.id
}

output "bastion_security_group_id" {
  description = "Bastion security group."
  value       = aws_security_group.bastion.id
}

