output "load_balancer_id" {
  description = "ALB ID."
  value       = aws_lb.this.id
}

output "load_balancer_arn" {
  description = "ALB ARN."
  value       = aws_lb.this.arn
}

output "load_balancer_dns_name" {
  description = "Internal ALB DNS name."
  value       = aws_lb.this.dns_name
}

output "load_balancer_zone_id" {
  description = "ALB canonical hosted zone ID."
  value       = aws_lb.this.zone_id
}

output "http_listener_arn" {
  description = "HTTP listener ARN."
  value       = aws_lb_listener.http.arn
}

output "target_group_arns" {
  description = "Target group ARNs indexed by microservice key."
  value = {
    for key, target_group in aws_lb_target_group.this :
    key => target_group.arn
  }
}

output "target_group_arn" {
  description = "Default target group ARN."
  value       = aws_lb_target_group.this[var.default_target_group_key].arn
}