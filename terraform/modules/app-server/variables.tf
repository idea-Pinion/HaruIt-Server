variable "name_prefix" {
  description = "리소스 이름 접두사"
  type        = string
}

variable "instance_type" {
  description = "EC2 인스턴스 타입"
  type        = string
  default     = "t4g.small"
}

variable "root_volume_size" {
  description = "루트 EBS 크기(GiB)"
  type        = number
  default     = 20
}

variable "swap_size_mb" {
  description = "스왑 파일 크기(MB)"
  type        = number
  default     = 2048
}

variable "compose_version" {
  description = "설치할 Docker Compose 플러그인 버전"
  type        = string
  default     = "v5.8.1"
}

variable "app_dir" {
  description = "compose 파일과 .env를 둘 서버 디렉터리"
  type        = string
  default     = "/opt/haruit"
}

variable "instance_name" {
  description = "EC2 Name 태그 (콘솔 표시 이름이자 일일 스냅샷 대상 태그)"
  type        = string
}
