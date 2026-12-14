output "instance_id" {
  description = "Bastion EC2 instance ID."
  value       = aws_instance.this.id
}

output "private_ip" {
  description = "Bastion private IPv4 address."
  value       = aws_instance.this.private_ip
}

output "public_ip" {
  description = "Bastion public IPv4 address, if assigned."
  value       = aws_instance.this.public_ip
}

output "security_group_id" {
  description = "Bastion security group ID."
  value       = aws_security_group.this.id
}