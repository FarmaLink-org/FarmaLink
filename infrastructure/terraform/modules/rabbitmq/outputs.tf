output "instance_id" {
  description = "RabbitMQ EC2 instance ID."
  value       = aws_instance.this.id
}

output "private_ip" {
  description = "Private IP address used by the microservices as RABBITMQ_HOST."
  value       = aws_instance.this.private_ip
}

output "amqp_port" {
  description = "Plain AMQP port exposed inside the VPC."
  value       = 5672
}

output "management_port" {
  description = "Management UI port (reach it through SSM port forwarding)."
  value       = 15672
}
