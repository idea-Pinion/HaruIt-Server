variable "name_prefix" {
  description = "리소스 이름 접두사"
  type        = string
}

variable "domain_name" {
  description = "프론트를 서비스할 도메인"
  type        = string
}

variable "acm_certificate_arn" {
  description = "us-east-1에서 발급·검증된 ACM 인증서 ARN"
  type        = string
}

variable "api_origin_domain" {
  description = "/api/* 요청을 전달할 오리진 도메인"
  type        = string
}

variable "price_class" {
  description = "CloudFront 엣지 범위"
  type        = string
  default     = "PriceClass_200"
}
