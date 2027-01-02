output "broker_id" {
  description = "Amazon MQ RabbitMQ broker ID."
  value       = aws_mq_broker.this.id
}

output "broker_arn" {
  description = "Amazon MQ RabbitMQ broker ARN."
  value       = aws_mq_broker.this.arn
}

output "broker_name" {
  description = "Amazon MQ RabbitMQ broker name."
  value       = aws_mq_broker.this.broker_name
}

output "broker_instances" {
  description = "RabbitMQ broker instance information."
  value       = aws_mq_broker.this.instances
}

output "broker_console_url" {
  description = "RabbitMQ management console URL."
  value       = try(aws_mq_broker.this.instances[0].console_url, null)
}

output "broker_endpoints" {
  description = "RabbitMQ protocol endpoints."
  value       = try(aws_mq_broker.this.instances[0].endpoints, [])
}

output "broker_amqps_endpoint" {
  description = "Secure AMQP endpoint for Spring RabbitMQ clients."
  value       = try(aws_mq_broker.this.instances[0].endpoints[0], null)
}
