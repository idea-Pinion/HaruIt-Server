variable "aws_region" {
  description = "메인 리전"
  type        = string
  default     = "ap-northeast-2"
}

variable "project" {
  description = "리소스 이름과 태그에 쓰는 프로젝트 이름"
  type        = string
  default     = "haruit"
}

variable "environment" {
  description = "환경 이름"
  type        = string
  default     = "prod"
}

variable "domain_name" {
  description = "구매한 도메인"
  type        = string
}

variable "api_subdomain" {
  description = "EC2(Caddy)로 직접 연결되는 API 서브도메인. Swagger도 여기서 연다"
  type        = string
  default     = "api"
}

variable "instance_type" {
  description = "앱 서버 인스턴스 타입"
  type        = string
  default     = "t4g.small"
}

variable "backend_repository" {
  description = "이 레포 (owner/repo, 대소문자 정확히)"
  type        = string
  default     = "idea-Pinion/HaruIt-Server"
}

variable "frontend_repository" {
  description = "프론트 레포 (owner/repo, 대소문자 정확히)"
  type        = string
}

variable "budget_limit_usd" {
  description = "월 예산 한도(USD). 실제 비용 80%, 예상 비용 100%에서 메일 알림"
  type        = number
  default     = 10
}

variable "budget_alert_email" {
  description = "예산 알림을 받을 이메일"
  type        = string
}
