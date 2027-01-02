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

output "ssm_session_command" {
  description = "Command to open a shell on the bastion with SSM Session Manager."
  value       = "aws ssm start-session --target ${aws_instance.this.id} --region ${data.aws_region.current.name}"
}

output "db_port_forward_command" {
  description = "Command to forward the RDS port to localhost:15432 through the bastion (SSM)."
  value       = "aws ssm start-session --target ${aws_instance.this.id} --region ${data.aws_region.current.name} --document-name AWS-StartPortForwardingSessionToRemoteHost --parameters host=${var.db_host},portNumber=${var.db_port},localPortNumber=15432"
}

output "init_databases_command" {
  description = "Command (run on the bastion) that re-runs the idempotent database bootstrap."
  value       = "sudo /opt/farmalink/init-databases.sh"
}
