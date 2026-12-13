variable "name_prefix" {
  description = "리소스 이름 접두사"
  type        = string
}

variable "backend_repository" {
  description = "백엔드 배포 Role을 쓸 GitHub 레포"
  type        = string
}

variable "backend_branch" {
  description = "백엔드 배포를 허용할 브랜치"
  type        = string
  default     = "main"
}

variable "frontend_repository" {
  description = "프론트 배포 Role을 쓸 GitHub 레포"
  type        = string
}

variable "frontend_branch" {
  description = "프론트 배포를 허용할 브랜치"
  type        = string
  default     = "main"
}

variable "app_instance_arn" {
  description = "백엔드 배포 Role이 SSM 명령을 보낼 수 있는 EC2 인스턴스 ARN"
  type        = string
}

variable "frontend_bucket_arn" {
  description = "프론트 배포 Role이 업로드할 S3 버킷 ARN"
  type        = string
}

variable "distribution_arn" {
  description = "프론트 배포 Role이 캐시를 무효화할 CloudFront 배포 ARN"
  type        = string
}
