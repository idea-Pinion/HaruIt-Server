output "instance_id" {
  description = "EC2 인스턴스 ID"
  value       = aws_instance.app.id
}

output "instance_arn" {
  description = "EC2 인스턴스 ARN"
  value       = aws_instance.app.arn
}

output "public_ip" {
  description = "고정 퍼블릭 IP"
  value       = aws_eip.app.public_ip
}

output "security_group_id" {
  description = "앱 서버 Security Group ID"
  value       = aws_security_group.app.id
}
