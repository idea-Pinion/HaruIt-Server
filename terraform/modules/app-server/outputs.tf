output "instance_id" {
  description = "EC2 인스턴스 ID"
  value       = aws_instance.app.id
}

output "instance_arn" {
  description = "EC2 인스턴스 ARN"
  value       = aws_instance.app.arn
}

output "role_name" {
  description = "EC2 인스턴스 역할 이름 (SES 발송 등 추가 권한을 붙일 때 사용)"
  value       = aws_iam_role.app.name
}

output "public_ip" {
  description = "고정 퍼블릭 IP"
  value       = aws_eip.app.public_ip
}

output "security_group_id" {
  description = "앱 서버 Security Group ID"
  value       = aws_security_group.app.id
}
