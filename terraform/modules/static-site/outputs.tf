output "bucket_name" {
  description = "프론트 빌드 결과물을 올릴 S3 버킷 이름"
  value       = aws_s3_bucket.frontend.bucket
}

output "bucket_arn" {
  description = "프론트 S3 버킷 ARN"
  value       = aws_s3_bucket.frontend.arn
}

output "distribution_id" {
  description = "CloudFront 배포 ID (캐시 무효화에 사용)"
  value       = aws_cloudfront_distribution.this.id
}

output "distribution_arn" {
  description = "CloudFront 배포 ARN"
  value       = aws_cloudfront_distribution.this.arn
}

output "distribution_domain_name" {
  description = "CloudFront 기본 도메인"
  value       = aws_cloudfront_distribution.this.domain_name
}

output "distribution_hosted_zone_id" {
  description = "Route53 alias 레코드에 쓰는 CloudFront hosted zone ID"
  value       = aws_cloudfront_distribution.this.hosted_zone_id
}
