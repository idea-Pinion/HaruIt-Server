locals {
  name_prefix = "${var.project}-${var.environment}"
  api_domain  = "${var.api_subdomain}.${var.domain_name}"

  default_tags = {
    Project     = var.project
    Environment = var.environment
    ManagedBy   = "terraform"
    Repository  = var.backend_repository
  }
}
