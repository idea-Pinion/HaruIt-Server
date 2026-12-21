output "site_url" {
  description = "프론트 + API 접속 주소"
  value       = "https://${var.domain_name}"
}

output "swagger_url" {
  description = "Swagger UI 주소 (EC2 Caddy 직접)"
  value       = "https://${local.api_domain}/swagger-ui/index.html"
}

output "app_instance_id" {
  description = "SSM 접속/배포 대상 EC2 인스턴스 ID"
  value       = module.app_server.instance_id
}

output "app_public_ip" {
  description = "앱 서버 고정 IP"
  value       = module.app_server.public_ip
}

output "frontend_bucket_name" {
  description = "프론트 빌드 결과물 업로드 버킷"
  value       = module.static_site.bucket_name
}

output "cloudfront_distribution_id" {
  description = "프론트 배포 후 캐시 무효화에 쓰는 배포 ID"
  value       = module.static_site.distribution_id
}

output "backend_deploy_role_arn" {
  description = "이 레포 GitHub Actions에서 assume할 Role ARN"
  value       = module.github_oidc.backend_deploy_role_arn
}

output "mail_from_address" {
  description = "서버 .env의 MAIL_FROM에 넣을 발송 주소"
  value       = local.mail_from_address
}

output "frontend_deploy_role_arn" {
  description = "프론트 레포 GitHub Actions에서 assume할 Role ARN"
  value       = module.github_oidc.frontend_deploy_role_arn
}
