variable "aws_region" {
  description = "state 버킷을 만들 리전"
  type        = string
  default     = "ap-northeast-2"
}

variable "project" {
  description = "리소스 이름과 태그에 쓰는 프로젝트 이름"
  type        = string
  default     = "haruit"
}

variable "environment" {
  description = "태그에 쓰는 환경 이름"
  type        = string
  default     = "prod"
}

variable "domain_name" {
  description = "구매한 도메인"
  type        = string
}

variable "force_destroy" {
  description = "true면 객체가 남아 있어도 state 버킷을 삭제한다. 행사 후 정리할 때만 true로 바꿔서 apply한 뒤 destroy"
  type        = bool
  default     = false
}
