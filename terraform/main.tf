module "app_server" {
  source = "./modules/app-server"

  name_prefix   = local.name_prefix
  instance_name = var.project
  instance_type = var.instance_type
}

module "static_site" {
  source = "./modules/static-site"

  name_prefix         = local.name_prefix
  domain_name         = var.domain_name
  acm_certificate_arn = aws_acm_certificate_validation.site.certificate_arn
  api_origin_domain   = local.api_domain
}

module "github_oidc" {
  source = "./modules/github-oidc"

  name_prefix         = local.name_prefix
  backend_repository  = var.backend_repository
  frontend_repository = var.frontend_repository
  app_instance_arn    = module.app_server.instance_arn
  frontend_bucket_arn = module.static_site.bucket_arn
  distribution_arn    = module.static_site.distribution_arn
}
