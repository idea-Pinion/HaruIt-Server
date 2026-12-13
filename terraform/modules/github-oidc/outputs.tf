output "backend_deploy_role_arn" {
  description = "백엔드 레포 GitHub Actions에서 assume할 Role ARN"
  value       = aws_iam_role.backend_deploy.arn
}

output "frontend_deploy_role_arn" {
  description = "프론트 레포 GitHub Actions에서 assume할 Role ARN"
  value       = aws_iam_role.frontend_deploy.arn
}
