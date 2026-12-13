terraform {
  backend "s3" {
    key          = "haruit/prod/terraform.tfstate"
    region       = "ap-northeast-2"
    encrypt      = true
    use_lockfile = true
  }
}
