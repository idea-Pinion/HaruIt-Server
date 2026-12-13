output "state_bucket_name" {
  description = "main 스택 init 시 -backend-config=\"bucket=...\"에 넣을 값"
  value       = aws_s3_bucket.tfstate.bucket
}

output "hosted_zone_id" {
  description = "Route53 hosted zone ID"
  value       = aws_route53_zone.main.zone_id
}

output "name_servers" {
  description = "도메인 구매처(가비아 등)의 네임서버 설정에 등록할 4개 값"
  value       = aws_route53_zone.main.name_servers
}
